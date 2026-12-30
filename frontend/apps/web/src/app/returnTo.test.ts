import { expect, test } from 'vitest';
import { safeReturnTo, signInPath } from './returnTo';

test('after signing in a person stays inside the app', () => {
  expect(safeReturnTo('/listings/12?wish=1')).toBe('/listings/12?wish=1');
  for (const elsewhere of [null, '', '//evil.example', '/\\evil.example', 'https://evil.example']) {
    expect(safeReturnTo(elsewhere)).toBe('/listings');
  }
  expect(signInPath('/listings/12?wish=1')).toBe('/sign-in?returnTo=%2Flistings%2F12%3Fwish%3D1');
});
