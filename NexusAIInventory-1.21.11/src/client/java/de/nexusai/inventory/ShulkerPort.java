package de.nexusai.inventory;

import de.nexusai.inventory.SortPlanner.Entry;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Alles, was der {@link ShulkerController} vom Spiel sieht und tun darf. Beobachtungen zeigen den
 * Zustand des Clients, der vom Server korrigiert wird. Befehle lösen nur reguläre Minecraft-Interaktionen aus.
 */
public interface ShulkerPort {
    enum View { NONE, ENDER_CHEST, SHULKER, PAUSED, OTHER }

    enum Block { AIR, SHULKER, OTHER }

    enum Action { PLACE, OPEN_SHULKER, OPEN_CHEST, BREAK }

    enum Area { CHEST, INVENTORY }

    /** Inventar-Index 0-8 ist die Hotbar, 9-35 das Hauptinventar. */
    record Spot(Area area, int index) {
    }

    record ChestShulker(int slot, Map<Integer, Integer> contents, boolean needsSort) {
    }

    View view();

    /** @return Grund für einen sofortigen Stopp (Tod, Sneaken, Bewegung, Creative ...), sonst null */
    String hazard();

    /** Prüft, ob die geöffnete Endertruhe eindeutig als Block gefunden wurde. @return Fehlertext oder null */
    String locateChest();

    List<ChestShulker> chestShulkers();

    int freeHotbarSlot();

    int freeChestSlot();

    int selectedHotbar();

    void selectHotbar(int index);

    boolean mainHandHoldsShulker();

    /** Sucht einen freien, erreichbaren Platz neben dem Spieler. @return Fehlertext oder null */
    String findPlacement();

    Block placedBlock();

    /** Dreht die Blickrichtung auf das Ziel der Aktion, damit der Server eine stimmige Interaktion sieht. */
    void aim(Action action);

    /** Eine reguläre Interaktion. BREAK startet oder setzt das Abbauen fort (einmal pro Tick). */
    void act(Action action);

    void stopBreaking();

    List<Integer> inventoryShulkers();

    Map<Integer, Integer> inventoryShulkerContents(int index);

    /** Klickbare Slots (nur Linksklick) in der Reihenfolge der Liste. */
    SortExecutor.Port clicks(List<Spot> spots);

    SortExecutor.Port sortPort();

    Set<Integer> sortBundleGroups();

    /** @return Grund, warum in der geöffneten Shulker nicht sortiert werden darf, sonst null */
    String sortBlockReason();

    void closeContainer();

    static Map<Integer, Integer> totals(List<Entry> slots) {
        Map<Integer, Integer> totals = new java.util.HashMap<>();
        for (Entry entry : slots) {
            if (entry != null) {
                totals.merge(entry.group(), entry.count(), Integer::sum);
            }
        }
        return totals;
    }
}
