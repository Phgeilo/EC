package de.nexusai.inventory;

import java.util.List;
import java.util.Locale;

/**
 * Entscheidet, ob ein Kistenfenster eine Endertruhe ist. Der Client sieht nur Titel und Slot-Anzahl;
 * deshalb zählt auch ein Rechtsklick auf einen Endertruhen-Block unmittelbar vor dem Öffnen.
 * Reines Java ohne Minecraft-Klassen.
 */
public final class EnderChestDetector {
    public static final long CLICK_WINDOW_MILLIS = 3000;

    public record Verdict(boolean enderChest, String reason) {
    }

    private EnderChestDetector() {
    }

    /**
     * @param titleKey Übersetzungsschlüssel des Titels oder ""
     * @param millisSinceClick Zeit seit dem letzten Rechtsklick auf eine Endertruhe, negativ = keiner
     * @param keywords Titel-Stichwörter aus der Konfiguration (nur Teile des Titels, Groß-/Kleinschreibung egal)
     */
    public static Verdict detect(boolean chestMenu, int slots, String titleKey, String titleText,
                                 long millisSinceClick, List<String> keywords) {
        if (!chestMenu || slots < 9 || slots > 54 || slots % 9 != 0) {
            return new Verdict(false, "kein Kistenfenster mit 9 bis 54 Slots");
        }
        if ("container.enderchest".equals(titleKey)) {
            return new Verdict(true, "Standardtitel");
        }
        if (millisSinceClick >= 0 && millisSinceClick <= CLICK_WINDOW_MILLIS) {
            return new Verdict(true, "Rechtsklick auf Endertruhe");
        }
        String lower = titleText.toLowerCase(Locale.ROOT);
        for (String keyword : keywords) {
            String word = keyword.trim().toLowerCase(Locale.ROOT);
            if (!word.isEmpty() && lower.contains(word)) {
                return new Verdict(true, "Titel enthält '" + word + "'");
            }
        }
        return new Verdict(false, "weder Titel noch Rechtsklick passen");
    }
}
