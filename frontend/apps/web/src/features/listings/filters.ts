import type { Condition, FindListingsData } from '@swapverse/api';
import { CONDITIONS } from '@swapverse/domain';

export const PAGE_SIZE = 24;

/** What the search page shows. All of it is in the address, so a search can be sent to somebody. */
export type Filters = Omit<NonNullable<FindListingsData['query']>, 'page' | 'size'> & {
  page: number;
  /** Only to show the place: `near` holds its id. */
  nearName?: string;
};

const SORTS = ['NEAREST', 'BEST'] as const;

const number = (params: URLSearchParams, name: string, min: number, max: number) => {
  const text = params.get(name);
  const value = Number(text);
  return text && Number.isInteger(value) && value >= min && value <= max ? value : undefined;
};

/** Anybody can write an address by hand, so everything that makes no sense is left out. */
export function readFilters(params: URLSearchParams): Filters {
  const condition = params.get('minCondition') as Condition;
  return {
    q: params.get('q')?.trim().slice(0, 100) || undefined,
    category: params.get('category') || undefined,
    minCondition: CONDITIONS.includes(condition) ? condition : undefined,
    minValue: number(params, 'minValue', 0, 1e10),
    maxValue: number(params, 'maxValue', 0, 1e10),
    near: number(params, 'near', 1, 1e9),
    nearName: params.get('nearName') || undefined,
    maxKm: number(params, 'maxKm', 1, 500),
    courier: params.get('courier') === 'true' || undefined,
    postedWithin: number(params, 'postedWithin', 1, 365),
    offer: number(params, 'offer', 1, 1e9),
    accepting: params.get('accepting') === 'true' || undefined,
    sort: SORTS.find((sort) => sort === params.get('sort')),
    page: number(params, 'page', 0, 100_000) ?? 0,
  };
}

/** The other way around; what is not set is not in the address. */
export function writeFilters(filters: Partial<Filters>): string {
  const params = new URLSearchParams();
  for (const [name, value] of Object.entries(filters)) {
    if (
      value !== undefined &&
      value !== '' &&
      value !== false &&
      !(name === 'page' && value === 0)
    ) {
      params.set(name, String(value));
    }
  }
  return params.size > 0 ? `?${params}` : '';
}

type Person = { hasPlace: boolean; signedIn: boolean };

/**
 * For the server. A limit or an order by distance makes sense only with a place to measure from, and
 * comparing only with a listing of the person.
 */
export function toQuery(filters: Filters, person: Person): FindListingsData['query'] {
  const measured = person.hasPlace || filters.near !== undefined;
  const offer = person.signedIn ? filters.offer : undefined;
  const possible = filters.sort === 'BEST' ? offer !== undefined : measured;
  const query: Filters = {
    ...filters,
    maxKm: measured ? filters.maxKm : undefined,
    offer,
    accepting: offer === undefined ? undefined : filters.accepting,
    sort: possible ? filters.sort : undefined,
  };
  delete query.nearName;
  return { ...query, size: PAGE_SIZE };
}
