# SWAPVERSE

[![CI](https://github.com/PetarM09/swapverse/actions/workflows/ci.yml/badge.svg)](https://github.com/PetarM09/swapverse/actions/workflows/ci.yml)

**Projektovanje i implementacija inteligentne platforme za višestruku razmenu dobara primenom adaptivnih grafovskih algoritama** — master rad.

SWAPVERSE modeluje tržište razmene kao usmereni težinski graf: čvor je oglas, grana `a → b` znači da vlasnik oglasa `b` prihvata predmet iz oglasa `a`. Sistem traži zatvorene cikluse razmene dužine 2..K u kojima nijedan korisnik ne učestvuje dvaput, a zatim bira skup ciklusa bez konflikta po korisnicima (cycle packing).

> **Status (v0.1):** istraživački prototip algoritamskog jezgra i projektovani model baze. Ovo još nije web aplikacija. Backend, frontend, adaptivni solver i Neo4j su planirani (vidi [Kanban](https://github.com/users/PetarM09/projects/7)).

## Struktura repozitorijuma

| Putanja | Sadržaj |
|---|---|
| `graph-engine/` | Java 21 modul bez spoljnih zavisnosti: graf, iterativni Tarjan SCC, ograničena DFS pretraga ciklusa, konfliktni indeks, Greedy i Branch and Bound solveri, JUnit testovi |
| `solver-ortools/` | Referentni egzaktni solver (cycle formulation u Google OR-Tools CP-SAT) i column generation |
| `demo/` | Simulacija živog tržišta u jednom gradu: krugovi uparivanja na 10 minuta, prikaz na mapi u HTML stranici |
| `db/migrations/` | PostgreSQL migracije (`V001__initial_schema.sql` sa 25 tabela, pa `V002`; format kompatibilan sa Flyway) |
| `db/neo4j/` | Opciona Cypher projekcija za eksperiment (nije pokretana) |
| `docs/` | Model baze, ERD, algoritamski dizajn, backlog i Kanban pravila |
| `scripts/` | Pokretanje testova i provera migracija |
| `.github/` | CI workflow, šabloni za issue i pull request |
| `pom.xml`, `mvnw` | Maven parent projekat i Maven Wrapper (nije potrebna lokalna instalacija Maven-a) |

Planirani moduli (dodaju se kroz backlog): `backend/` (Spring Boot + Flyway), `frontend/` (React + TypeScript), `experiments/` (Python simulator i analiza).

## Preduslovi

- JDK 21 (npr. Eclipse Temurin 21)
- Git
- Docker Desktop, samo za lokalnu PostgreSQL bazu

## Pokretanje testova algoritamskog jezgra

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

## Lokalna baza (PostgreSQL 17)

```bash
cp .env.example .env     # zameni POSTGRES_PASSWORD lokalnom lozinkom
docker compose up -d
```

Sve migracije iz `db/migrations` se izvršavaju automatski, redom, samo pri kreiranju novog volumena. Naredne izmene šeme idu isključivo kao nove migracije (`V003__...sql`), nikada izmenom već primenjene. Postojeći volumen ne brisati bez bekapa.

Provera da se sve migracije primenjuju na praznu bazu (isto radi CI):

```bash
PGHOST=localhost PGUSER=swapverse PGDATABASE=swapverse PGPASSWORD=... bash scripts/check-migrations.sh
```

## Kontinuirana integracija

GitHub Actions (`.github/workflows/ci.yml`) na svaki push na `main` i svaki pull request pokreće:

1. **Graph engine** — `./mvnw verify` na Java 21 (kompajliranje + JUnit testovi, izveštaji kao artefakt).
2. **Database migrations** — PostgreSQL 17 servis, primena svih migracija na praznu bazu i provera broja tabela.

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

## Licenca

Repozitorijum za sada nema javnu licencu (sva prava zadržana).
