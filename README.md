# SWAPVERSE

[![CI](https://github.com/PetarM09/swapverse/actions/workflows/ci.yml/badge.svg)](https://github.com/PetarM09/swapverse/actions/workflows/ci.yml)

**Projektovanje i implementacija inteligentne platforme za višestruku razmenu dobara primenom adaptivnih grafovskih algoritama** — master rad.

SWAPVERSE modeluje tržište razmene kao usmereni težinski graf: čvor je oglas, grana `a → b` znači da vlasnik oglasa `b` prihvata predmet iz oglasa `a`. Sistem traži zatvorene cikluse razmene dužine 2..K u kojima nijedan korisnik ne učestvuje dvaput, a zatim bira skup ciklusa bez konflikta po korisnicima (cycle packing).

> **Status (v0.1):** motor uparivanja je gotov, tri servisa su postavljena i povezana, a nalozi, oglasi, uslovi razmene i želje rade od veb aplikacije do baze. Veza sa motorom i predlozi su sledeći (vidi [Kanban](https://github.com/users/PetarM09/projects/7)).

## Struktura repozitorijuma

| Putanja | Sadržaj |
|---|---|
| `graph-engine/` | Java 21 modul bez spoljnih zavisnosti: graf, iterativni Tarjan SCC, ograničena DFS pretraga ciklusa, konfliktni indeks, Greedy i Branch and Bound solveri, JUnit testovi |
| `solver-ortools/` | Referentni egzaktni solver (cycle formulation u Google OR-Tools CP-SAT) i column generation |
| `demo/` | Simulacija živog tržišta u jednom gradu: krugovi uparivanja na 10 minuta, prikaz na mapi u HTML stranici |
| `core/` | Servis za naloge, oglase, predloge i rezervacije, sa svojom bazom (Spring Boot, Flyway); izmene oglasa šalje motoru preko tabele `outbox_event` |
| `matching/` | Servis sa motorom uparivanja; tržište drži u memoriji, pa radi samo u jednom primerku, a pri pokretanju ga preuzima od servisa `core` |
| `notification/` | Servis za mejlove i podsetnike, sa svojom bazom |
| `messages/` | Poruke koje servisi razmenjuju preko RabbitMQ-a |
| `Dockerfile`, `compose.yaml` | Slike servisa i pokretanje cele platforme |
| `frontend/` | Veb aplikacija (React, TypeScript, pnpm); raspored je opisan ispod |
| `sample-data/` | Probno tržište: 19 ljudi i 35 oglasa u Novom Sadu, sa slikama i skriptom koja ih unosi |
| `db/init/` | Pravi baze i korisnike za servise pri prvom pokretanju |
| `db/neo4j/` | Opciona Cypher projekcija za eksperiment (nije pokretana) |
| `docs/` | Model baze, ERD, algoritamski dizajn, backlog i Kanban pravila |
| `scripts/` | Pokretanje testova, provera migracija i provera pokrenute platforme |
| `.github/` | CI workflow, šabloni za issue i pull request |
| `pom.xml`, `mvnw` | Maven parent projekat i Maven Wrapper (nije potrebna lokalna instalacija Maven-a) |

### Raspored paketa u servisu `core`

Svaka oblast (`auth`, `account`, `place`, `category`, `photo`, `listing`, `preference`) ima svoj paket. U njemu su kontroler i servis, a ispod:

| Potpaket | Sadržaj |
|---|---|
| `domain` | JPA entiteti i enumi |
| `repo` | Spring Data repozitorijumi |
| `web` | zahtevi i odgovori (`...Request`, `...Response`) |
| po potrebi | `auth/security` (sesije), `photo/storage` (slike na disku) |

Zajedničko je u `common` (`domain`, `exception`, `web`), a podešavanja u `config`.

### Raspored u folderu `frontend`

| Putanja | Sadržaj |
|---|---|
| `packages/api/openapi.yaml` | Dogovor između veba i servera. Iz njega se pravi klijent, a test proverava da ga `core` tačno prati |
| `packages/domain` | Računanje i pravila bez ekrana: novac, udaljenost, vreme, uslovi, provera unosa |
| `packages/i18n` | Svi tekstovi aplikacije |
| `packages/tokens` | Boje, slova i razmaci iz dizajna |
| `apps/web/src/app` | Rute, zaglavlje i podnožje, prijava, veza sa serverom |
| `apps/web/src/features` | Ekrani po oblastima: `home`, `account`, `categories`, `listings`, `new-listing`, `listing-form`, `my-listings`, `wishes` |
| `apps/web/src/ui` | Dugmad, polja, prozori i ostali zajednički delovi |
| `apps/web/e2e` | Testovi koji u pravom pregledaču prolaze kroz aplikaciju |

## Preduslovi

- JDK 21 (npr. Eclipse Temurin 21)
- Git
- Docker, za pokretanje platforme i za testove servisa (bez njega se ti testovi preskaču)

## Pokretanje testova

```bash
./mvnw verify            # Linux / macOS / Git Bash
mvnw.cmd verify          # Windows (cmd / PowerShell)
```

Ili skripta koja posle testova pokreće i demo (Greedy 4, Exact 7):

```bash
bash scripts/test.sh
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/test.ps1
```

## Demo: krugovi uparivanja na mapi

Simulira tržište u Novom Sadu: oglasi pristižu, svakih 10 minuta krug predlaže najbolje razmene među svežim oglasima, korisnici prihvataju ili odbijaju, a ishod svakog kruga se crta na mapi. Na kraju se u pregledaču otvara `target/swapverse-demo.html`.

```bash
bash scripts/demo.sh                                                    # Linux / macOS / Git Bash
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/demo.ps1    # Windows
```

Opcioni argumenti su broj krugova, seed i izlazni fajl, npr. `bash scripts/demo.sh 20 3 target/demo.html`.

## Pokretanje platforme

Potreban je samo Docker. Prvi put treba napraviti `.env` i u njemu zameniti sve lozinke:

```bash
cp .env.example .env
docker compose up --build --wait     # PostgreSQL, RabbitMQ, Mailpit, tri servisa i veb aplikacija
bash scripts/check-services.sh       # stanje servisa i probna poruka od core do ostalih i nazad
```

| Šta | Adresa |
|---|---|
| **Veb aplikacija** | http://localhost:8089 |
| `core` | http://localhost:8090 |
| `matching` | http://localhost:8091 |
| `notification` | http://localhost:8092 |
| Uhvaćeni mejlovi (Mailpit) | http://localhost:8035 |
| RabbitMQ stranica (korisnik `swapverse`) | http://localhost:15682 |
| PostgreSQL | `localhost:5442`, baze `swapverse_core` i `swapverse_notification` |

Kad se servisi pokreću iz razvojnog okruženja, dovoljna je infrastruktura: `docker compose up --wait postgres rabbitmq mailpit`. Servisi lozinke čitaju iz `.env`. `core` i `matching` se međusobno traže na `localhost`, a druge adrese se zadaju promenljivama `MATCHING_URL` i `CORE_URL`. Kad `matching` ne radi, aplikacija radi i dalje, samo bez broja oglasa koji se uklapaju. Slike oglasa tada idu u folder `data/photos` iz kog je `core` pokrenut, a drugi folder se zadaje promenljivom `PHOTOS_DIR`. U Docker-u su u volumenu `photos`.

`docker compose down` gasi platformu i čuva podatke. Sa `-v` se brišu i baze i slike.

### Probno tržište

```bash
node sample-data/load.mjs            # potreban je Node 22 ili noviji
```

Skripta kroz isti API kao i aplikacija pravi 19 ljudi i 35 oglasa. Milica namerno nema oglas: kad objavi gradski bicikl od oko 22.000 din i zatraži analogni fotoaparat, motor nađe krug od četvoro (bicikl, gitara, kasetofon, fotoaparat). Vidi se na `http://localhost:8091/internal/circles?listing=ID`. Može da se pokrene više puta i radi samo na `localhost`. Svi probni nalozi imaju lozinku `proba-proba-2026`, na primer `milica.savic@swapverse.test`. Autori fotografija su u [sample-data/AUTORI.md](sample-data/AUTORI.md).

### Rad na veb aplikaciji

Potrebni su Node 22 ili noviji i pokrenut `core`. Komanda `corepack enable` se pokreće samo jednom na računaru.

```bash
corepack enable
cd frontend
pnpm install
pnpm dev                             # http://localhost:5173, izmene se vide odmah
pnpm check                           # tipovi, pravila koda, testovi i build
pnpm e2e                             # prolaz kroz pokrenutu platformu u pregledaču
```

Pre prvog `pnpm e2e` treba preuzeti pregledač: `pnpm --filter @swapverse/web exec playwright install chromium`. Ti testovi ostavljaju svoje naloge i oglase u bazi.

## Migracije

Svaki servis sa bazom ima svoje Flyway migracije u `src/main/resources/db/migration` i primenjuje ih pri pokretanju. Izmene šeme idu isključivo kao nove migracije (`V011__...sql`), nikada izmenom već primenjene.

Provera migracija servisa `core` na praznoj bazi, bez Jave (isto radi CI):

```bash
PGHOST=localhost PGUSER=swapverse PGDATABASE=swapverse PGPASSWORD=... bash scripts/check-migrations.sh
```

## Kontinuirana integracija

GitHub Actions (`.github/workflows/ci.yml`) na svaki push na `main` i svaki pull request pokreće:

1. **Build and test** — `./mvnw verify` na Java 21: testovi motora i servisa, sa pravim PostgreSQL-om i RabbitMQ-om.
2. **Database migrations** — primena svih migracija na praznu PostgreSQL 17 bazu i provera broja tabela.
3. **Web app** — tipovi, pravila koda, testovi i build veb aplikacije.
4. **Whole platform** — pokreće sve preko Docker Compose-a, šalje probnu poruku kroz servise, unosi probno tržište i u pregledaču prolazi kroz aplikaciju.

## Način rada

- `main` je stabilna grana; rad ide kroz kratke grane (`feat/sw-11-cycle-finder`, `docs/sw-07-graph-model`) i pull request sa `Closes #N`.
- Zadaci su GitHub Issues (`SW-xx` i podzadaci `SW-xx.y`), tok rada je na [GitHub Project tabli](https://github.com/users/PetarM09/projects/7). Pravila: [docs/kanban.md](docs/kanban.md).
- Jezik: kod, identifikatori, tabele i komentari na engleskom; Kanban i akademska dokumentacija na srpskom.
- Tajne (lozinke, tokeni) nikada ne idu u repozitorijum; koristi se `.env` koji je u `.gitignore`.

## Dokumentacija

- [docs/algorithm-design.md](docs/algorithm-design.md) — matematički model i istraživački plan
- [docs/database-model.md](docs/database-model.md), [docs/erd-overview.svg](docs/erd-overview.svg) — model podataka
- [docs/backlog.md](docs/backlog.md) — backlog po fazama
- [docs/kanban.md](docs/kanban.md) — Kanban metodologija

## Podaci trećih strana

Spisak mesta u `V005__places.sql` je iz [OpenStreetMap-a](https://www.openstreetmap.org/copyright), © OpenStreetMap contributors, pod licencom ODbL. Fotografije probnih oglasa su sa Flickr-a, pod licencom CC BY 2.0; autori su u [sample-data/AUTORI.md](sample-data/AUTORI.md).

## Licenca

Repozitorijum za sada nema javnu licencu (sva prava zadržana).
