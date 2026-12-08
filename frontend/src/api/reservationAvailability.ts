import { bookingApi } from './client';

export async function getUnavailableTableIds(reservationTime: Date, signal: AbortSignal): Promise<Set<number>> {
  const response = await bookingApi.get<number[]>('/orders/table-availability', {
    params: { reservationTime: reservationTime.toISOString() },
    signal,
    timeout: 8_000,
  });
  return new Set(response.data);
}
