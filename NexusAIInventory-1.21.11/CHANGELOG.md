# Änderungen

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
