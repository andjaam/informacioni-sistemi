# Prototip

Radi ceo tok na šalteru, po slučajevima upotrebe **Preuzimanje vozila** (5.13) i **Vraćanje vozila** (5.14).
React (TypeScript) → Spring Boot REST API → baza, kao u poglavlju o arhitekturi.

## Pokretanje

Potrebni su [Java 21](https://adoptium.net/temurin/releases/?version=21) i [Node.js](https://nodejs.org/) 22 ili noviji.

Windows: `pokreni.bat`. Prvi put preuzima biblioteke, pa traje nekoliko minuta. Posle izmene koda obrisati `server/target`.

Mac i Linux:

```
cd klijent && npm ci && npm run build
cd ../server && sh mvnw package && java -jar target/rentacar.jar
```

Aplikacija je na http://localhost:8080. Nalog: `ana@primer.rs`, lozinka `demo1234`.

Baza (H2) je u memoriji, pa svako pokretanje kreće od istih demo podataka. Za PostgreSQL postoji profil `postgres`
(`application-postgres.properties`).

## Demo

**1. Preuzimanje** (Izdavanje)
1. Vozačka dozvola `100000001`, Petar Petrović sa rezervacijom za danas.
2. Za važenje dozvole prvo uneti sutrašnji datum: sistem odbija, jer dozvola ne važi do kraja najma. Zatim uneti ispravan datum.
3. Evidentirati uplatu, odštampati ugovor i račun, označiti da je ugovor potpisan.
4. Uneti zapisnik, odštampati ga, označiti da je potpisan i potvrditi primopredaju.

**2. Vraćanje sa troškovima** (Pregled → Milica Milić → Vrati vozilo)
1. Najam kasni dva i po sata. Uneti 34160 km, gorivo 3/4, oštećenje sa procenom 60 € i mehaničara.
2. Obračun: kašnjenje 13,50 € + gorivo 15 € + šteta 60 € = 88,50 €.
3. Evidentirati uplatu (ili dug), potpisati zapisnik i zatvoriti najam. U Pregledu je otvoren nalog za popravku, a vozilo je neispravno.

**Ostali slučajevi**

| Vozačka dozvola | Šta pokazuje |
|---|---|
| `100000002` | rezervisano vozilo je neispravno, bira se zamensko po istoj ceni |
| `100000003` | kupac bez rezervacije, rezervacija na šalteru |
| `100000004` | kupac sa dugom ne može da rezerviše |
| bilo koja druga | novi kupac se unosi uz rezervaciju |

Ugovor `2027-0002` (broj počinje tekućom godinom) je najam u roku, za vraćanje bez troškova.

## Kod

- `klijent/src`: `Izdavanje.tsx`, `NovaRezervacija.tsx`, `Vracanje.tsx`, `Pregledi.tsx`
- `server/.../servis`: poslovna pravila. `PreuzimanjeServis` i `VracanjeServis` prate korake iz dokumentacije, `Tarifa` računa penale, `PlanerZadataka` označava kašnjenja i otkazuje nepreuzete rezervacije
- `server/.../web`: REST API i prijava (JWT), `model`: klase sa dijagrama klasa
- testovi: `sh mvnw test` (Windows: `.\mvnw.cmd test`) u folderu `server`

## Pojednostavljeno

- Plaćanje se samo evidentira, nema POS terminala.
- Potpis se označava na ekranu, a potpisuje se odštampan dokument.
- Procenu mehaničara unosi zaposleni. Nalog za popravku se otvara, a dalji rad na njemu nije deo prototipa.
- Nema dodavanja fotografija oštećenja, ni ekrana za kupca i mehaničara.
- Cena goriva (7,50 € po osmini), 200 km dnevno i 0,10 € po dodatnom kilometru su pretpostavljeni. Menjaju se u `application.properties`.
