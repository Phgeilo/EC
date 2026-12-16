# Kompatibilität Minecraft 26.2 (Stand des Ports)

Status: **nicht gebaut, nicht im Spiel getestet.** Reine Logik (SortPlanner, ClickPlanner, SortExecutor, SortProfile, NexusConfig) kompiliert und besteht `SortPlannerTest` und `SortExecutionTest` (JDK 21).

## Aus Quellen bestätigt (Fabric-Doku 26.2, Mod-Release-Notes, NeoForge-Primer)
| Alt (1.21.11) | Neu (26.2) |
|---|---|
| Loom `fabric-loom-remap` + Mojang-Mappings | Loom `fabric-loom`, keine Mappings, `implementation` |
| Java 21 | Java 25 |
| `KeyBindingHelper.registerKeyBinding` | `KeyMappingHelper.registerKeyMapping` |
| `Minecraft#setScreen` | `Minecraft.getInstance().gui.setScreen(...)` (alternativ `setScreenAndShow`, erzwingt einen Extra-Frame) |
| `GuiGraphics` | `GuiGraphicsExtractor` |
| `Screen#render` | `Screen#extractRenderState` |
| `drawString` / `drawCenteredString` | `text` / `centeredText` |
| `ItemContainerContents#nonEmptyItems()` (ItemStack) | liefert `ItemStackTemplate`; Kopien über `nonEmptyItemCopyStream()` |
| `Player#displayClientMessage` | `sendSystemMessage` (in der 26.2-Doku verwendet) |

## Beim ersten echten Build prüfen (aus Quellen nicht bestätigt)
1. Paket von `KeyMappingHelper` (angenommen `net.fabricmc.fabric.api.client.keymapping.v1`).
2. `GuiGraphicsExtractor`: `textWithWordWrap`, `item`, `itemDecorations` (Namen aus 1.21.11 abgeleitet) und die Parameter von `centeredText`.
3. `MultiPlayerGameMode#handleInventoryMouseClick` und `ClickType` (in `ContainerPort#click`): Name/Paket in 26.x nicht bestätigt. Das ist die einzige Stelle, die klickt.
4. `ScreenEvents.AFTER_INIT`, `Screens.getButtons`, `ContainerScreen`, `InventoryScreen`, `Font#plainSubstrByWidth`, `KeyEvent#isConfirmation` – unverändert angenommen.
5. Versionen: Fabric API 0.154.2+26.2, Loader 0.19.3, Loom 1.15.5, Gradle 9.3.0 – auf https://fabricmc.net/develop prüfen, ggf. `./gradlew wrapper --gradle-version latest`.

## Nicht erledigt
Gradle-Build, JAR, Sources-JAR, Laden mit Fabric Loader, Dashboard-/Inventar-/Vorschau-/Sortiertest im Spiel.
