import { expect, test } from 'vitest';
import {
  alsoOffered,
  formatClock,
  formatDate,
  formatDay,
  formatDistance,
  formatMoney,
  formatTimeLeft,
  parseDinars,
  ringSegments,
  tidyDinars,
  valueWindow,
} from './index';

test('money is shown in dinars without a sign', () => {
  expect(formatMoney(-300_000)).toBe('3.000 din');
  expect(formatMoney(123_456_700)).toBe('1.234.567 din');
});

test('the deadline is shown in Belgrade time', () => {
  const expiresAt = '2026-12-23T08:36:00Z';
  expect(formatDay(expiresAt)).toBe('sreda, 23. decembar');
  expect(formatClock(expiresAt)).toBe('9:36');
  expect(formatTimeLeft(expiresAt, new Date('2026-12-22T14:12:00Z'))).toBe('18 h 24 min');
  expect(formatTimeLeft(expiresAt, new Date('2026-12-24T00:00:00Z'))).toBe('0 min');
});

test('an amount is read the way people type it', () => {
  expect(parseDinars('22.000')).toBe(2_200_000);
  expect(parseDinars('0')).toBe(0);
  expect(parseDinars('')).toBeNull();
  expect(parseDinars('12,5')).toBeNull();
  expect(tidyDinars('0022000 din')).toBe('22.000');
  expect(tidyDinars('')).toBe('');
});

test('distance and date', () => {
  expect(formatDistance(3.4)).toBe('3,4 km');
  expect(formatDistance(4)).toBe('4 km');
  expect(formatDate('2026-12-31T23:30:00Z')).toBe('1. januar');
});

test('one step worse is offered, damaged only when chosen', () => {
  expect(alsoOffered('NEW')).toBe('LIKE_NEW');
  expect(alsoOffered('GOOD')).toBe('USED');
  expect(alsoOffered('USED')).toBeNull();
  expect(alsoOffered('DAMAGED')).toBeNull();
});

test('values that fit follow both cash limits', () => {
  expect(valueWindow(2_200_000, 500_000, 400_000)).toEqual({
    fromMinor: 1_800_000,
    toMinor: 2_700_000,
  });
  expect(valueWindow(300_000, 0, 400_000)).toEqual({ fromMinor: 0, toMinor: 300_000 });
  expect(valueWindow(300_000, 0, null).fromMinor).toBeNull();
});

test('a ring has one part per person', () => {
  expect(ringSegments(4, 40, 7, 2)).toHaveLength(4);
  expect(new Set(ringSegments(5, 40, 7, 2)).size).toBe(5);
});
