# Änderungen

## 0.3.0+mc26.2 – Port auf Minecraft 26.2 (ungebaut, ungetestet)

Geändert
- Build: Loom `net.fabricmc.fabric-loom` 1.15.5 (ohne Remap), Java 25, Gradle 9.3.0, Fabric Loader 0.19.3, Fabric API 0.154.2+26.2; keine Mappings, `implementation` statt `modImplementation`.
- `fabric.mod.json`: Minecraft `>=26.2- <26.3-`, Java >=25, Loader >=0.19.3.
- `NexusClient`: `KeyBindingHelper` -> `KeyMappingHelper`, `InputConstants.KEY_O`, `client.gui.setScreen`.
- Screens: `GuiGraphics` -> `GuiGraphicsExtractor`, `render` -> `extractRenderState`, `drawString`/`drawCenteredString` -> `text`/`centeredText`, `renderItem`/`renderItemDecorations` -> `item`/`itemDecorations`, `drawWordWrap` -> `textWithWordWrap`, `setScreen` -> `gui.setScreen`.
- `ContainerPort`: Shulker-Inhalt über `nonEmptyItemCopyStream()`; Nachricht über `sendSystemMessage`.
- Sortierlogik, Profile, Konfiguration, Vorschau und Dashboard-Befehle unverändert.

Unverifiziert: siehe `COMPATIBILITY-26.2.md`.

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
