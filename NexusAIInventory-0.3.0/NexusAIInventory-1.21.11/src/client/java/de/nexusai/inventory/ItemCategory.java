package de.nexusai.inventory;

import java.util.Set;

/** Lokale, regelbasierte Einordnung anhand der Item-ID. Keine KI, kein Netzwerk. */
public enum ItemCategory {
    PVP("Crystal-PvP"), WEAPONS("Waffen"), ARMOR("Rüstung"), TOOLS("Werkzeuge"), FOOD("Nahrung"),
    POTIONS("Tränke"), ORES("Erze/Barren"), REDSTONE("Redstone"), BLOCKS("Blöcke"), STORAGE("Lager"),
    MISC("Sonstiges");

    private static final Set<String> PVP_ITEMS = Set.of("end_crystal", "obsidian", "respawn_anchor", "glowstone",
            "totem_of_undying", "ender_pearl", "golden_apple", "enchanted_golden_apple", "experience_bottle",
            "cobweb", "ender_chest");
    private static final Set<String> ORE_ITEMS = Set.of("diamond", "emerald", "coal", "charcoal", "lapis_lazuli",
            "quartz", "amethyst_shard", "ancient_debris", "netherite_scrap");
    private static final Set<String> REDSTONE_ITEMS = Set.of("redstone", "redstone_torch", "repeater",
            "comparator", "piston", "sticky_piston", "observer", "hopper", "dropper", "dispenser", "lever");

    private final String label;

    ItemCategory(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static ItemCategory of(String itemId, boolean food, boolean block) {
        String id = itemId.substring(itemId.indexOf(':') + 1);
        if (PVP_ITEMS.contains(id)) {
            return PVP;
        }
        if (id.endsWith("shulker_box") || id.endsWith("bundle") || id.equals("chest") || id.equals("barrel")) {
            return STORAGE;
        }
        if (id.endsWith("_sword") || id.endsWith("_spear") || id.endsWith("arrow") || id.equals("bow")
                || id.equals("crossbow") || id.equals("trident") || id.equals("mace")) {
            return WEAPONS;
        }
        if (id.endsWith("_helmet") || id.endsWith("_chestplate") || id.endsWith("_leggings")
                || id.endsWith("_boots") || id.equals("elytra") || id.equals("shield")) {
            return ARMOR;
        }
        if (id.endsWith("_pickaxe") || id.endsWith("_axe") || id.endsWith("_shovel") || id.endsWith("_hoe")
                || id.endsWith("bucket") || id.equals("shears") || id.equals("flint_and_steel")
                || id.equals("fishing_rod") || id.equals("brush")) {
            return TOOLS;
        }
        if (id.endsWith("potion")) {
            return POTIONS;
        }
        if (food) {
            return FOOD;
        }
        if (ORE_ITEMS.contains(id) || id.endsWith("_ore") || id.endsWith("_ingot") || id.startsWith("raw_")) {
            return ORES;
        }
        if (REDSTONE_ITEMS.contains(id) || id.endsWith("rail") || id.endsWith("_button")
                || id.endsWith("_pressure_plate")) {
            return REDSTONE;
        }
        return block ? BLOCKS : MISC;
    }
}
