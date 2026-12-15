package de.nexusai.inventory;

import de.nexusai.inventory.SortPlanner.Entry;
import de.nexusai.inventory.SortPlanner.Move;
import de.nexusai.inventory.SortPlanner.Plan;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** Test ohne Abhängigkeiten. Aufruf siehe README. */
public final class SortPlannerTest {
    public static void main(String[] args) {
        // Zusammenlegen und Sortieren
        List<Entry> chest = new ArrayList<>(Arrays.asList(
                new Entry(0, "minecraft:stone", 40, 64), null,
                new Entry(1, "minecraft:apple", 5, 64), new Entry(0, "minecraft:stone", 40, 64)));
        Plan plan = SortPlanner.plan(chest);
        check(plan.target().equals(Arrays.asList(new Entry(1, "minecraft:apple", 5, 64),
                new Entry(0, "minecraft:stone", 64, 64), new Entry(0, "minecraft:stone", 16, 64), null)), "merge");
        verify(chest, plan);

        // Leere Kiste
        check(SortPlanner.plan(Arrays.asList(null, null)).moves().isEmpty(), "leer");

        // Zufällige Kisten inklusive übergroßer Stapel
        Random random = new Random(42);
        for (int run = 0; run < 20_000; run++) {
            List<Entry> slots = new ArrayList<>();
            for (int i = 0; i < 27; i++) {
                int group = random.nextInt(8);
                int max = group == 0 ? 1 : group == 1 ? 16 : 64;
                int count = 1 + random.nextInt(run % 10 == 0 ? max * 2 : max);
                // Gruppen 6 und 7: gleicher Schlüssel, aber verschiedene Komponenten
                slots.add(random.nextInt(3) == 0 ? null : new Entry(group, "item" + Math.min(group, 6), count, max));
            }
            verify(slots, SortPlanner.plan(slots));
        }
        System.out.println("SortPlanner: alle Tests bestanden");
    }

    private static void verify(List<Entry> current, Plan plan) {
        // Schritte auf Mengen anwenden: Ergebnis muss exakt dem Ziel entsprechen (nichts geht verloren)
        int size = current.size();
        int[][] counts = new int[size][16];
        for (int i = 0; i < size; i++) {
            if (current.get(i) != null) {
                counts[i][current.get(i).group()] += current.get(i).count();
            }
        }
        for (Move move : plan.moves()) {
            int group = current.get(move.from()).group();
            check(move.count() > 0 && move.from() != move.to(), "ungültiger Schritt");
            counts[move.from()][group] -= move.count();
            counts[move.to()][group] += move.count();
        }
        for (int i = 0; i < size; i++) {
            for (int group = 0; group < 16; group++) {
                Entry want = plan.target().get(i);
                check(counts[i][group] == (want != null && want.group() == group ? want.count() : 0), "Menge");
            }
        }
        // Eine bereits sortierte Kiste darf keine Schritte mehr erzeugen
        check(SortPlanner.plan(plan.target()).moves().isEmpty(), "nicht stabil");
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new AssertionError(message);
        }
    }
}
