# Dynamic Display System

Pannello Spring Boot per gestire impianti pubblicitari a LED: anagrafica, palinsesti e report delle visualizzazioni.
Gli schermi e la mappa in tempo reale sono nel progetto [JavaEE](https://github.com/GiuseppeGiuliani19/JavaEE), che usa lo stesso database.

## Avvio

Servono Java 21 e MySQL 8.

1. Crea il database e il suo utente, da MySQL Workbench o con `mysql -u root -p`:

```sql
CREATE DATABASE IF NOT EXISTS db_web;
CREATE USER 'pannello'@'localhost' IDENTIFIED BY 'scegli-una-password';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES ON db_web.* TO 'pannello'@'localhost';
```

2. Avvia il pannello. `ADMIN_USERNAME` e `ADMIN_PASSWORD` servono solo la prima volta.

Windows (PowerShell):

```powershell
$env:DB_USER="pannello"; $env:DB_PASSWORD="scegli-una-password"
$env:ADMIN_USERNAME="admin"; $env:ADMIN_PASSWORD="scegli-una-password"
.\mvnw.cmd spring-boot:run
```

Linux e macOS:

```bash
export DB_USER=pannello DB_PASSWORD=scegli-una-password
export ADMIN_USERNAME=admin ADMIN_PASSWORD=scegli-una-password
sh ./mvnw spring-boot:run
```

Poi apri <http://localhost:8080/login>. Le tabelle si creano da sole; il primo utente viene creato solo se il database non ne contiene.
Se la porta 8080 è occupata, per esempio da Tomcat con JavaEE, imposta anche `SERVER_PORT=8081`.

| Variabile | Predefinito |
|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/db_web` |
| `DB_USER` | `root` |
| `DB_PASSWORD` | vuota |
| `LOGIN_PATH` | `/login`; in rete scegline uno difficile da indovinare, per esempio `/ingresso-7f3k` |
| `FORWARD_HEADERS` | `none`; metti `native` se davanti c'è un proxy |
| `COOKIE_SECURE` | `false`; metti `true` quando il sito è in HTTPS |

## Sicurezza

- Usa un utente MySQL dedicato, come sopra: `root` darebbe a chi buca il sito l'accesso a tutti i database.
- Le pagine del pannello rispondono «non trovato» a chi non ha fatto l'accesso. Prima di metterlo in rete scegli l'indirizzo del login con `LOGIN_PATH`.
- Nel database le password sono solo hash (BCrypt).
- Dopo 5 password sbagliate in 15 minuti l'indirizzo viene bloccato. Dal sesto tentativo parte un avviso, nel registro e in cima all'elenco degli impianti.
- I dati dei moduli si ricontrollano sul server: palinsesto e stato solo tra quelli previsti, coordinate valide.

Test: `.\mvnw.cmd test` o `sh ./mvnw test` (usano un database in memoria). Il meteo arriva da [Open-Meteo](https://open-meteo.com), senza chiave.
