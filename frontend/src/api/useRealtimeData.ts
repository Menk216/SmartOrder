import { useCallback, useEffect, useRef, useState } from 'react';
import { Client, ReconnectionTimeMode } from '@stomp/stompjs';
import { isAxiosError } from 'axios';
import { API_GATEWAY_BASE_URL } from './client';

const ordersTopic = { destination: '/topic/smartorder.orders.changed', id: 'orders' };
const tablesTopic = { destination: '/topic/smartorder.tables.changed', id: 'tables' };
export const ORDERS_TOPICS = [ordersTopic];
export const TABLES_TOPICS = [tablesTopic];
export const STAFF_TABLES_TOPICS = [tablesTopic, ordersTopic];

type LoadMode = 'initial' | 'manual' | 'background';
type Topic = { destination: string; id: string };

export function isRealtimeAccessError(error: unknown) {
  return isAxiosError(error) && (error.response?.status === 401 || error.response?.status === 403);
}

function getTokenExpiry(token: string): number | undefined {
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const { exp } = JSON.parse(window.atob(payload));
    return Number.isFinite(exp) ? exp * 1_000 : undefined;
  } catch {
    return undefined;
  }
}

export function resolveRealtimeSocketUrl(
  realtimeUrl?: string,
  gatewayBaseUrl: string = API_GATEWAY_BASE_URL,
  originHref: string = window.location.href,
): string {
  const normalizedGateway = gatewayBaseUrl.replace(/\/+$/, '');
  const target = realtimeUrl?.trim() || `${normalizedGateway}/realtime`;
  const url = new URL(target, originHref);
  if (url.protocol === 'http:') url.protocol = 'ws:';
  if (url.protocol === 'https:') url.protocol = 'wss:';
  if (url.protocol !== 'ws:' && url.protocol !== 'wss:') throw new Error('URL WebSocket không hợp lệ.');
  return url.href;
}

function getSocketUrl() {
  return resolveRealtimeSocketUrl(import.meta.env.VITE_REALTIME_URL, API_GATEWAY_BASE_URL, window.location.href);
}

export function useRealtimeData<T>(
  load: (signal: AbortSignal) => Promise<T>,
  topics: ReadonlyArray<Topic>,
  token?: string | null,
) {
  const [data, setData] = useState<T>();
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState<unknown>(null);
  const [live, setLive] = useState(false);
  const [deniedToken, setDeniedToken] = useState<string>();
  const accessDenied = Boolean(token && token === deniedToken);
  const request = useRef<(mode: LoadMode) => Promise<void>>(async () => {});
  const refresh = useCallback(() => request.current('manual'), []);
  const reload = useCallback(() => request.current('initial'), []);

  useEffect(() => {
    if (!token) return;
    const expiresAt = getTokenExpiry(token);
    if (expiresAt === undefined) return;

    let timer: number;
    const checkExpiry = () => {
      window.clearTimeout(timer);
      const remaining = expiresAt - Date.now();
      if (remaining <= 0) {
        setDeniedToken(token);
      } else {
        timer = window.setTimeout(checkExpiry, Math.min(remaining, 2_147_483_647));
      }
    };
    checkExpiry();
    document.addEventListener('visibilitychange', checkExpiry);
    return () => {
      window.clearTimeout(timer);
      document.removeEventListener('visibilitychange', checkExpiry);
    };
  }, [token]);

  useEffect(() => {
    const controller = new AbortController();
    const { signal } = controller;
    let running = false;
    let pending: LoadMode | undefined;
    let resolvePending: (() => void) | undefined;
    let pendingLoad: Promise<void> | undefined;
    setData(undefined);
    setError(null);
    setRefreshing(false);
    if (accessDenied) {
      setLoading(false);
      return;
    }

    async function fetchData(mode: LoadMode): Promise<void> {
      if (signal.aborted) return;
      if (running) {
        // Nếu tín hiệu đến giữa một lần đọc, đọc thêm lần nữa sau khi lần hiện tại hoàn tất.
        if (!pending || mode !== 'background') pending = mode;
        pendingLoad ??= new Promise<void>((resolve) => { resolvePending = resolve; });
        return pendingLoad;
      }
      running = true;
      if (mode === 'initial') setLoading(true);
      if (mode === 'manual') setRefreshing(true);
      try {
        const snapshot = await load(signal);
        if (signal.aborted) return;
        setData(snapshot);
        setError(null);
      } catch (err) {
        if (signal.aborted) return;
        if (token && isRealtimeAccessError(err)) {
          controller.abort();
          setDeniedToken(token);
        } else {
          setError(err);
        }
      } finally {
        running = false;
        if (!signal.aborted) {
          setLoading(false);
          setRefreshing(false);
          if (pending) {
            const next = pending;
            const resolve = resolvePending;
            pending = undefined;
            pendingLoad = undefined;
            resolvePending = undefined;
            void fetchData(next).finally(resolve);
          }
        }
      }
    }

    request.current = fetchData;
    void request.current('initial');
    return () => {
      controller.abort();
      resolvePending?.();
      request.current = async () => {};
    };
  }, [load, token, accessDenied]);

  useEffect(() => {
    setLive(false);
    if (accessDenied || token === null || import.meta.env.VITE_REALTIME_ENABLED === 'false') return;

    let brokerURL: string;
    try {
      brokerURL = getSocketUrl();
    } catch {
      return;
    }

    let disposed = false;
    let updateTimer: number | undefined;
    let receiptTimer: number | undefined;

    const scheduleRefresh = () => {
      if (disposed || updateTimer !== undefined) return;
      updateTimer = window.setTimeout(() => {
        updateTimer = undefined;
        void request.current('background');
      }, 100);
    };

    const client = new Client({
      brokerURL,
      connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
      connectionTimeout: 8_000,
      reconnectDelay: 2_000,
      maxReconnectDelay: 30_000,
      reconnectTimeMode: ReconnectionTimeMode.EXPONENTIAL,
      heartbeatIncoming: 10_000,
      heartbeatOutgoing: 10_000,
      discardWebsocketOnCommFailure: true,
      onConnect: () => {
        if (disposed) return;
        let remaining = topics.length;
        receiptTimer = window.setTimeout(() => client.forceDisconnect(), 8_000);
        topics.forEach(({ destination, id }) => {
          const receipt = `subscribed-${id}`;
          client.watchForReceipt(receipt, () => {
            if (disposed || --remaining !== 0) return;
            window.clearTimeout(receiptTimer);
            setLive(true);
            // Đọc lại sau khi broker xác nhận đăng ký để bù thay đổi trong lúc kết nối.
            scheduleRefresh();
          });
          client.subscribe(destination, scheduleRefresh, { id, receipt });
        });
      },
      onWebSocketClose: () => {
        window.clearTimeout(receiptTimer);
        if (!disposed) setLive(false);
      },
      onStompError: () => client.forceDisconnect(),
    });

    client.activate();
    return () => {
      disposed = true;
      window.clearTimeout(receiptTimer);
      window.clearTimeout(updateTimer);
      void client.deactivate({ force: true });
    };
  }, [topics, token, accessDenied]);

  useEffect(() => {
    const syncVisible = () => {
      if (document.visibilityState === 'visible') void request.current('background');
    };
    const timer = window.setInterval(syncVisible, live ? 60_000 : 15_000);
    document.addEventListener('visibilitychange', syncVisible);
    window.addEventListener('online', syncVisible);
    return () => {
      window.clearInterval(timer);
      document.removeEventListener('visibilitychange', syncVisible);
      window.removeEventListener('online', syncVisible);
    };
  }, [live]);

  return {
    data: accessDenied ? undefined : data,
    error,
    loading: !accessDenied && loading,
    refreshing: !accessDenied && refreshing,
    live: !accessDenied && live,
    accessDenied,
    refresh,
    reload,
  };
}
