import { describe, expect, it } from 'vitest';
import { getRestaurantDate, getTomorrowAtRestaurant, toReservationInstant } from '../utils/reservationTime';

describe('Ngày giờ đặt bàn theo giờ Việt Nam', () => {
  it('đổi ngày đúng lúc 00:00 ở Việt Nam, kể cả khi sang năm mới', () => {
    const beforeMidnight = new Date('2026-12-31T16:59:59Z');
    const afterMidnight = new Date('2026-12-31T17:00:00Z');

    expect(getRestaurantDate(beforeMidnight)).toBe('2026-12-31');
    expect(getTomorrowAtRestaurant(beforeMidnight)).toBe('2027-01-01');
    expect(getRestaurantDate(afterMidnight)).toBe('2027-01-01');
    expect(getTomorrowAtRestaurant(afterMidnight)).toBe('2027-01-02');
  });

  it('chuyển giờ Việt Nam sang UTC, kể cả khi UTC còn ở ngày trước', () => {
    expect(toReservationInstant('2026-12-02', '18:30')?.toISOString()).toBe('2026-12-02T11:30:00.000Z');
    expect(toReservationInstant('2026-12-02', '00:15')?.toISOString()).toBe('2026-12-01T17:15:00.000Z');
  });

  it('chuyển đổi thời gian khi bước trung gian vượt sang năm có năm chữ số', () => {
    expect(toReservationInstant('9999-12-31', '18:00')?.toISOString()).toBe('9999-12-31T11:00:00.000Z');
  });

  it.each([
    ['2026-02-30', '18:30'],
    ['2026-12-02', '24:00'],
    ['2026-12-02', ''],
  ])('từ chối ngày giờ không hợp lệ %s %s', (date, time) => {
    expect(toReservationInstant(date, time)).toBeNull();
  });
});
