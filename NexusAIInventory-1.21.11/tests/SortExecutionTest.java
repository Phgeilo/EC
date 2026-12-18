package de.nexusai.inventory;

import de.nexusai.inventory.ClickPlanner.Step;
import de.nexusai.inventory.SortPlanner.Entry;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** Klickfolgen, Ausführung gegen einen simulierten Server, Profile, Konfiguration. */
public final class SortExecutionTest {
    private static final int BUNDLE = 7;

    public static void main(String[] args) throws IOException {
        SortPlannerTest.main(args);
        clickPlans();
        executor();
        profiles();
        ShulkerControllerTest.main(args);
        ConfigAndDetectorTest.main(args);
        LogicTest.main(args);
        System.out.println("Klickfolgen, Profile, Konfiguration: alle Tests bestanden");
    }

    private static List<Entry> random(Random random, int size, int filledPercent) {
        List<Entry> slots = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            int group = random.nextInt(8);
            int max = group == 0 || group == BUNDLE ? 1 : group == 1 ? 16 : group == 2 ? 99 : 64;
            slots.add(random.nextInt(100) >= filledPercent ? null
                    : new Entry(group, "item" + group, 1 + random.nextInt(max), max));
        }
        return slots;
    }

    private static Map<Integer, Integer> totals(List<Entry> slots, Entry cursor) {
        Map<Integer, Integer> totals = new HashMap<>();
        for (Entry e : slots) {
            if (e != null) {
                totals.merge(e.group(), e.count(), Integer::sum);
            }
        }
        if (cursor != null) {
            totals.merge(cursor.group(), cursor.count(), Integer::sum);
        }
        return totals;
    }

    private static void clickPlans() {
        Random random = new Random(7);
        int planned = 0;
        for (int run = 0; run < 30_000; run++) {
            int size = run % 2 == 0 ? 27 : 36;
            List<Entry> current = random(random, size, run % 3 == 0 ? 100 : random.nextInt(101));
            List<Entry> target = SortPlanner.plan(current).target();
            List<Step> steps;
            try {
                steps = ClickPlanner.plan(current, target, Set.of(BUNDLE));
            } catch (IllegalStateException e) {
                check(e.getMessage().startsWith("Bündel") && !current.contains(null), "Plan: " + e.getMessage());
                continue;
            }
            planned++;
            List<Entry> slots = current;
            Entry cursor = null;
            for (Step step : steps) {
                Entry there = slots.get(step.slot());
                check(cursor == null || there == null || (cursor.group() != BUNDLE && there.group() != BUNDLE),
                        "Bündel auf Item geklickt");
                check(totals(step.slots(), step.cursor()).equals(totals(current, null)), "Items verloren");
                slots = step.slots();
                cursor = step.cursor();
            }
            check(cursor == null && slots.equals(target), "Ziel nicht erreicht");
        }
        check(planned > 20_000, "zu wenige Pläne");
        List<Entry> oversized = List.of(new Entry(1, "a", 100, 64));
        try {
            ClickPlanner.plan(oversized, SortPlanner.plan(oversized).target(), Set.of());
            check(false, "übergroßer Stapel akzeptiert");
        } catch (IllegalStateException expected) {
            // gewollt
        }
    }

    /** Server, der Klicks selbst ausführt und einzelne ablehnen oder verändern kann. */
    private static final class FakeServer implements SortExecutor.Port {
        List<Entry> slots;
        Entry cursor;
        boolean open = true;
        int clicks;
        int rejectClick = -1;

        FakeServer(List<Entry> start) {
            slots = new ArrayList<>(start);
        }

        public boolean stillOpen() {
            return open;
        }

        public List<Entry> slots() {
            return slots;
        }

        public Entry cursor() {
            return cursor;
        }

        public void click(int slot) {
            check(open, "Klick bei geschlossenem Inventar");
            if (++clicks == rejectClick) {
                return;
            }
            Entry there = slots.get(slot);
            if (cursor == null) {
                cursor = there;
                slots.set(slot, null);
            } else if (there != null && there.group() == cursor.group()) {
                int moved = Math.min(cursor.count(), there.maxCount() - there.count());
                slots.set(slot, new Entry(there.group(), there.sortKey(), there.count() + moved, there.maxCount()));
                cursor = moved == cursor.count() ? null
                        : new Entry(cursor.group(), cursor.sortKey(), cursor.count() - moved, cursor.maxCount());
            } else {
                slots.set(slot, cursor);
                cursor = there;
            }
        }
    }

    private static SortExecutor executor(FakeServer server) {
        List<Entry> start = new ArrayList<>(server.slots);
        List<Step> steps = ClickPlanner.plan(start, SortPlanner.plan(start).target(), Set.of());
        return new SortExecutor(server, start, steps, 2);
    }

    private static void run(SortExecutor executor) {
        for (int i = 0; i < 100_000 && executor.state() == SortExecutor.State.RUNNING; i++) {
            executor.tick();
        }
    }

    private static void executor() {
        List<Entry> chest = Arrays.asList(new Entry(3, "c", 40, 64), new Entry(1, "a", 5, 16), null,
                new Entry(3, "c", 40, 64), new Entry(2, "b", 1, 99));
        Map<Integer, Integer> before = totals(chest, null);

        FakeServer server = new FakeServer(chest);
        SortExecutor ok = executor(server);
        run(ok);
        check(ok.state() == SortExecutor.State.DONE
                && server.slots.equals(SortPlanner.plan(chest).target()), "Erfolg");
        check(server.clicks == ok.clicksTotal(), "Klickzahl");

        // Jeder einzelne Klick wird einmal abgelehnt
        for (int reject = 1; reject <= ok.clicksTotal(); reject++) {
            FakeServer refusing = new FakeServer(chest);
            refusing.rejectClick = reject;
            SortExecutor failed = executor(refusing);
            run(failed);
            check(failed.state() == SortExecutor.State.FAILED, "Ablehnung nicht erkannt");
            check(refusing.clicks <= reject + 1, "nach Ablehnung weitergeklickt");
            check(totals(refusing.slots, refusing.cursor).equals(before) && refusing.cursor == null, "Verlust");
        }

        // Geordneter und sofortiger Abbruch nach jeder Anzahl Ticks: Mauszeiger ist leer
        for (int ticks = 0; ticks < 40; ticks++) {
            for (boolean immediately : new boolean[]{false, true}) {
                FakeServer s = new FakeServer(chest);
                SortExecutor e = executor(s);
                for (int i = 0; i < ticks; i++) {
                    e.tick();
                }
                if (immediately) {
                    e.abortNow();
                } else {
                    e.requestCancel();
                    run(e);
                }
                check(e.state() != SortExecutor.State.RUNNING && s.cursor == null, "Abbruch");
                check(totals(s.slots, null).equals(before), "Verlust bei Abbruch");
            }
        }

        // Fremde Änderung vor dem Start: kein einziger Klick
        FakeServer changed = new FakeServer(chest);
        SortExecutor stale = executor(changed);
        changed.slots.set(2, new Entry(4, "d", 1, 64));
        run(stale);
        check(stale.state() == SortExecutor.State.FAILED && changed.clicks == 0, "veraltete Vorschau");

        FakeServer closed = new FakeServer(chest);
        SortExecutor gone = executor(closed);
        closed.open = false;
        run(gone);
        check(gone.state() == SortExecutor.State.FAILED && closed.clicks == 0, "geschlossen");
    }

    private static void profiles() throws IOException {
        check(ItemCategory.of("minecraft:netherite_pickaxe", false, false) == ItemCategory.TOOLS, "Spitzhacke");
        check(ItemCategory.of("minecraft:ender_chest", false, true) == ItemCategory.PVP, "Endertruhe");
        check(ItemCategory.of("minecraft:red_shulker_box", false, true) == ItemCategory.STORAGE, "Shulker");
        check(ItemCategory.of("minecraft:bread", true, false) == ItemCategory.FOOD, "Brot");
        check(ItemCategory.of("minecraft:stone", false, true) == ItemCategory.BLOCKS, "Stein");
        for (SortProfile profile : SortProfile.values()) {
            if (profile != SortProfile.CUSTOM) {
                check(profile.order(List.of()).size() == ItemCategory.values().length, "Profil unvollständig");
            }
        }
        List<String> order = SortProfile.parseOrder("Minecraft:Bread, tools ,FOOD");
        check(Collections.indexOfSubList(order, List.of("minecraft:bread", "TOOLS", "FOOD")) == 0, "parse");
        check(SortProfile.rank(order, "minecraft:bread", ItemCategory.FOOD) == 0, "Item vor Kategorie");

        Path file = Files.createTempFile("nexus", ".properties");
        Files.delete(file);
        NexusConfig config = new NexusConfig(file);
        config.setProfile(SortProfile.MINING);
        check(new NexusConfig(file).profile() == SortProfile.MINING, "speichern");
        Files.writeString(file, "profile=NOPE\n");
        check(!new NexusConfig(file).error().isEmpty(), "Fehlermeldung");
        Files.delete(file);
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new AssertionError(message);
        }
    }
}
