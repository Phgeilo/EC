package de.nexusai.inventory;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Der Inhalt der Dashboard-Seiten. */
final class DashboardPages {
    private DashboardPages() {
    }

    static void build(NexusDashboardScreen s, NexusDashboardScreen.Page page, Ui ui) {
        if (!s.message().isEmpty()) {
            ui.text("» " + s.message(), UiTheme.WARN);
        }
        switch (page) {
            case HOME -> home(s, ui);
            case ENDER -> ender(s, ui);
            case INVENTORY -> inventory(s, ui);
            case SHULKER -> shulker(s, ui);
            case PROFILES -> profiles(s, ui);
            case LOGIC -> logic(s, ui);
            case SPEED -> speed(ui);
            case HISTORY -> history(ui);
            case SETTINGS -> settings(ui);
            default -> console(s, ui);
        }
    }

    private static boolean busy() {
        return NexusShulkerRunner.running() || EnderChestOpener.running();
    }

    private static void cancel() {
        NexusShulkerRunner.cancel();
        EnderChestOpener.cancel();
    }

    // ---- Übersicht ----

    private static void home(NexusDashboardScreen s, Ui ui) {
        NexusConfig c = NexusClient.config();
        ui.heading("Übersicht");
        ui.stats("PROFIL", c.profileLabel(), ui.accent(), "TEMPO", c.clickDelayTicks() + " Ticks pro Klick", UiTheme.TEXT);
        ui.stats("SHULKER-AUTOMATIK", c.shulkerAutomation() ? "AN" : "AUS",
                c.shulkerAutomation() ? UiTheme.OK : UiTheme.MUTED, "STATUS", busy() ? "AKTIV" : "BEREIT",
                busy() ? UiTheme.WARN : UiTheme.OK);
        if (busy()) {
            ui.text(NexusShulkerRunner.running() ? NexusShulkerRunner.status() : EnderChestOpener.status(), UiTheme.TEXT);
            ui.button("Vorgang abbrechen", true, DashboardPages::cancel);
        }
        ui.section("home.quick", "Schnellstart", () -> {
            ui.button("Endertruhe öffnen und sortieren", true,
                    () -> s.setMessage(NexusModules.openEnderChest(EnderChestOpener.Then.SORT)));
            ui.button("Inventar sortieren", true, () -> s.setMessage(NexusModules.sortInventory()));
            ui.button("Shulker in der Endertruhe verarbeiten", true,
                    () -> s.setMessage(NexusModules.openEnderChest(EnderChestOpener.Then.SHULKER)));
        });
        ui.section("home.tips", "Hinweise", () -> {
            ui.text("Stelle dich für die Endertruhe direkt davor (max. 4 Blöcke, freie Sicht).", UiTheme.MUTED);
            ui.text("Sortiert wird erst nach Vorschau und Bestätigung. Es wird nichts gelöscht oder weggeworfen.", UiTheme.MUTED);
        });
    }

    // ---- Endertruhe und Inventar ----

    private static void ender(NexusDashboardScreen s, Ui ui) {
        ui.heading("Endertruhe");
        ui.text("Stelle dich vor die Endertruhe. Die Mod öffnet sie per Rechtsklick und zeigt die Vorschau.", UiTheme.MUTED);
        ui.section("ender.actions", "Aktionen", () -> {
            ui.button("Öffnen und sortieren", true,
                    () -> s.setMessage(NexusModules.openEnderChest(EnderChestOpener.Then.SORT)));
            ui.button("Öffnen und Shulker verarbeiten", true,
                    () -> s.setMessage(NexusModules.openEnderChest(EnderChestOpener.Then.SHULKER)));
        });
        ui.section("ender.info", "Was zuletzt erkannt wurde", () -> {
            ui.text(NexusContainerIntegration.lastInfo(), UiTheme.MUTED);
            ui.text("Wird deine Endertruhe nicht erkannt: Titel unter Einstellungen als Stichwort eintragen.", UiTheme.MUTED);
        });
    }

    private static void inventory(NexusDashboardScreen s, Ui ui) {
        NexusConfig c = NexusClient.config();
        ui.heading("Inventar");
        ui.section("inv.actions", "Aktionen", () -> {
            ui.button("Inventar sortieren", true, () -> s.setMessage(NexusModules.sortInventory()));
            ui.toggle("Hotbar einbeziehen", c.includeHotbar(), c::toggleHotbar);
        });
        ui.text("Sortiert werden Hauptinventar und auf Wunsch die Hotbar. Rüstung, Zweithand und Handwerksfelder bleiben unberührt.", UiTheme.MUTED);
        ui.text("Ein freier Platz im Inventar ist aus Sicherheitsgründen Pflicht.", UiTheme.MUTED);
    }

    // ---- Shulker ----

    private static void shulker(NexusDashboardScreen s, Ui ui) {
        NexusConfig c = NexusClient.config();
        ui.heading("Shulker-Automatik");
        ui.stats("AUTOMATIK", c.shulkerAutomation() ? "AN" : "AUS", c.shulkerAutomation() ? UiTheme.OK : UiTheme.MUTED,
                "PHASEN-LIMIT", c.shulkerPhaseLimit() + " von 6", UiTheme.TEXT);
        ui.section("shulker.actions", "Steuerung", () -> {
            ui.toggle("Shulker-Automatik aktivieren", c.shulkerAutomation(),
                    () -> c.setShulkerAutomation(!c.shulkerAutomation()));
            ui.choice("Phasen-Limit (zum schrittweisen Testen)", new String[]{"1", "2", "3", "4", "5", "6"},
                    c.shulkerPhaseLimit() - 1, i -> c.setShulkerPhaseLimit(i + 1));
            ui.button("Endertruhe öffnen und Shulker wählen", true,
                    () -> s.setMessage(NexusModules.openEnderChest(EnderChestOpener.Then.SHULKER)));
            ui.button("Laufenden Vorgang abbrechen", busy(), DashboardPages::cancel);
        });
        ui.section("shulker.info", "So funktioniert es", () -> {
            ui.text("1 entnehmen, 2 platzieren, 3 öffnen, 4 sortieren, 5 aufnehmen und zurücklegen, 6 alle nacheinander.", UiTheme.MUTED);
            ui.text("Nicht bewegen und nicht sneaken. Abbrechen mit Taste K. Nur Überlebensmodus.", UiTheme.MUTED);
        });
    }

    // ---- Profile ----

    private static void profiles(NexusDashboardScreen s, Ui ui) {
        NexusConfig c = NexusClient.config();
        ui.heading("Profile");
        for (String name : c.profileNames()) {
            boolean user = c.isUserProfile(name);
            ui.listRow(name, name.equals(c.profileLabel()), user ? "Bearbeiten" : null,
                    () -> c.selectByName(name), () -> {
                        NexusDashboardScreen.EDITOR.load(name, c.userProfileOrder(name));
                        s.switchTo(NexusDashboardScreen.Page.LOGIC);
                    });
        }
        ui.gap(2);
        ui.button("+ Neues Profil (Kopie des aktiven)", true, () -> {
            NexusDashboardScreen.EDITOR.startNew(c.order());
            s.switchTo(NexusDashboardScreen.Page.LOGIC);
        });
        ui.text("Aktive Reihenfolge: " + String.join("  >  ", c.order()), UiTheme.MUTED);
    }

    // ---- Sortierlogik ----

    private static void logic(NexusDashboardScreen s, Ui ui) {
        NexusConfig c = NexusClient.config();
        LogicEditor e = NexusDashboardScreen.EDITOR;
        if (e.revision() == 0) {
            if (c.isUserProfile(c.profileLabel())) {
                e.load(c.profileLabel(), c.userProfileOrder(c.profileLabel()));
            } else {
                e.startNew(c.order());
            }
        }
        s.syncEditorName();

        ui.heading("Sortierlogik-Editor");
        ui.text(e.original() == null ? "Neues Profil. Oben stehende Regeln sortieren zuerst."
                : "Bearbeite: " + e.original(), UiTheme.MUTED);
        ui.field(s.nameBox());
        ui.buttons("Speichern", () -> e.save(c, s.nameBox().getValue()), "Neu (Kopie des aktiven)",
                () -> e.startNew(c.order()));
        if (!e.message().isEmpty()) {
            ui.text(e.message(), UiTheme.WARN);
        }

        ui.section("logic.rules", "Regeln (" + e.tokens().size() + ")  oben zuerst", () -> {
            List<String> tokens = e.tokens();
            for (int i = 0; i < tokens.size(); i++) {
                int index = i;
                SortRule rule = SortRule.parse(tokens.get(i));
                ui.ruleRow((i + 1) + ". " + rule.describe() + (rule.back() ? "  [Ende]" : ""), rule.back(),
                        i > 0, i < tokens.size() - 1, () -> e.move(index, -1), () -> e.move(index, 1),
                        () -> e.toggleBack(index), () -> e.remove(index));
            }
            ui.text("E = Treffer ans Ende schieben. Genaue Regeln (Item, Textteil) gehen vor Kategorien.", UiTheme.MUTED);
        });

        ui.section("logic.add", "Regel hinzufügen", () -> {
            List<ItemCategory> free = new ArrayList<>();
            for (ItemCategory category : ItemCategory.values()) {
                if (!e.tokens().contains(category.name())) {
                    free.add(category);
                }
            }
            if (!free.isEmpty()) {
                ui.text("Kategorie:", UiTheme.MUTED);
                ui.chips(free.stream().map(ItemCategory::label).toList(), i -> e.addCategory(free.get(i)));
            }
            ui.text("Item-ID (diamond_sword) oder Textteil der ID (sword):", UiTheme.MUTED);
            ui.field(s.ruleBox());
            ui.buttons("+ Item-ID", () -> {
                if (e.addItem(s.ruleBox().getValue())) {
                    s.ruleBox().setValue("");
                }
            }, "+ Textteil", () -> {
                if (e.addContains(s.ruleBox().getValue())) {
                    s.ruleBox().setValue("");
                }
            });
        });

        ui.section("logic.tools", "Kopieren, Importieren, Löschen", () -> {
            ui.buttons("Regelliste kopieren", () -> {
                Minecraft.getInstance().keyboardHandler.setClipboard(e.exportList());
                s.setMessage("Regelliste in die Zwischenablage kopiert.");
            }, "Aus Feld importieren", () -> e.importList(s.ruleBox().getValue()));
            ui.text("Zum Importieren: Liste mit Strg+V in das Feld oben einfügen (kommagetrennt).", UiTheme.MUTED);
            ui.button("Dieses Profil löschen", e.original() != null, () -> e.delete(c));
        });

        ui.section("logic.live", "Live-Vorschau mit deinem Inventar", () -> {
            List<String> lines = live(e.tokens());
            if (lines.isEmpty()) {
                ui.text("Dein Inventar ist leer.", UiTheme.MUTED);
            }
            for (String line : lines) {
                ui.text(line, UiTheme.TEXT);
            }
        });
    }

    /** So würden deine Items mit den aktuellen Regeln aufeinander folgen. */
    private static List<String> live(List<String> tokens) {
        List<String> lines = new ArrayList<>();
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            return lines;
        }
        StackBook book = new StackBook(tokens);
        Map<Integer, SortPlanner.Entry> groups = new LinkedHashMap<>();
        for (int i = 0; i < 36; i++) {
            SortPlanner.Entry entry = book.entry(client.player.getInventory().getItem(i));
            if (entry != null) {
                groups.putIfAbsent(entry.group(), entry);
            }
        }
        List<SortPlanner.Entry> sorted = new ArrayList<>(groups.values());
        sorted.sort(Comparator.comparing(SortPlanner.Entry::sortKey));
        for (int i = 0; i < Math.min(10, sorted.size()); i++) {
            ItemStack stack = book.preview(sorted.get(i));
            lines.add((i + 1) + ". " + stack.getHoverName().getString() + "  (" + StackBook.category(stack).label() + ")");
        }
        if (sorted.size() > 10) {
            lines.add("... und " + (sorted.size() - 10) + " weitere");
        }
        return lines;
    }

    // ---- Tempo ----

    private static void speed(Ui ui) {
        NexusConfig c = NexusClient.config();
        int delay = c.clickDelayTicks();
        int[] presets = {12, 8, 5, 4};
        ui.heading("Sortier-Tempo");
        ui.stats("WARTEZEIT PRO KLICK", delay + " Ticks", ui.accent(), "GESCHWINDIGKEIT",
                String.format(Locale.ROOT, "%.1f Klicks/s", 20.0 / delay), UiTheme.TEXT);
        ui.section("speed.presets", "Geschwindigkeit", () -> {
            ui.choice("Voreinstellung", new String[]{"Sicher", "Normal", "Schnell", "Turbo"}, finalSelected(delay, presets),
                    i -> c.setClickDelayTicks(presets[i]));
            ui.slider("Feineinstellung", delay + " Ticks (" + delay * 50 + " ms)", 4, 40, delay, c::setClickDelayTicks);
            ui.text("Beispiel: 27 Slots mit etwa 60 Klicks dauern " + (60 * delay / 20) + " Sekunden.", UiTheme.MUTED);
            if (delay <= 5) {
                ui.text("Schnell: bei Lag oder Server-Plugins können Klicks abgelehnt werden. Die Sortierung bricht dann sicher ab.", UiTheme.WARN);
            }
        });
        ui.section("speed.more", "Weitere Optionen", () -> {
            ui.toggle("Blick auf das Ziel drehen (Shulker)", c.lookAtTarget(), () -> c.setLookAtTarget(!c.lookAtTarget()));
            ui.text("Die Wartezeit gilt für Sortierung und Shulker-Automatik. 20 Ticks sind eine Sekunde.", UiTheme.MUTED);
        });
    }

    private static int finalSelected(int delay, int[] presets) {
        for (int i = 0; i < presets.length; i++) {
            if (presets[i] == delay) {
                return i;
            }
        }
        return -1;
    }

    // ---- Verlauf ----

    private static void history(Ui ui) {
        ui.heading("Verlauf");
        List<NexusHistory.Entry> entries = NexusHistory.entries();
        ui.section("history.list", "Letzte Vorgänge (" + entries.size() + ")", () -> {
            if (entries.isEmpty()) {
                ui.text("Noch nichts in dieser Sitzung.", UiTheme.MUTED);
            }
            for (NexusHistory.Entry entry : entries) {
                ui.text(entry.time() + "  " + entry.title(), UiTheme.TEXT);
                ui.text("    " + entry.detail(), UiTheme.MUTED);
            }
        });
        ui.button("Verlauf löschen", !entries.isEmpty(), NexusHistory::clear);
    }

    // ---- Einstellungen ----

    private static void settings(Ui ui) {
        NexusConfig c = NexusClient.config();
        ui.heading("Einstellungen");
        ui.section("settings.design", "Design", () -> {
            UiTheme.Accent[] accents = UiTheme.Accent.values();
            String[] labels = new String[accents.length];
            for (int i = 0; i < accents.length; i++) {
                labels[i] = accents[i].label();
            }
            ui.choice("Akzentfarbe", labels, c.theme().ordinal(), i -> c.setTheme(accents[i]));
        });
        ui.section("settings.ender", "Erkennung der Endertruhe", () -> {
            ui.text("Titel-Stichwörter: " + String.join(", ", c.enderChestKeywords()), UiTheme.TEXT);
            ui.text("Eintragen in der Konfigurationsdatei unter ender_chest_title_keywords.", UiTheme.MUTED);
            ui.text("Zuletzt: " + NexusContainerIntegration.lastInfo(), UiTheme.MUTED);
        });
        ui.section("settings.file", "Konfigurationsdatei", () -> {
            ui.button("Neu laden", true, c::reload);
            if (!c.error().isEmpty()) {
                ui.text(c.error(), UiTheme.BAD);
            }
        });
        ui.section("settings.info", "Info", () -> {
            ui.text("Nexus AI Inventory " + NexusDashboardScreen.VERSION + " für Minecraft 1.21.11", UiTheme.TEXT);
            ui.text("Nur Client. Keine KI-API, kein Netzwerk. Tasten: O Dashboard, K Abbruch.", UiTheme.MUTED);
        });
    }

    // ---- Befehle ----

    private static void console(NexusDashboardScreen s, Ui ui) {
        ui.heading("Befehle");
        ui.section("console.run", "Befehlszeile", () -> {
            ui.field(s.commandBox());
            ui.buttons("Ausführen", s::runCommand, "Hilfe", () -> s.setCommandResponse(NexusCommands.HELP));
            if (!s.commandResponse().isEmpty()) {
                ui.text(s.commandResponse(), UiTheme.TEXT);
            }
        });
    }
}
