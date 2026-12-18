package de.nexusai.inventory;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Das Nexus-Dashboard: komplett selbst gezeichnet (Seitenleiste mit Modulen, ausklappbare Bereiche,
 * Schalter, Regler, Editor). Die Seiten beschreibt {@link DashboardPages}.
 */
final class NexusDashboardScreen extends Screen {
    static final String VERSION = "0.5.0";
    static final LogicEditor EDITOR = new LogicEditor();

    enum Page {
        HOME("Übersicht", Items.COMPASS), ENDER("Endertruhe", Items.ENDER_CHEST), INVENTORY("Inventar", Items.CHEST),
        SHULKER("Shulker", Items.SHULKER_BOX), PROFILES("Profile", Items.WRITABLE_BOOK),
        LOGIC("Sortierlogik", Items.COMPARATOR), SPEED("Tempo", Items.CLOCK), HISTORY("Verlauf", Items.PAPER),
        SETTINGS("Einstellungen", Items.REPEATER), CONSOLE("Befehle", Items.COMMAND_BLOCK);

        private final String label;
        private final Item item;

        Page(String label, Item item) {
            this.label = label;
            this.item = item;
        }

        String label() {
            return label;
        }
    }

    private static Page page = Page.HOME;
    private static boolean collapsed;
    /** Ausgeklappte Bereiche; bleiben über das Schließen des Dashboards erhalten. */
    private static final Set<String> OPEN = new HashSet<>(Set.of("home.quick", "ender.actions", "inv.actions",
            "shulker.actions", "logic.rules", "logic.add", "history.list", "settings.design", "console.run",
            "speed.presets"));

    private final List<Ui.Hit> hits = new ArrayList<>();
    private final ItemStack[] icons = new ItemStack[Page.values().length];
    private EditBox nameBox;
    private EditBox ruleBox;
    private EditBox commandBox;
    private String message = "";
    private String commandResponse = "";
    private int seenRevision = -1;
    private int scroll;
    private int contentHeight;
    private int contentX;
    private int contentY;
    private int contentW;
    private int contentH;

    NexusDashboardScreen() {
        super(Component.literal("NEXUS DASHBOARD"));
        for (Page p : Page.values()) {
            icons[p.ordinal()] = new ItemStack(p.item);
        }
    }

    @Override
    protected void init() {
        nameBox = box(nameBox, 20, "Profilname");
        ruleBox = box(ruleBox, 120, "z. B. totem oder minecraft:diamond");
        commandBox = box(commandBox, 64, "hilfe");
    }

    private EditBox box(EditBox old, int maxLength, String hint) {
        EditBox box = new EditBox(this.font, 0, 0, 100, 18, Component.literal(hint));
        box.setMaxLength(maxLength);
        box.setHint(Component.literal(hint));
        if (old != null) {
            box.setValue(old.getValue());
        }
        box.visible = false;
        addRenderableWidget(box);
        return box;
    }

    // ---- Zugriff für die Seiten ----

    EditBox nameBox() {
        return nameBox;
    }

    EditBox ruleBox() {
        return ruleBox;
    }

    EditBox commandBox() {
        return commandBox;
    }

    String message() {
        return message;
    }

    void setMessage(String text) {
        message = text == null ? "" : text;
    }

    String commandResponse() {
        return commandResponse;
    }

    void setCommandResponse(String text) {
        commandResponse = text;
    }

    void switchTo(Page next) {
        page = next;
        scroll = 0;
        message = "";
        for (EditBox box : new EditBox[]{nameBox, ruleBox, commandBox}) {
            box.setFocused(false);
        }
    }

    /** Übernimmt den Profilnamen in das Namensfeld, wenn der Editor ein anderes Profil geladen hat. */
    void syncEditorName() {
        if (seenRevision != EDITOR.revision()) {
            seenRevision = EDITOR.revision();
            nameBox.setValue(EDITOR.original() == null ? "" : EDITOR.original());
        }
    }

    void runCommand() {
        commandResponse = NexusCommands.run(commandBox.getValue());
        commandBox.setValue("");
    }

    // ---- Zeichnen ----

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        hits.clear();
        int accent = NexusClient.config().theme().rgb();
        long now = System.currentTimeMillis();
        int pw = Math.min(this.width - 8, 430);
        int ph = Math.min(this.height - 8, 280);
        int px = (this.width - pw) / 2;
        int py = (this.height - ph) / 2;
        boolean slim = collapsed || pw < 340;
        int side = slim ? 30 : 104;

        drawBackground(g, px, py, pw, ph, accent, now);
        drawHeader(g, px, py, pw, accent, now);
        drawSidebar(g, px, py, ph, side, slim, accent, mouseX, mouseY);

        contentX = px + side + 8;
        contentY = py + 32;
        contentW = pw - side - 14;
        contentH = ph - 32 - 16;
        for (EditBox box : new EditBox[]{nameBox, ruleBox, commandBox}) {
            box.visible = false;
        }
        g.enableScissor(contentX, contentY, contentX + contentW, contentY + contentH);
        Ui ui = new Ui(g, this.font, mouseX, mouseY, hits, OPEN, accent, contentX, contentY,
                contentX + contentW - 8, contentY + contentH, contentY - scroll);
        DashboardPages.build(this, page, ui);
        g.disableScissor();

        contentHeight = ui.contentBottom() - (contentY - scroll);
        scroll = Math.max(0, Math.min(scroll, contentHeight - contentH));
        if (contentHeight > contentH) {
            int thumb = Math.max(14, contentH * contentH / contentHeight);
            int thumbY = contentY + (contentH - thumb) * scroll / (contentHeight - contentH);
            g.fill(contentX + contentW - 4, contentY, contentX + contentW - 1, contentY + contentH, UiTheme.argb(accent, 0x20));
            g.fill(contentX + contentW - 4, thumbY, contentX + contentW - 1, thumbY + thumb, UiTheme.argb(accent, 0xFF));
        }
        g.drawString(this.font, this.font.plainSubstrByWidth(
                "O Dashboard  ·  K Abbruch  ·  Mausrad scrollt  ·  Esc schließt", pw - 20),
                px + 10, py + ph - 12, UiTheme.MUTED, false);

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawBackground(GuiGraphics g, int px, int py, int pw, int ph, int accent, long now) {
        g.fillGradient(px, py, px + pw, py + ph, UiTheme.BG_TOP, UiTheme.BG_BOTTOM);
        for (int gx = px + 20; gx < px + pw; gx += 20) {
            g.fill(gx, py, gx + 1, py + ph, UiTheme.argb(accent, 0x0E));
        }
        for (int gy = py + 20; gy < py + ph; gy += 20) {
            g.fill(px, gy, px + pw, gy + 1, UiTheme.argb(accent, 0x0E));
        }
        // Wandernde Scanlinie
        int scan = py + (int) ((now / 25) % ph);
        g.fill(px, scan, px + pw, scan + 1, UiTheme.argb(accent, 0x34));
        g.fill(px, scan + 1, px + pw, scan + 3, UiTheme.argb(accent, 0x12));
        // Neon-Rahmen mit Eckklammern
        int line = UiTheme.argb(accent, 0x55);
        g.fill(px, py, px + pw, py + 1, line);
        g.fill(px, py + ph - 1, px + pw, py + ph, line);
        g.fill(px, py, px + 1, py + ph, line);
        g.fill(px + pw - 1, py, px + pw, py + ph, line);
        int c = UiTheme.argb(accent, 0xFF);
        int len = 14;
        g.fill(px, py, px + len, py + 2, c);
        g.fill(px, py, px + 2, py + len, c);
        g.fill(px + pw - len, py, px + pw, py + 2, c);
        g.fill(px + pw - 2, py, px + pw, py + len, c);
        g.fill(px, py + ph - 2, px + len, py + ph, c);
        g.fill(px, py + ph - len, px + 2, py + ph, c);
        g.fill(px + pw - len, py + ph - 2, px + pw, py + ph, c);
        g.fill(px + pw - 2, py + ph - len, px + pw, py + ph, c);
    }

    private void drawHeader(GuiGraphics g, int px, int py, int pw, int accent, long now) {
        g.drawString(this.font, Component.literal("N E X U S").withStyle(ChatFormatting.BOLD),
                px + 10, py + 6, UiTheme.argb(accent, 0xFF), false);
        g.drawString(this.font, "AI INVENTORY CORE  ·  v" + VERSION, px + 10, py + 17, UiTheme.MUTED, false);
        boolean busy = NexusShulkerRunner.running() || EnderChestOpener.running();
        int led = busy ? 0xFFC857 : 0x3CCB7F;
        int glow = (int) (0x30 + 0x50 * UiTheme.pulse(now, busy ? 600 : 2200));
        String state = busy ? "AKTIV" : "BEREIT";
        int tx = px + pw - 12 - this.font.width(state);
        g.fill(tx - 16, py + 9, tx - 4, py + 21, UiTheme.argb(led, glow));
        g.fill(tx - 13, py + 12, tx - 7, py + 18, UiTheme.argb(led, 0xFF));
        g.drawString(this.font, state, tx, py + 12, UiTheme.argb(led, 0xFF), false);
        g.fill(px + 8, py + 28, px + pw - 8, py + 29, UiTheme.argb(accent, 0x70));
    }

    private void drawSidebar(GuiGraphics g, int px, int py, int ph, int side, boolean slim, int accent,
                             int mouseX, int mouseY) {
        int x = px + 6;
        int w = side - 4;
        int y = py + 34;
        // Eintragshöhe passt sich der Fensterhöhe an, damit alle Module Platz haben
        int step = Math.max(15, Math.min(19, (ph - 70) / Page.values().length));
        int h = step - 1;
        for (Page p : Page.values()) {
            boolean selected = p == page;
            boolean hovered = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
            if (selected) {
                g.fill(x, y, x + w, y + h, UiTheme.argb(accent, 0x40));
                g.fill(x, y, x + 2, y + h, UiTheme.argb(accent, 0xFF));
            } else if (hovered) {
                g.fill(x, y, x + w, y + h, UiTheme.argb(accent, 0x20));
            }
            g.renderItem(icons[p.ordinal()], x + 5, y + (h - 16) / 2);
            if (!slim) {
                g.drawString(this.font, p.label(), x + 24, y + (h - 8) / 2, selected ? 0xFFFFFFFF : UiTheme.TEXT, false);
            }
            hits.add(new Ui.Hit(x, y, w, h, () -> switchTo(p), null));
            y += step;
        }
        // Einklappen der Seitenleiste
        int by = py + ph - 30;
        boolean hovered = mouseX >= x && mouseX < x + w && mouseY >= by && mouseY < by + 14;
        g.fill(x, by, x + w, by + 14, hovered ? UiTheme.argb(accent, 0x40) : UiTheme.CARD);
        g.drawCenteredString(this.font, slim ? "»" : "« einklappen", x + w / 2, by + 3, UiTheme.TEXT);
        hits.add(new Ui.Hit(x, by, w, 14, () -> collapsed = !collapsed, null));
    }

    // ---- Eingabe ----

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        if (event.button() != 0) {
            return false;
        }
        for (int i = hits.size() - 1; i >= 0; i--) {
            Ui.Hit hit = hits.get(i);
            if (hit.contains(event.x(), event.y())) {
                if (hit.clickX() != null) {
                    hit.clickX().accept((int) event.x());
                } else {
                    hit.action().run();
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX >= contentX && mouseX < contentX + contentW && mouseY >= contentY && mouseY < contentY + contentH) {
            scroll = Math.max(0, scroll - (int) Math.signum(scrollY) * 24);
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isConfirmation() && commandBox.isFocused() && commandBox.visible) {
            runCommand();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
