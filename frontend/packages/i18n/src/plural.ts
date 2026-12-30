const rules = new Intl.PluralRules('sr');

/** plural(3, 'pokušaj', 'pokušaja', 'pokušaja') */
export function plural(count: number, one: string, few: string, many: string): string {
  const form = rules.select(count);
  return form === 'one' ? one : form === 'few' ? few : many;
}
