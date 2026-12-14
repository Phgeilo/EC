# Nexus AI Inventory 0.2.0

**Target:** Minecraft Java 1.21.11 · Fabric · Java 21 · client-only

## Current state

- `O` opens the Nexus dashboard with a local, rule-based command field (no API key, no costs).
- Inside an Ender Chest, the **Nexus** button opens a sorting preview.
- The preview only reads copies of the chest slots. **No item is moved, deleted or dropped.**

Not implemented yet: moving items after confirmation, custom sorting rules, shulker management, natural-language commands.

The Ender Chest is recognised by the vanilla title `container.enderchest` and 27 slots. Servers that use their own title for virtual ender chests are not recognised. A server menu that deliberately reuses the vanilla title cannot be told apart by the client.

See `CHANGELOG.md` for all changes.

## Build requirements

- JDK 21
- Internet connection for the first dependency download
- IntelliJ IDEA Community (optional, free)

The project uses Fabric Loom remap for obfuscated Minecraft 1.21.11 and official Mojang mappings.

## Build

The Gradle wrapper (9.2.1) is included; no separate Gradle installation is needed. Run from the project directory:
```bash
./gradlew build
```
If the file is not executable on Linux/macOS, run `sh gradlew build`.

On Windows:
```bat
gradlew.bat build
```

The mod JAR should be created in `build/libs/`.

## Install

Copy the built JAR into the `mods` folder of a Minecraft 1.21.11 Fabric profile. Fabric API for 1.21.11 must also be installed.

## Controls

- Press `O` (outside of containers) to open the dashboard. Commands: `hilfe`, `status`, `sortiere ec`; run with Enter.
- Open an Ender Chest and click **Nexus** next to it. Hover over a step to highlight source and target.
- `Esc` or **Zurück zur Kiste** returns to the chest.

## Sorting logic test

Needs only a JDK, no Minecraft:
```bash
javac -d build/plannertest src/client/java/de/nexusai/inventory/SortPlanner.java tests/SortPlannerTest.java
java -cp build/plannertest de.nexusai.inventory.SortPlannerTest
```

## In-game checklist (not yet performed)

1. The dashboard opens with `O` without crashing.
2. The Nexus button appears for an Ender Chest, not for a normal chest, and survives resizing the window.
3. The preview matches the chest; returning and closing the chest leaves all items unchanged.

## Safety and design constraints

- Client-only: no server-side mod is required for the planned ordinary inventory interactions.
- The mod must not bypass server permissions, inventory restrictions, or anti-cheat systems.
- Only the currently open inventory/container may be considered.
- Destructive actions such as dropping items must require a preview and explicit confirmation.
- The default behavior must never discard items automatically.

## Important

This project has **not** been built with Gradle or tested in Minecraft: the Fabric and Mojang servers were not reachable. Only `SortPlanner` was compiled and tested for real. Minecraft and Fabric API usage was compared with public 1.21.11 sources. Test in a disposable world first.
