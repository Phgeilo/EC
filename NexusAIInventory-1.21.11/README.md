# Nexus AI Inventory 0.5.0

Minecraft Java 1.21.11 · Fabric Loader 0.18.1 · Fabric API 0.141.1+1.21.11 · Java 21 · nur Client · keine KI-API, offline.

## Stand ehrlich zusammengefasst

| Bereich | Stand |
|---|---|
| Manuelle Sortierung (Endertruhe, Inventar, Profile, Vorschau) | aus 0.3.0, in deinem Codespace gebaut |
| Shulker-Automatik, Phasen 1-6 | gebaut (0.4.1 kompiliert in deinem Workflow), **im Spiel nicht getestet** |
| Neues Dashboard und Sortierlogik-Editor (0.5.0) | **geschrieben, noch nicht gebaut und nicht im Spiel getestet** |
| Zustandsmaschine gegen simulierte Welt | getestet (Phasen, Verzögerung, Ablehnungen, Abbruch zu jedem Zeitpunkt) |
| Minecraft-Anbindung (Platzieren, Öffnen, Abbauen) | nur gegen Platzhalter kompiliert, Schnittstellen mit öffentlichen 1.21.11-Quellen abgeglichen |

Die Shulker-Automatik ist standardmäßig **aus**. Bitte in einer Wegwerf-Welt phasenweise testen (`TESTPLAN.md`).

## Ablauf je Shulker

Endertruhe prüfen → Shulker entnehmen (Klicks) → Truhe schließen → freies Feld neben dir suchen → Shulker platzieren (`useItemOn`) → öffnen (`useItemOn`) → mit dem gewählten Profil sortieren (Klicks) → prüfen → schließen → abbauen → Aufnahme prüfen (Inhalt muss identisch sein) → Truhe öffnen → zurücklegen (Klicks) → prüfen → nächste Shulker. Shulker, die leer oder schon sortiert sind, werden bei „Alle“ übersprungen.

Es gibt weder Teleportieren noch lokales Überschreiben noch eigene Pakete. Der Spieler wird nie bewegt; nur die Blickrichtung wird auf das Ziel gedreht.

## Dashboard (Taste O)

Ein selbst gezeichnetes Neon-Dashboard. Links die Module (Seitenleiste einklappbar), rechts der Inhalt mit ausklappbaren Bereichen; das Mausrad scrollt.

| Seite | Inhalt |
|---|---|
| Übersicht | Kennzahlen, Schnellstart, laufender Vorgang mit Abbrechen |
| Endertruhe | Öffnen per Rechtsklick und sortieren oder Shulker verarbeiten; was zuletzt erkannt wurde |
| Inventar | Sortieren, Hotbar ein/aus |
| Shulker | Automatik an/aus, Phasen-Limit, Start |
| Profile | Wählen, neues Profil, bearbeiten |
| Sortierlogik | Regeln bauen (Kategorie, Item-ID, ID enthält Text), Reihenfolge, „ans Ende“, Import und Export, Live-Vorschau mit deinem Inventar |
| Tempo | Sicher, Normal, Schnell, Turbo oder Regler von 4 bis 40 Ticks pro Klick |
| Verlauf | Letzte Vorgänge dieser Sitzung |
| Einstellungen | Akzentfarbe, Endertruhen-Erkennung, Konfigurationsdatei, Info |
| Befehle | Die frühere Befehlszeile (`hilfe`, `status`, `profil`, `tempo`, `thema`, `shulker ...`, `abbrechen`) |

### Sortierlogik
Eine Regelliste wird von oben nach unten gelesen. Genaue Regeln (Item-ID, Textteil) gehen vor Kategorie-Regeln. In der Konfigurationsdatei steht jede Regel als Token: `FOOD` (Kategorie), `minecraft:totem_of_undying` (Item), `~sword` (ID enthält), ein vorangestelltes `!` schiebt Treffer ans Ende.

## Bedienung

- Endertruhe öffnen → **Shulker** → Automatik einschalten, Phasen-Limit wählen → **Bearbeiten** oder **Alle bearbeiten**.
- Während des Ablaufs: nicht bewegen, nicht sneaken, nicht Creative. **K** bricht ab und nimmt eine platzierte Shulker wieder auf. `Esc` oder Bewegung stoppt sofort ohne Aufräumen.
- Dashboard (`O`): `status`, `profil …`, `shulker an|aus`, `shulker phase <1-6>`, `shulker status`, `abbrechen`.
- Manuelle Sortierung: **Nexus** (Endertruhe, Inventar) wie in 0.3.0.

## Phasen-Limit (Testmodus)

1 entnehmen · 2 platzieren · 3 öffnen · 4 sortieren · 5 aufnehmen und zurücklegen (eine Shulker) · 6 alle nacheinander. Bei Limit < 5 endet der Ablauf mit einer Meldung, wo die Shulker liegt.

## Einstellungen (`config/nexus_ai_inventory.properties`)

`custom_order`, `ender_chest_title_keywords`, `userprofile.<Name>`, `active_user_profile`, `ui_theme`, `click_delay_ticks` (je Klick und Prüfung, bei Lag erhöhen), `shulker_automation`, `shulker_phase_limit`, `look_at_target`, `profile`, `include_hotbar`.

## Einschränkungen durch Minecraft und Server

- **Der Server bestätigt Aktionen nicht einzeln.** Geprüft wird der vom Server korrigierte Client-Zustand nach einer Wartezeit. Echte Bestätigungen sind nur: Öffnen (der Server sendet das Fenster) und Aufnahme (der Server ändert das Inventar). Starker Lag kann Abweichungen verzögert sichtbar machen.
- Voraussetzungen: Überlebensmodus; freier Hotbar-Slot; direkt neben dir ein freies Feld mit festem Boden, zwei Blöcken Luft und freier Sicht. Fehlt das, startet nichts.
- Während des Ablaufs steht die Shulker kurz in der Welt (Mitspieler, Schutzplugins, Explosionen). Schutzgebiete verhindern das Platzieren; dann bricht die Mod ab.
- Nach dem Abbauen liegt die Shulker kurz als Item am Boden. Mitspieler oder Trichter könnten sie nehmen; sie verschwindet nach 5 Minuten. Die Mod meldet, wenn die Aufnahme ausbleibt.
- Schließt der Server das Inventar mitten in einem Klickvorgang (Tod, Verbindungsabbruch), gilt dasselbe wie beim Sortieren von Hand.
- Anti-Cheat-Plugins können automatisierte Interaktionen ablehnen. Prüfe die Serverregeln.
- Die Endertruhe wird am Vanilla-Titel erkannt; ihre Position stammt vom letzten Rechtsklick oder, wenn eindeutig, aus der Umgebung.

## Was fehlt

Creative-Modus, Laufen zu Platzierungsflächen, normale Kisten (Server-Menüs sehen gleich aus), mehrere Endertruhen, Wiederholung bei abgelehntem Öffnen, Aufräumen nach Bewegung oder `Esc`.

## Bauen

```bash
cd NexusAIInventory-1.21.11
./gradlew clean build
```
JAR: `build/libs/`. Die Logiktests laufen dabei mit (`logicTest`).
