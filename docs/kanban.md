# Metodologija: Kanban

Tabla: **SWAPVERSE — Master project**. GitHub Issues su jedini izvor radnih zadataka; svaki zadatak ima fazu, prioritet, opis i kriterijum prihvatanja.

| Status | Pravilo |
|---|---|
| Backlog | Kandidat, nije spreman za realizaciju |
| Todo | Razrađeni kriterijumi i nema blokirajućih zavisnosti |
| In Progress | Aktivni rad, WIP limit 2 |
| Review / Testing | Pregled koda ili dokumentacije, testovi, WIP limit 2 |
| Done | Ispunjeni kriterijumi, pregledan commit/PR, relevantni testovi i dokumentacija |

GitHub Project CLI kreira projekat i dodaje issues. U web interfejsu izabrati Board layout, grupisati po Status, dodati Backlog i Review / Testing i rasporediti stavke prema `backlog.json`. Početno stanje je predlog: prototip je testiran lokalno, ali nije pregledan niti objavljen; ne označavati kao Done pre provere. WIP limit je timsko pravilo (nije automatska blokada GitHub-a).

Rad: `main` je stabilna grana; kratke feature grane, npr. `feat/sw-07-graph-model`; PR sa `Closes #N`, gde je N stvarni GitHub broj. Ne praviti lažne završene zadatke. Pregled backloga jednom nedeljno. Dokumentacija ide uz implementaciju, sigurnost i testiranje počinju od prve iteracije. Odluke beležiti kao ADR.

Faze RAF-a: 1 organizacija, 2 specifikacija, 3 implementacija, 4 bezbednost, 5 testiranje, 6 analiza arhitekture, 7 dokumentacija. Prioritet P0 = neophodno, P1 = važno, P2 = opciono istraživanje/proširenje.

## Podzadaci, labele i polja

- Krupni zadatak `SW-xx` je roditelj; rad se vodi kroz podzadatke `[SW-xx.y]` povezane kao GitHub *sub-issues* (roditelj prikazuje procenat završenih podzadataka).
- Podzadatak je veličine 0,5–2 dana i ima sopstvene kriterijume prihvatanja (svaki u posebnom pasusu).
- Zadaci SW-01..SW-13 razbijeni su unapred ([backlog-podzadaci.md](backlog-podzadaci.md)); kasniji se razrađuju kada pređu u Todo.
- Labele: prioritet `P0`/`P1`/`P2` i oblast `oblast:algoritam`, `oblast:baza`, `oblast:infrastruktura`, `oblast:dokumentacija`, `oblast:istrazivanje`, `oblast:specifikacija`, `oblast:organizacija`.
- Polja na tabli: Status, Faza (1–7), Prioritet, Procena (S/M/L).
- Automatizacija table: novi issue iz repozitorijuma se automatski dodaje; zatvoren issue i spojen PR prelaze u Done.

## Definition of Done

Zadatak je Done kada: kriterijumi prihvatanja su ispunjeni; promena je ušla u `main` kroz PR; CI je zelen; dokumentacija je ažurirana; u issue-u je link na PR ili rezultat.
