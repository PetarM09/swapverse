/** Amounts are whole numbers of para. The sign says who pays, so it is never printed. */
export function formatMoney(minor: number): string {
  return `${formatDinars(minor)} din`;
}

/** The same without the currency, for fields and ranges. */
export function formatDinars(minor: number): string {
  const dinars = Math.round(Math.abs(minor) / 100);
  return String(dinars).replace(/\B(?=(\d{3})+$)/g, '.');
}

/** What a person typed, e.g. "22.000", in para. Null for an empty field or anything that is not a whole number. */
export function parseDinars(text: string): number | null {
  const digits = text.replace(/[.\s]/g, '');
  return /^\d{1,9}$/.test(digits) ? Number(digits) * 100 : null;
}

/** Puts the dots in while the person types and drops everything that is not a digit. */
export function tidyDinars(text: string): string {
  const digits = text
    .replace(/\D/g, '')
    .replace(/^0+(?=\d)/, '')
    .slice(0, 9);
  return digits.replace(/\B(?=(\d{3})+$)/g, '.');
}
