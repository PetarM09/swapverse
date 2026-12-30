import { plural } from '../plural';

export const wishes = {
  title: 'Šta želiš',
  text: 'Uvek ih računamo kao odlično poklapanje za predmet koji daješ. Granice doplate i udaljenosti i dalje važe.',
  forMine: 'Za tvoj predmet',
  draftWithoutTitle: 'Nacrt bez naslova',
  remove: (title: string) => `Ukloni iz želja: ${title}`,
  removed: 'Želja je uklonjena',
  noneTitle: 'Još ništa ne želiš',
  noneText: 'Kad naiđeš na nešto što ti treba, dodirni „Želim ovo” i izaberi šta daješ za to.',
  browse: 'Pogledaj oglase',
  state: {
    WAITING: 'Na čekanju',
    DRAFT: 'Čeka objavu',
    PAUSED: 'Pauziran',
    GONE: 'Nije više u ponudi',
  },
  dialog: {
    title: (title: string) => `Šta daješ za „${title}”?`,
    text: (money: string) => `Vredi oko ${money}. Izaberi jedan ili više svojih predmeta.`,
    pays: (cash: string, limit?: string) =>
      `Doplaćuješ ${cash}${limit ? `, granica ti je ${limit}` : ''}`,
    receives: (cash: string) => `Primaš ${cash}`,
    even: 'Bez doplate',
    payLimit: (cash: string, limit: string) => `Doplata bi bila ${cash}, a granica ti je ${limit}`,
    receiveLimit: (cash: string, limit: string) => `Razlika je ${cash}, a primaš najviše ${limit}`,
    distance: (distance: string, limit: number) =>
      `Do vlasnika je ${distance}, a ideš do ${limit} km`,
    paused: 'Ne ulazi u nove krugove dok ga ne vratiš',
    inProposal: 'Oglas je već u predlogu',
    changeLimit: 'Promeni granicu',
    resume: 'Vrati oglas',
    wished: 'Već je u željama',
    new: 'Dajem nešto drugo',
    newHint: 'Objavi nov oglas, a ovo odmah ide u želje za njega',
    note: 'Želja važi i kad ovu kategoriju ne tražiš. Granice doplate i udaljenosti iz tvog oglasa i dalje važe.',
    submit: 'Dodaj u želje',
    saved: (count: number) =>
      `Dodato u želje za ${count} ${plural(count, 'predmet', 'predmeta', 'predmeta')}`,
  },
} as const;
