package de.nexusai.inventory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Regeln, Editor, Verlauf, Farbschema. */
public final class LogicTest {
    public static void main(String[] args) throws IOException {
        rules();
        editor();
        misc();
        System.out.println("Regeln, Editor, Verlauf, Design: alle Tests bestanden");
    }

    private static void rules() {
        check(SortRule.parse("FOOD").kind() == SortRule.Kind.CATEGORY, "Kategorie");
        check(SortRule.parse("minecraft:stone").kind() == SortRule.Kind.ITEM, "Item");
        check(SortRule.parse("!~sword").back() && SortRule.parse("!~sword").kind() == SortRule.Kind.CONTAINS, "Ende+Text");
        for (String token : List.of("FOOD", "minecraft:stone", "~sword", "!MISC", "!~axe", "!minecraft:dirt")) {
            check(SortRule.parse(token).token().equals(token), "Rundlauf " + token);
        }
        check(SortRule.normalize(" food ").equals("FOOD") && SortRule.normalize("Minecraft:Stone").equals("minecraft:stone")
                && SortRule.normalize("!~SWORD").equals("!~sword") && SortRule.normalize("  ").isEmpty()
                && SortRule.normalize("~").isEmpty() && SortRule.normalize("!").isEmpty(), "normalize");

        // Alte Reihenfolgen verhalten sich wie vorher: genaue Regel geht vor Kategorie
        List<String> old = SortProfile.parseOrder("minecraft:totem_of_undying,WEAPONS,FOOD");
        check(SortProfile.rank(old, "minecraft:totem_of_undying", ItemCategory.PVP) == 0, "Item zuerst");
        check(SortProfile.rank(old, "minecraft:diamond_sword", ItemCategory.WEAPONS) == 1, "Kategorie");
        check(SortProfile.rank(old, "minecraft:stone", ItemCategory.BLOCKS) == old.size() + ItemCategory.BLOCKS.ordinal(), "unbekannt");
        // Genaue Regel gewinnt auch, wenn sie unter der Kategorie steht
        List<String> late = SortProfile.parseOrder("WEAPONS,~wooden,FOOD");
        check(SortProfile.rank(late, "minecraft:wooden_sword", ItemCategory.WEAPONS) == 1, "Textregel vor Kategorie");
        // Ans Ende
        List<String> back = SortProfile.parseOrder("!minecraft:dirt,WEAPONS");
        check(SortProfile.rank(back, "minecraft:dirt", ItemCategory.BLOCKS) >= 5000, "Ende");
        check(SortProfile.rank(back, "minecraft:diamond_sword", ItemCategory.WEAPONS) == 1, "Rest unverändert");
        check(SortProfile.sortKey(back, "minecraft:dirt", ItemCategory.BLOCKS, null, "Dirt")
                .compareTo(SortProfile.sortKey(back, "minecraft:zzz", ItemCategory.MISC, null, "Z")) > 0, "Ende sortiert zuletzt");
        // Erste passende Textregel gewinnt
        List<String> two = SortProfile.parseOrder("~axe,~pickaxe");
        check(SortProfile.rank(two, "minecraft:iron_pickaxe", ItemCategory.TOOLS) == 0, "erste Regel gewinnt");
        check(SortRule.parse("~axe").describe().contains("axe") && SortRule.parse("FOOD").describe().contains("Nahrung"), "Beschreibung");
    }

    private static void editor() throws IOException {
        Path file = Files.createTempFile("nexus", ".properties");
        Files.delete(file);
        NexusConfig config = new NexusConfig(file);
        LogicEditor editor = new LogicEditor();
        editor.startNew(config.order());
        int base = editor.tokens().size();
        check(base > 0 && editor.original() == null, "Kopie des aktiven Profils");

        check(!editor.addCategory(ItemCategory.PVP) && editor.message().contains("schon"), "Kategorie schon vorhanden");
        editor.tokens().remove("PVP");
        check(editor.addCategory(ItemCategory.PVP) && editor.tokens().contains("PVP"), "Kategorie hinzufügen");
        editor.tokens().clear();
        check(editor.addItem("Totem_of_Undying") && editor.tokens().get(0).equals("minecraft:totem_of_undying"), "Item mit Namensraum");
        check(!editor.addItem("totem_of_undying") && !editor.message().isEmpty(), "doppelt");
        check(!editor.addItem("Bad Id!") && !editor.addContains("") && !editor.addContains("a b"), "ungültig");
        check(editor.addContains("~Sword") && editor.tokens().get(1).equals("~sword"), "Textteil");
        editor.addCategory(ItemCategory.FOOD);
        editor.move(2, -1);
        check(editor.tokens().equals(List.of("minecraft:totem_of_undying", "FOOD", "~sword")), "verschieben");
        editor.move(0, -1);
        editor.move(2, 1);
        check(editor.tokens().size() == 3 && editor.tokens().get(0).equals("minecraft:totem_of_undying"), "Grenzen");
        editor.toggleBack(1);
        check(editor.tokens().get(1).equals("!FOOD"), "ans Ende");
        editor.toggleBack(1);
        editor.remove(2);
        check(editor.tokens().size() == 2, "entfernen");

        check(!editor.save(config, "survival") && !editor.save(config, ""), "reservierte Namen");
        check(editor.save(config, "PvP Kit") && config.profileLabel().equals("PvP Kit"), "speichern");
        check(config.userProfileOrder("PvP Kit").equals("minecraft:totem_of_undying,FOOD"), "gespeicherte Regeln");

        LogicEditor second = new LogicEditor();
        second.load("PvP Kit", config.userProfileOrder("PvP Kit"));
        int revision = second.revision();
        check(second.original().equals("PvP Kit") && second.tokens().size() == 2, "laden");
        check(second.save(config, "PvP Neu") && config.userProfileNames().equals(List.of("PvP Neu")), "umbenennen");
        check(second.importList("FOOD, ~bow , !minecraft:dirt") == 3 && second.exportList().equals("FOOD,~bow,!minecraft:dirt"), "Import");
        check(second.importList("  ,  ") == 0, "leerer Import");
        second.startNew(List.of("MISC"));
        check(second.revision() > revision && second.original() == null, "Revision");
        second.load("PvP Neu", "FOOD");
        second.delete(config);
        check(config.userProfileNames().isEmpty() && second.original() == null, "löschen");
        Files.delete(file);
    }

    private static void misc() {
        NexusHistory.clear();
        for (int i = 0; i < 40; i++) {
            NexusHistory.add(1_000_000L * i, "Test " + i, "Detail");
        }
        List<NexusHistory.Entry> entries = NexusHistory.entries();
        check(entries.size() == 30 && entries.get(0).title().equals("Test 39"), "Verlauf: neueste zuerst, höchstens 30");
        check(entries.get(0).time().matches("\\d\\d:\\d\\d:\\d\\d"), "Zeitformat " + entries.get(0).time());
        NexusHistory.clear();
        check(NexusHistory.entries().isEmpty(), "Verlauf leeren");

        check(UiTheme.Accent.byName("violett") == UiTheme.Accent.VIOLET && UiTheme.Accent.byName("?") == UiTheme.Accent.CYAN, "Design");
        check(UiTheme.argb(0x35C9FF, 0x80) == 0x8035C9FF, "ARGB");
        double pulse = UiTheme.pulse(123456, 1000);
        check(pulse >= 0 && pulse <= 1, "Pulsieren");
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new AssertionError(message);
        }
    }
}
