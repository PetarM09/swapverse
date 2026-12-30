import { expect, test } from 'vitest';
import { readFilters, toQuery, writeFilters } from './filters';

const read = (address: string) => readFilters(new URLSearchParams(address));

const guest = { hasPlace: false, signedIn: false };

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
  expect(toQuery(filters, guest)).toMatchObject({ maxKm: undefined, sort: undefined });
  expect(toQuery(filters, { hasPlace: true, signedIn: true })).toMatchObject({
    maxKm: 5,
    sort: 'NEAREST',
  });
  expect(toQuery(read('?maxKm=5&near=3&nearName=Telep'), guest)).toMatchObject({
    maxKm: 5,
    near: 3,
  });
  expect(toQuery(read('?near=3&nearName=Telep'), guest)).not.toHaveProperty('nearName');
});

test('comparing needs an own listing', () => {
  const me = { hasPlace: true, signedIn: true };
  const compared = read('?offer=12&accepting=true&sort=BEST');

  expect(toQuery(compared, me)).toMatchObject({ offer: 12, accepting: true, sort: 'BEST' });
  expect(toQuery(compared, guest)).toMatchObject({
    offer: undefined,
    accepting: undefined,
    sort: undefined,
  });
  expect(toQuery(read('?accepting=true&sort=BEST'), me)).toMatchObject({
    accepting: undefined,
    sort: undefined,
  });
});
