package de.nexusai.inventory;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Die letzten Vorgänge dieser Spielsitzung (nur im Speicher). */
public final class NexusHistory {
    private static final int MAX = 30;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final List<Entry> ENTRIES = new ArrayList<>();

    public record Entry(long timeMillis, String title, String detail) {
        public String time() {
            return TIME.format(Instant.ofEpochMilli(timeMillis).atZone(ZoneId.systemDefault()));
        }
    }

    private NexusHistory() {
    }

    public static synchronized void add(String title, String detail) {
        add(System.currentTimeMillis(), title, detail);
    }

    static synchronized void add(long time, String title, String detail) {
        ENTRIES.add(0, new Entry(time, title, detail));
        while (ENTRIES.size() > MAX) {
            ENTRIES.remove(ENTRIES.size() - 1);
        }
    }

    /** Neueste zuerst. */
    public static synchronized List<Entry> entries() {
        return new ArrayList<>(ENTRIES);
    }

    public static synchronized void clear() {
        ENTRIES.clear();
    }
}
