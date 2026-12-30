/** "3,4 km" */
export function formatDistance(km: number): string {
  return `${String(Math.round(km * 10) / 10).replace('.', ',')} km`;
}
