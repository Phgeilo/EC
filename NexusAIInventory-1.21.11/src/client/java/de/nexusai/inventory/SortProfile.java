package de.nexusai.inventory;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Reihenfolge der Kategorien je Profil. CUSTOM nimmt die Reihenfolge aus der Konfiguration. */
public enum SortProfile {
    CRYSTAL_PVP("Crystal PvP", "PVP,WEAPONS,ARMOR,POTIONS,FOOD,TOOLS,STORAGE,BLOCKS,REDSTONE,ORES,MISC"),
    SURVIVAL("Survival", "WEAPONS,TOOLS,ARMOR,FOOD,POTIONS,PVP,ORES,BLOCKS,REDSTONE,STORAGE,MISC"),
    BUILDING("Building", "BLOCKS,REDSTONE,TOOLS,STORAGE,FOOD,ORES,WEAPONS,ARMOR,POTIONS,PVP,MISC"),
    MINING("Mining", "TOOLS,ORES,STORAGE,FOOD,BLOCKS,WEAPONS,ARMOR,POTIONS,REDSTONE,PVP,MISC"),
    CUSTOM("Custom", "");

    private final String label;
    private final List<String> order;

    SortProfile(String label, String order) {
        this.label = label;
        this.order = parseOrder(order);
    }

    public String label() {
        return label;
    }

    public List<String> order(List<String> customOrder) {
        return this == CUSTOM ? customOrder : order;
    }

    public SortProfile next() {
        return values()[(ordinal() + 1) % values().length];
    }

    /** Einträge: Kategorienamen (z. B. FOOD) oder Item-IDs (z. B. minecraft:totem_of_undying). */
    public static List<String> parseOrder(String text) {
        return Arrays.stream(text.split(",")).map(String::trim).filter(s -> !s.isEmpty())
                .map(s -> s.contains(":") ? s.toLowerCase(Locale.ROOT) : s.toUpperCase(Locale.ROOT))
                .toList();
    }

    /** Kleiner Wert = weiter vorne. Eine genannte Item-ID geht vor ihrer Kategorie. */
    public static int rank(List<String> order, String itemId, ItemCategory category) {
        int index = order.indexOf(itemId);
        if (index < 0) {
            index = order.indexOf(category.name());
        }
        return index < 0 ? order.size() + category.ordinal() : index;
    }

    public static String sortKey(List<String> order, String itemId, ItemCategory category,
                                 ItemCategory shulkerContent, String name) {
        int content = shulkerContent == null ? 0 : rank(order, "", shulkerContent) + 1;
        return String.format(Locale.ROOT, "%04d|%04d|%s|%s", rank(order, itemId, category), content, itemId, name);
    }
}
