# Algoritamsko jezgro

Opis modela, algoritama, donetih odluka i merenja. Prati stanje koda u modulima `graph-engine` i `solver-ortools`.

## 1. Formalni model

Tržište je usmereni težinski graf $G=(V,E,w)$.

| Oznaka | Značenje | U kodu |
|---|---|---|
| $U$ | skup korisnika (vlasnika) | `ownerId` |
| $V$ | skup oglasa; svaki oglas je jedan čvor | `Offer`, čvorovi u `Graph` |
| $owner: V \to U$ | vlasnik oglasa; jedan vlasnik može imati više oglasa | `Graph.owner` |
| $a \to b \in E$ | vlasnik oglasa $b$ prihvata predmet iz oglasa $a$ | `Edge`, `CompatibilityRules.level` |
| $w(a,b)$ | težina grane (odeljak 3) | `CompatibilityRules.weight` |
| $K$ | najveća dužina ciklusa, $K=5$ | parametar pretrage |
| $D$ | najviše ulaznih grana koje čuva svaki oglas, $D=50$ | `CompatibilityIndex.DEFAULT_LIMIT` |

Smer grane prati kretanje predmeta: po grani $a \to b$ predmet $a$ ide vlasniku oglasa $b$.

Razmena je jednostavan ciklus dužine od 2 do $K$ u kome su svi vlasnici različiti. Skup svih takvih ciklusa je $C_K$. Svaki učesnik daje jedan svoj predmet i dobija jedan tuđi.

## 2. Problem pakovanja ciklusa (ILP)

Za svaki ciklus $c \in C_K$ uvodi se promenljiva $x_c$, koja je 1 ako je ciklus izabran. Težina ciklusa je zbir težina njegovih grana, $W(c)=\sum_{e \in c} w(e)$.

$$
\begin{aligned}
\max \quad & \sum_{c \in C_K} W(c)\, x_c \\
\text{uz} \quad & \sum_{c \,:\, u \in owners(c)} x_c \le 1 && \forall u \in U \\
& x_c \in \{0,1\} && \forall c \in C_K
\end{aligned}
$$

Ograničenje je po vlasniku, a ne po oglasu. Zato vlasnik u jednoj rundi ulazi u najviše jednu novu razmenu, ali kroz više rundi može biti u više otvorenih predloga, po jedan za svaki svoj oglas.

**Složenost.** Za $K=2$ problem se svodi na težinsko uparivanje. Za fiksno $K \ge 3$ je NP-težak (Abraham, Blum i Sandholm, 2007, za cikluse disjunktne po čvorovima; to je poseban slučaj ovog modela u kome svaki vlasnik ima jedan oglas).

## 3. Kompatibilnost i težina grane

Tvrda pravila odlučuju da li grana postoji. Meka pravila određuju samo nivo poklapanja.

**Tvrda pravila** za granu $a \to b$ (sva moraju da važe):

1. Vlasnici su različiti.
2. Kategorija predmeta $a$ je među traženima. Srodna kategorija (isti roditelj) prolazi samo ako je primalac to uključio (`acceptRelated`).
3. Stanje je najviše jedan stepen lošije od traženog. Stepeni su `NEW`, `LIKE_NEW`, `GOOD`, `USED`, `DAMAGED`. Oštećen predmet prolazi samo ako je primalac izabrao `DAMAGED`.
4. Doplata $value(a)-value(b)$ nije veća od najveće doplate primaoca, a iznos koji on prima, $value(b)-value(a)$, nije veći od najvećeg koji prihvata (`maxReceiveMinor`, podrazumevano bez granice).
5. Udaljenost je u granicama primaoca, osim kad oba oglasa idu kurirom.
6. Primalac taj predmet nije već odbio za ovaj oglas. Odbijanje važi dok ponuđeni oglas ne napusti tržište; ako se vrati izmenjen, ponovo se nudi.

Za oglas koji je primalac izričito poželeo (`favourites`) pravila 2 i 3 ne važe, a sva ostala važe.

**Nivo poklapanja:**

| Nivo | Kada |
|---|---|
| 3 | stanje je bar kao traženo i vrednosti su u okviru 15%, ili je oglas među omiljenima |
| 2 | ispunjeno je samo jedno od ta dva |
| 1 | nije ispunjeno nijedno, ili je kategorija srodna |

**Težina.** $w(a,b)=M+level(a,b)$, gde je $M=2n+1$, a $n$ broj oglasa u delu tržišta koji se rešava.

Cilj je leksikografski: prvo što više ljudi, pa bolje poklapanje. Rešenje sa $P$ ljudi ima $P$ grana i težinu $MP+L$, gde je $P \le L \le 3P$. Najlošije rešenje sa $P+1$ ljudi i dalje je teže od najboljeg sa $P$ ljudi:

$$M(P+1)+(P+1)-(MP+3P)=M+1-2P=2(n+1-P) \ge 2, \quad \text{jer je } P \le n.$$

**Primer.** Za $n=8$ je $M=17$. Tri osobe sa najlošijim poklapanjem daju $3 \cdot 18=54$, a dve sa najboljim $2 \cdot 20=40$.

**Doplate u ciklusu.** Vlasnik oglasa $b$ koji dobija $a$ plaća $value(a)-value(b)$, a prima novac ako je razlika negativna. Zbir po ciklusu je uvek nula, jer se svaka vrednost jednom doda i jednom oduzme. Pravilo 4 na svakoj grani zato garantuje i da su doplate izvodljive za ceo ciklus.

Granica za primanje je potrebna jer se male doplate u dugom ciklusu sabiraju kod jedne osobe. Kad četvoro ljudi doplati do 5.000 din, vlasnik predmeta od 22.000 din može da dobije predmet od 2.000 i 20.000 din u novcu.

## 4. Tok algoritma

```mermaid
flowchart TD
  A[Događaj na tržištu] --> B[MarketState: lokalno ažuriranje grana]
  B --> C{Prošao prozor W od prve sveže izmene?}
  C -- ne --> A
  C -- da --> D[FreshCycleSearch: ciklusi kroz sveže oglase i grane]
  D --> E[Pakovanje: CP-SAT ili Greedy]
  E --> F[Predlozi, oglasi se zaključavaju, rok 24 h]
  F -- svi prihvate --> G[Razmena, oglasi izlaze sa tržišta]
  F -- odbijanje ili povlačenje --> H[Ostali oglasi su slobodni i sveži, odbijeni predmet se tom oglasu više ne nudi]
  F -- istek roka --> I[Oglasi onih koji ćute se pauziraju]
  H --> A
  I --> A
  N[Noćna optimizacija slobodnih oglasa] --> F
```

## 5. Šta je implementirano

| Deo | Klase | Napomena |
|---|---|---|
| Jake komponente | `Tarjan` | iterativno, $O(\lvert V\rvert+\lvert E\rvert)$ |
| Nabrajanje ciklusa | `BoundedCycleFinder`, `CycleSearch` | DFS do dužine $K$, svaki ciklus se nalazi samo iz najmanjeg oglasa |
| Heuristika | `GreedySolver` | od najtežeg ciklusa; može da blokira do $K$ boljih |
| Tačno rešavanje bez biblioteka | `BranchAndBoundSolver` | granica `OwnerShareBound`, posebno za svaku komponentu konflikata |
| Tačno rešavanje | `CpSatSolver` | OR-Tools CP-SAT |
| Velika tržišta | `ColumnGenerationSolver`, `PricingSearch` | LP daje gornju granicu, ciklusi se dodaju po potrebi |
| Pravila i indeks | `CompatibilityRules`, `CompatibilityIndex` | indeks po kategoriji i ćeliji od 50 km, sortiran po vrednosti |
| Živo tržište | `MarketState`, `FreshCycleSearch` | menjaju se samo grane oko izmenjenog oglasa |
| Runde i predlozi | `MatchingRounds` | zaključavanje, odgovori, istek, oporavak |
| Motor | `LiveEngine` | jedan pisac, ulaz su događaji, izlaz su efekti; ne zna za bazu |
| Noćna optimizacija | `NightlyOptimizer` | prozori preko granica regiona, rezultat nikad nije lošiji od početnog |
| Motor u aplikaciji | `matching`: `Market`, `ListingMapper`, `MatchRating`, `MarketLoader`, `MarketListener` | tržište iz baze i izmene preko RabbitMQ-a, opisano ispod |
| Raniji adaptivni pristup | `IncrementalEngine`, `CandidatePool` | čuva sve cikluse i ponovo rešava samo dirnute komponente; za manja tržišta |

Referentna provera nabrajanja je Johnsonov algoritam iz biblioteke JGraphT, samo u testovima.

### Zašto je lokalna pretraga dovoljna

Nov ciklus može da nastane samo ako sadrži nov oglas, oslobođen oglas ili novu granu. `MarketState` pamti tačno to, pa pretraga kreće samo odatle umesto iz celog tržišta. Pretraga po startu ima budžet čvorova; kad ga potroši, rezultat je označen kao nepotpun (`complete`).

Lokalno rešavanje garantuje ispravnost (ciklusi ne dele vlasnika), ali ne i globalni optimum, jer su raniji predlozi zaključani. Koliko se time gubi meri se u poređenju A1–A4.

### Kako tržište stiže iz baze u motor

Baza servisa `core` je izvor istine, a `matching` drži kopiju tržišta u memoriji.

1. Svaka izmena objavljenog oglasa (objava, nova verzija, promena onoga što vlasnik traži, pauza, vraćanje, povlačenje, promena mesta vlasnika) upisuje red u `outbox_event`, u istoj transakciji kao i sama izmena.
2. `MarketPublisher` te redove čita na 300 ms i za svaki oglas šalje `ListingChanged` sa **trenutnim** stanjem oglasa i rednim brojem (`revision`) iz sekvence. Red se označava kao poslat tek kad RabbitMQ potvrdi prijem, pa se posle prekida šalje ponovo.
3. `matching` pri pokretanju preuzme ceo snimak (`GET /internal/market` na servisu `core`), pa tek onda čita izmene iz trajnog reda `matching.market`. Izmena čiji je `revision` manji ili jednak poslednjem primenjenom za taj oglas se preskače, zato ponovljena ili zakasnela poruka ne kvari tržište.

**Preslikavanje** je u klasi `ListingMapper`: identifikatori oglasa, vlasnika i kategorija prelaze iz `long` u `int` uz proveru opsega, vrednosti ostaju u parama, a granica koja nije zadata postaje „bez granice". Poruka koja ne može da se pročita se odbacuje i zapisuje u log, da ne bi zaustavila ostale. Isti snimak i isti parametri uvek daju isto tržište i iste cikluse, bez obzira na redosled oglasa u snimku; to proverava `MarketTest`.

**Šta se već koristi:** broj i nivo oglasa koji se uklapaju, i pretraga prema svom predmetu. Krugovi mogu da se pogledaju na `GET /internal/circles?listing=ID` servisa `matching`, ali se još ne predlažu: predlozi i rezervacije su sledeći korak (SW-19, SW-20). Tada `Market` prelazi na `LiveEngine`, a u želju ulaze i odbijene ponude.

### Column generation, koraci

0. Najteži kratki ciklusi pune početni LP. Za $K \le 3$ svi ciklusi se nabroje i reše direktno.
1. LP relaksacija (GLOP) i traženje ciklusa sa pozitivnim redukovanim troškom. Prvo ide brza heuristika, a tačna pretraga samo kad heuristika ne nađe ništa. Kad ni tačna ne nađe ništa, LP je dokazana gornja granica.
2. LP diving: fiksiraju se ciklusi koje LP skoro cele uzima, uz ponovno traženje ciklusa.
3. Nabrajaju se svi ciklusi koji još mogu da poprave rešenje.
4. CP-SAT bira među njima, polazeći od rešenja iz koraka 2.

Ako je rešenje posle koraka 2 dovoljno blizu LP granice, vraća se odmah.

## 6. Donete odluke

| Odluka | Razlog |
|---|---|
| Cilj je broj ljudi, pa poklapanje ($M+level$) | jedna osoba više uvek vredi više od boljeg poklapanja |
| $K=5$ | $K=7$ je u merenju doneo samo 3 osobe više, uz mnogo duže računanje |
| $D=50$ | košta oko 3 razmene od 510, a ograničava memoriju i vreme |
| Srodne kategorije samo uz pristanak, uvek nivo 1 | u demu su se ranije dobijala besmislena poklapanja |
| Najviše primljenog novca je stroga granica | inače vlasnik vrednog predmeta u dugom ciklusu može da dobije skoro samo novac |
| Izričita želja važi van traženih kategorija i stanja | osoba je videla baš taj predmet; ranije želja van tih uslova nije imala nikakav efekat |
| Oštećeno se nudi samo onome ko ga je izabrao | uz „jedan stepen lošije" bi ga dobijao svako ko traži korišćeno |
| Veliki grad se ne deli na fiksne grupe | podela je na retkom tržištu gubila do 13,8% razmena |
| Rok za odgovor je 24 h, podsetnik posle 8 h i 2 h pre isteka | neaktivni korisnici ne smeju da drže tuđe razmene |
| Ko ne odgovori, oglas mu se pauzira | isto |
| Odbijen predmet se istom oglasu više ne nudi | inače bi osoba odmah dobila razmenu koju je upravo odbila |
| Baza je izvor istine, grane su samo u memoriji | grane se menjaju stalno, a posle pada se ponovo izračunaju |
| Predlozi se upisuju pre slanja obaveštenja | korisnik ne sme da dobije predlog koji ne postoji u bazi |
| Rokovi su apsolutna vremena i produžavaju se za vreme pada | pad servisa ne sme da pojede nečiji rok |
| Izmene idu preko tabele `outbox_event`, a ne pravo na RabbitMQ | izmena u bazi i poruka ne mogu da se raziđu ni kad servis ili RabbitMQ padnu |
| Motor obrađuje događaje jedan po jedan | predlog i povlačenje istog oglasa ne mogu da se ukrste |
| Podsetnike i email šalje zaseban servis | nisu deo uparivanja; istek predloga ostaje uz tržište |
| Tri servisa: `core`, `matching`, `notification` | motor drži tržište u memoriji i sme da radi samo jednom, a `core` može u više primeraka; nalozi, oglasi i predlozi su zajedno, jer rezervacija mora u jednu transakciju |
| Noćna optimizacija ostaje | dobitak je mali (do 0,6%), ali je jeftina |

## 7. Merenja

### Tačnost
Nijedna provera nije našla grešku.

| Provera | Obim |
|---|---|
| `CompatibilityIndex` naspram poređenja svih parova | 102.711 provera |
| `MarketState` naspram ponovne izgradnje | 63.414 provera |
| Sveža pretraga naspram potpune | 42.673 nova ciklusa, nijedan propušten |
| Odbijene ponude i želje naspram poređenja svih parova | 598.111 provera |
| Ponavljanje odbijene ponude u motoru | 1.686 odbijanja, nijedno ponavljanje |
| Rešavači naspram iscrpne pretrage | slučajne instance |
| Nabrajanje naspram Johnsonovog algoritma | slučajni grafovi |

### Kvalitet
- **Podela grada na grupe** (2.000 oglasa): gusto tržište gubi 0,7% sa 2 grupe i 1,0% sa 4, a retko 7,0% i 13,8%.
- **Runde naspram rešavanja svega odjednom:** 901–919 prema 1.041 vlasniku. Razlika je cena toga što se budući oglasi ne znaju.
- **Noćni korak:** 5.000 oglasa na gustom tržištu, 4.801 → 4.830 (+0,6%). Na retkom tržištu od 3.000 oglasa bez promene, a od 6.000 +0,1%.

### Kašnjenje motora (16.12.2026)
Generisano je 500.000 oglasa raspoređenih kao stanovništvo Srbije. Posle odmah mogućih razmena ostalo je 171.079 slobodnih oglasa i 7,3 miliona grana (oko 540 MB). Simulirano je 48 sati: 75% prihvata, 17,2% odbija, 7,8% ne odgovori. Prozor $W=0$, $K=5$, $D=50$.

| | Greedy | CP-SAT |
|---|---|---|
| Od događaja do predloga, p50 | 1,5 ms | 3,2 ms |
| Od događaja do predloga, p99 | 0,43 s | 1,10 s |
| Od događaja do predloga, najduže | 0,83 s | 1,51 s |
| Samo pakovanje u rundi, p50 | ispod 0,01 ms | 1,9 ms |
| Razmenjeno oglasa | 50.186 | 56.096 |
| Dogovorene razmene | 11.659 | 14.508 |
| Istekli predlozi | 4.588 | 4.952 |

Izgradnja tržišta od 500.000 oglasa trajala je 16,3 s, a od 171.079 oko 4,3 s. Dodavanje oglasa traje 2,2 ms, a uklanjanje 0,8 ms (p50).

**Ograničenja ovog merenja:**
- Urađeno je sa jednim seed-om.
- p99 do predloga računa se po predlogu, pa runda sa 50 predloga ulazi 50 puta.
- Tržište se tokom simulacije smanjilo na 112–118 hiljada, jer dolasci nisu nadoknađivali razmene.
- Mereno je pre nego što je motor počeo da pamti odbijene ponude. Ista razmena je mogla ponovo da se predloži istim ljudima, pa je broj razmena verovatno previsok. Merenje treba ponoviti.

### Poređenje metoda A1–A4 (22–24.12.2026)

| Metoda | Kako radi |
|---|---|
| A1 | motor, ali samo sa razmenama u paru ($K=2$) |
| A2 | Greedy nad celim tržištem |
| A3 | tačno rešavanje celog tržišta |
| A4 | `LiveEngine`: $K=5$, $W=0$, pretraga samo oko promene |

**Živo tržište, 48 sati.** Simulirano je 48 sati, 5 seed-ova, sa rokom od 24 h: 75% prihvata, 17,2% odbija, 7,8% ne odgovori. A2 i A3 rade rundu na svakih 10 minuta nad ciklusima nastalim od prošle runde; ispod je provereno kada je to isto što i pretraga celog tržišta. Sve metode dobijaju iste oglase i iste ljude. Posle $\pm$ je 95% interval poverenja za upareno poređenje po seed-u.

| | 8.900 slobodnih oglasa | u odnosu na A3 | 12.800 slobodnih oglasa | u odnosu na A3 | Čekanje do prvog predloga (medijana) |
|---|---|---|---|---|---|
| A1 | 273 | −52,5% ± 2,2 | 451 | −50,5% ± 2,3 | odmah |
| A2 | 566 | −1,7% ± 6,9 | 894 | −2,0% ± 1,7 | 9,4–9,6 min |
| A3 | 576 | | 912 | | 9,4–9,6 min |
| A4 | 572 | −0,5% ± 5,6 | 945 | +3,6% ± 2,6 | odmah |

- Krugovi do pet ljudi daju oko dva puta više razmena nego samo parovi.
- Motor razmeni koliko i A3, a predlog daje odmah. Prednost od 3,6% na većem tržištu potiče uglavnom od ranijeg starta: na 14 dana je nestala.
- U svih 217 proverenih rundi pretraga celog tržišta našla je iste cikluse kao sveža pretraga.
- Na većem tržištu motor je za 48 sati imao oko 4.200 rundi i potrošio 11 s. Pretraga celog tržišta traje oko 93 ms, pa bi za isto toliko rundi trebalo oko 395 s, tj. 35 puta više (računica iz izmerenih vremena).
- Udeo uspešnih predloga pada sa dužinom: 46% sa dvoje, 34% sa troje, 23% sa četvoro i 16% sa petoro. Cilj sada ne uzima u obzir verovatnoću da ljudi prihvate.

**Živo tržište, 14 dana.** Isto kao gore, ali 20 seed-ova, samo A3 i A4. Prva dva dana se ne broje.

| | A3 | A4 | A4 u odnosu na A3 |
|---|---|---|---|
| 8.900 slobodnih oglasa | 6.224 | 6.234 | +0,2% ± 0,5 |
| 12.800 slobodnih oglasa | 9.866 | 9.898 | +0,3% ± 0,3 |

- Broj razmena je praktično isti. Prednost motora je to što se na predlog ne čeka, a ne veći broj razmena.
- U svih 728 proverenih rundi pretraga celog tržišta našla je iste cikluse.

**Tržište veličine Srbije, 48 sati.** Od 500.000 generisanih oglasa posle svih odmah mogućih razmena ostaje 78.903 slobodnih. Tržište je jedno, a 3 seed-a menjaju ponašanje ljudi i nove oglase.

| | Razmenjeno oglasa | U odnosu na A3 | Čekanje do prvog predloga (medijana) |
|---|---|---|---|
| A1 | 6.134 | −36,3% ± 1,0 | odmah |
| A2 | 8.559 | −11,1% ± 2,5 | 9,2 min |
| A3 | 9.627 | | 9,2 min |
| A4 | 9.733 | +1,1% ± 5,7 | odmah |

- Motor i A3 su izjednačeni u granicama greške, a Greedy (A2) ovde jasno zaostaje.
- Motor je imao oko 32.700 rundi (p50 3 ms, p99 oko 0,3 s) i potrošio oko 8 minuta računanja. Jedna pretraga celog tržišta traje 3,4–7,8 s, pa bi za isto toliko rundi trebalo više od 200 puta više vremena (računica).
- **Nerešeno:** ovde sveža pretraga nije uvek dala iste cikluse kao pretraga celog tržišta. Kod A3 su bili isti u 12 od 27 proverenih rundi, a nedostajalo je oko 6% ciklusa. Pretpostavka je da na gustom tržištu pretraga dostigne ograničenja po startu (50.000 čvorova i 200 ciklusa za nov oglas, deset puta manje za novu granu), ali to još nije potvrđeno. Dok se ne proveri, A3 na ovoj veličini nije pretraga celog tržišta.

**Ponovljeno posle izmene pravila (30.12.2026).** Gornja merenja su rađena pre granice za primanje, želja van traženih kategorija i strožeg pravila za oštećene predmete. Test od 48 sati je zato ponovljen na 25.000 generisanih oglasa, sa 5 seed-ova. Slobodnih ostaje više, oko 11.700 umesto 8.900, jer oštećene predmete sada prihvata manje ljudi. Generisane želje nemaju ni granicu za primanje ni omiljene oglase, pa ovaj test meri samo treće pravilo.

| | Razmenjeno oglasa | U odnosu na A3 | Čekanje do prvog predloga (medijana) |
|---|---|---|---|
| A1 | 328 | −47,6% ± 3,1 | odmah |
| A2 | 607 | −3,1% ± 6,1 | 9,7–10,3 min |
| A3 | 627 | | 9,4–10,5 min |
| A4 | 648 | +3,4% ± 2,0 | odmah |

Zaključci su isti. U svih 116 proverenih rundi pretraga celog tržišta našla je iste cikluse kao sveža pretraga.

**Statički test.** Svi oglasi su poznati unapred, svaki vlasnik ima jedan oglas i svi prihvataju. A4 dobija iste oglase jedan po jedan i razmenjuje odmah. Prosek 5 seed-ova, udeo razmenjenih ljudi u odnosu na A3:

| | 2.000 oglasa | 5.000 oglasa |
|---|---|---|
| A1 | 36,7% ± 2,5 | 45,9% ± 1,5 |
| A2 | 67,5% ± 1,2 | 69,2% ± 1,2 |
| A3 | 100% (746 ljudi) | 100% (2.665 ljudi) |
| A4 | 71,0% ± 2,2 | 76,5% ± 1,6 |

- Na 2.000 oglasa A3 je u proseku 1,2% ispod dokazane gornje granice. Na 5.000 za 4 minuta nije dokazao dobru granicu, pa je tu A3 samo najbolje nađeno rešenje, a ne optimum.
- Razlika između A4 i A3 je cena toga što se budući oglasi ne znaju. Na živom tržištu tu prednost nema nijedna metoda.

**Ograničenja:** tržište i ponašanje ljudi su simulirani. Na veličini Srbije poređenje ima samo 3 seed-a i jedno početno tržište.

## 8. Problemi i rešenja

| Problem | Rešenje |
|---|---|
| `StackOverflowError` u rekurzivnom Tarjanu | iterativna verzija sa eksplicitnim stekom |
| Eksplozija broja ciklusa za $K=5$ | column generation, ciklusi se dodaju po potrebi |
| Spor LP (GLOP u Javi nema topli start; CLP i PDLP nisu pomogli) | heuristička pretraga, rano zaustavljanje, Lagranžova granica |
| `OutOfMemoryError` posle svakog dopunjavanja ponuda | prate se sveže grane umesto celih oglasa, uz budžet po startu |
| LP bez rešenja u divingu, jer dva ciklusa malo iznad 0,5 dele vlasnika | fiksira se od najvećeg $x$, a ciklusi koji se preklapaju se preskaču |
| Preko 10 GB memorije kad je sveže 100.000 oglasa odjednom | svaki start pretrage oslobađa svoje mape čim završi |
| Motor odmah ponovo predlaže upravo odbijenu razmenu | odbijene ponude se pamte u `Wish.declined` |
| GLOP povremeno prijavi `ABNORMAL` i column generation pukne | drugi pokušaj dualnim simpleksom, a zatim nastavak sa već nađenim ciklusima, bez dokaza optimalnosti |
| Prvo učitavanje OR-Tools-a traje oko 10 s | servis sa motorom treba da ga učita pri pokretanju |

## 9. Otvoreno

1. **Dopuna poređenja A1–A4:** proveriti zašto na tržištu veličine Srbije sveža pretraga propušta deo ciklusa i koliko to menja broj razmena. Zatim različite pretpostavke o tome koliko ljudi prihvata, a posle aplikacije i stvarni korisnici.
2. **Prozor $W$:** izmeriti 0, 30 s, 2 min i 10 min. Podrazumevano je 30 s.
3. **Granice regiona u noćnom koraku:** kad je jedan grad veštački podeljen na dva regiona, nacionalni korak je vratio samo 19 od 27 razmena.
4. **Vreme Tarjana i rast broja ciklusa** po gustini i $K$: grafici još nisu napravljeni.
5. **Saglasnosti i stabilnost (SW-20):** motor zna samo za prihvatanje i odbijanje tačno određene razmene (`EXACT`). Unapred data saglasnost za opseg alternativa (`ENVELOPE`) i kazna za menjanje već prihvaćenih uslova nisu urađene.
6. **Verovatnoća prihvatanja:** u težinu uračunati koliko je verovatno da svi prihvate, jer dugi ciklusi često propadnu. Menja funkciju cilja, pa čeka odluku.
7. **Pravednost:** mali bonus oglasima koji dugo čekaju. Menja funkciju cilja, pa je samo ideja.

## Literatura
- R. Tarjan, Depth-First Search and Linear Graph Algorithms (1972), DOI 10.1137/0201010.
- D. B. Johnson, Finding All the Elementary Circuits of a Directed Graph (1975), DOI 10.1137/0204007.
- D. Abraham, A. Blum, T. Sandholm, Clearing Algorithms for Barter Exchange Markets (2007), https://www.cs.cmu.edu/~avrim/Papers/ec150abraham.pdf
- R. Anderson, I. Ashlagi, D. Gamarnik, Y. Kanoria, A Dynamic Model of Barter Exchange, https://dspace.mit.edu/entities/publication/adb6589b-b093-46e8-8027-9eff7e056deb (oglasi stižu jedan po jedan; krugovi od troje skraćuju čekanje).
- I. Ashlagi, A. Nikzad, P. Strack, Matching in Dynamic Imbalanced Markets, https://www.restud.com/matching-in-dynamic-imbalanced-markets-2/ (na velikom tržištu je bolje upariti odmah nego čekati).
- X. Qiu i dr., Real-time Constrained Cycle Detection in Large Dynamic Graphs (2018), DOI 10.14778/3229863.3229874 (ciklusi u grafu koji se stalno menja, za otkrivanje prevara).
- J. Dickerson, A. Procaccia, T. Sandholm, Failure-Aware Kidney Exchange (2019), DOI 10.1287/mnsc.2018.3026 (verovatnoća da razmena propadne).
- Dokumentacija: https://developers.google.com/optimization ; https://www.postgresql.org/docs/current/
