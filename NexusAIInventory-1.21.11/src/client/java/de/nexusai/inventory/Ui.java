package de.nexusai.inventory;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Set;
import java.util.function.IntConsumer;

/**
 * Kleines Zeichen-Gerüst für das Dashboard. Jede Seite beschreibt ihren Inhalt Zeile für Zeile; die Elemente
 * zeichnen sich selbst und merken sich ihre Klickflächen. Geklickt wird mit den Flächen des letzten Bildes.
 */
final class Ui {
    private static final int ROW = 20;

    /** Klickfläche; bei Schiebereglern erfährt die Aktion die Mausposition. */
    record Hit(int x, int y, int w, int h, Runnable action, IntConsumer clickX) {
        boolean contains(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    private final GuiGraphics g;
    private final Font font;
    private final int mouseX;
    private final int mouseY;
    private final List<Hit> hits;
    private final Set<String> open;
    private final int accent;
    private final int top;
    private final int bottom;
    private final int right;
    private int left;
    private int y;

    Ui(GuiGraphics g, Font font, int mouseX, int mouseY, List<Hit> hits, Set<String> open, int accentRgb,
       int left, int top, int right, int bottom, int startY) {
        this.g = g;
        this.font = font;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.hits = hits;
        this.open = open;
        this.accent = accentRgb;
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
        this.y = startY;
    }

    int contentBottom() {
        return y;
    }

    int accent() {
        return UiTheme.argb(accent, 0xFF);
    }

    private int accent(int alpha) {
        return UiTheme.argb(accent, alpha);
    }

    private boolean inView(int height) {
        return y + height > top && y < bottom;
    }

    private boolean hover(int x, int yy, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= Math.max(yy, top) && mouseY < Math.min(yy + h, bottom)
                && mouseY >= yy && mouseY < yy + h;
    }

    /** Klickfläche auf den sichtbaren Teil beschneiden. */
    private void hit(int x, int yy, int w, int h, Runnable action, IntConsumer clickX) {
        int y1 = Math.max(yy, top);
        int y2 = Math.min(yy + h, bottom);
        if (y2 > y1) {
            hits.add(new Hit(x, y1, w, y2 - y1, action, clickX));
        }
    }

    private void frame(int x, int yy, int w, int h, int color) {
        g.fill(x, yy, x + w, yy + 1, color);
        g.fill(x, yy + h - 1, x + w, yy + h, color);
        g.fill(x, yy, x + 1, yy + h, color);
        g.fill(x + w - 1, yy, x + w, yy + h, color);
    }

    // ---- Texte ----

    void gap(int height) {
        y += height;
    }

    void heading(String text) {
        if (inView(18)) {
            g.drawString(font, Component.literal(text).withStyle(ChatFormatting.BOLD), left, y + 2, accent(), false);
            g.fill(left, y + 13, right, y + 14, accent(0x90));
        }
        y += 18;
    }

    void text(String text, int color) {
        String rest = text;
        int width = right - left - 2;
        while (!rest.isEmpty()) {
            String part = font.plainSubstrByWidth(rest, width);
            if (part.isEmpty()) {
                break;
            }
            if (inView(10)) {
                g.drawString(font, part, left, y, color, false);
            }
            y += 10;
            rest = rest.substring(part.length()).trim();
        }
        y += 2;
    }

    // ---- Bereiche ----

    /** Ausklappbarer Bereich. Der Zustand bleibt gespeichert. */
    void section(String id, String title, Runnable body) {
        boolean isOpen = open.contains(id);
        int width = right - left;
        if (inView(ROW)) {
            boolean hovered = hover(left, y, width, ROW);
            g.fill(left, y, right, y + ROW, hovered ? UiTheme.CARD_HOVER : UiTheme.CARD);
            g.fill(left, y, left + 2, y + ROW, accent());
            g.drawString(font, (isOpen ? "▼ " : "▶ ") + title, left + 8, y + 6, hovered ? accent() : UiTheme.TEXT, false);
            hit(left, y, width, ROW, () -> {
                if (!open.remove(id)) {
                    open.add(id);
                }
            }, null);
        }
        y += ROW + 2;
        if (isOpen) {
            int saved = left;
            left += 8;
            body.run();
            left = saved;
            y += 4;
        }
    }

    // ---- Bedienelemente ----

    private void buttonAt(int x, int width, String label, boolean enabled, Runnable action) {
        if (inView(ROW)) {
            boolean hovered = enabled && hover(x, y, width, ROW);
            g.fill(x, y, x + width, y + ROW, hovered ? accent(0x55) : UiTheme.CARD);
            frame(x, y, width, ROW, enabled ? accent(hovered ? 0xFF : 0x88) : UiTheme.argb(0x8FA3BF, 0x40));
            g.drawCenteredString(font, font.plainSubstrByWidth(label, width - 6), x + width / 2, y + 6,
                    enabled ? (hovered ? 0xFFFFFFFF : UiTheme.TEXT) : UiTheme.MUTED);
            if (enabled) {
                hit(x, y, width, ROW, action, null);
            }
        }
    }

    void button(String label, boolean enabled, Runnable action) {
        buttonAt(left, right - left, label, enabled, action);
        y += ROW + 3;
    }

    void buttons(String first, Runnable firstAction, String second, Runnable secondAction) {
        int half = (right - left - 4) / 2;
        buttonAt(left, half, first, true, firstAction);
        buttonAt(left + half + 4, right - left - half - 4, second, true, secondAction);
        y += ROW + 3;
    }

    void toggle(String label, boolean on, Runnable action) {
        int width = right - left;
        if (inView(ROW)) {
            boolean hovered = hover(left, y, width, ROW);
            g.fill(left, y, right, y + ROW, hovered ? UiTheme.CARD_HOVER : UiTheme.CARD);
            g.drawString(font, label, left + 6, y + 6, UiTheme.TEXT, false);
            int tx = right - 34;
            g.fill(tx, y + 4, tx + 28, y + 16, on ? accent(0xA0) : 0xFF1D2B45);
            frame(tx, y + 4, 28, 12, on ? accent() : UiTheme.argb(0x8FA3BF, 0x80));
            g.fill(on ? tx + 17 : tx + 1, y + 5, on ? tx + 27 : tx + 11, y + 15, on ? 0xFFFFFFFF : UiTheme.MUTED);
            hit(left, y, width, ROW, action, null);
        }
        y += ROW + 3;
    }

    /** Auswahl-Leiste; selected = -1 markiert nichts. */
    void choice(String label, String[] options, int selected, IntConsumer pick) {
        if (inView(11)) {
            g.drawString(font, label, left, y, UiTheme.MUTED, false);
        }
        y += 11;
        int width = right - left;
        for (int i = 0; i < options.length; i++) {
            int x0 = left + width * i / options.length;
            int x1 = left + width * (i + 1) / options.length;
            if (inView(ROW)) {
                boolean hovered = hover(x0, y, x1 - x0, ROW);
                boolean chosen = i == selected;
                g.fill(x0, y, x1 - 1, y + ROW, chosen ? accent(0x70) : hovered ? accent(0x30) : UiTheme.CARD);
                frame(x0, y, x1 - x0 - 1, ROW, chosen ? accent() : accent(0x50));
                g.drawCenteredString(font, options[i], (x0 + x1) / 2, y + 6, chosen ? 0xFFFFFFFF : UiTheme.TEXT);
                int index = i;
                hit(x0, y, x1 - x0, ROW, () -> pick.accept(index), null);
            }
        }
        y += ROW + 3;
    }

    void slider(String label, String valueText, int min, int max, int value, IntConsumer change) {
        if (inView(11)) {
            g.drawString(font, label, left, y, UiTheme.MUTED, false);
            g.drawString(font, valueText, right - font.width(valueText), y, accent(), false);
        }
        y += 11;
        int barX = left + 20;
        int barW = right - left - 40;
        if (inView(ROW)) {
            buttonAt(left, 16, "-", true, () -> change.accept(Math.max(min, value - 1)));
            buttonAt(right - 16, 16, "+", true, () -> change.accept(Math.min(max, value + 1)));
            g.fill(barX, y + 8, barX + barW, y + 12, UiTheme.CARD);
            int knob = barX + (int) Math.round((value - min) / (double) (max - min) * barW);
            g.fill(barX, y + 8, knob, y + 12, accent(0xC0));
            g.fill(knob - 2, y + 3, knob + 2, y + 17, 0xFFFFFFFF);
            hit(barX - 2, y, barW + 4, ROW, null, px -> change.accept(Math.max(min, Math.min(max,
                    min + (int) Math.round((px - barX) / (double) barW * (max - min))))));
        }
        y += ROW + 3;
    }

    /** Zwei Kennzahlen nebeneinander. */
    void stats(String firstLabel, String firstValue, int firstColor, String secondLabel, String secondValue,
               int secondColor) {
        int half = (right - left - 4) / 2;
        card(left, half, firstLabel, firstValue, firstColor);
        card(left + half + 4, right - left - half - 4, secondLabel, secondValue, secondColor);
        y += 32;
    }

    private void card(int x, int width, String label, String value, int color) {
        if (inView(28)) {
            g.fill(x, y, x + width, y + 28, UiTheme.CARD);
            g.fill(x, y, x + 2, y + 28, accent(0xC0));
            g.drawString(font, font.plainSubstrByWidth(label, width - 10), x + 6, y + 4, UiTheme.MUTED, false);
            g.drawString(font, font.plainSubstrByWidth(value, width - 10), x + 6, y + 16, color, false);
        }
    }

    /** Zeile einer Liste: links wählen, rechts optional eine zweite Aktion. */
    void listRow(String label, boolean selected, String actionLabel, Runnable select, Runnable action) {
        int width = right - left;
        int selectWidth = actionLabel == null ? width : width - 84;
        if (inView(ROW)) {
            boolean hovered = hover(left, y, selectWidth, ROW);
            g.fill(left, y, left + selectWidth, y + ROW, selected ? accent(0x40) : hovered ? UiTheme.CARD_HOVER : UiTheme.CARD);
            if (selected) {
                g.fill(left, y, left + 2, y + ROW, accent());
            }
            g.drawString(font, font.plainSubstrByWidth((selected ? "● " : "○ ") + label, selectWidth - 12), left + 8, y + 6,
                    selected ? 0xFFFFFFFF : UiTheme.TEXT, false);
            hit(left, y, selectWidth, ROW, select, null);
        }
        if (actionLabel != null) {
            buttonAt(right - 80, 80, actionLabel, true, action);
        }
        y += ROW + 3;
    }

    /** Eine Regel im Editor: Pfeile, Beschreibung, "Ende"-Schalter und Entfernen. */
    void ruleRow(String label, boolean back, boolean canUp, boolean canDown, Runnable up, Runnable down,
                 Runnable toggleBack, Runnable remove) {
        int width = right - left;
        if (inView(ROW)) {
            g.fill(left + 40, y, right - 42, y + ROW, UiTheme.CARD);
            g.drawString(font, font.plainSubstrByWidth(label, width - 100), left + 44, y + 6,
                    back ? UiTheme.WARN : UiTheme.TEXT, false);
        }
        buttonAt(left, 18, "▲", canUp, up);
        buttonAt(left + 20, 18, "▼", canDown, down);
        buttonAt(right - 40, 18, back ? "E" : "-", true, toggleBack);
        buttonAt(right - 20, 20, "×", true, remove);
        y += ROW + 3;
    }

    /** Auswahl-Plättchen, die bei Platzmangel in die nächste Zeile umbrechen. */
    void chips(List<String> labels, IntConsumer pick) {
        int x = left;
        int rowY = y;
        for (int i = 0; i < labels.size(); i++) {
            int width = font.width(labels.get(i)) + 12;
            if (x + width > right) {
                x = left;
                rowY += 22;
            }
            int saved = y;
            y = rowY;
            if (inView(18)) {
                boolean hovered = hover(x, rowY, width, 18);
                g.fill(x, rowY, x + width, rowY + 18, hovered ? accent(0x55) : UiTheme.CARD);
                frame(x, rowY, width, 18, accent(hovered ? 0xFF : 0x70));
                g.drawString(font, labels.get(i), x + 6, rowY + 5, UiTheme.TEXT, false);
                int index = i;
                hit(x, rowY, width, 18, () -> pick.accept(index), null);
            }
            y = saved;
            x += width + 4;
        }
        y = rowY + 22;
    }

    /** Texteingabe: sichtbar nur, wenn sie ganz im Fenster liegt. */
    void field(EditBox box) {
        boolean visible = y >= top && y + ROW <= bottom;
        box.visible = visible;
        if (visible) {
            box.setX(left + 1);
            box.setY(y + 1);
            box.setWidth(right - left - 2);
            frame(left - 1, y - 1, right - left + 2, ROW + 2, accent(0x90));
        }
        y += ROW + 4;
    }

    void bar(double fraction, String label) {
        if (inView(14)) {
            g.fill(left, y, right, y + 12, UiTheme.CARD);
            g.fill(left, y, left + (int) ((right - left) * Math.max(0, Math.min(1, fraction))), y + 12, accent(0x90));
            g.drawCenteredString(font, label, (left + right) / 2, y + 2, 0xFFFFFFFF);
        }
        y += 16;
    }
}
