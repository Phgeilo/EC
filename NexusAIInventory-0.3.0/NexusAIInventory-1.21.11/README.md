# Nexus AI Inventory 0.3.0

Minecraft Java 1.21.11 · Fabric Loader 0.18.1 · Fabric API 0.141.1+1.21.11 · Java 21 · nur Client · keine KI-API, offline.

## Bedienung

- **Endertruhe:** „Nexus“ rechts neben dem Fenster. **Inventar:** „Nexus“ über dem Fenster (nicht im Kreativmodus).
- Profil wählen, Vorschau prüfen, **Sortieren**, dann **Bestätigen**.
- **Abbrechen** oder `Esc` beendet den laufenden Vorgang und stoppt.
- `O` öffnet das Dashboard: `hilfe`, `status`, `profil crystal|survival|building|mining|custom`.

## Einstellungen (`config/nexus_ai_inventory.properties`)

- `custom_order`: Kategorien (`PVP, WEAPONS, ARMOR, TOOLS, FOOD, POTIONS, ORES, REDSTONE, BLOCKS, STORAGE, MISC`) oder Item-IDs, mit Komma.
- `click_delay_ticks`: Wartezeit je Klick (Standard 8, bei hohem Ping erhöhen).

Nach Änderungen „Aktualisieren“ drücken.

## Sicherheit und Grenzen

- Es gibt nur Linksklicks auf Slots: kein Wegwerfen, kein Klick außerhalb, keine eigenen Pakete.
- Der Server bestätigt korrekte Klicks nicht. Die Mod wartet auf Korrekturen und vergleicht. Bei starkem Lag kann eine Abweichung erst später auffallen; danach Inventar neu öffnen und prüfen.
- Schließt der Server das Inventar mitten in einem Vorgang (Tod, Verbindungsabbruch, Kiste weg), verhält sich Minecraft wie beim Sortieren von Hand: Das Item am Mauszeiger kann ins Inventar oder auf den Boden fallen. Ein freier Inventarplatz ist deshalb Pflicht.
- Abbruch bei übergroßen Stapeln, gesperrten Slots und unerwarteten Änderungen (auch aufgesammelte Items).
- Nur Endertruhe (Vanilla-Titel, 27 Slots) und eigenes Inventar. Normale Kisten fehlen, weil Server-Menüs genauso aussehen und ein Klick dort Aktionen auslösen kann.
- Manche Server verbieten Sortier-Mods. Prüfe die Regeln.

## Bauen

```bash
cd NexusAIInventory-1.21.11
./gradlew clean build
```
Die JAR liegt in `build/libs/`. Testen im Spiel: `TESTPLAN.md`.
