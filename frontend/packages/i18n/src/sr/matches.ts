import { plural } from '../plural';

const listings = (count: number) => plural(count, 'oglas', 'oglasa', 'oglasa');

export const matches = {
  now: 'Trenutno se uklapa',
  nowText: (count: number) => `${listings(count)}. Doplatu i udaljenost biraš u sledećem koraku.`,
  level: { EXCELLENT: 'Odlično', GOOD: 'Dobro', WEAK: 'Slabije' },
  reason: {
    FAVOURITE: 'Tvoja želja',
    FITS: 'Stanje i vrednost odgovaraju',
    CONDITION_LOWER: 'Stanje je stepen niže',
    VALUE_FAR: 'Veća razlika u vrednosti',
    RELATED: 'Srodna kategorija',
  },
  bothReasons: 'Niže stanje i veća razlika',
  left: (all: number) => `od ${all} ${listings(all)} ostaje uz ove uslove`,
  within: (km: number) => `Do ${km} km od tebe`,
  byCourier: 'Dalje, kurirom',
  afterChange: 'Posle ove izmene',
  before: (count: number) => `${listings(count)}, do sada`,
  fits: (count: number) => `Uklapa se uz ${count} ${listings(count)}`,
  alreadyFits: (count: number) => `Već se uklapa uz ${count} ${listings(count)}.`,
  none: 'Za sada se ništa ne uklapa. Dodaj još neku kategoriju ili povećaj granice.',
  noneOnMyListing: 'Čim se pojavi nešto što se uklapa, tražimo krug.',
  seeAll: 'Pogledaj sve',
  offer: 'Nudiš',
  offerNothing: 'Ne poredi',
  accepting: 'Samo oglasi čiji vlasnik prihvata moj predmet',
  acceptingShort: 'Prihvata moj predmet',
  acceptsOffer: 'Prihvata tvoj predmet',
  sortBest: 'Najbolje poklapanje',
} as const;
