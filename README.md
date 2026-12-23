# Pizzeria UKF v Nitre

Semestrálny projekt z predmetu Vývoj webových aplikácií v Jave.

**Autorky:** Nikola Černá, Sára Dzurechová  
**Variant:** B – dvojčlenný tím

## O projekte

Webová aplikácia umožňuje objednávanie pizze s doručením v rámci mesta Nitra.
Zákazník si môže prezerať ponuku, vybrať veľkosť pizze, vytvoriť objednávku
a sledovať jej stav.

Kuchár spravuje ponuku a pripravuje objednávky. Kuriér zabezpečuje
doručovanie objednávok a potvrdzuje ich prevzatie zákazníkom.

## Použité technológie

- Java 25
- Spring Boot 4.2.0
- Spring MVC
- Spring Data JPA
- Spring Security
- Thymeleaf
- HTML, CSS, JavaScript
- Bootstrap
- MariaDB
- Maven
- Geoapify API

## Spustenie projektu

### 1. Databáza

Spustite MySQL/MariaDB, napríklad pomocou XAMPP, a otvorte phpMyAdmin.

V priečinku `pizzeria/database` sa nachádzajú súbory:

- `create_script.sql` – vytvorenie databázy a tabuliek
- `demo_data.sql` – vloženie demonštračných údajov
- `db_full.sql` – vytvorenie databázy vrátane demonštračných údajov
- `erd.png` – E-R diagram databázy

Na vytvorenie a naplnenie databázy stačí importovať `db_full.sql`.

Alternatívne je možné spustiť najprv `create_script.sql` a následne
`demo_data.sql`.

Skripty sú určené na vytvorenie novej databázy. Ak databáza `pizzeria`
už existuje a obsahuje údaje, pred jej nahradením je potrebné vytvoriť zálohu.

### 2. Konfigurácia pripojenia

V súbore `pizzeria/src/main/resources/application.properties`
sa nachádza konfigurácia databázového pripojenia:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/pizzeria
spring.datasource.username=root
spring.datasource.password=
```

V prípade potreby upravte port, používateľské meno a heslo podľa
vlastného nastavenia databázového servera.

### 3. Geoapify API

Aplikácia využíva Geoapify API na overovanie doručovacích adries
a získavanie geografických súradníc.

API kľúč sa nastavuje pomocou premennej prostredia:

```text
GEOAPIFY_API_KEY
```

V IntelliJ IDEA je možné premennú nastaviť v konfigurácii spustenia
aplikácie v časti Environment variables.

Pri spustení cez PowerShell:

```powershell
$env:GEOAPIFY_API_KEY = "vlastny_api_kluc"
```

API kľúč nie je súčasťou repozitára. Bez jeho nastavenia nie je
dostupné overovanie nových adries.

### 4. Spustenie aplikácie

Otvorte Maven projekt v priečinku `pizzeria` v IntelliJ IDEA
a spustite triedu `PizzeriaApplication`.

Aplikáciu je možné spustiť aj cez terminál v priečinku obsahujúcom
súbor `pom.xml`:

Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

Linux alebo macOS:

```bash
./mvnw spring-boot:run
```

Aplikácia je dostupná na adrese:

http://localhost:8080

## Demonštračné účty

Všetky demonštračné účty majú heslo `Pizzeria123!`.

| Rola | E-mail |
|---|---|
| Zákazník | zakaznik1@example.com |
| Zákazník | zakaznik2@example.com |
| Kuchár | kuchar1@example.com |
| Kuchár | kuchar2@example.com |
| Kuriér | kurier1@example.com |
| Kuriér | kurier2@example.com |

Heslá sú v databáze uložené v podobe BCrypt hashov.

## Funkcionality

### Návštevník

- Prezeranie ponuky a detailov pízz
- Vyhľadávanie, filtrovanie, zoraďovanie a stránkovanie
- Registrácia a prihlásenie

### Zákazník

- Správa profilu a doručovacích adries
- Správa nákupného košíka
- Vytváranie objednávok
- Výber spôsobu platby
- Sledovanie stavu objednávky a upozornenia
- História objednávok
- Zrušenie novej objednávky

### Kuchár

- Správa pízz, ingrediencií, tagov a veľkostí
- Správa cien a dostupnosti variantov
- Nahrávanie a výmena obrázkov pízz
- Prevzatie objednávky a zmena stavu prípravy
- História objednávok

### Kuriér

- Prehľad objednávok pripravených na rozvoz
- Prevzatie objednávky na doručenie
- Zobrazenie doručovacej adresy na mape
- Potvrdenie doručenia a hotovostnej platby
- História doručených objednávok

Platba kartou je simulovaná. Aplikácia nevykonáva skutočné platobné
transakcie.

## Testovanie aplikácie

1. Prihláste sa ako prvý zákazník a vytvorte objednávku z košíka.
2. Prihláste sa ako kuchár a prevezmite novú objednávku.
3. Po dokončení prípravy označte objednávku ako pripravenú.
4. Prihláste sa ako kuriér, prevezmite objednávku a potvrďte doručenie.
5. Prihláste sa ako zákazník a skontrolujte stav a históriu objednávky.

Demonštračné údaje obsahujú 10 pízz v troch veľkostiach, 27 ingrediencií,
8 tagov, 6 používateľov a 13 objednávok v rôznych stavoch.

Na účtoch s číslom 1 je možné otestovať aj stránkovanie histórie
objednávok.

## Obrázky pízz

Demonštračné obrázky sú uložené v priečinku:

`pizzeria/src/main/resources/static/images/pizzas`

Obrázky nahrané kuchárom počas používania aplikácie sa ukladajú
do priečinka `uploads/pizzas` vzhľadom na pracovný priečinok aplikácie.
Cesty k obrázkom sú evidované v databáze.

Priečinok s nahranými obrázkami nie je súčasťou Git repozitára.