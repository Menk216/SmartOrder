export const RESTAURANT_TIME_ZONE = 'Asia/Ho_Chi_Minh';

const dateTimeFormatter = new Intl.DateTimeFormat('en-GB', {
  timeZone: RESTAURANT_TIME_ZONE,
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  second: '2-digit',
  hour12: false,
});

function getRestaurantLocalDateTime(instant: Date): string {
  const { year, month, day, hour, minute, second } = Object.fromEntries(
    dateTimeFormatter.formatToParts(instant).map(({ type, value }) => [type, value]),
  );
  const isoYear = year.length > 4 ? '+' + year.padStart(6, '0') : year.padStart(4, '0');
  const normalizedHour = hour === '24' ? '00' : hour;
  return `${isoYear}-${month}-${day}T${normalizedHour}:${minute}:${second}`;
}

export function getRestaurantDate(instant: Date): string {
  return getRestaurantLocalDateTime(instant).split('T')[0];
}

export function getTomorrowAtRestaurant(now: Date): string {
  const calendarDate = new Date(getRestaurantDate(now) + 'T00:00:00Z');
  calendarDate.setUTCDate(calendarDate.getUTCDate() + 1);
  return calendarDate.toISOString().slice(0, 10);
}

export function toReservationInstant(date: string, time: string): Date | null {
  const wallTime = `${date}T${time}:00`;
  const asUtc = new Date(wallTime + 'Z');
  if (!Number.isFinite(asUtc.getTime()) || asUtc.toISOString().slice(0, 19) !== wallTime) {
    return null;
  }

  // Tính độ lệch của giờ nhà hàng so với UTC tại thời điểm cần chuyển đổi.
  const offset = Date.parse(getRestaurantLocalDateTime(asUtc) + 'Z') - asUtc.getTime();
  if (!Number.isFinite(offset)) return null;

  const reservationInstant = new Date(asUtc.getTime() - offset);
  return getRestaurantLocalDateTime(reservationInstant) === wallTime ? reservationInstant : null;
}
