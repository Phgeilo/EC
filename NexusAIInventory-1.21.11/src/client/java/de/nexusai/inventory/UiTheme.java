package de.nexusai.inventory;

/** Farben des Dashboards. Reines Java; Farben als ARGB-Ganzzahlen. */
public final class UiTheme {
    public enum Accent {
        CYAN("Cyan", 0x35C9FF), VIOLET("Violett", 0xB07CFF), LIME("Limette", 0x7CFF6B), AMBER("Bernstein", 0xFFB347);

        private final String label;
        private final int rgb;

        Accent(String label, int rgb) {
            this.label = label;
            this.rgb = rgb;
        }

        public String label() {
            return label;
        }

        public int rgb() {
            return rgb;
        }

        public static Accent byName(String name) {
            for (Accent accent : values()) {
                if (accent.name().equalsIgnoreCase(name) || accent.label.equalsIgnoreCase(name)) {
                    return accent;
                }
            }
            return CYAN;
        }
    }

    public static final int BG_TOP = 0xF2040A16;
    public static final int BG_BOTTOM = 0xF2091A33;
    public static final int CARD = 0xC0101C34;
    public static final int CARD_HOVER = 0xE0182A4A;
    public static final int TEXT = 0xFFE7EDF5;
    public static final int MUTED = 0xFF8FA3BF;
    public static final int OK = 0xFF3CCB7F;
    public static final int WARN = 0xFFFFC857;
    public static final int BAD = 0xFFFF5C6C;

    private UiTheme() {
    }

    public static int argb(int rgb, int alpha) {
        return (alpha & 0xFF) << 24 | (rgb & 0xFFFFFF);
    }

    /** Sanftes Pulsieren zwischen 0.0 und 1.0. */
    public static double pulse(long millis, int periodMillis) {
        return 0.5 + 0.5 * Math.sin(millis * 2 * Math.PI / periodMillis);
    }
}
