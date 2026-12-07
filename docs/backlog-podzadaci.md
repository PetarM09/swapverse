# Predlog razbijanja backlog-a na podzadatke

Status: **predlog za pregled** (nijedan issue još nije kreiran).

Princip: zadaci faza 1–3 do SW-13 (ono na čemu se radi narednih nedelja) razbijeni su odmah na podzadatke od 0,5 do 2 dana rada, sa kriterijumima prihvatanja. Kasniji zadaci (SW-14..SW-34) imaju samo predložene naslove podzadataka i detaljno se razrađuju kada pređu u Todo (*just-in-time* razrada, uobičajena Kanban praksa: detalji napisani mesecima unapred obično zastare).

Svaki podzadatak postaje GitHub issue `[SW-xx.y] Naslov`, povezan kao *sub-issue* roditeljskog `SW-xx`, sa labelama `P0/P1/P2` i `oblast:*`.

## SW-01 (#1)

### SW-01.1 — Maven struktura i graph-engine modul  `P0` `oblast:infrastruktura`

**Opis:** Uvesti standardni Maven build kako bi projekat mogao da raste u više modula (graph-engine, kasnije backend).

**Plan rada:** Dodati parent pom.xml sa Java 21; izdvojiti graph-engine kao modul; dodati Maven Wrapper i enforcer pravilo za Javu 21.

**Kriterijumi prihvatanja:**

`./mvnw verify` prolazi lokalno bez instaliranog Maven-a.

Verzije Jave i Maven-a su zaključane u build-u.

### SW-01.2 — Prevođenje smoke testova u JUnit 5  `P0` `oblast:algoritam`

**Opis:** Postojeće ručne provere (SmokeTests) zameniti JUnit 5 testovima kako bi ih CI i IDE prepoznavali.

**Plan rada:** Podeliti provere po klasama (TarjanTest, BoundedCycleFinderTest, PackingTest); zadržati oracle test sa seed-om 42.

**Kriterijumi prihvatanja:**

Svih 10 ranijih provera postoji kao JUnit testovi.

Izveštaj testova se generiše u target/surefire-reports.

### SW-01.3 — README i uputstvo za pokretanje  `P0` `oblast:dokumentacija`

**Opis:** README treba da objasni cilj projekta, strukturu i kako se sve pokreće na Windows-u i Linux-u.

**Plan rada:** Opisati strukturu repozitorijuma, preduslove, pokretanje testova, lokalnu bazu i CI; dodati CI badge.

**Kriterijumi prihvatanja:**

Nova osoba može da pokrene testove samo prateći README.

README jasno razlikuje urađeno od planiranog.

### SW-01.4 — Git higijena: .gitignore, .gitattributes, .editorconfig, .env.example  `P0` `oblast:infrastruktura`

**Opis:** Sprečiti da tajne i build fajlovi uđu u repozitorijum i ujednačiti kraj linija između Windows-a i Linux-a.

**Plan rada:** Proširiti .gitignore; dodati .gitattributes (LF, CRLF za .cmd/.ps1) i .editorconfig; proveriti da .env.example nema stvarnu lozinku.

**Kriterijumi prihvatanja:**

.env je ignorisan, .env.example nema tajni.

Skripte rade i na Windows-u i u CI-ju.

### SW-01.5 — GitHub Actions CI: testovi i migracije  `P0` `oblast:infrastruktura`

**Opis:** Automatski proveravati svaku promenu: Java testove i primenu migracija na pravu PostgreSQL bazu.

**Plan rada:** Job graph-engine (./mvnw verify, Java 21); job database (PostgreSQL 17 servis, scripts/check-migrations.sh); upload izveštaja testova.

**Kriterijumi prihvatanja:**

Oba job-a su zelena na main grani.

Link na prvo uspešno izvršavanje je zabeležen u ovom issue-u.

### SW-01.6 — Zaštita main grane i šabloni za issue/PR  `P1` `oblast:infrastruktura`

**Opis:** Main treba da bude stabilan: izmene ulaze kroz PR sa zelenim CI-jem.

**Plan rada:** Dodati šablon za zadatak i PR; u podešavanjima uključiti pravilo za main (obavezan PR i zelen CI).

**Kriterijumi prihvatanja:**

Direktan push na main je onemogućen ili svesno dozvoljen samo vlasniku.

Novi issue i PR dobijaju šablon.

## SW-02 (#2)

### SW-02.1 — Board prikaz i statusne kolone  `P0` `oblast:organizacija`

**Opis:** Tabla treba da prikazuje tok rada po dogovorenim statusima.

**Plan rada:** U Project-u izabrati Board layout; Status polje: Backlog, Todo, In Progress, Review / Testing, Done; postaviti WIP limit 2 na In Progress i Review / Testing.

**Kriterijumi prihvatanja:**

Tabla ima svih pet kolona.

WIP limit je vidljiv na kolonama.

### SW-02.2 — Polja Faza, Prioritet i Procena; labele i milestones  `P0` `oblast:organizacija`

**Opis:** Omogućiti filtriranje i planiranje po fazama i prioritetima.

**Plan rada:** Dodati custom polja Faza (1..7), Prioritet (P0/P1/P2), Procena (S/M/L); kreirati labele oblasti i milestone po fazama.

**Kriterijumi prihvatanja:**

Svaki SW zadatak ima popunjenu fazu i prioritet.

Postoji pogled filtriran po trenutnoj fazi.

### SW-02.3 — Automatizacija table  `P1` `oblast:organizacija`

**Opis:** Smanjiti ručno održavanje table.

**Plan rada:** Uključiti workflow-e: Auto-add (repo:PetarM09/swapverse), Item closed → Done, Pull request merged → Done.

**Kriterijumi prihvatanja:**

Novi issue se sam pojavljuje na tabli.

Zatvoren issue sam prelazi u Done.

### SW-02.4 — Razbijanje zadataka na podzadatke  `P0` `oblast:organizacija`

**Opis:** Krupni zadaci SW-01..SW-13 dele se na podzadatke veličine 0,5–2 dana kako bi napredak bio merljiv.

**Plan rada:** Kreirati podzadatke SW-xx.y; povezati ih kao sub-issues roditeljskog zadatka; kasnije zadatke razbijati kada pređu u Todo.

**Kriterijumi prihvatanja:**

Svaki zadatak iz faza 1–3 do SW-13 ima podzadatke sa kriterijumima prihvatanja.

Roditeljski zadatak prikazuje procenat završenih podzadataka.

### SW-02.5 — Definition of Done i pravila rada u docs/kanban.md  `P1` `oblast:dokumentacija`

**Opis:** Pravila table moraju biti zapisana da bi bila odbranjiva pred mentorom.

**Plan rada:** Dopuniti docs/kanban.md: podzadaci, labele, grane, PR, Definition of Done, nedeljni pregled.

**Kriterijumi prihvatanja:**

docs/kanban.md opisuje kompletan tok jednog zadatka od Backlog do Done.

## SW-03 (#3)

### SW-03.1 — Strategija pretrage i prikupljanje izvora  `P0` `oblast:istrazivanje`

**Opis:** Sistematski prikupiti literaturu umesto nasumičnog čitanja.

**Plan rada:** Definisati ključne reči (barter exchange, kidney exchange, cycle packing, cycle enumeration, dynamic matching); pretražiti Google Scholar, IEEE, ACM, Springer; voditi izvore u Zotero-u.

**Kriterijumi prihvatanja:**

Postoji lista od najmanje 25 relevantnih izvora sa kratkom beleškom o svakom.

Zabeleženi su upiti i baze pretrage.

### SW-03.2 — Sinteza: enumeracija ciklusa i cycle packing  `P0` `oblast:istrazivanje`

**Opis:** Najbliži istraženi domen je razmena bubrega (kidney exchange), koji koristi iste modele ciklusa ograničene dužine.

**Plan rada:** Obraditi Tarjan, Johnson, ILP modele (cycle formulation, edge formulation), NP-teškost za K ≥ 3.

**Kriterijumi prihvatanja:**

Napisana sekcija od 3–5 strana sa referencama.

Jasno je navedeno šta SWAPVERSE preuzima, a šta menja.

### SW-03.3 — Sinteza: dinamički grafovi i adaptivna optimizacija  `P0` `oblast:istrazivanje`

**Opis:** Istraživački doprinos rada je adaptivno ažuriranje, pa je potrebna osnova u literaturi.

**Plan rada:** Obraditi dinamičku razmenu bubrega, inkrementalne SCC algoritme i online matching.

**Kriterijumi prihvatanja:**

Napisana sekcija sa referencama.

Identifikovana je praznina koju rad pokriva.

### SW-03.4 — Pregled postojećih platformi za razmenu  `P1` `oblast:istrazivanje`

**Opis:** Pokazati kako postojeća rešenja rade i šta im nedostaje.

**Plan rada:** Analizirati 4–6 platformi (direktna i višestruka razmena) po tabeli kriterijuma.

**Kriterijumi prihvatanja:**

Tabela poređenja sa izvorima.

### SW-03.5 — Formulacija doprinosa i bibliografija  `P0` `oblast:istrazivanje`

**Opis:** Zaključiti pregled literature jasnom izjavom o doprinosu.

**Plan rada:** Napisati odeljak o doprinosu; izvesti bibliografiju u BibTeX.

**Kriterijumi prihvatanja:**

Doprinos je formulisan u 3–5 tačaka i pregledan sa mentorom.

docs/references.bib postoji u repozitorijumu.

## SW-04 (#4)

### SW-04.1 — Akteri, uloge i dozvole  `P0` `oblast:specifikacija`

**Opis:** Definisati ko koristi sistem i šta sme da radi.

**Plan rada:** Navesti aktere (posetilac, korisnik, administrator, sistem/optimizator); matrica uloga i dozvola.

**Kriterijumi prihvatanja:**

Matrica dozvola pokriva sve resurse MVP-a.

### SW-04.2 — Funkcionalni zahtevi i slučajevi korišćenja  `P0` `oblast:specifikacija`

**Opis:** Popisati šta sistem radi, numerisano (FR-xx) radi praćenja.

**Plan rada:** Napisati FR po oblastima: nalog, oglasi, preferencije, optimizacija, predlozi, saglasnosti, rezervacije, predaja, ocene.

**Kriterijumi prihvatanja:**

Svaki FR ima ID, opis i kriterijum prihvatanja.

Svaki FR je povezan sa bar jednim SW zadatkom.

### SW-04.3 — Nefunkcionalni zahtevi  `P0` `oblast:specifikacija`

**Opis:** Definisati merljive zahteve kvaliteta.

**Plan rada:** Performanse (npr. vreme runde za N oglasa), bezbednost, pouzdanost, održivost, privatnost.

**Kriterijumi prihvatanja:**

Svaki NFR je merljiv ili proverljiv.

### SW-04.4 — Poslovna pravila životnog ciklusa razmene  `P0` `oblast:specifikacija`

**Opis:** Precizirati šta se dešava kod prihvatanja, odbijanja, isteka i povlačenja saglasnosti.

**Plan rada:** Opisati pravila i izuzetke; nacrt automata stanja predloga i rezervacije.

**Kriterijumi prihvatanja:**

Pokriven je slučaj kada jedan učesnik odbije ciklus.

Definisani su rokovi isteka.

### SW-04.5 — Granice MVP-a i pregled SRS-a sa mentorom  `P0` `oblast:specifikacija`

**Opis:** Zaključati šta ulazi u MVP, a šta ne.

**Plan rada:** Napraviti listu u/van opsega; poslati SRS mentoru; uneti primedbe.

**Kriterijumi prihvatanja:**

SRS v1.0 je u docs/ i odobren od mentora.

## SW-05 (#5)

### SW-05.1 — Pregled entiteta: korisnik, oglas, kategorija, preferencije  `P0` `oblast:baza`

**Opis:** Proveriti prvi deo modela u odnosu na zahteve.

**Plan rada:** Pregledati app_user, user_profile, category, listing, listing_version, listing_image, preference_set, preference_rule: ključeve, kardinalnosti, verzionisanje.

**Kriterijumi prihvatanja:**

Sve primedbe su zapisane kao odluke ili izmene za V002.

### SW-05.2 — Pregled entiteta: snapshot, graf i optimizacija  `P0` `oblast:baza`

**Opis:** Proveriti tabele koje povezuju bazu sa algoritamskim jezgrom.

**Plan rada:** Pregledati graph_snapshot, graph_vertex, compatibility_edge, optimization_run, candidate_cycle, candidate_member; uskladiti sa formalnim modelom (SW-07).

**Kriterijumi prihvatanja:**

Smer grane i canonical_key su isti kao u kodu.

### SW-05.3 — Pregled entiteta: razmena, saglasnost, rezervacija, predaja  `P0` `oblast:baza`

**Opis:** Proveriti tabele poslovnog toka razmene.

**Plan rada:** Pregledati exchange, exchange_version, exchange_participant, exchange_transfer, exchange_consent, reservation, handover_confirmation, review.

**Kriterijumi prihvatanja:**

Svako poslovno pravilo iz SRS-a ima mesto gde se sprovodi (baza ili aplikacija).

### SW-05.4 — Pomoćne tabele: notifikacije, audit, outbox  `P1` `oblast:baza`

**Opis:** Proveriti tabele za događaje i trag izmena.

**Plan rada:** Pregledati notification, audit_event, outbox_event; definisati zadržavanje podataka i idempotentnost.

**Kriterijumi prihvatanja:**

Definisano je ko piše i ko čita svaku tabelu.

### SW-05.5 — Rečnik podataka i invarijante  `P0` `oblast:baza`

**Opis:** Napraviti referencu za rad i odbranu.

**Plan rada:** Za svaku tabelu: svrha, kolone, ograničenja; spisak invarijanti sa oznakom gde se sprovode.

**Kriterijumi prihvatanja:**

docs/database-model.md sadrži rečnik za svih 25 tabela.

### SW-05.6 — Ažuriran ERD  `P0` `oblast:baza`

**Opis:** Dijagram mora odgovarati stvarnoj šemi.

**Plan rada:** Ažurirati erd-overview.dot i ponovo generisati SVG; po potrebi podeliti na pod-dijagrame po oblastima.

**Kriterijumi prihvatanja:**

ERD odgovara poslednjoj migraciji.

## SW-06 (#6)

### SW-06.1 — Primena V001 na čistu PostgreSQL bazu  `P0` `oblast:baza`

**Opis:** Dokazati da migracija radi na pravoj bazi.

**Plan rada:** Pokrenuti PostgreSQL 17 (Docker i CI); primeniti V001 preko scripts/check-migrations.sh.

**Kriterijumi prihvatanja:**

CI job database je zelen.

Rezultat lokalnog pokretanja je zabeležen.

### SW-06.2 — SQL testovi ograničenja  `P0` `oblast:baza`

**Opis:** Proveriti da baza odbija neispravne podatke.

**Plan rada:** Za svako bitno ograničenje (PK, FK, CHECK, UNIQUE, parcijalni indeksi) napisati pozitivan i negativan primer; pokretati ih u CI-ju.

**Kriterijumi prihvatanja:**

Svaki negativan primer završava očekivanom greškom.

Testovi se izvršavaju u CI-ju.

### SW-06.3 — Test konkurentne rezervacije  `P0` `oblast:baza`

**Opis:** Proveriti da dva istovremena zahteva ne mogu rezervisati isti oglas.

**Plan rada:** Dve paralelne transakcije nad istim oglasom; proveriti uq_active_listing_reservation i ponašanje pri izolaciji READ COMMITTED.

**Kriterijumi prihvatanja:**

Tačno jedna rezervacija uspeva, druga dobija grešku jedinstvenosti.

### SW-06.4 — Testni skup podataka (seed)  `P1` `oblast:baza`

**Opis:** Potrebni su realistični podaci za razvoj i demonstraciju.

**Plan rada:** Napraviti seed sa 10–20 korisnika, oglasima, preferencijama i jednim poznatim ciklusom.

**Kriterijumi prihvatanja:**

Seed se primenjuje bez grešaka posle migracija.

### SW-06.5 — Izveštaj o validaciji migracije  `P0` `oblast:dokumentacija`

**Opis:** Rezultati validacije moraju biti dokumentovani za rad.

**Plan rada:** Napisati docs/database-validation.md: okruženje, koraci, rezultati, uočeni problemi i odluke za V002.

**Kriterijumi prihvatanja:**

Izveštaj postoji i povezan je iz README-ja.

## SW-07 (#7)

### SW-07.1 — Skupovi, funkcije i smer grane  `P0` `oblast:algoritam`

**Opis:** Formalno definisati elemente modela kako bi kod, baza i tekst rada bili usklađeni.

**Plan rada:** Zapisati U, V, E, w, owner, K i konvenciju a → b u docs/algorithm-design.md.

**Kriterijumi prihvatanja:**

Definicije se poklapaju sa Graph.java i tabelom compatibility_edge.

### SW-07.2 — Funkcija težine grane  `P0` `oblast:algoritam`

**Opis:** Težina grane mora biti normalizovana, ponovljiva i objašnjiva.

**Plan rada:** Predložiti formulu (kategorija, atributi, stanje, vrednost, udaljenost); razdvojiti tvrda ograničenja (nema grane) od mekih (težina).

**Kriterijumi prihvatanja:**

Formula je zapisana sa primerima računanja.

Svaka komponenta je u opsegu [0,1].

### SW-07.3 — Odluka o primarnoj funkciji cilja  `P0` `oblast:algoritam`

**Opis:** Zbir, prosek ili minimum težina daju različite optimume; izbor mora biti obrazložen.

**Plan rada:** Uporediti tri varijante na malim primerima; zapisati odluku kao ADR.

**Kriterijumi prihvatanja:**

ADR sa izabranom funkcijom cilja i obrazloženjem.

### SW-07.4 — Odluka o maksimalnoj dužini ciklusa K  `P0` `oblast:algoritam`

**Opis:** K određuje broj kandidata i praktičnost razmene.

**Plan rada:** Izmeriti broj ciklusa za K = 2..5 na nasumičnim grafovima; zapisati odluku.

**Kriterijumi prihvatanja:**

Grafikon broja kandidata u zavisnosti od K.

ADR sa izabranim K.

### SW-07.5 — ILP formulacija problema pakovanja ciklusa  `P0` `oblast:algoritam`

**Opis:** Formalni optimizacioni model je osnova za egzaktno rešavanje i poređenje.

**Plan rada:** Zapisati cycle formulation (x_c, ograničenje po vlasniku); navesti referencu za NP-teškost za K ≥ 3.

**Kriterijumi prihvatanja:**

Model je zapisan u LaTeX notaciji u dokumentaciji.

### SW-07.6 — Potvrda formalnog modela sa mentorom  `P0` `oblast:algoritam`

**Opis:** Model se zaključava pre implementacije koja zavisi od njega.

**Plan rada:** Poslati sažetak modela mentoru; uneti primedbe.

**Kriterijumi prihvatanja:**

Mentor je potvrdio model; verzija dokumenta je zabeležena.

## SW-08 (#8)

### SW-08.1 — Use case dijagram  `P0` `oblast:specifikacija`

**Opis:** Vizuelno prikazati aktere i slučajeve korišćenja iz SRS-a.

**Plan rada:** Nacrtati dijagram (PlantUML ili draw.io) i čuvati izvor u docs/uml/.

**Kriterijumi prihvatanja:**

Svaki FR iz SRS-a je pokriven slučajem korišćenja.

### SW-08.2 — Domenski klasni dijagram  `P0` `oblast:specifikacija`

**Opis:** Prikazati domenske entitete i njihove veze.

**Plan rada:** Izvesti iz SRS-a i ERD-a.

**Kriterijumi prihvatanja:**

Dijagram je usklađen sa ERD-om.

### SW-08.3 — Sekvencni dijagrami ključnih tokova  `P0` `oblast:specifikacija`

**Opis:** Prikazati optimizacionu rundu i prihvatanje predloga.

**Plan rada:** Dva do tri sekvencna dijagrama.

**Kriterijumi prihvatanja:**

Pokriveni su optimizaciona runda i saglasnost učesnika.

### SW-08.4 — Dijagram stanja predloga i rezervacije  `P0` `oblast:specifikacija`

**Opis:** Formalizovati životni ciklus iz poslovnih pravila.

**Plan rada:** State dijagram za exchange i reservation.

**Kriterijumi prihvatanja:**

Statusi se poklapaju sa CHECK ograničenjima u bazi.

### SW-08.5 — Komponentni i deployment dijagram  `P0` `oblast:specifikacija`

**Opis:** Prikazati arhitekturu i okruženje izvršavanja.

**Plan rada:** Komponente: UI, API, domen, Graph Engine, Optimization Engine, PostgreSQL, opciono Neo4j.

**Kriterijumi prihvatanja:**

Dijagrami su u docs/uml/ sa izvornim fajlovima.

### SW-08.6 — ADR šablon i prve arhitekturne odluke  `P1` `oblast:dokumentacija`

**Opis:** Važne odluke se beleže da bi bile odbranjive.

**Plan rada:** Dodati docs/adr/ sa šablonom; zapisati odluke: PostgreSQL kao izvor istine, monorepo, Java 21.

**Kriterijumi prihvatanja:**

Postoje bar tri ADR-a.

## SW-09 (#9)

### SW-09.1 — Zajednički testni snapshot za PostgreSQL i Neo4j  `P1` `oblast:istrazivanje`

**Opis:** Poređenje je fer samo nad identičnim podacima.

**Plan rada:** Generisati snapshot (više veličina) i učitati ga u obe baze.

**Kriterijumi prihvatanja:**

Isti broj čvorova i grana u obe baze.

### SW-09.2 — SQL upiti za pronalaženje ciklusa  `P1` `oblast:istrazivanje`

**Opis:** Implementirati pretragu ciklusa rekurzivnim CTE-om.

**Plan rada:** Upit za cikluse dužine do K sa kanonizacijom.

**Kriterijumi prihvatanja:**

Rezultat se poklapa sa graph-engine na istom snapshot-u.

### SW-09.3 — Cypher upiti za pronalaženje ciklusa  `P1` `oblast:istrazivanje`

**Opis:** Implementirati ekvivalentnu pretragu u Neo4j-u.

**Plan rada:** Ažurirati db/neo4j/projection.cypher.

**Kriterijumi prihvatanja:**

Rezultat se poklapa sa graph-engine na istom snapshot-u.

### SW-09.4 — Merenje i odluka o Neo4j-u  `P1` `oblast:istrazivanje`

**Opis:** Odluku o Neo4j-u doneti na osnovu podataka.

**Plan rada:** Izmeriti vreme za više veličina; uporediti sa in-memory pristupom; zapisati ADR.

**Kriterijumi prihvatanja:**

Tabela rezultata i ADR sa odlukom.

## SW-10 (#10)

### SW-10.1 — Stabilan API modela grafa  `P0` `oblast:algoritam`

**Opis:** Model grafa mora jasno razlikovati oglas (čvor) i vlasnika i biti pogodan za velike instance.

**Plan rada:** Pregledati Graph.java; definisati identifikatore (listingId, ownerId), nepromenljivost i način izgradnje iz snapshot-a; dokumentovati javni API.

**Kriterijumi prihvatanja:**

Javni API je dokumentovan Javadoc-om.

Postojeći testovi prolaze.

### SW-10.2 — Iterativni Tarjan algoritam  `P0` `oblast:algoritam`

**Opis:** Rekurzivna implementacija može izazvati StackOverflowError na dugim lancima (desetine hiljada čvorova).

**Plan rada:** Prepisati Tarjan bez rekurzije (eksplicitan stek); dodati test sa lancem od 100 000 čvorova.

**Kriterijumi prihvatanja:**

Test sa 100 000 čvorova prolazi bez povećanja steka JVM-a.

Rezultati su isti kao kod rekurzivne verzije.

### SW-10.3 — Testovi SCC: granični slučajevi i oracle  `P0` `oblast:algoritam`

**Opis:** Povećati poverenje u ispravnost SCC dekompozicije.

**Plan rada:** Testovi: prazan graf, jedan čvor, lanac, kompletan graf, više komponenti; nezavisni oracle (Kosaraju ili tranzitivno zatvorenje) na nasumičnim grafovima.

**Kriterijumi prihvatanja:**

Oracle test na bar 500 nasumičnih grafova prolazi.

### SW-10.4 — Benchmark SCC i analiza složenosti  `P1` `oblast:algoritam`

**Opis:** Potvrditi O(|V|+|E|) merenjem.

**Plan rada:** Dodati JMH modul ili jednostavan benchmark; meriti za rastuće |V| i |E|.

**Kriterijumi prihvatanja:**

Grafikon vremena u odnosu na |V|+|E| i kratak komentar.

## SW-11 (#11)

### SW-11.1 — Pregled i refaktor BoundedCycleFinder  `P0` `oblast:algoritam`

**Opis:** Kod mora biti čitljiv i objašnjiv pred komisijom.

**Plan rada:** Razbiti metodu, imenovati korake, dodati Javadoc sa objašnjenjem kanonizacije (početak od najmanjeg čvora).

**Kriterijumi prihvatanja:**

Testovi prolaze; svaki korak algoritma je opisan.

### SW-11.2 — Kanonski ključ ciklusa  `P0` `oblast:algoritam`

**Opis:** Isti ciklus mora imati isti ključ u kodu i u bazi (candidate_cycle.canonical_key).

**Plan rada:** Definisati format ključa; dodati metodu i testove da rotacije daju isti ključ.

**Kriterijumi prihvatanja:**

Rotacije istog ciklusa daju identičan ključ.

Format je dokumentovan.

### SW-11.3 — Oracle testovi enumeracije ciklusa  `P0` `oblast:algoritam`

**Opis:** Proveriti da pretraga nalazi sve i samo dozvoljene cikluse.

**Plan rada:** Brute-force enumeracija permutacija na malim grafovima (do 8 čvorova) kao oracle; nasumični grafovi sa više oglasa po vlasniku.

**Kriterijumi prihvatanja:**

Oracle test na bar 500 nasumičnih grafova prolazi.

Pokriven je slučaj više oglasa istog vlasnika.

### SW-11.4 — Merenje rasta broja ciklusa  `P1` `oblast:algoritam`

**Opis:** Kvantifikovati eksploziju broja kandidata.

**Plan rada:** Meriti broj ciklusa i vreme za različite gustine grafa i K.

**Kriterijumi prihvatanja:**

Tabela/grafikon koji ulazi u poglavlje eksperimenta.

## SW-12 (#12)

### SW-12.1 — Konfliktni graf i indeks po vlasniku  `P0` `oblast:algoritam`

**Opis:** Brzo pronalaženje konflikata je osnova svih solvera.

**Plan rada:** Napraviti strukturu vlasnik → ciklusi; konfliktni graf ciklusa.

**Kriterijumi prihvatanja:**

Testovi potvrđuju da su konflikti tačno parovi sa zajedničkim vlasnikom.

### SW-12.2 — Zajednički interfejs solvera  `P0` `oblast:algoritam`

**Opis:** Svi solveri (Greedy, B&B, kasnije lokalna pretraga) moraju se pozivati isto da bi poređenje bilo fer.

**Plan rada:** Definisati interfejs (ulaz: kandidati, budžet; izlaz: rešenje, vrednost, dokazana optimalnost, vreme).

**Kriterijumi prihvatanja:**

Greedy i B&B implementiraju isti interfejs.

### SW-12.3 — Jača gornja granica u Branch and Bound  `P0` `oblast:algoritam`

**Opis:** Trenutna granica (zbir preostalih težina) slabo odseca pretragu.

**Plan rada:** Uvesti granicu koja uzima u obzir konflikte (npr. po vlasniku); uporediti broj posećenih čvorova pretrage.

**Kriterijumi prihvatanja:**

Rezultati se ne menjaju (oracle test).

Broj posećenih čvorova je izmeren pre i posle.

### SW-12.4 — Vremenski budžet i dokazana optimalnost  `P0` `oblast:algoritam`

**Opis:** Egzaktni solver ne sme raditi neograničeno.

**Plan rada:** Dodati prekid po vremenu; vratiti najbolje rešenje i oznaku optimality_proven.

**Kriterijumi prihvatanja:**

Pri isteku budžeta vraća se validno rešenje sa optimality_proven = false.

### SW-12.5 — Eksperiment Greedy vs Exact i prag kandidata  `P0` `oblast:algoritam`

**Opis:** Prag od 35 kandidata mora biti potvrđen merenjem.

**Plan rada:** Meriti vreme B&B za rastući broj kandidata; meriti odstupanje Greedy-ja od optimuma.

**Kriterijumi prihvatanja:**

Grafikon vremena i odstupanja; prag je dokumentovan na osnovu merenja.

## SW-13 (#13)

### SW-13.1 — Johnsonov algoritam kao referentna enumeracija  `P1` `oblast:algoritam`

**Opis:** Nezavisna metoda za proveru enumeracije ciklusa.

**Plan rada:** Iskoristiti JGraphT (Johnson) uz filtriranje dužine i vlasnika; uporedni test sa BoundedCycleFinder.

**Kriterijumi prihvatanja:**

Skupovi ciklusa se poklapaju na test instancama.

### SW-13.2 — OR-Tools formulacija pakovanja  `P1` `oblast:algoritam`

**Opis:** Nezavisan egzaktni solver za poređenje kvaliteta.

**Plan rada:** Implementirati ILP/CP-SAT model iz SW-07 u OR-Tools.

**Kriterijumi prihvatanja:**

Vrednosti se poklapaju sa B&B na malim instancama.

### SW-13.3 — Uporedni izveštaj referentnih metoda  `P1` `oblast:dokumentacija`

**Opis:** Dokumentovati poređenje za poglavlje rada.

**Plan rada:** Tabela vremena i rezultata; opis razlika u modelima.

**Kriterijumi prihvatanja:**

Izveštaj u docs/experiments/.

## Kasniji zadaci — samo naslovi (razrađuju se kada pređu u Todo)

- **SW-14:** Maven modul backend i Spring Boot skelet; PostgreSQL konekcija i Flyway; Konfiguracija okruženja i profili; Health endpoint i integracioni test (Testcontainers)
- **SW-15:** Registracija i heširanje lozinki; Prijava i izdavanje tokena/sesije; Autorizacija po ulozi i vlasništvu; Testovi pristupa tuđim resursima
- **SW-16:** CRUD kategorija; CRUD oglasa i verzije oglasa; Upload i validacija slika; Validacija ulaznih podataka
- **SW-17:** Format preferencija (pravila AND/OR); Provera tvrdih ograničenja; Normalizovano bodovanje kompatibilnosti; Testovi kompatibilnosti
- **SW-18:** Formiranje konzistentnog snapshot-a; Mapiranje oglasa u čvorove i kompatibilnosti u grane; Čuvanje optimization_run i kandidata; Adapter backend ↔ graph-engine
- **SW-19:** Kreiranje predloga iz rezultata optimizacije; Životni ciklus predloga; Transakciona rezervacija; Testovi konkurentnosti
- **SW-20:** Evidencija saglasnosti; Odbijanje i istek; Provera verzija pri saglasnosti; Ponovna saglasnost posle izmene
- **SW-21:** Indeks zavisnosti ciklus → čvorovi/grane; Invalidacija pogođenih kandidata; Lokalna regeneracija kandidata; Lokalna reoptimizacija i provera globalne validnosti
- **SW-22:** Operatori lokalne pretrage; Vremenski budžet i fallback; Poređenje sa referentnim pristupima
- **SW-23:** Model razlike vrednosti; Individualne granice i bilans nula; Simulacija bez stvarnih plaćanja
- **SW-24:** React + TypeScript skelet; Oglasi i pretraga; Preferencije; Prikaz predloga i ciklusa; Potvrda/odbijanje i status razmene
- **SW-25:** Notifikacije o predlozima i statusu; Ocene posle završene razmene
- **SW-26:** Outbox procesor (idempotentan); Neo4j projekcija; Detekcija zastarele projekcije
- **SW-27:** Resursi i granice poverenja; Pretnje (STRIDE); Procena rizika i mere
- **SW-28:** Validacija i autorizacija; Rate limiting; Audit događaji; Testovi neovlašćenog pristupa
- **SW-29:** Integracioni testovi API-ja; E2E tok razmene; Neuspešni i konkurentni scenariji u CI-ju
- **SW-30:** Generator korisnika i oglasa; Simulacija promena tržišta; Ponovljivost (seed, parametri)
- **SW-31:** Plan eksperimenata i instance; Merenja (vreme, kvalitet, kandidati); Puno vs adaptivno računanje; Statistička analiza i grafikoni
- **SW-32:** Atributi kvaliteta i metode procene; Analiza kompromisa; Povezivanje sa ADR-ovima
- **SW-33:** Reproduktivno pokretanje (Docker Compose); Testni podaci i demo scenario; Korisničko uputstvo
- **SW-34:** Usklađivanje SRS, UML i implementacije; Rezultati u tekstu rada; Priprema demonstracije i odbrane

Ukupno detaljnih podzadataka: **64**; predloženih naslova za kasnije: **74**.
