import { expect, test } from '@playwright/test';
import { publish, signUp } from './person';

const MATCHING = process.env.MATCHING_URL ?? 'http://localhost:8091';

test('two listings that fit find each other through the engine', async ({
  page,
  browser,
  request,
}) => {
  // Nobody else is this precise about the value, so the two of them are the best for each other.
  const camera = { title: `Lubitel ${Date.now()}`, value: String(30_000 + (Date.now() % 40_000)) };
  const other = await browser.newPage();
  await signUp(other, 'Ana');
  await publish(other, {
    photo: 'kasetofon',
    title: 'Kasetofon za razmenu',
    category: 'Kasetofoni',
    value: camera.value,
    wants: ['Analogni fotoaparati'],
  });
  const recorder = Number(/listings\/(\d+)/.exec(other.url())?.[1]);

  await signUp(page, 'Luka');
  await publish(page, {
    ...camera,
    photo: 'foto-lubitel',
    category: 'Analogni fotoaparati',
    wants: ['Kasetofoni'],
  });
  await expect(page.getByText(/Već se uklapa uz \d+ oglas/)).toBeVisible();
  const mine = Number(/listings\/(\d+)/.exec(page.url())?.[1]);

  await test.step('the engine has both and sees the circle', async () => {
    const circles = `${MATCHING}/internal/circles?listing=${mine}`;
    await expect
      .poll(async () => (await (await request.get(circles)).json()) as number[][])
      .toContainEqual([recorder, mine]);
  });

  await test.step('the search can start from my listing', async () => {
    await page.getByRole('link', { name: 'Pogledaj oglas' }).click();
    await expect(page.getByRole('heading', { name: /Uklapa se uz \d+ oglas/ })).toBeVisible();
    await page.getByRole('link', { name: 'Pogledaj sve' }).click();
    const first = page.getByRole('article').first();
    await expect(first.getByRole('link', { name: 'Kasetofon za razmenu' })).toBeVisible();
    await expect(first.getByText('Prihvata tvoj predmet')).toBeVisible();
  });
  await other.close();
});
