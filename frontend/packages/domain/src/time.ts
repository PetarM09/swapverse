const timeZone = 'Europe/Belgrade';
const dayFormat = new Intl.DateTimeFormat('sr-Latn-RS', {
  weekday: 'long',
  day: 'numeric',
  month: 'long',
  timeZone,
});
const clockFormat = new Intl.DateTimeFormat('sr-Latn-RS', {
  hour: 'numeric',
  minute: '2-digit',
  hourCycle: 'h23',
  timeZone,
});

const dateFormat = new Intl.DateTimeFormat('sr-Latn-RS', {
  day: 'numeric',
  month: 'long',
  timeZone,
});

/** "23. decembar" */
export const formatDate = (iso: string) => dateFormat.format(new Date(iso));

/** "sreda, 23. decembar" */
export const formatDay = (iso: string) => dayFormat.format(new Date(iso));

/** "9:36" */
export const formatClock = (iso: string) => clockFormat.format(new Date(iso));

/** "18 h 24 min", rounded down so that the screen never promises more time than there is. */
export function formatTimeLeft(expiresAt: string, now: Date = new Date()): string {
  const minutes = Math.max(0, Math.floor((Date.parse(expiresAt) - now.getTime()) / 60_000));
  const hours = Math.floor(minutes / 60);
  return hours > 0 ? `${hours} h ${minutes % 60} min` : `${minutes} min`;
}
