import axios, { AxiosInstance } from 'axios';

export function resolveGatewayBaseUrl(rawUrl?: string): string {
  const trimmed = rawUrl?.trim();
  if (!trimmed) {
    return '/api/v1';
  }
  const normalized = trimmed.replace(/\/+$/, '');
  return normalized || '/api/v1';
}

export const API_GATEWAY_BASE_URL = resolveGatewayBaseUrl(import.meta.env.VITE_API_GATEWAY_URL);

export function getOrderRequestError(error: unknown, fallback: string): string {
  if (!axios.isAxiosError<{ message?: unknown; messages?: { reservationTime?: unknown } }>(error)) {
    return fallback;
  }

  if (!error.response || error.response.status >= 500) {
    return 'Không thể xác nhận kết quả gửi đơn. Vui lòng kiểm tra lịch sử đơn trước khi thử lại.';
  }

  const { data } = error.response;
  const message = data?.messages?.reservationTime ?? data?.message;
  return typeof message === 'string' && message.trim() ? message : fallback;
}

// Helper để lấy Token hiện tại từ localStorage
const getAuthToken = (): string | null => {
  try {
    const authStorage = localStorage.getItem('auth-storage');
    if (authStorage) {
      const parsed = JSON.parse(authStorage);
      return parsed.state?.token || null;
    }
  } catch (e) {
    console.error('Lỗi khi đọc token từ localStorage', e);
  }
  return null;
};

// Hàm gắn Interceptor gắn Token và xử lý response
const setupInterceptors = (instance: AxiosInstance): AxiosInstance => {
  instance.interceptors.request.use((config) => {
    const token = getAuthToken();
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  }, (error) => {
    return Promise.reject(error);
  });

  instance.interceptors.response.use(
    (response) => response,
    (error) => {
      if (error.response?.status === 401) {
        console.warn('Phiên đăng nhập hết hạn hoặc không hợp lệ.');
      }
      return Promise.reject(error);
    }
  );

  return instance;
};

// Một điểm truy cập duy nhất qua API Gateway (Port 8080 ở local hoặc VITE_API_GATEWAY_URL trên Cloud)
export const apiClient = setupInterceptors(axios.create({
  baseURL: API_GATEWAY_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
}));

// Giữ các tên export theo nghiệp vụ nhưng tất cả đều đi qua cùng 1 API Gateway duy nhất
export const authApi = apiClient;
export const catalogApi = apiClient;
export const bookingApi = apiClient;
