# Änderungen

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
