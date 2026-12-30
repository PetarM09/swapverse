import type { Condition } from '@swapverse/api';

/** From best to worst. */
export const CONDITIONS = [
  'NEW',
  'LIKE_NEW',
  'GOOD',
  'USED',
  'DAMAGED',
] as const satisfies readonly Condition[];

/** One step worse is still offered, but damaged items only to those who chose them. */
export function alsoOffered(wanted: Condition): Condition | null {
  const next = CONDITIONS[CONDITIONS.indexOf(wanted) + 1];
  return next === undefined || next === 'DAMAGED' ? null : next;
}

/** Which values fit an item: from its value minus the cash received to its value plus the cash paid. */
export function valueWindow(
  valueMinor: number,
  maxPayMinor: number,
  maxReceiveMinor: number | null,
) {
  return {
    fromMinor: maxReceiveMinor === null ? null : Math.max(0, valueMinor - maxReceiveMinor),
    toMinor: valueMinor + maxPayMinor,
  };
}
