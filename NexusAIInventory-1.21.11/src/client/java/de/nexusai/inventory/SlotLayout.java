package de.nexusai.inventory;

import java.util.stream.IntStream;

/** Welche Menü-Slots sortiert werden: Spielerinventar und Endertruhe überschneiden sich nie. */
public final class SlotLayout {
    private SlotLayout() {
    }

    /**
     * @param inventory true = Spielerinventar (InventoryMenu), false = Kiste (Endertruhe)
     * @param chestSize Anzahl Kisten-Slots (27 oder 54)
     */
    public static int[] ids(boolean inventory, int chestSize, boolean includeHotbar) {
        if (!inventory) {
            return IntStream.range(0, chestSize).toArray();
        }
        // InventoryMenu: 0 Ergebnis, 1-4 Handwerk, 5-8 Rüstung, 9-35 Hauptinventar, 36-44 Hotbar, 45 Zweithand
        return IntStream.range(9, includeHotbar ? 45 : 36).toArray();
    }
}
