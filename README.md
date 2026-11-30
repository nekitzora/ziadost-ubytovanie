# Žiadosť o ubytovanie – prototyp

Prototyp systému podľa DNR (`ziadost_ubytovanie_kompletny.docx`): pokrýva požiadavky S.01 – S.09
a beží na celom stacku z kapitoly Prototyp.

| Oblasť | Technológia | Kde |
|---|---|---|
| Jazyk, framework | Java 21, Spring Boot 3 | `app/` |
| UI | Thymeleaf + Bootstrap 5 (+ Bootstrap Icons, Chart.js) | `app/src/main/resources/templates` |
| Databáza | PostgreSQL (Docker) | entity v `app/src/main/java/sk/euba/ubyt/domain` |
| Autentifikačný systém | Keycloak (Docker), OIDC + simulované 2FA tlačidlom v aplikácii (`/2fa`) | `keycloak/realm-ubyt.json`, `TwoFactorController.java` |
| AIS | WireMock (REST, 43 testovacích študentov) | `wiremock/mappings/students.json` |
| Hosting | Docker Compose | `docker-compose.yml` |

## Spustenie

Treba iba Docker Desktop (Java ani Maven netreba, aplikácia sa zostaví v kontajneri).

```bash
docker compose up -d --build
```

Po ~30 s otvor http://localhost:8080. Pri prvom štarte sa databáza naplní testovacími údajmi
(43 študentov, 3 akademické roky, ~80 žiadostí, odvolania, záznamy o zmenách, notifikácie, denné poradie).

## Testovacie účty (heslo = login)

| Účet | Rola | Čo ukazuje |
|---|---|---|
| `student1` | študent | podaná žiadosť, body, poradie a jeho zmena, graf, história 3 rokov (aj úspešné odvolanie) |
| `student2` | študent | ešte nepodal žiadosť – formulár s údajmi z AIS a kontrolami (a) – (d) |
| `student3` | študent | zamietnutá žiadosť – môže podať odvolanie |
| `admin1` | administrátor | poradie, overenie s AIS, opravy, ručné poradie, rozhodnutia, odvolania, obdobie, záznamy |

Po prihlásení v Keycloaku (meno a heslo) sa všetkým používateľom (študentom aj administrátorom) zobrazí obrazovka simulovaného 2FA overenia (`/2fa`), kde stačí kliknúť na tlačidlo **Potvrdiť prihlásenie (2FA)** bez potreby mobilného autentifikátora.

## Automatizované testy (bez GUI)

```bash
cd app
mvn test
```

Testy overujú výpočet bodov a poradia (UC.03), validáciu a podanie žiadosti (UC.02), podanie a prehodnotenie odvolania (UC.05, UC.06) a simulované 2FA overenie (UC.01).

## Čo kde nájdeš

| Požiadavka | Obrazovka |
|---|---|
| S.01 prihlásenie a roly | Keycloak, `/student/**` iba študent, `/admin/**` iba administrátor |
| S.02, S.03 podanie a kontrola žiadosti | Študent → Žiadosť |
| S.04, S.05 body, poradie, zmena oproti včerajšku | Študent → Prehľad, Administrátor → Žiadosti a poradie |
| S.06 odvolanie | Študent → Odvolanie, Administrátor → Odvolania |
| S.07 notifikácie | Študent → Notifikácie, Administrátor → Odoslané notifikácie |
| S.08 história s filtrami | Študent → História |
| Bodová tabuľka | body = 100 − 25 × (VŠP − 1) + vzdialenosť od trvalého bydliska (1 bod za km, najviac 100) + 20 za sociálne zázemie + 20 za zdravotný stav (`BodovaTabulka.java`) |
| S.09 správa žiadostí | Administrátor → detail žiadosti (AIS porovnanie, oprava, ručné poradie, rozhodnutie) |
| UC.14 obdobie podávania | Administrátor → Obdobie podávania |

## Adresy

- Aplikácia: http://localhost:8080
- Keycloak admin konzola: http://localhost:8180 (admin / admin)
- Simulovaný AIS: http://localhost:8089/api/students
- PostgreSQL: `localhost:5432`, db/user/heslo `ubyt`

Zastavenie: `docker compose down`. Úplný reset údajov aj 2FA: `docker compose down -v` a znova `up`.
