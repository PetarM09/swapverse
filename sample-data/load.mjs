// Fills an empty platform with sample people and listings, through the same API the web app uses:
//   node sample-data/load.mjs [http://localhost:8090]
// It can be run again: people who already have listings are left as they are.
import { readFile } from 'node:fs/promises';

const server = process.argv[2] ?? 'http://localhost:8090';
const password = 'proba-proba-2026';
const here = new URL('.', import.meta.url);

if (!['localhost', '127.0.0.1'].includes(new URL(server).hostname)) {
  throw new Error('Sample people share a known password, so they belong only on this computer.');
}

/** One signed-in person: remembers the cookies and sends the CSRF token back. */
class Session {
  #cookies = new Map();

  async call(method, path, body) {
    const token = this.#cookies.get('XSRF-TOKEN');
    const json = body !== undefined && !(body instanceof FormData);
    const response = await fetch(`${server}/api${path}`, {
      method,
      body: json ? JSON.stringify(body) : body,
      headers: {
        cookie: [...this.#cookies].map(([name, value]) => `${name}=${value}`).join('; '),
        ...(token && { 'X-XSRF-TOKEN': decodeURIComponent(token) }),
        ...(json && { 'Content-Type': 'application/json' }),
      },
    });
    for (const cookie of response.headers.getSetCookie()) {
      const [, name, value] = /^([^=]+)=([^;]*)/.exec(cookie);
      if (value) this.#cookies.set(name, value);
      else this.#cookies.delete(name);
    }
    const text = await response.text();
    if (!response.ok) {
      throw Object.assign(new Error(`${method} ${path}: ${response.status} ${text}`), {
        status: response.status,
      });
    }
    return text ? JSON.parse(text) : null;
  }
}

async function enter({ firstName, lastName, email }) {
  const session = new Session();
  await session.call('GET', '/categories'); // the first answer brings the CSRF token
  try {
    const account = { firstName, lastName, email, password, acceptsTerms: true };
    await session.call('POST', '/auth/sign-up', account);
  } catch (error) {
    if (error.status !== 409) throw error;
    await session.call('POST', '/auth/sign-in', { email, password, remember: false });
  }
  return session;
}

async function findPlace(session, name) {
  const { items } = await session.call('GET', `/places?${new URLSearchParams({ q: name, size: 50 })}`);
  const place = items.find((each) => each.name.toLowerCase() === name.toLowerCase() && each.city === 'Novi Sad');
  if (!place) throw new Error(`There is no place called ${name} in Novi Sad`);
  return place.id;
}

async function publish(session, person, { photo, value, wants, ...listing }) {
  const { id } = await session.call('POST', '/me/listings', {});
  const form = new FormData();
  const file = await readFile(new URL(`photos/${photo}.jpg`, here));
  form.append('photo', new Blob([file], { type: 'image/jpeg' }), `${photo}.jpg`);
  const { id: photoId } = await session.call('POST', `/me/listings/${id}/images`, form);
  await session.call('PATCH', `/me/listings/${id}`, {
    ...listing,
    valueMinor: value * 100,
    photos: [photoId],
  });
  await session.call('PUT', `/me/listings/${id}/preferences`, {
    categories: wants.categories,
    acceptRelated: wants.acceptRelated,
    minCondition: wants.minCondition,
    maxPayMinor: wants.maxPay * 100,
    maxReceiveMinor: wants.maxReceive * 100,
    maxDistanceKm: person.maxDistanceKm,
  });
  await session.call('POST', `/me/listings/${id}/publish`);
}

const people = JSON.parse(await readFile(new URL('market.json', here), 'utf8'));
let published = 0;
for (const person of people) {
  const session = await enter(person);
  await session.call('PATCH', '/me/profile', {
    about: person.about,
    placeId: await findPlace(session, person.place),
    maxDistanceKm: person.maxDistanceKm,
  });
  const { counts } = await session.call('GET', '/me/listings');
  if (Object.values(counts).some((count) => count > 0)) continue;
  for (const listing of person.listings) {
    await publish(session, person, listing);
    published++;
  }
}
console.log(`${people.length} people, ${published} new listings.`);
console.log(`Sign in as ${people[0].email} with the password ${password}`);
