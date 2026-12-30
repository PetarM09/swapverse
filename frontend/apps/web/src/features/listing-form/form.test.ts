import type { MyListing } from '@swapverse/api';
import { expect, test } from 'vitest';
import {
  contentOf,
  emptyContent,
  isEmpty,
  itemErrors,
  toDraftChange,
  toPreferencesChange,
  valueErrors,
  wantsOf,
} from './form';

const listing: MyListing = {
  id: 7,
  status: 'ACTIVE',
  version: 2,
  title: 'Gradski bicikl',
  description: 'Nove gume.',
  category: [
    { slug: 'bicikli', name: 'Bicikli' },
    { slug: 'gradski-bicikli', name: 'Gradski bicikli' },
  ],
  condition: 'GOOD',
  valueMinor: 2_200_000,
  courier: true,
  photos: [{ id: 'a', url: '/a', smallUrl: '/a?size=small' }],
  createdAt: '2026-12-15T10:00:00Z',
  publishedAt: '2026-12-15T10:00:00Z',
  changedAt: '2026-12-15T10:00:00Z',
  wants: {
    version: 3,
    categories: [{ slug: 'akusticne-gitare', name: 'Akustične gitare' }],
    acceptRelated: true,
    minCondition: 'USED',
    maxPayMinor: 500_000,
    maxReceiveMinor: null,
    maxDistanceKm: 4,
  },
};

test('a listing goes to the form and back unchanged', () => {
  expect(toDraftChange(contentOf(listing))).toEqual({
    title: 'Gradski bicikl',
    description: 'Nove gume.',
    category: 'gradski-bicikli',
    condition: 'GOOD',
    valueMinor: 2_200_000,
    courier: true,
    photos: ['a'],
  });
  expect(toPreferencesChange(wantsOf(listing.wants), 3)).toMatchObject({
    basedOn: 3,
    categories: ['akusticne-gitare'],
    maxPayMinor: 500_000,
    maxReceiveMinor: null,
  });
});

test('no limit and a limit of nothing are not the same', () => {
  const wants = wantsOf(listing.wants);
  expect(toPreferencesChange({ ...wants, maxReceive: '0' }, 3).maxReceiveMinor).toBe(0);
  expect(toPreferencesChange({ ...wants, maxReceive: '' }, 3).maxReceiveMinor).toBeNull();
});

test('an unfinished draft is saved without what is missing', () => {
  const change = toDraftChange(emptyContent);
  expect(change.category).toBeUndefined();
  expect(change.valueMinor).toBeUndefined();
  expect(Object.keys(itemErrors(emptyContent))).toEqual([
    'photos',
    'title',
    'category',
    'description',
  ]);
  expect(isEmpty(valueErrors(contentOf(listing)))).toBe(true);
});
