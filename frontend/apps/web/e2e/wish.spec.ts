import { expect, test } from '@playwright/test';
import { publish, signUp } from './person';

test('a guest wants something, signs up and gives an item for it', async ({ page, browser }) => {
  const title = `Olympus ${Date.now()}`;
  const owner = await browser.newPage();
  await signUp(owner, 'Luka');
  await publish(owner, {
    photo: 'foto-olympus',
    title,
    category: 'Analogni fotoaparati',
    value: '25000',
    wants: ['Kasetofoni'],
  });
  await owner.close();

  await page.goto(`/listings?q=${encodeURIComponent(title)}`);
  await page.getByRole('link', { name: title }).click();
  await page.getByRole('button', { name: 'Želim ovo' }).click();
  await expect(page).toHaveURL(/\/sign-in\?returnTo=/);
  const back = new URL(page.url()).search;

  await signUp(page, 'Milica');
  await publish(page, {
    photo: 'bicikl-plavi',
    title: 'Gradski bicikl',
    category: 'Gradski bicikli',
    value: '22000',
    wants: ['Akustične gitare'],
  });

  await page.goto(new URLSearchParams(back).get('returnTo') ?? '/');
  const dialog = page.getByRole('dialog', { name: `Šta daješ za „${title}”?` });
  await expect(dialog.getByText('Doplaćuješ 3.000 din')).toBeVisible();
  await dialog.getByRole('checkbox', { name: 'Gradski bicikl' }).check();
  await dialog.getByRole('button', { name: 'Dodaj u želje' }).click();
  await expect(page.getByText('Dodato u želje za 1 predmet')).toBeVisible();

  await page.goto('/my/wishes');
  await expect(page.getByRole('link', { name: title })).toBeVisible();
  await expect(page.getByText('Na čekanju')).toBeVisible();
  await page.getByRole('button', { name: `Ukloni iz želja: ${title}` }).click();
  await expect(page.getByRole('heading', { name: 'Još ništa ne želiš' })).toBeVisible();
});

test('pages for signed-in people lead to the sign-in page and back', async ({ page }) => {
  const email = await signUp(page, 'Ana');
  await page.context().clearCookies();
  await page.goto('/my/wishes');
  await expect(page).toHaveURL('/sign-in?returnTo=%2Fmy%2Fwishes');
  await page.getByLabel('E-adresa').fill(email.toLowerCase());
  await page.getByLabel('Lozinka', { exact: true }).fill('pogresna-lozinka');
  await page.getByRole('button', { name: 'Prijavi se' }).click();
  await expect(page.getByRole('alert')).toContainText('se ne poklapaju');
  await page.getByLabel('Lozinka', { exact: true }).fill('duga-lozinka-za-test');
  await page.getByRole('button', { name: 'Prijavi se' }).click();
  await expect(page).toHaveURL('/my/wishes');
});
