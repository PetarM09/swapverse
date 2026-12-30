import { expect, test } from 'vitest';
import { readFilters, toQuery, writeFilters } from './filters';

const read = (address: string) => readFilters(new URLSearchParams(address));

test('a search survives the way to the address and back', () => {
  const address =
    '?q=gitara&category=gitare&minCondition=GOOD&minValue=500000&maxKm=10&courier=true&sort=NEAREST&page=2';
  expect(new URLSearchParams(writeFilters(read(address)))).toEqual(new URLSearchParams(address));
  expect(writeFilters(read(''))).toBe('');
});

test('what makes no sense in an address is left out', () => {
  const filters = read('?minCondition=BEST&minValue=-1&maxKm=9999&page=x&sort=CHEAPEST&q=%20');
  expect(writeFilters(filters)).toBe('');
});

test('distance needs a place to measure from', () => {
  const filters = read('?maxKm=5&sort=NEAREST');
  expect(toQuery(filters, false)).toMatchObject({ maxKm: undefined, sort: undefined });
  expect(toQuery(filters, true)).toMatchObject({ maxKm: 5, sort: 'NEAREST' });
  expect(toQuery(read('?maxKm=5&near=3&nearName=Telep'), false)).toMatchObject({
    maxKm: 5,
    near: 3,
  });
  expect(toQuery(read('?near=3&nearName=Telep'), false)).not.toHaveProperty('nearName');
});
