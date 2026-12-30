import { expect, test } from '@playwright/test';
import { publish, signUp } from './person';

const bicycle = {
  photo: 'bicikl-plavi',
  title: 'Gradski bicikl, 28 inča',
  category: 'Gradski bicikli',
  value: '22000',
  wants: ['Analogni fotoaparati', 'Akustične gitare'],
};

test('a person signs up, publishes a listing, changes it and withdraws it', async ({ page }) => {
  await signUp(page, 'Milica');
  await publish(page, bicycle);

  await page.getByRole('link', { name: 'Pogledaj oglas' }).click();
  await expect(page.getByRole('heading', { name: bicycle.title })).toBeVisible();
  await expect(page.getByText('Aktivan')).toBeVisible();
  await expect(page.getByText('do 5.000 din')).toBeVisible();

  await test.step('a change makes a new version and the old one can come back', async () => {
    await page.getByRole('button', { name: 'Izmeni oglas' }).click();
    await page.getByLabel('Koliko vredi').fill('24000');
    await page.getByRole('button', { name: 'Sačuvaj kao verziju 2' }).click();
    await expect(page.getByText(/oko 24\.000 din.*verzija 2/)).toBeVisible();
    await page.getByRole('button', { name: 'Sve verzije' }).click();
    await expect(page.getByText('22.000 din').first()).toBeVisible();
    await page.getByRole('button', { name: 'Vrati ovu verziju' }).click();
    await expect(page.getByRole('heading', { name: 'Verzija 3' })).toBeVisible();
    await page.getByRole('navigation', { name: 'Putanja' }).getByText(bicycle.title).click();
  });

  await test.step('what is wanted changes on its own page', async () => {
    await page.getByRole('link', { name: 'Promeni šta tražiš' }).click();
    await page
      .getByRole('group', { name: 'Poželjno stanje' })
      .getByText('Korišćeno', { exact: true })
      .click();
    await page.getByRole('button', { name: 'Ukloni: Akustične gitare' }).click();
    await page.getByRole('button', { name: 'Sačuvaj izmene' }).click();
    await expect(page.getByText('Korišćeno', { exact: true })).toBeVisible();
    await expect(page.getByText('Akustične gitare')).toHaveCount(0);
  });

  await test.step('it can be paused, returned and withdrawn', async () => {
    await page.getByRole('button', { name: 'Pauziraj' }).click();
    await expect(page.getByText('Pauziran', { exact: true })).toBeVisible();
    await page.getByRole('button', { name: 'Vrati oglas' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Vrati oglas' }).click();
    await expect(page.getByText('Aktivan')).toBeVisible();
    await page.getByRole('button', { name: 'Povuci oglas' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Povuci oglas' }).click();
    await expect(page.getByText('Povučen', { exact: true })).toBeVisible();
  });
});

test('an unfinished listing waits as a draft', async ({ page }) => {
  await signUp(page, 'Vuk');
  await page.goto('/my/listings/new/item');
  await page.getByRole('button', { name: 'Dalje' }).click();
  await expect(page.getByText('Dodaj bar jednu sliku')).toBeVisible();
  await expect(page.getByText('Unesi naslov')).toBeVisible();

  await page.getByLabel('Naslov', { exact: true }).fill('Moka džezva');
  await page.getByRole('button', { name: 'Sačuvaj nacrt i izađi' }).click();
  await page.getByRole('link', { name: 'Moka džezva' }).click();
  await expect(page.getByLabel('Naslov', { exact: true })).toHaveValue('Moka džezva');
});
