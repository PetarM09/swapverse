import { expect, type Page } from '@playwright/test';
import { fileURLToPath } from 'node:url';

export const photo = (name: string) =>
  fileURLToPath(new URL(`../../../../sample-data/photos/${name}.jpg`, import.meta.url));

/** A new person for every test, so the tests do not depend on each other. */
export async function signUp(page: Page, firstName: string) {
  const email = `${firstName}.${Date.now()}.${Math.floor(Math.random() * 1e6)}@swapverse.test`;
  await page.goto('/sign-up');
  await page.getByLabel('Ime', { exact: true }).fill(firstName);
  await page.getByLabel('Prezime').fill('Testić');
  await page.getByLabel('E-adresa').fill(email.toLowerCase());
  await page.getByLabel('Lozinka', { exact: true }).fill('duga-lozinka-za-test');
  await page.getByLabel(/Imam najmanje 18 godina/).check();
  await page.getByRole('button', { name: 'Napravi nalog' }).click();
  await choosePlace(page, 'grbav', 'Grbavica, Novi Sad');
  return email;
}

export async function choosePlace(page: Page, typed: string, place: string) {
  await page.getByRole('combobox', { name: 'Deo grada' }).fill(typed);
  await page.getByRole('option', { name: place }).click();
  await page.getByRole('button', { name: 'Dalje' }).click();
  await page.waitForURL((url) => !url.pathname.startsWith('/welcome'));
}

type Item = {
  photo: string;
  title: string;
  category: string;
  value: string;
  /** Precise categories that are wanted in return */
  wants: string[];
};

/** All four steps, the review and publishing. */
export async function publish(page: Page, item: Item, start = '/my/listings/new/item') {
  await page.goto(start);
  await page.locator('input[type=file]').setInputFiles(photo(item.photo));
  await expect(page.getByText('Naslovna')).toBeVisible();
  await page.getByLabel('Naslov', { exact: true }).fill(item.title);
  await page.getByRole('button', { name: /Izaberi kategoriju/ }).click();
  await page.getByLabel('Nađi kategoriju').fill(item.category);
  await page.getByRole('button', { name: item.category, exact: true }).click();
  await page.getByLabel(/^Opis/).fill('Ispravan i čuvan, slika je od juče.');
  await page.getByRole('button', { name: 'Dalje' }).click();

  await page.getByRole('radio', { name: /^Dobro/ }).check();
  await page.getByLabel('Koliko vredi').fill(item.value);
  await page.getByRole('button', { name: 'Dalje' }).click();

  await page.getByRole('button', { name: 'Dodaj prvu kategoriju' }).click();
  for (const wanted of item.wants) {
    await page.getByLabel('Nađi kategoriju').fill(wanted);
    await page.getByRole('button', { name: wanted, exact: true }).click();
  }
  await page.getByRole('button', { name: 'Gotovo' }).click();
  await page.getByRole('button', { name: 'Dalje' }).click();

  await page.getByLabel('Najviše doplaćujem').fill('5000');
  await page.getByLabel('Najviše primam').fill('4000');
  await page.getByRole('button', { name: 'Pregledaj oglas' }).click();

  await page.getByLabel(/Predmet je moj/).check();
  await page.getByRole('button', { name: 'Objavi oglas' }).click();
  await expect(page.getByRole('heading', { name: 'Oglas je u potrazi' })).toBeVisible();
}
