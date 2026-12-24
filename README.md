# Bibliothek

Konsolenprogramm für eine kleine Bibliothek: Bücher suchen, ausleihen, zurückgeben und überfällige Bücher anzeigen. Java 17 und MySQL.

## Regeln

- Leihfrist: 28 Tage
- höchstens 5 Bücher gleichzeitig pro Mitglied
- wer ein überfälliges Buch hat, kann nichts Neues ausleihen

## Starten

Benötigt Java 17, Maven und Docker.

1. `.env.example` nach `.env` kopieren und ein Passwort eintragen.
2. Datenbank starten: `docker compose up -d`
3. Dasselbe Passwort als Umgebungsvariable `DB_PASSWORD` setzen.
4. Programm starten: `mvn compile exec:java`

## Tests

`mvn test` prüft die Regeln ohne Datenbank. Die Tests mit MySQL laufen nur, wenn `TEST_DB_URL` gesetzt ist. Achtung: Sie leeren alle Tabellen, deshalb nur mit einer eigenen Test-Datenbank benutzen.

## Aufbau

| Klasse | Aufgabe |
|---|---|
| `Ausleihregeln` | Fristen und Grenzen, ohne Datenbank |
| `Bibliothek` | alle SQL-Zugriffe |
| `Main` | Menü in der Konsole |

Ausleihen läuft in einer Transaktion mit `SELECT ... FOR UPDATE`. So bekommen zwei Personen nicht gleichzeitig das letzte Exemplar. Ein Test prüft das mit acht gleichzeitigen Anfragen.

## Geplant

- Bücher verlängern
- Bücher vormerken

Entwickelt mit Unterstützung von KI (Claude).
