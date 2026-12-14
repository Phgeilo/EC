package de.nexusai.inventory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Berechnet eine Sortiervorschau. Reines Java ohne Minecraft-Klassen und ohne Seiteneffekte:
 * Hier wird nichts angeklickt, verschoben oder gelöscht.
 */
public final class SortPlanner {
    /** Ein belegter Slot. Gleiche group = gleiches Item mit gleichen Komponenten. Leere Slots sind null. */
    public record Entry(int group, String sortKey, int count, int maxCount) {
    }

    /** Geplante Umlagerung von count Items. Slots sind 0-basiert. */
    public record Move(int from, int to, int count) {
    }

    public record Plan(List<Entry> target, List<Move> moves) {
    }

    private SortPlanner() {
    }

    public static Plan plan(List<Entry> current) {
        int size = current.size();
        Map<Integer, List<Entry>> groups = new LinkedHashMap<>();
        for (Entry entry : current) {
            if (entry != null) {
                groups.computeIfAbsent(entry.group(), key -> new ArrayList<>()).add(entry);
            }
        }
        List<List<Entry>> ordered = new ArrayList<>(groups.values());
        // Stabile Sortierung: bei gleichem Schlüssel bleibt die bisherige Reihenfolge
        ordered.sort(Comparator.comparing(group -> group.get(0).sortKey()));

        List<Entry> target = new ArrayList<>(Collections.nCopies(size, (Entry) null));
        int next = 0;
        for (List<Entry> stacks : ordered) {
            Entry first = stacks.get(0);
            if (stacks.stream().anyMatch(e -> e.count() > e.maxCount())) {
                // Übergroße Stapel (z. B. von Server-Plugins) nicht aufteilen, sonst reichen die Slots evtl. nicht
                List<Entry> bySize = new ArrayList<>(stacks);
                bySize.sort(Comparator.comparingInt(Entry::count).reversed());
                for (Entry entry : bySize) {
                    target.set(next++, entry);
                }
            } else {
                int total = stacks.stream().mapToInt(Entry::count).sum();
                while (total > 0) {
                    int amount = Math.min(total, first.maxCount());
                    target.set(next++, new Entry(first.group(), first.sortKey(), amount, first.maxCount()));
                    total -= amount;
                }
            }
        }
        return new Plan(Collections.unmodifiableList(target), moves(current, target));
    }

    private static List<Move> moves(List<Entry> current, List<Entry> target) {
        int size = current.size();
        int[] surplus = new int[size];
        int[] missing = new int[size];
        for (int i = 0; i < size; i++) {
            Entry have = current.get(i);
            Entry want = target.get(i);
            surplus[i] = have == null ? 0 : have.count();
            missing[i] = want == null ? 0 : want.count();
            // Was schon richtig liegt, bleibt liegen
            if (have != null && want != null && have.group() == want.group()) {
                int stays = Math.min(surplus[i], missing[i]);
                surplus[i] -= stays;
                missing[i] -= stays;
            }
        }
        List<Move> moves = new ArrayList<>();
        for (int to = 0; to < size; to++) {
            for (int from = 0; from < size && missing[to] > 0; from++) {
                if (surplus[from] > 0 && current.get(from).group() == target.get(to).group()) {
                    int amount = Math.min(surplus[from], missing[to]);
                    moves.add(new Move(from, to, amount));
                    surplus[from] -= amount;
                    missing[to] -= amount;
                }
            }
        }
        return Collections.unmodifiableList(moves);
    }
}
