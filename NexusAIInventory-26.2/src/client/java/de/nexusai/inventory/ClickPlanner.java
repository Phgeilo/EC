package de.nexusai.inventory;

import de.nexusai.inventory.SortPlanner.Entry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Übersetzt ein Sortierziel in einzelne Linksklicks (PICKUP, Maustaste 0) auf Slots.
 * Es gibt weder Klicks außerhalb des Fensters noch Wurf-Aktionen. Reines Java.
 */
public final class ClickPlanner {
    /** Ein Klick und der Zustand, den er erzeugen muss. */
    public record Step(int slot, List<Entry> slots, Entry cursor) {
    }

    private final List<Entry> slots;
    private final Set<Integer> bundles;
    private final List<Step> steps = new ArrayList<>();
    private Entry cursor;

    private ClickPlanner(List<Entry> current, Set<Integer> bundles) {
        this.slots = new ArrayList<>(current);
        this.bundles = bundles;
    }

    /**
     * @param bundles Gruppen, die Bündel sind: sie werden nie auf ein anderes Item geklickt
     * @throws IllegalStateException wenn nicht sicher sortiert werden kann (Text ist für den Spieler)
     */
    public static List<Step> plan(List<Entry> current, List<Entry> target, Set<Integer> bundles) {
        if (current.stream().anyMatch(e -> e != null && e.count() > e.maxCount())) {
            throw new IllegalStateException("Übergroße Stapel: nicht sicher sortierbar.");
        }
        ClickPlanner planner = new ClickPlanner(current, bundles);
        planner.mergePartials();
        planner.arrange(target);
        if (planner.cursor != null || !planner.slots.equals(target)) {
            throw new IllegalStateException("Interner Planungsfehler: es wird nichts verschoben.");
        }
        return Collections.unmodifiableList(planner.steps);
    }

    private void mergePartials() {
        for (int into = 0; into < slots.size(); into++) {
            for (int from = slots.size() - 1; from > into && partial(into); from--) {
                if (partial(from) && slots.get(from).group() == slots.get(into).group()) {
                    click(from);
                    click(into);
                    if (cursor != null) {
                        click(from);
                    }
                }
            }
        }
    }

    private void arrange(List<Entry> target) {
        for (int to = 0; to < slots.size(); to++) {
            Entry want = target.get(to);
            if (want == null || want.equals(slots.get(to))) {
                continue;
            }
            int from = to + 1;
            while (from < slots.size()
                    && !(want.equals(slots.get(from)) && !Objects.equals(slots.get(from), target.get(from)))) {
                from++;
            }
            if (from == slots.size()) {
                throw new IllegalStateException("Interner Planungsfehler: es wird nichts verschoben.");
            }
            Entry there = slots.get(to);
            if (there != null && (bundles.contains(there.group()) || bundles.contains(want.group()))) {
                int empty = slots.indexOf(null);
                if (empty < 0) {
                    throw new IllegalStateException("Bündel in vollem Bereich: bitte einen Slot freimachen.");
                }
                click(to);
                click(empty);
            }
            click(from);
            click(to);
            if (cursor != null) {
                click(from);
            }
        }
    }

    private boolean partial(int slot) {
        Entry entry = slots.get(slot);
        return entry != null && entry.count() < entry.maxCount();
    }

    /** Bildet den Linksklick von Minecraft für normale Items nach. */
    private void click(int slot) {
        Entry there = slots.get(slot);
        if (cursor == null) {
            cursor = there;
            slots.set(slot, null);
        } else if (there == null) {
            slots.set(slot, cursor);
            cursor = null;
        } else if (there.group() == cursor.group()) {
            int moved = Math.min(cursor.count(), there.maxCount() - there.count());
            slots.set(slot, withCount(there, there.count() + moved));
            cursor = moved == cursor.count() ? null : withCount(cursor, cursor.count() - moved);
        } else {
            slots.set(slot, cursor);
            cursor = there;
        }
        steps.add(new Step(slot, Collections.unmodifiableList(new ArrayList<>(slots)), cursor));
    }

    private static Entry withCount(Entry entry, int count) {
        return new Entry(entry.group(), entry.sortKey(), count, entry.maxCount());
    }
}
