# Algoritamsko jezgro — inicijalni istraživački dizajn

## Problem
Za snapshot tržišta G=(V,E,w), V su oglasi, funkcija owner(v) mapira oglas na korisnika, E su usmerene kompatibilnosti. Grana a→b znači da vlasnik b prihvata predmet a; težina je nenegativna ocena kompatibilnosti. U implementiranom prototipu težine su celi brojevi (fiksna preciznost), bez stvarnih doplata. U bazi je score u [0,1]; adapter treba da ga skalira, npr. množenjem sa 1 000 000.

## Osnovni model
Za dozvoljene jednostavne cikluse C_K (2 ≤ dužina ≤ K, različiti vlasnici, K inicijalno 4):

- x_c ∈ {0,1}: ciklus je izabran ili nije.
- W(c) = suma težina grana (ili broj učesnika u prvom eksperimentu).
- max Σ W(c) x_c.
- Za svakog korisnika u: Σ_{c : u ∈ owners(c)} x_c ≤ 1.

Ograničenje je po vlasniku, ne samo po čvoru, jer jedan korisnik može objaviti više oglasa. Za fiksno K≥3 problem je u opštem slučaju NP-težak; broj potencijalnih ciklusa i kombinacija može eksplodirati. Za K=2 primenljivo je težinsko uparivanje.

## Tok algoritma
```mermaid
flowchart TD
  A[Snapshot aktivnih oglasa i preferencija] --> B[Izgradnja usmerenog grafa kompatibilnosti]
  B --> C[Tarjan SCC]
  C --> D[Ograniceni DFS / referentni Johnson]
  D --> E[Validacija jedinstvenih vlasnika i uslova]
  E --> F[Odabir disjunktnih ciklusa]
  F --> G[Predlozi razmena i verzionisanje]
  G --> H[Dogovori i rezervacije u PostgreSQL]
  I[Promena trzista] --> J[Delta grafa i pogođeni ciklusi]
  J --> K[Adaptivna lokalna optimizacija]
  K --> G
```

**Implementirano:** model grafa, Tarjan (O(V+E) u apstraktnom algoritmu; konkretna implementacija koristi sortirane kolekcije), ograničeni DFS sa kanonskom rotacijom i jedinstvenim vlasnicima, greedy, egzaktni Branch and Bound za ≤35 kandidata. Branch and Bound koristi zbir preostalih nenegativnih težina kao sigurnu gornju granicu; i dalje eksponencijalna najgora složenost. DFS i Tarjan su rekurzivni: za velike grafove testirati i po potrebi preći na iterativne verzije. Nema tvrdnje o produkcionoj skalabilnosti.

**Nije implementirano:** stvarna kompatibilnost atributa i doplata, Johnson kao referentna implementacija, OR-Tools, dinamički graf, indeks kandidata, stabilnost/saglasnosti, Neo4j adapter, eksperimentalni simulator. Ove tačke su istraživački backlog.

## Razrada adaptivnog algoritma (glavni doprinos)
1. Događaj izmene oglasa ili preferencije generiše novu reviziju. Ažurirati ulazne i izlazne grane, invalidirati cikluse sa uklonjenim ili promenjenim uslovima. Prilikom dodavanja grane (a,b), enumerisati jednostavne putanje b→a dužine najviše K−1. Kod više izmena deduplikovati kanonske cikluse.
2. Održavati indeks `owner → candidate cycles` i `edge → candidate cycles`. Kandidati su u konfliktu ako dele vlasnika. Pratiti komponente konfliktnog grafa i njihove promene (uključujući spajanja/raspade).
3. Ako je funkcija cilja aditivna, nema dodatnih globalnih ograničenja i prethodne nepogođene komponente imaju optimalna rešenja, ponovno egzaktno rešavanje svih pogođenih komponenti daje globalni optimum. Ako se optimizuje ograničeno susedstvo, garantuje se samo validnost, ne optimum.
4. Uvesti stroga ograničenja za saglasnosti. Važeća EXACT saglasnost ne sme se automatski preneti na promenjene uslove. ENVELOPE saglasnost se prenosi samo uz proveru svih eksplicitnih ograničenja; korisnik koji odustane isključuje se. Ako reorganizacija nije izvodljiva bez nove saglasnosti, traži se nova potvrda ili se predlog otkazuje.
5. U okviru dozvoljenog prostora maksimizovati U(M) − λD(M,M_prev). U je korisnost; D broji pogođene ranije prihvaćene individualne uslove ili potrebne ponovne potvrde (preciznu metriku usaglasiti). Stabilnost ne zamenjuje tvrda ograničenja saglasnosti.
6. Za velike pogođene komponente: greedy, lokalna zamena jednog ciklusa sa dva kompatibilna ili obrnut smer, proširenje susedstva pod vremenskim budžetom; fallback na globalni solver kada lokalno rešenje ne dostigne definisani kvalitet ili promena postane globalna.
7. Validirati globalnu disjunktnost i verzije; izračunati delta predloga; transakcioni servis primenjuje samo nepromenjene i važeće ulaze.

## Evaluacija
Porediti A1 direktno uparivanje, A2 greedy, A3 potpunu egzaktno rešenu optimizaciju, A4 lokalnu adaptivnu optimizaciju. Za fer poređenje A3 i A4 koriste identične ulaze, ograničenja i funkciju cilja; za velike instance evidentirati time limit i najbolju poznatu granicu, ne nazivati heuristiku optimumom. Porediti i sa globalnom heuristikom pod istim budžetom.

- Varirati broj oglasa, gustinu grafa, K, događaje dodavanja/brisanja i odustajanja, učestalost promena i raspodelu preferencija. Seed i konfiguracije čuvati.
- Meriti vreme ažuriranja + pretrage + optimizacije (posebno i ukupno), memoriju, vrednost cilja, relativni gap prema dokazanom optimumu, broj korisnika, broj promena i novih potvrda, validnost.
- Hipoteza: lokalna reorganizacija može smanjiti računanje i promene bez velikog pada kvaliteta. Originalnost i prednost nisu unapred utvrđene.

## Literatura za dalje izučavanje
- R. Tarjan, Depth-First Search and Linear Graph Algorithms (1972), DOI 10.1137/0201010.
- D. B. Johnson, Finding All the Elementary Circuits of a Directed Graph (1975), DOI 10.1137/0204007.
- D. Abraham, A. Blum, T. Sandholm, Clearing Algorithms for Barter Exchange Markets (2007), https://www.cs.cmu.edu/~avrim/Papers/ec150abraham.pdf
- Dokumentacija: https://neo4j.com/docs/cypher-manual/ ; https://www.postgresql.org/docs/current/ ; https://developers.google.com/optimization
