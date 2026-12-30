import type { Category } from '@swapverse/api';
import { expect, test } from 'vitest';
import { pathTo, plainText, wantedRows } from './categories';

const category = (slug: string, children: Category[] = []): Category => ({
  slug,
  name: slug.toUpperCase(),
  listings: 0,
  children,
});
const tree = [
  category('music', [
    category('guitars', [category('acoustic'), category('electric')]),
    category('drums', [category('sets'), category('sticks')]),
  ]),
];

test('a path starts from the group', () => {
  expect(pathTo(tree, 'electric').map(({ slug }) => slug)).toEqual([
    'music',
    'guitars',
    'electric',
  ]);
  expect(pathTo(tree, 'nothing')).toEqual([]);
});

test('a whole kind is one row', () => {
  const rows = wantedRows(tree, [category('acoustic'), category('electric'), category('sets')]);
  expect(rows).toEqual([
    {
      slug: 'guitars',
      name: 'GUITARS',
      group: 'MUSIC',
      slugs: ['acoustic', 'electric'],
      whole: true,
    },
    { slug: 'sets', name: 'SETS', group: 'MUSIC, DRUMS', slugs: ['sets'], whole: false },
  ]);
});

test('names are searched without accents', () => {
  expect(plainText('Šatori i Đembe')).toBe('satori i djembe');
});
