# SkyWars

Ein modernes SkyWars-Minigame-Plugin für Paper 1.21 mit Solo- und Duo-Modus,
Kits, Voting, Arenen in eigenen Void-Welten, Auto-Reset, Statistiken und
Velocity-Unterstützung.

Die Texte sind standardmäßig auf Deutsch, können aber in `messages.yml`
komplett auf Englisch umgestellt werden.

---

## Inhaltsverzeichnis

1. [Features](#1-features)
2. [Voraussetzungen](#2-voraussetzungen)
3. [Installation](#3-installation)
4. [Erste Einrichtung](#4-erste-einrichtung)
5. [Kits](#5-kits)
6. [Voting und Loot](#6-voting-und-loot)
7. [Arenen, Void-Welten und Auto-Reset](#7-arenen-void-welten-und-auto-reset)
8. [Befehle](#8-befehle)
9. [Berechtigungen](#9-berechtigungen)
10. [Konfiguration](#10-konfiguration)
11. [Velocity-Netzwerk einrichten](#11-velocity-netzwerk-einrichten)
12. [ViaVersion und ViaBackwards](#12-viaversion-und-viabackwards)
13. [Statistiken](#13-statistiken)
14. [Selbst bauen](#14-selbst-bauen)
15. [Fehlerbehebung](#15-fehlerbehebung)
16. [Hinweise und Grenzen](#16-hinweise-und-grenzen)

---

## 1. Features

- Solo-Modus mit einem Spieler pro Team
- Duo-Modus mit zwei Spielern pro Team
- Wartelobby, Countdown, Spectator-Modus und Sieg-Erkennung
- Team-Farben: Rot, Blau, Grün, Gelb
- Kits mit Inventar- und Rüstungsausrüstung
- Voting für Zeit, Wetter und Loot
- Eigenes Scoreboard
- Statistiken für Kills, Deaths, Wins, Losses, Spiele und KDR
- Arena-Setup per Befehl und GUI
- Automatisch gebaute Testarena in einer eigenen Void-Welt
- Map-Reset von Blöcken, Chests, Entities, Explosionen, Feuer, Flüssigkeiten, Zeit und Wetter
- Manueller Map-Reset per `/sw reset <arena>`
- Arenen können lokal laufen oder über Velocity auf eigene Server geleitet werden
- Proxy wird automatisch erkannt und kann alternativ fest ein- oder ausgeschaltet werden
- Deutsch und Englisch über `messages.yml`

---

## 2. Voraussetzungen

| Komponente | Version |
|---|---|
| Paper | 1.21.11 |
| Java | 21 oder neuer |
| Velocity (optional) | passend zur eigenen Velocity-Version |
| Maven (nur zum Selbstbauen) | 3.9 oder neuer |

Wichtig:

- Paper 1.21.11 läuft mit Java 21.
- Velocity 4.x benötigt Java 25. Die Java-Version muss zur verwendeten
  Velocity-Version passen.

---

## 3. Installation

### 3.1 Fertiges Plugin installieren

1. `SkyWars-1.0.0.jar` herunterladen oder selbst bauen.
2. Jar in den Ordner `plugins/` des Paper-Servers legen.
3. Server starten.
4. Der Ordner `plugins/SkyWars/` wird automatisch erzeugt.

Enthaltene Dateien:

| Datei | Bedeutung |
|---|---|
| `config.yml` | Grundeinstellungen |
| `messages.yml` | Alle Texte und die Sprache |
| `kits.yml` | Kits, Inventar-Items und Rüstung |
| `loot.yml` | Loot für Normal- und OP-Modus |
| `arenas.yml` | Arenen, Spawns, Chests und Server-Routing (wird beim ersten Speichern erzeugt) |
| `stats.yml` | Spielerstatistiken (wird beim ersten Speichern erzeugt) |

### 3.2 Plugin aktualisieren

1. Server stoppen.
2. Altes Jar ersetzen.
3. Server starten.

Vorhandene Konfigurationen und Arenen bleiben erhalten. Neue
Nachrichten-Keys werden bei einem Update allerdings nicht automatisch in eine
bestehende `messages.yml` übernommen. Wenn nach einem Update ein Key als Text
angezeigt wird, die `messages.yml` löschen und neu generieren lassen.

---

## 4. Erste Einrichtung

> Ein einzelner Server ohne Proxy: Abschnitt 10.4 beachten.
> Netzwerk mit Velocity/BungeeCord: Abschnitt 10.5 und 11 beachten.

### 4.1 Lobby-Spawn setzen

Auf dem Server:

```text
/sw setlobby
```

Damit werden Spieler nach Spielende zurück zur Lobby teleportiert, sofern kein
Proxy-Routing aktiv ist.

### 4.2 Schnellstart mit einer Testarena

```text
/sw testmap test
```

Dieser Befehl:

- erstellt die Arena `test`, falls sie noch nicht existiert
- erzeugt eine eigene Void-Welt `skywars_test`
- baut eine Insel in der Mitte und vier Team-Inseln
- setzt Waiting-Spawn, Spectator-Spawn und Team-Spawns
- platziert Chests
- aktiviert die Arena
- teleportiert dich in die Arena

Danach:

```text
/sw start test
```

Das Spiel startet sofort. Alternativ wartest du, bis genug Spieler online sind.

> `testmap` überschreibt keine bestehende normale Welt. Jede Arena kann eine
> eigene Welt bekommen. Für weitere Tests einfach einen anderen Arena-Namen
> verwenden, zum Beispiel `/sw testmap test2`.

### 4.3 Arena manuell einrichten

```text
/sw setup <arena>
```

Öffnet das Setup-GUI. Alternativ stehen folgende Befehle zur Verfügung:

```text
/sw setwaiting <arena>
/sw setspectator <arena>
/sw addspawn <arena> <RED|BLUE|GREEN|YELLOW>
/sw addchest <arena>
/sw settype <arena> <solo|duo>
/sw setmin <arena> <anzahl>
/sw setmax <arena> <anzahl-teams>
/sw setvoid <arena> <y>
/sw setreset <arena> <true|false>
/sw enable <arena>
/sw save <arena>
```

Eine Arena ist bereit, wenn:

- sie aktiviert ist
- ein Waiting-Spawn gesetzt ist
- ein Spectator-Spawn gesetzt ist
- mindestens ein Team-Spawn existiert
- mindestens eine Chest existiert

Chests müssen nicht einzeln eingetragen werden: `/sw save <arena>` (oder der
Speichern-Knopf im Setup-GUI) gleicht die Chest-Liste mit der Map ab, ebenso jede
neu geöffnete Runde. Neue Chests kommen dazu, entfernte fallen raus. Eine Welt, die
nur von einer Arena genutzt wird, wird komplett durchsucht. In der Hauptwelt des
Servers und in Welten mit mehreren Arenen ist es nur der Bereich 64 Blöcke um die
Spawns der Arena (dort also erst die Spawns setzen), damit fremde Chests nicht
geleert und befüllt werden.
`/sw save` meldet außerdem, was der Arena noch fehlt, und legt im Reset-Modus
`preset` das Preset an, falls noch keines existiert.

---

## 5. Kits

### 5.1 Verfügbare Kits

Es gibt sieben Standard-Kits:

| Kit | ID | Inhalt |
|---|---|---|
| Starter | `starter` | Steinschwert, 16 Eichenholzbretter, 8 Steak |
| Ritter / Knight | `knight` | Eisenschwert (Schärfe I), 6 Steak, Eisenbrustplatte |
| Bogenschütze / Archer | `archer` | Bogen (Power I), 24 Pfeile, Steinschwert, Lederbrustplatte |
| Panzer / Tank | `tank` | Steinschwert, goldener Apfel, komplette Eisenrüstung |
| Pyromane / Pyro | `pyro` | Feuerzeug, 2 Lavaeimer, Steinschwert, 6 Steak, Kettenbrustplatte |
| Ender | `ender` | 4 Enderperlen, Steinschwert, 16 Bretter, Lederbrustplatte |
| Heiler / Healer | `healer` | 4 goldene Äpfel, 1 verzauberter goldener Apfel, Steinschwert, 8 Steak, Lederbrustplatte |

Das Standard-Kit ist immer `starter`. Wenn ein Spieler kein Kit auswählt,
bekommt er automatisch das Starter-Kit.

### 5.2 Kit auswählen

Im Spiel:

```text
/kit
```

oder über das Kit-Menü. Mit folgender Option öffnet sich das Menü automatisch
beim Betreten einer Arena:

```yml
settings:
  kit-menu-on-join: true
```

Kits können komplett deaktiviert werden:

```yml
settings:
  allow-kits: false
```

### 5.3 Kits anpassen oder neue Kits hinzufügen

Die Kits werden in `plugins/SkyWars/kits.yml` verwaltet. Beim ersten Start wird
die Datei automatisch aus dem Plugin erzeugt. Das Standard-Kit wird über
`default-kit` festgelegt.

Beispiel für ein eigenes Kit:

```yml
default-kit: starter

kits:
  mage:
    name-de: "Magier"
    name-en: "Mage"
    icon: minecraft:blaze_rod
    lore-de:
      - "&7Feuerkraft und schnelle Angriffe."
    lore-en:
      - "&7Fire power and fast attacks."
    items:
      - material: minecraft:blaze_rod
        amount: 1
        name: "&6Feuerstab"
        enchantments:
          sharpness: 2
      - material: minecraft:fire_charge
        amount: 8
      - material: minecraft:cooked_beef
        amount: 6
    armor:
      helmet: ""
      chestplate:
        material: minecraft:leather_chestplate
      leggings: ""
      boots: ""
```

Item-Format:

- `material` – Materialname, z.B. `minecraft:iron_sword`
- `amount` – Anzahl (optional, Standard 1)
- `name` – Anzeigename (optional)
- `lore` – Liste von Beschreibungszeilen (optional)
- `enchantments` – Verzauberungen (optional, z.B. `sharpness: 1`)
- `unbreakable` – unzerstörbar (optional)
- `glow` – Glow-Effekt (optional)

Ein Kit besteht aus:

- einer eindeutigen ID
- deutschem und englischem Namen
- einem Icon für das GUI
- optionaler Lore in beiden Sprachen
- Inventar-Items
- optionaler Rüstung (Helm, Brustplatte, Hose, Schuhe)

Nach Änderungen `/sw reload` ausführen oder den Server neu starten. Fehlt
`kits.yml` oder enthält sie keine Kits, greift ein eingebauter Fallback.

---

## 6. Voting und Loot

Spieler können mit `/vote` abstimmen über:

| Kategorie | Optionen |
|---|---|
| Zeit | Tag, Sonnenuntergang, Nacht |
| Wetter | Klar, Regen |
| Loot | Normal, OP |

Die Mehrheit gewinnt. Bei Gleichstand oder ohne Stimmen wird der Standardwert
verwendet.

Loot-Tabellen liegen in `loot.yml`. Die Optionen `normal` und `op` können dort
angepasst werden.

Voting deaktivieren:

```yml
settings:
  allow-voting: false
```

---

## 7. Arenen, Void-Welten und Auto-Reset

### 7.1 Eigene Void-Welt pro Arena

Mit `/sw testmap <arena>` wird automatisch eine eigene Welt erzeugt:

```text
skywars_<arena>
```

Diese Welt wird mit einer Markierungsdatei versehen, damit das Plugin sie als
Arena-Welt erkennt. Normale Welten werden nicht überschrieben.

Beim Start lädt das Plugin alle konfigurierten Arena-Welten automatisch.

### 7.2 Auto-Reset und manueller Map-Reset

Mit Auto-Reset wird die Arena nach jedem Spielende wieder in den
Ausgangszustand gebracht:

- abgebaute und gesetzte Blöcke
- Explosionen, Feuer und Ausbreitung
- fließendes Wasser und Lava
- Wachstum und Blöcke, die durch Entities verändert wurden
- Chest-Inhalte
- Drops, Pfeile, TNT, Erfahrungsorbs, Fahrzeuge und Mobs im Arena-Bereich
- Zeit und Wetter werden auf Tag und klar zurückgesetzt

Aktivieren:

```text
/sw setreset <arena> true
```

Oder im Setup-GUI den Hebel in Slot 23 verwenden.

Zusätzlich kann die Arena jederzeit manuell zurückgesetzt werden:

```text
/sw reset <arena>
```

Der manuelle Reset funktioniert auch, wenn Auto-Reset deaktiviert ist. Er
verweigert nur dann, wenn in der Arena gerade ein Spiel läuft. Blockänderungen
werden jedoch nur mitgeschrieben, solange Auto-Reset für die Arena aktiv ist;
ohne Auto-Reset werden nur Chests, Entities, Zeit und Wetter zurückgesetzt.

> Für den Reset werden die während des Spiels veränderten Blöcke
> mitgeschrieben. Bei einer Arena in einer normalen, geteilten Welt werden
> Entities nur im Bereich der Arena entfernt. Für ein sauberes Ergebnis ist
> trotzdem eine eigene Arena-Welt empfehlenswert.

### 7.3 Mehrere Arenen pro Server

Jede Arena kann eine eigene Welt haben. Mehrere Arenen in derselben Welt werden
nicht empfohlen, weil sich Zeit, Wetter und Reset gegenseitig beeinflussen können.

---

## 8. Befehle

### Spieler

| Befehl | Beschreibung |
|---|---|
| `/sw join [arena]` | Arena betreten oder beste Arena suchen |
| `/sw leave` | Aktuelles Spiel verlassen |
| `/sw gui` | Arena-Auswahl öffnen |
| `/sw list` | Arenen und Status anzeigen |
| `/kit` | Kit-Menü öffnen |
| `/vote` | Abstimmungsmenü öffnen |
| `/stats [spieler]` | Statistiken anzeigen |
| `/sw hub` | Zur Lobby teleportieren |

### Administration

| Befehl | Beschreibung |
|---|---|
| `/sw setup <arena>` | Arena erstellen und Setup-GUI öffnen |
| `/sw setupgui <arena>` | Setup-GUI öffnen |
| `/sw testmap <arena> [welt]` | Testarena in eigener Void-Welt bauen |
| `/sw setwaiting <arena>` | Waiting-Spawn setzen |
| `/sw setspectator <arena>` | Spectator-Spawn setzen |
| `/sw addspawn <arena> <team>` | Team-Spawn hinzufügen |
| `/sw addchest <arena>` | Chest an der aktuellen Position hinzufügen |
| `/sw settype <arena> <solo\|duo>` | Spielmodus setzen |
| `/sw setmin <arena> <n>` | Minimale Spielerzahl setzen |
| `/sw setmax <arena> <n>` | Maximale Teamzahl setzen |
| `/sw setvoid <arena> <y>` | Void-Höhe setzen |
| `/sw setreset <arena> <true\|false>` | Auto-Reset umschalten |
| `/sw reset <arena>` | Arena sofort zurücksetzen |
| `/sw setserver <arena> <server\|->` | Arena an einen Proxy-Server routen |
| `/sw enable <arena>` | Arena aktivieren/deaktivieren |
| `/sw save <arena>` | Arena speichern |
| `/sw start <arena>` | Spiel sofort starten |
| `/sw delete <arena>` | Arena löschen |
| `/sw setlobby` | Lobby-Spawn setzen |
| `/sw reload` | Konfiguration und Arenen neu laden |

---

## 9. Berechtigungen

| Permission | Standard | Bedeutung |
|---|---|---|
| `skywars.use` | `true` | Spielen, Join, Kits, Voting, Stats |
| `skywars.setup` | `op` | Arenen einrichten und verwalten |
| `skywars.admin` | `op` | Vollzugriff inklusive Reload, Delete und Force-Start |

`skywars.admin` enthält automatisch `skywars.setup` und `skywars.use`.

---

## 10. Konfiguration

### 10.1 config.yml

```yml
settings:
  waiting-countdown: 30
  min-players-solo: 2
  min-players-duo: 4
  max-teams: 12
  end-delay-seconds: 8

  allow-block-break: true
  allow-block-place: true
  allow-kits: true
  allow-voting: true
  auto-join: false

  void-y: -10
  scoreboard: true
  kit-menu-on-join: false
  apply-votes: true

lobby:
  location: ""

proxy:
  # auto = Proxy automatisch erkennen, on = immer, off = nie
  mode: auto
  lobby-server: "lobby"
  send-to-lobby-on-game-end: true
```

Wichtige Optionen:

| Option | Bedeutung |
|---|---|
| `waiting-countdown` | Countdown bis zum Spielstart |
| `min-players-solo` / `min-players-duo` | Standard-Minimum pro Modus |
| `max-teams` | Standard-Maximum an Teams |
| `end-delay-seconds` | Wartezeit nach Spielende |
| `auto-join` | Spieler beim Join automatisch in die beste Arena setzen |
| `void-y` | Standardhöhe für Void-Tod |
| `scoreboard` | Scoreboard ein- oder ausschalten |
| `proxy.mode` | `auto` erkennt Velocity/Bungee automatisch, `on` erzwingt Proxy-Nutzung, `off` nutzt nur den lokalen Lobby-Spawn |
| `proxy.lobby-server` | Zielserver für „zurück zur Lobby“ |

### 10.2 messages.yml

Sprache:

```yml
locale: de
```

oder:

```yml
locale: en
```

Alle Texte liegen unter `de:` und `en:`. Das Prefix wird separat gesetzt.

### 10.3 arenas.yml

Wird normalerweise über die Befehle und das Setup-GUI verwaltet. Direkte
Bearbeitung ist möglich, aber nur mit gestopptem Server empfohlen.

### 10.4 Betrieb ohne Proxy

Das Plugin läuft auch vollständig ohne Velocity oder BungeeCord:

```yml
proxy:
  mode: off
  lobby-server: "lobby"
  send-to-lobby-on-game-end: true
```

Zusätzlich muss ein lokaler Lobby-Spawn gesetzt sein:

```text
/sw setlobby
```

Nach Spielende und bei `/sw hub` werden Spieler dann direkt zum Lobby-Spawn
teleportiert. Remote-Arenen mit gesetztem `server` werden ohne Proxy ignoriert
bzw. als nicht bereit behandelt.

### 10.5 Betrieb mit Proxy

Mit Velocity oder BungeeCord genügt:

```yml
proxy:
  mode: auto
  lobby-server: "lobby"
  send-to-lobby-on-game-end: true
```

`auto` erkennt die Proxy-Konfiguration aus `config/paper-global.yml`
(Velocity) bzw. `spigot.yml` (BungeeCord). Wenn die Erkennung in einer
speziellen Umgebung nicht greift, `mode: on` setzen. Ohne Proxy `mode: off`
verwenden, damit kein Plugin-Messaging gesendet wird.

---

## 11. Velocity-Netzwerk einrichten

Diese Variante ermöglicht:

- eine zentrale Lobby
- mehrere SkyWars-Server
- Weiterleitung vom Lobby-Server auf einen Arena-Server
- Rückkehr zur Lobby nach Spielende

### 11.1 Server vorbereiten

Benötigt werden mindestens:

- ein Velocity-Proxy
- ein Lobby-Paper-Server
- ein oder mehrere SkyWars-Paper-Server

Auf jedem Paper-Server:

1. Plugin in `plugins/` installieren.
2. In `server.properties`:
   ```properties
   online-mode=false
   ```
3. Server einmal starten und wieder stoppen, damit die Paper-Konfiguration
   erzeugt wird.

### 11.2 Forwarding-Secret erzeugen

Im Velocity-Ordner eine Datei `forwarding.secret` mit einem langen,
zufälligen Wert anlegen. Derselbe Wert wird später in Paper eingetragen.

### 11.3 Velocity konfigurieren

In `velocity.toml`:

```toml
online-mode = true
player-info-forwarding-mode = "modern"
forwarding-secret-file = "forwarding.secret"

[servers]
lobby = "127.0.0.1:25566"
sw1 = "127.0.0.1:25567"

try = ["lobby"]

[advanced]
bungee-plugin-message-channel = true
```

Hinweise:

- `bungee-plugin-message-channel = true` ist für die Weiterleitung durch das
  Plugin zwingend erforderlich.
- Die Server-Namen unter `[servers]` müssen exakt den Namen entsprechen, die
  später mit `/sw setserver` verwendet werden.
- Für einen reinen Offline-Test kann `online-mode = false` gesetzt werden.
  Für einen öffentlichen Server `online-mode = true` verwenden.

### 11.4 Paper für Velocity konfigurieren

In `config/paper-global.yml` auf **jedem** Paper-Server:

```yml
proxies:
  velocity:
    enabled: true
    online-mode: true
    secret: 'DEIN_FORWARDING_SECRET'
```

`online-mode` hier auf `true` setzen, wenn der Proxy im Online-Modus läuft.
Bei einem Offline-Test auf `false` setzen.

Zusätzlich in `server.properties`:

```properties
online-mode=false
enforce-secure-profile=false
```

### 11.5 SkyWars-Server einrichten

Auf dem Arena-Server (zum Beispiel `sw1`):

1. Plugin installieren.
2. Arena bauen bzw. bauen lassen:
   ```text
   /sw testmap test
   ```
3. Auto-Join aktivieren, damit ankommende Spieler direkt in die Arena kommen:
   ```yml
   settings:
     auto-join: true
   ```
4. Proxy-Unterstützung aktivieren (bei `auto` normalerweise nicht nötig):
   ```yml
   proxy:
     mode: auto
     lobby-server: "lobby"
     send-to-lobby-on-game-end: true
   ```

Ohne `auto-join` landet ein vom Proxy gesendeter Spieler nur auf dem Server,
aber nicht automatisch im Spiel.

### 11.6 Lobby einrichten

Auf dem Lobby-Server:

1. Plugin installieren.
2. Proxy aktivieren (bei `auto` normalerweise nicht nötig):
   ```yml
   proxy:
     mode: auto
     lobby-server: "lobby"
     send-to-lobby-on-game-end: true
   ```
3. Remote-Arena anlegen:
   ```text
   /sw setup test
   ```
4. Zielserver setzen:
   ```text
   /sw setserver test sw1
   ```
5. Arena aktivieren:
   ```text
   /sw enable test
   ```

Die Lobby-Arena benötigt keine eigene Welt, keine Spawns und keine Chests.
Sie dient nur als Eintrag im GUI und leitet Spieler an `sw1` weiter.

### 11.7 Ablauf testen

1. Über den Proxy verbinden.
2. In der Lobby `/sw join test` oder `/sw gui` ausführen.
3. Velocity verbindet den Spieler mit `sw1`.
4. `auto-join` setzt ihn auf `sw1` in die Arena.
5. Nach Spielende schickt das Plugin ihn zurück zur Lobby.

### 11.8 Weitere Arena-Server hinzufügen

1. Neuen Paper-Server aufsetzen und Plugin installieren.
2. Server in `velocity.toml` unter `[servers]` eintragen.
3. Auf dem neuen Server eine Arena bauen und `auto-join: true` setzen.
4. Auf der Lobby:
   ```text
   /sw setup <arena>
   /sw setserver <arena> <servername>
   /sw enable <arena>
   ```

### 11.9 Sicherheit

- Backend-Ports sollten nur vom Proxy erreichbar sein (Firewall).
- Für öffentliche Server moderne Forwarding-Nutzung mit geheimem Secret.
- Kein Offline-Modus auf einem öffentlichen Proxy.

---

## 12. ViaVersion und ViaBackwards

Wenn ältere Clients joinen sollen, können ViaVersion und ViaBackwards auf dem
Velocity-Proxy installiert werden.

Beispiel:

```text
velocity/plugins/ViaVersion-<version>.jar
velocity/plugins/ViaBackwards-<version>.jar
```

Danach Velocity neu starten. Die Paper-Server können auf 1.21.11 bleiben.

Wichtig:

- Die Übersetzung greift nur über den Proxy.
- Direct-Verbindungen auf die Paper-Server werden nicht übersetzt.
- ViaVersion und ViaBackwards sollten zueinander passende Versionen haben.

---

## 13. Statistiken

Statistiken werden pro Server in `plugins/SkyWars/stats.yml` gespeichert.

Erfasst werden:

- Kills
- Deaths
- Wins
- Losses
- Spiele
- KDR

Anzeigen:

```text
/stats
/stats <spieler>
```

Die Statistiken werden regelmäßig automatisch gespeichert und beim
Serverstopp gesichert.

Auf einem Proxy-Netzwerk hat jeder Server eigene Statistiken. Es gibt aktuell
keine gemeinsame MySQL-Datenbank.

---

## 14. Selbst bauen

Im Projektordner:

```bash
mvn -B -DskipTests package
```

Das fertige Jar liegt unter:

```text
target/SkyWars-1.0.0.jar
```

Danach in `plugins/` kopieren und den Server neu starten.

Entwicklungsumgebung:

- Java 21
- Maven 3.9+
- Paper API 1.21.11

---

## 15. Fehlerbehebung

### Arena erscheint nicht im GUI oder bei `/sw join`

Prüfen:

```text
/sw list
```

Eine lokale Arena muss aktiviert sein und vollständig eingerichtet sein.
Eine Remote-Arena benötigt zusätzlich:

- `enabled: true`
- einen gesetzten `server`
- `proxy.mode: auto` oder `proxy.mode: on`

### Plugin läuft ohne Proxy, aber Spieler werden nicht zur Lobby geschickt

- `proxy.mode: off` setzen.
- Mit `/sw setlobby` einen lokalen Lobby-Spawn setzen.
- Remote-Arenen mit gesetztem `server` benötigen einen Proxy und werden ohne
  Proxy nicht als spielbar behandelt.

### Proxy wird nicht automatisch erkannt

`proxy.mode: auto` liest `config/paper-global.yml` (Velocity) und
`spigot.yml` (BungeeCord). Wenn die Erkennung nicht greift, `proxy.mode: on`
setzen. Mit `proxy.mode: off` wird das Plugin bewusst ohne Proxy betrieben.

### Spieler wird gesendet, landet aber nicht im Spiel

Auf dem Zielserver muss `auto-join: true` gesetzt sein. Alternativ muss der
Spieler dort selbst `/sw join <arena>` ausführen.

### „Unable to connect you to …“

- Server-Name in `/sw setserver` und `velocity.toml` müssen identisch sein.
- Zielserver muss laufen.
- Port muss erreichbar sein.

### „If you wish to use IP forwarding, please enable it“

- `player-info-forwarding-mode = "modern"` in Velocity
- `proxies.velocity.enabled: true` in Paper
- Secret in `forwarding.secret` und `paper-global.yml` muss identisch sein
- `online-mode=false` in `server.properties`

### Neue Nachricht wird als Key angezeigt

Nach einem Plugin-Update fehlt der Key in der bestehenden `messages.yml`.
`messages.yml` löschen und neu generieren lassen.

### Scoreboard zeigt Farbcodes wie `&f`

Das aktuelle Jar verwenden. Ältere Versionen haben Farbcodes nicht vollständig
übersetzt.

### Spieler gilt nach Spielende noch als „im Spiel“

Das aktuelle Jar verwenden und alle Server neu starten. Der Fehler in der
Spieler-Zuordnung ist in aktuellen Versionen behoben.

### Velocity startet nicht

Die Java-Version prüfen. Velocity 4.x benötigt Java 25.

---

## 16. Hinweise und Grenzen

- Kits werden über `kits.yml` verwaltet; fehlt die Datei oder ist sie leer,
  greift ein eingebauter Fallback.
- Statistiken sind pro Server getrennt (YAML, keine gemeinsame Datenbank).
- Remote-Arenen zeigen keine Live-Spielerzahlen des Zielservers.
- Es gibt keinen automatischen Fallback, wenn ein Zielserver voll oder offline ist.
- Mehrere Arenen in derselben Welt werden nicht empfohlen.
- Auto-Reset stellt Blöcke, Chests, Entities, Zeit und Wetter wieder her,
  generiert aber keine Welt neu.
- Der Reset merkt sich nur Änderungen während eines laufenden Spiels. Nach
  einem Serverabsturz können Änderungen verloren gehen, wenn der Server nicht
  sauber gestoppt wurde.
- `messages.yml` wird bei Updates nicht automatisch um neue Keys ergänzt.
