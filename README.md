# Dynamic Display System

Pannello Spring Boot per gestire impianti pubblicitari a LED: anagrafica, palinsesti e report delle visualizzazioni.
Gli schermi e la mappa in tempo reale sono nel progetto [JavaEE](https://github.com/GiuseppeGiuliani19/JavaEE), che usa lo stesso database.

## Avvio

Servono Java 21 e MySQL 8.

```bash
mysql -u root -p <<'SQL'
CREATE DATABASE IF NOT EXISTS db_web;
CREATE USER 'pannello'@'localhost' IDENTIFIED BY 'scegli-una-password';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES ON db_web.* TO 'pannello'@'localhost';
SQL
export DB_USER=pannello DB_PASSWORD=scegli-una-password
export ADMIN_USERNAME=admin ADMIN_PASSWORD=scegli-una-password   # solo al primo avvio
sh mvnw spring-boot:run
```

Poi apri <http://localhost:8080>. Le tabelle si creano da sole; il primo utente viene creato solo se il database non ne contiene.

| Variabile | Predefinito |
|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/db_web` |
| `DB_USER` | `root` |
| `DB_PASSWORD` | vuota |
| `COOKIE_SECURE` | `false`; metti `true` quando il sito è in HTTPS |

## Sicurezza

- Usa un utente MySQL dedicato, come sopra: `root` darebbe a chi buca il sito l'accesso a tutti i database.
- Dopo 10 password sbagliate in 15 minuti l'indirizzo viene bloccato.
- I dati dei moduli si ricontrollano sul server: palinsesto e stato solo tra quelli previsti, coordinate valide.

Test: `sh mvnw test` (usano un database in memoria). Il meteo arriva da [Open-Meteo](https://open-meteo.com), senza chiave.
