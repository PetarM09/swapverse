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
    APP_USER ||--o{ LISTING : owns
    CATEGORY ||--o{ CATEGORY : parent
    CATEGORY ||--o{ LISTING_VERSION : categorizes
    LISTING ||--o{ LISTING_VERSION : versions
    LISTING_VERSION ||--o{ LISTING_IMAGE : images
    LISTING ||--o{ PREFERENCE_SET : versions
    PREFERENCE_SET ||--o{ PREFERENCE_RULE : rules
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
    APP_USER ||--o{ NOTIFICATION : receives
    APP_USER o|--o{ AUDIT_EVENT : actor
```

Outbox događaj je generički zapis sa identifikatorom agregata, bez polimorfnog FK. `audit_event` ima isti obrazac. Izvor kompletnih kolona, PK, FK, CHECK i indeksa su migracije u `db/migrations/` (`V001__initial_schema.sql` i naredne).

## Rečnik podataka
| Tabela | Odgovornost / ključ |
|---|---|
| app_user | Identitet, hash lozinke, uloga, status; id, jedinstven email bez obzira na veličinu slova |
| user_profile | Profil i približna lokacija; user_id |
| category | Hijerarhija kategorija; id i jedinstven slug |
| listing | Stabilan oglas, vlasnik i status; id |
| listing_version | Naziv, stanje, procena vrednosti, atributi; listing_id + version_no |
| listing_image | Referenca na skladište slika; id, verzija oglasa |
| preference_set | Granice doplate/udaljenosti; listing_id + version_no |
| preference_rule | Alternativni prihvatljivi predmeti; id, verzija preferencija |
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
| notification | Obaveštenje; id |
| audit_event | Evidencija važnih radnji; id |
| outbox_event | Događaj za eventualnu sinhronizaciju i ponovni pokušaj; id |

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

## Predlog razvoja
Migracija V001 je početna šema, nije produkcijski verifikovana. Sledeće: izvršiti je na PostgreSQL 17, dodati testove FK/unique/konkurentnih rezervacija, usaglasiti SRS i uvesti Flyway kroz Spring Boot. V002 dodaje status PAUSED, ukida ograničenje na jednu aktivnu rezervaciju po korisniku i dozvoljava da id razmene dodeli motor uparivanja. Dalje izmene idu kao nove migracije; ne prepravljati već primenjene. Podaci o eksperimentima mogu imati posebnu politiku retencije.

## Razlike između šeme i motora
Motor uparivanja (`graph.weight`) je napredovao posle V001. Pre povezivanja treba ih uskladiti novom migracijom:

| Motor | Šema | Šta nedostaje |
|---|---|---|
| `Condition.USED` | `FAIR` | isti stepen ima dva imena |
| `Offer.courier` | — | kolona za slanje kurirom |
| `Wish.acceptRelated` | — | pristanak na srodne kategorije |
| `Wish.favourites` | — | tabela omiljenih oglasa |
| jedno `Wish.minCondition` po oglasu | `preference_rule.min_condition` po kategoriji | izabrati jedno |
| — | `required_attributes`, `min_receive_minor`, `max_receive_minor` | motor ih ne koristi |
| `Wish.declined` | — | tabela odbijenih ponuda (oglas, odbijeni oglas); briše se kad se odbijeni oglas izmeni |

Tabele `graph_snapshot`, `graph_vertex` i `compatibility_edge` služe eksperimentima. Živo tržište ne upisuje grane u bazu, nego ih pri pokretanju računa iz aktivnih oglasa.

`compose.yaml` izvršava migracije pri kreiranju volumena. Kad se uvede Flyway, to treba ukloniti, jer bi zatekao već popunjenu bazu bez svoje istorije.

Grafički pregled svih 25 entiteta i FK referenci: [erd-overview.svg](erd-overview.svg). Strelice pokazuju smer od zavisne tabele ka referenciranoj tabeli; kardinalnosti su u Mermaid modelu, a kompletne kolone i ključevi u SQL-u.
