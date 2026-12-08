import { describe, it, expect } from 'vitest';
import {
  API_GATEWAY_BASE_URL,
  apiClient,
  authApi,
  bookingApi,
  catalogApi,
  resolveGatewayBaseUrl,
} from '../api/client';
import { resolveRealtimeSocketUrl } from '../api/useRealtimeData';

describe('API Gateway Client Configuration', () => {
  it('tất cả client nghiệp vụ dùng chung một instance kết nối API Gateway', () => {
    expect(authApi).toBe(apiClient);
    expect(catalogApi).toBe(apiClient);
    expect(bookingApi).toBe(apiClient);
    expect(apiClient.defaults.baseURL).toBe(API_GATEWAY_BASE_URL);
  });

  it('chuẩn hóa đường dẫn gốc API Gateway chính xác', () => {
    expect(resolveGatewayBaseUrl(undefined)).toBe('/api/v1');
    expect(resolveGatewayBaseUrl('')).toBe('/api/v1');
    expect(resolveGatewayBaseUrl('  https://gateway.bepviet.vn/api/v1/  ')).toBe(
      'https://gateway.bepviet.vn/api/v1',
    );
  });

  it('xây dựng URL WebSocket đi qua API Gateway và chuyển đổi giao thức ws/wss', () => {
    expect(
      resolveRealtimeSocketUrl(undefined, '/api/v1', 'http://localhost:5173/staff/orders'),
    ).toBe('ws://localhost:5173/api/v1/realtime');

    expect(
      resolveRealtimeSocketUrl(
        undefined,
        'https://gateway.bepviet.vn/api/v1/',
        'https://app.bepviet.vn/',
      ),
    ).toBe('wss://gateway.bepviet.vn/api/v1/realtime');

    expect(
      resolveRealtimeSocketUrl(
        'wss://realtime.bepviet.vn/api/v1/realtime',
        'https://gateway.bepviet.vn/api/v1',
        'https://app.bepviet.vn/',
      ),
    ).toBe('wss://realtime.bepviet.vn/api/v1/realtime');
  });
});
