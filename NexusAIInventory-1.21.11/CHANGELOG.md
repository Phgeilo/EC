# Änderungen

## 0.5.0 – Neues Dashboard, Sortierlogik-Editor, Tempo-Regler

Neu
- **Dashboard komplett neu und selbst gezeichnet** (`NexusDashboardScreen`, `DashboardPages`, `Ui`): dunkles Neon-Design mit Raster, wandernder Scanlinie, Eckklammern, pulsierender Status-LED, Seitenleiste mit Item-Symbolen (einklappbar) und ausklappbaren Bereichen, Schaltern, Auswahlleisten und Schiebereglern. Mausrad scrollt. Vier Akzentfarben (Cyan, Violett, Limette, Bernstein).
- Seiten: Übersicht, Endertruhe, Inventar, Shulker, Profile, Sortierlogik, Tempo, Verlauf, Einstellungen, Befehle (die frühere Befehlszeile bleibt erhalten).
- **Sortierlogik-Editor** (`LogicEditor`, `SortRule`): eigene Profile aus Regeln bauen: Kategorie, Item-ID oder „ID enthält Text“, Reihenfolge per Pfeil, einzelne Regeln ans Ende schieben, Liste kopieren und importieren, speichern, umbenennen, löschen. Live-Vorschau zeigt, wie deine Items mit den Regeln aufeinander folgen.
- **Tempo-Seite:** Voreinstellungen Sicher, Normal, Schnell, Turbo, Regler von 4 bis 40 Ticks, Anzeige in Klicks pro Sekunde, Warnung bei sehr schnellen Einstellungen.
- **Verlauf** (`NexusHistory`): die letzten Sortierungen und Shulker-Läufe dieser Sitzung.
- Sortier-Vorschau zeigt jetzt Klickzahl und geschätzte Dauer.
- Befehle `tempo <4-40>` und `thema <farbe>`.

Geändert
- `SortProfile.rank` kennt die neuen Regelarten. Bisherige Profile und Konfigurationen sortieren unverändert (genaue Regeln vor Kategorien).
- `NexusConfig`: `ui_theme`.
- Der separate Profil-Editor aus 0.4.1 ist im Sortierlogik-Editor aufgegangen (gleiche Funktionen, mehr Möglichkeiten).

## 0.4.1 – Endertruhen-Erkennung und neues Dashboard

Fehlerursache: In 0.4.0 wurde die Endertruhe nur erkannt, wenn der Titel exakt `container.enderchest` lautete und die Truhe genau 27 Slots hatte. Bei eigenem Titel (Server, `/ec`) oder 54 Slots erschienen „Nexus“ und „Shulker“ nie, ohne jede Rückmeldung. Die Schaltflächen waren außerdem nicht gegen kleine Fenster abgesichert.

Behoben
- `EnderChestDetector` (reines Java, getestet): erkennt Vanilla-Titel, einen Rechtsklick auf eine Endertruhe unmittelbar vor dem Öffnen (egal wie der Server sie nennt) oder ein Titel-Stichwort aus der Konfiguration (`ender_chest_title_keywords`). 9 bis 54 Slots.
- Schaltflächen bleiben sichtbar (rechts, sonst links, sonst am Rand) und folgen der Kistenhöhe.
- Vorschau und Shulker-Automatik unterstützen 27 und 54 Slots; das Layout der Vorschau passt sich an.
- `SlotLayout` (getestet): Spielerinventar (Slots 9-35, optional Hotbar bis 44) und Endertruhe überschneiden sich nie.
- Diagnose im Dashboard: zeigt, was beim letzten Fenster erkannt wurde und warum.

Neu
- Dashboard (`O`) neu gestaltet: ausklappbare Abschnitte Übersicht, Endertruhe, Inventar, Profile, Shulker-Automatik, Einstellungen, Diagnose und Befehle (die frühere Befehlszeile bleibt dort erhalten).
- Modul „Endertruhe öffnen und sortieren“ (`EnderChestOpener`): stelle dich vor die Endertruhe, die Mod öffnet sie per Rechtsklick (`useItemOn`) und zeigt die Nexus-Oberfläche. Ebenso „Shulker verarbeiten“.
- Modul „Inventar sortieren“ direkt aus dem Dashboard.
- Eigene Profile: erstellen, umbenennen, löschen und Kategorien per Pfeil sortieren (`NexusProfileEditorScreen`). Gespeichert in der Konfigurationsdatei.

Geändert
- Profilwahl in der Vorschau wechselt jetzt durch Standard- und eigene Profile.
- `MinecraftShulkerPort`: Endertruhe wird bevorzugt unter dem Fadenkreuz gesucht, danach die zuletzt geöffnete, danach die nächste in der Umgebung.

## 0.4.0 – Shulker-Automatik (neu, im Spiel ungetestet)

Neu
- `ShulkerController`: Zustandsmaschine mit allen Zuständen des Auftrags (IDLE bis DONE, dazu FAILED und CANCELLED). Jeder Schritt wird geprüft, bevor der nächste beginnt.
- `ShulkerPort` (reines Java) und `MinecraftShulkerPort` (Minecraft-Anbindung): Inventarklicks wie in 0.3.0, Platzieren und Öffnen über `useItemOn`, Abbauen über `startDestroyBlock`/`continueDestroyBlock`, Schließen über `closeContainer`.
- Platzsuche anhand der echten Umgebung: nur direkt angrenzende freie Felder mit festem Boden, zwei Blöcken Luft, freier Sicht und ohne Entities. Die Blickrichtung wird aus der Situation berechnet (abschaltbar mit `look_at_target=false`).
- `StackBook`: gemeinsame Item-Gruppen für Truhe, Shulker und Inventar. Dadurch wird geprüft, dass der Inhalt der Shulker vor und nach dem Ablauf identisch ist.
- Oberfläche: Schaltfläche „Shulker“ in der Endertruhe (Liste, Bearbeiten, Alle bearbeiten, Automatik an/aus, Phasen-Limit), Fortschritt in der Aktionsleiste, Dashboard-Befehle `shulker an|aus`, `shulker phase <1-6>`, `shulker status`, `abbrechen`, Abbruchtaste `K`.
- Einstellungen: `shulker_automation` (Standard aus), `shulker_phase_limit` (Standard 6), `look_at_target`.
- Tests: `tests/ShulkerControllerTest.java` (simulierte Welt mit Verzögerung und Ablehnungen).

Geändert
- `ContainerPort` nutzt `StackBook`; Verhalten der manuellen Sortierung unverändert.
- `NexusContainerIntegration.isEnderChest` ist jetzt paketweit sichtbar.

## 0.3.0 – Sortieren mit echten Inventarklicks

Neu
- `ContainerPort`: einzige Stelle mit Klicks (`handleInventoryMouseClick`, Linksklick, `ClickType.PICKUP`).
- `ClickPlanner`: Klickfolge mit Zusammenlegen, Tausch über den Mauszeiger und Sonderfall Bündel.
- `SortExecutor`: ein Klick, warten, vergleichen; bei Abweichung Abbruch.
- `SortProfile`, `ItemCategory`: Crystal PvP, Survival, Building, Mining, Custom.
- `NexusConfig`: `config/nexus_ai_inventory.properties`.
- Sortierung des Spielerinventars (Hotbar optional); Rüstung und Offhand bleiben unberührt.
- Shulker-Inhalte werden gelesen und angezeigt, nie verändert.
- Tests in `tests/`, ausgeführt durch `gradlew build`.

Geändert
- Vorschau-Bildschirm neu aufgebaut (Profil, Sortieren/Bestätigen/Abbrechen, Aktualisieren).
- Dashboard: `profil <name>`, `sortiere inventar`.
- `build.gradle`: Task `logicTest`. Abhängigkeiten unverändert.

## 0.2.0 – Enderchest-Sortiervorschau

Neu
- `NexusContainerIntegration.java`: erkennt den Enderchest-Bildschirm (Titel `container.enderchest`, 27 Slots) und fügt rechts daneben die Schaltfläche „Nexus“ ein (Fabric `ScreenEvents.AFTER_INIT`, `Screens.getButtons`).
- `NexusSortPreviewScreen.java`: Vorschau mit Raster „Jetzt“ und „Nach Sortierung“, Liste der Schritte (Reihe/Spalte), Blättern und Hervorhebung beim Überfahren mit der Maus. Aktualisiert sich bei Inhaltsänderungen.
- `SortPlanner.java`: Sortierlogik ohne Minecraft-Abhängigkeit. Sortiert nach Item-ID, dann Anzeigename; legt nur Stapel mit gleichen Komponenten zusammen; übergroße Stapel werden nicht aufgeteilt.
- `tests/SortPlannerTest.java`: Test ohne Abhängigkeiten.

Geändert
- `NexusClient.java`: registriert die Container-Integration.
- `NexusDashboardScreen.java`: Texte für `status` und `sortiere ec`, Build-Label 0.2.0.
- `gradle.properties`: `mod_version=0.2.0`.
- `README.md` an den neuen Stand angepasst.

Nicht enthalten: Verschieben, Löschen oder Wegwerfen von Items.

## Korrekturen an 0.1.0

- `settings.gradle`: `dependencyResolutionManagement` mit `FAIL_ON_PROJECT_REPOS` entfernt (kollidiert mit Loom).
- Tastenkategorie auf `KeyMapping.Category` umgestellt, Sprachschlüssel `key.category.nexus_ai_inventory.main`.
- Doppelten `renderBackground()`-Aufruf im Dashboard entfernt.
- Gradle-Wrapper 9.2.1 vervollständigt.
- Dashboard: Zeilenumbruch, Enter-Taste, Eingabe bleibt bei Größenänderung, schmale Fenster.
- Befehle: `Locale.ROOT`, mehrfache Leerzeichen.
