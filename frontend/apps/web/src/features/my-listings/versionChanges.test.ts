import type { ListingVersion } from '@swapverse/api';
import { expect, test } from 'vitest';
import { versionChanges } from './versionChanges';

const first: ListingVersion = {
  version: 1,
  createdAt: '2026-12-15T21:47:00Z',
  title: 'Gradski bicikl',
  description: 'Nove gume.',
  category: [{ slug: 'gradski-bicikli', name: 'Gradski bicikli' }],
  condition: 'GOOD',
  valueMinor: 2_400_000,
  courier: false,
  photos: [{ id: 'a', url: '/a', smallUrl: '/a' }],
};

test('only what is different is shown', () => {
  const second = {
    ...first,
    version: 2,
    valueMinor: 2_200_000,
    description: 'Nove gume i sajle.',
  };
  expect(versionChanges(second, first)).toEqual([
    { label: 'Vrednost', before: '24.000 din', after: '22.000 din' },
    { label: 'Opis', after: 'Izmenjen' },
  ]);
});

test('the first version is described', () => {
  expect(versionChanges(first, undefined)).toEqual([
    { label: 'Objavljen oglas', after: '1 fotografija, dobro, 24.000 din' },
  ]);
});
