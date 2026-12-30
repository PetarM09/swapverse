# SWAPVERSE — model podataka v0.1

**Status:** inicijalna kompletna logička šema za MVP; predlog za reviziju u fazi 2.  
**Izvor istine:** PostgreSQL. Neo4j je opcioni izvedeni read model za istraživanje, ne druga autoritativna baza.

## Granice modela
- Korisnik može imati više oglasa. Svaki ciklus sadrži najviše jedan predmet po korisniku, a jedna runda optimizacije bira cikluse disjunktne po korisnicima. Korisnik može istovremeno biti u više otvorenih predloga, po jedan za svaki svoj oglas, pa može imati i više aktivnih rezervacija (jednu po oglasu). Oglas čiji vlasnik nije odgovorio na predlog u roku prelazi u status PAUSED dok ga vlasnik ne vrati.
- Čvorovi algoritamskog grafa su konkretni oglasi (sa vlasnikom), ne nužno korisnici. Grana `u → v` znači da vlasnik oglasa `v` želi predmet `u`. Oglas `v` je predmet koji taj vlasnik nudi u zamenu.
- Vrednosti su u parama (RSD); neto doplata > 0 označava plaćanje, < 0 primanje. Nema stvarnog escrow-a, procesiranja uplata ni integracije kurira.
- Oglas, preferencije i ponude razmene imaju verzije. Snapshot zamrzava tačno određene verzije. U istraživačkom prototipu snapshot je potpun; delte/retencija su naredno unapređenje.
- Lokalitet se prikazuje približno; kontakt/podaci za fizičku primopredaju tek uz odgovarajuću saglasnost.

## ER dijagram: ključne kardinalnosti

```mermaid
erDiagram
    APP_USER ||--o| USER_PROFILE : has
    PLACE ||--o{ USER_PROFILE : located
    APP_USER ||--o{ LISTING : owns
    CATEGORY ||--o{ CATEGORY : parent
    CATEGORY ||--o{ LISTING_VERSION : categorizes
    LISTING ||--o| LISTING_DRAFT : unfinished
    LISTING ||--o{ PHOTO : uploaded
    PHOTO ||--o{ LISTING_IMAGE : shown
    LISTING ||--o{ LISTING_VERSION : versions
    LISTING_VERSION ||--o{ LISTING_IMAGE : images
    LISTING ||--o{ PREFERENCE_SET : versions
    PREFERENCE_SET ||--o{ PREFERENCE_RULE : rules
    PREFERENCE_SET ||--o{ PREFERENCE_FAVOURITE : favourites
    LISTING ||--o{ PREFERENCE_FAVOURITE : wanted
    LISTING ||--o{ DECLINED_OFFER : turned_down
    LISTING_VERSION ||--o{ DECLINED_OFFER : offered
    CATEGORY ||--o{ PREFERENCE_RULE : desired
    GRAPH_SNAPSHOT ||--o{ GRAPH_VERTEX : contains
    LISTING_VERSION ||--o{ GRAPH_VERTEX : pins
    PREFERENCE_SET ||--o{ GRAPH_VERTEX : pins
    GRAPH_VERTEX ||--o{ COMPATIBILITY_EDGE : source
    GRAPH_VERTEX ||--o{ COMPATIBILITY_EDGE : target
    GRAPH_SNAPSHOT ||--o{ OPTIMIZATION_RUN : input
    OPTIMIZATION_RUN ||--o{ CANDIDATE_CYCLE : enumerates
    CANDIDATE_CYCLE ||--|{ CANDIDATE_MEMBER : consists_of
    GRAPH_VERTEX ||--o{ CANDIDATE_MEMBER : references
    CANDIDATE_CYCLE o|--o{ EXCHANGE_VERSION : origin
    EXCHANGE ||--|{ EXCHANGE_VERSION : terms
    EXCHANGE_VERSION ||--|{ EXCHANGE_PARTICIPANT : includes
    APP_USER ||--o{ EXCHANGE_PARTICIPANT : joins
    LISTING_VERSION ||--o{ EXCHANGE_PARTICIPANT : offered
    EXCHANGE_PARTICIPANT ||--o| EXCHANGE_TRANSFER : gives
    EXCHANGE_PARTICIPANT ||--o| EXCHANGE_TRANSFER : receives
    EXCHANGE_PARTICIPANT ||--o| EXCHANGE_CONSENT : decides
    EXCHANGE_PARTICIPANT ||--o{ RESERVATION : reserves
    EXCHANGE_PARTICIPANT ||--o| HANDOVER_CONFIRMATION : confirms
    EXCHANGE_PARTICIPANT ||--o{ REVIEW : writes
    EXCHANGE_PARTICIPANT ||--o{ REVIEW : receives
    APP_USER o|--o{ AUDIT_EVENT : actor
```

Outbox događaj je generički zapis sa identifikatorom agregata, bez polimorfnog FK. `audit_event` ima isti obrazac. Izvor kompletnih kolona, PK, FK, CHECK i indeksa su migracije u `core/src/main/resources/db/migration/`.

## Rečnik podataka
| Tabela | Odgovornost / ključ |
|---|---|
| app_user | Ime i prezime, hash lozinke, uloga, status; id, jedinstven email bez obzira na veličinu slova |
| user_profile | Opis, deo grada i najveća udaljenost; user_id |
| place | Gradovi, opštine i njihovi delovi, sa koordinatama centra; id, jedinstven par grad + naziv |
| sign_in_attempt | Pogrešne prijave i do kada adresa čeka; email, i kad nalog ne postoji |
| spring_session, spring_session_attributes | Otvorene prijave (Spring Session); `principal_name` je `app_user.id` |
| category | Kategorije u tri nivoa: grupa, vrsta i precizna kategorija; id i jedinstven slug |
| listing | Stabilan oglas, vlasnik, status, trenutna verzija i vreme prve objave; id |
| listing_draft | Ono što je u nacrtu do sada popunjeno; listing_id, briše se pri objavi |
| listing_version | Naziv, stanje, procena vrednosti, atributi; listing_id + version_no |
| photo | Poslata slika; id je i ime fajla na disku |
| listing_image | Koje su slike na kojoj verziji i kojim redom; id, verzija oglasa |
| preference_set | Granice doplate i udaljenosti, najlošije stanje, srodne kategorije; listing_id + version_no |
| preference_rule | Alternativni prihvatljivi predmeti; id, verzija preferencija |
| preference_favourite | Omiljeni oglasi; verzija preferencija + oglas |
| declined_offer | Odbijene ponude; oglas + odbijeni oglas i njegova verzija |
| graph_snapshot | Verzija tržišta, parametri bodovanja; id |
| graph_vertex | Oglas i verzije oglasa i preferencija u snapshot-u; snapshot_id + listing_id |
| compatibility_edge | Usmerena kompatibilnost i score; snapshot + from + to |
| optimization_run | Algoritam, parametri, seed, trajanje, cilj, dokaz optimuma; id |
| candidate_cycle | Kanonski ključ, težina, odabir; id |
| candidate_member | Redosled oglasa i vlasnika u ciklusu; cycle_id + position |
| exchange | Stabilan identitet i stanje razmene; id |
| exchange_version | Verzija uslova i rok za saglasnost; exchange_id + version_no |
| exchange_participant | Učesnik, ponuđena verzija oglasa, neto doplata; exchange + version + user |
| exchange_transfer | Usmereni prenos predmeta; exchange + version + giver |
| exchange_consent | Odluka i eksplicitno prihvaćeni uslovi; exchange + version + user |
| reservation | Aktivna rezervacija predmeta i vlasnika; id |
| handover_confirmation | Potvrda pojedinačnog učesnika; exchange + version + user |
| review | Ocena učesnika nakon realizacije; id |
| audit_event | Evidencija važnih radnji; id |
| outbox_event | Izmena oglasa koju treba poslati motoru; `published_at` je prazan dok RabbitMQ ne potvrdi prijem; id |

## Integritet: baza naspram aplikativne logike
**Baza**: referencijalni integritet, vlasništvo nad oglasom, ista verzija razmene u transferima, jedinstven pošiljalac i primalac, jedinstven vlasnik u kandidatu, validan status i opseg ocena, jedinstvena aktivna rezervacija oglasa (partial unique index).

**Servis / transakcija, još nije implementirano**:
1. Zaključati oglase i razmenu redosledom ID; proveriti verziju, vlasništvo, status i rok; kreirati sve rezervacije atomarno. Istek rezervacije mora se eksplicitno upisati, ne oslanjati se samo na sat.
2. Svaka objavljena verzija ima najmanje dva učesnika; transferi čine tačno jedan jednostavan ciklus; svi učesnici daju i primaju po jedan predmet. Kandidati moraju imati postojeće grane za svaki uzastopni par i zatvaranje ciklusa.
3. Proveriti `sum(net_cash_minor)=0` i individualne limite. Motor računa doplatu kao razliku vrednosti primljenog i datog predmeta, pa je zbir po ciklusu uvek nula, a limit svakog učesnika je proveren već na grani. Servis to ipak proverava pre upisa, jer se vrednost oglasa mogla promeniti.
4. Broj verzije dodeliti pod zaključavanjem roditelja; objavljene verzije i snapshot-ovi se ne menjaju. Dodatno ojačati privilegijama ili trigger-ima. Ispravka objavljene ponude stvara novu verziju.
5. Saglasnost EXACT važi za konkretnu verziju. ENVELOPE sadrži strukturisani skup prethodno dozvoljenih alternativa (predmet/atributi, stanje, doplata, lokacija i druga eksplicitno ugovorena pravila). Validaciju mora izvršiti serverski kod; prazna saglasnost nije dozvola za promenu. Prebacivanje saglasnosti na novu verziju zahteva dokaz da su svi uslovi očuvani i audit trag. Odbijanje/odustajanje ne sme biti ignorisano.
6. Kad svi pristanu i rezervacije su aktivne, razmena prelazi u CONFIRMED. Reorganizacija moguća samo pre fizičke primopredaje. COMPLETED tek nakon svih potvrda; fizička primopredaja nije ACID transakcija. Sporovi su izvan MVP-a.
7. Review samo za realizovanu razmenu. Pristup samo ovlašćenim učesnicima. Ne čuvati lozinke/token-e u audit/outbox payload-u. Kategorije ne smeju imati cikličnu hijerarhiju.
8. Neo4j projekcija je eventualno konzistentna. Pre rezervacije obavezno ponovo proveriti autoritativne podatke u PostgreSQL-u. Događaji idempotentni, uz redosled i verziju agregata.

## Nalozi i prijava
- Lozinka se čuva samo kao bcrypt hash. Dozvoljeno je od 12 znakova do 72 bajta, jer bcrypt ostatak ne gleda.
- Prijava je u bazi, a u pregledaču je samo kolačić `SESSION` koji skripte ne vide. Zato je restart servisa ne prekida, a `core` može da radi u više primeraka. Sesija čuva samo broj naloga; uloga i status se čitaju pri svakom zahtevu, pa zaustavljen nalog odmah gubi pristup.
- Uz „Zapamti me" sesija traje dok osoba ne izostane 30 dana, a bez toga do zatvaranja pregledača ili 12 sati bez zahteva.
- Pet pogrešnih pokušaja blokira adresu na 15 minuta. Pokušaj se broji pre provere lozinke, pa slanje mnogo zahteva odjednom ne zaobilazi granicu. Odgovor je isti i kad nalog ne postoji. Mana je što neko može namerno da zaključa tuđu adresu; već otvorene prijave to ne prekida.
- Svaki zahtev osim čitanja mora da nosi CSRF token u zaglavlju `X-XSRF-TOKEN`.

## Oglasi i slike
- **Kategorije** imaju tri nivoa: 8 grupa, 38 vrsta i 100 preciznih kategorija. Oglas je uvek u preciznoj. Srodne su kategorije iste vrste, isto kao u motoru, zato svaka vrsta ima bar dve.
- **Nacrt** sme da ima praznine i stoji odvojeno, u `listing_draft`. Objava traži sve podatke, bar jednu sliku i izabran deo grada, pa od nacrta pravi verziju 1.
- **Izmena objavljenog oglasa** pravi novu verziju, a stare se ne menjaju. Uz izmenu ide broj verzije koju je osoba gledala; ako je u međuvremenu nastala novija, izmena se odbija. Ako se ništa ne razlikuje, nova verzija ne nastaje.
- **Status** menjaju samo ove radnje: objava (DRAFT → ACTIVE), pauza (ACTIVE → PAUSED), vraćanje (PAUSED → ACTIVE) i povlačenje (ACTIVE ili PAUSED → WITHDRAWN). Nacrt se briše. Izmena, pauza i povlačenje rezervisanog oglasa dolaze sa predlozima, jer moraju i da otkažu predlog. Svaka radnja prvo zaključa red oglasa, pa od više istovremenih uspeva jedna.
- **Javno** se vide aktivni oglasi, a pojedinačno i rezervisani, jer ih gledaju ljudi iz kruga. Tuđ oglas u `/api/me` daje isti odgovor kao nepostojeći. O vlasniku se vide ime, prezime i deo grada.
- **Udaljenost** je između centara dva dela grada, po istoj formuli kao u motoru, zaokružena na 0,1 km.
- **Slike** su za sada na disku servera, svaka kao JPG do 1600 i do 480 tačaka po dužoj strani. Primaju se JPG i PNG do 10 MB. Tip se proverava iz sadržaja, a slika se ponovo iscrtava, pa se podaci koje upiše telefon (mesto, vreme, uređaj) ne čuvaju. Verzije dele iste slike. Slika koja nije ni na nacrtu ni na jednoj verziji briše se posle jednog dana. Dok su slike na disku, više primeraka servisa `core` mora da deli isti folder.
- **Pretraga** traži svaku reč u naslovu, opisu i nazivima kategorija, bez obzira na kvačice. Na 100.000 probnih oglasa pretraga traje 10–230 ms, zajedno sa poslednjim stranama spiska (30.12.2026, laptop).

## Kako `core` čita bazu
- Tabele su JPA entiteti u paketima `domain`, a upiti u Spring Data repozitorijumima u paketima `repo`. Šemu pravi samo Flyway; Hibernate je pri pokretanju poredi sa entitetima i servis ne kreće ako se razlikuju.
- Javna pretraga je `ListingSpecifications`: jedan upit koji sadrži samo uslove koje je osoba zadala.
- Brojanje pogrešnih prijava je namerno običan SQL (`INSERT ... ON CONFLICT`), da se istovremeni pokušaji ne bi izgubili.
- `listing_version` se samo dodaje; entitet je označen kao nepromenljiv.
- Ono što vlasnik traži ima svoje verzije (`preference_set`), nezavisne od verzija oglasa. Nacrt ima jednu koja se menja, a objavljen oglas pri svakoj izmeni dobija novu. I „Želim ovo" pravi novu verziju.
- Oglas ne može da se objavi dok vlasnik ne izabere bar jednu kategoriju koju traži.

## Migracije
Migracije servisa `core` su u `core/src/main/resources/db/migration`, a primenjuje ih Flyway pri pokretanju servisa. Dalje izmene idu kao nove migracije; ne prepravljati već primenjene.

| Migracija | Šta menja |
|---|---|
| V001 | početna šema, 25 tabela |
| V002 | status PAUSED, više aktivnih rezervacija po korisniku, id razmene dodeljuje motor |
| V003 | usklađuje šemu sa motorom (ispod) i izbacuje `notification`, koja prelazi u bazu servisa `notification` |
| V004 | nalozi: ime i prezime odvojeno, mesto iz spiska umesto slobodnog teksta i koordinata, sesije, pogrešne prijave |
| V005 | 1.107 mesta u 145 gradova i opština |
| V006 | nacrti, slike, trenutna verzija i vreme objave, tekst za pretragu |
| V007 | 146 kategorija u tri nivoa |
| V008 | funkcija `distance_km`, udaljenost po istoj formuli kao u motoru |
| V009 | `listing.current_preferences`, važeća verzija onoga što vlasnik traži; najveća udaljenost je obavezna, u celim kilometrima |
| V010 | sekvenca `market_revision` za redosled izmena koje se šalju motoru, prazan `payload` kao podrazumevan u `outbox_event` i indeks za brisanje poslatih redova |

Servisi ne dele bazu. U bazi servisa `notification` je `user_id` običan broj iz servisa `core`, bez stranog ključa.

**Mesta** su iz OpenStreetMap-a (© OpenStreetMap contributors, licenca ODbL), stanje od 30.12.2026. Pripadnost gradu ili opštini uzeta je iz zvaničnih granica u istom izvoru. Spisak pokriva centralnu Srbiju i Vojvodinu, jer su takve granice u izvoru. Lokacija osobe je centar izabranog dela grada, tačna adresa se nigde ne traži.

## Kako se motor čita iz šeme
| Motor | Šema posle V003 |
|---|---|
| `Condition` | `listing_version.condition_code`, isti nazivi (`FAIR` je sada `USED`) |
| `Offer.courier` | `listing_version.courier` |
| `Wish.minCondition` | `preference_set.min_condition`, jedno po oglasu; iz ranijih pravila po kategoriji zadržano je najstrože |
| `Wish.maxCashMinor` | `preference_set.max_pay_minor` |
| `Wish.maxReceiveMinor` | `preference_set.max_receive_minor`; `NULL` znači bez granice |
| `Wish.acceptRelated` | `preference_set.accept_related` |
| `Wish.favourites` | `preference_favourite`, uz verziju preferencija |
| `Wish.declined` | `declined_offer`; važi samo dok je `declined_version` poslednja verzija odbijenog oglasa, pa se izmenjen oglas ponovo nudi |
| — | `required_attributes`, `min_receive_minor`: motor ih ne koristi |

Tabele `graph_snapshot`, `graph_vertex` i `compatibility_edge` služe eksperimentima. Živo tržište ne upisuje grane u bazu, nego ih pri pokretanju računa iz aktivnih oglasa.

Grafički pregled entiteta i FK referenci: [erd-overview.svg](erd-overview.svg). Prikazuje stanje pre V003; ažuriranje je zadatak SW-05.6. Strelice pokazuju smer od zavisne tabele ka referenciranoj tabeli; kardinalnosti su u Mermaid modelu, a kompletne kolone i ključevi u SQL-u.
