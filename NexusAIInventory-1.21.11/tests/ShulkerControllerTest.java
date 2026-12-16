package de.nexusai.inventory;

import de.nexusai.inventory.ShulkerPort.Action;
import de.nexusai.inventory.ShulkerPort.Area;
import de.nexusai.inventory.ShulkerPort.Block;
import de.nexusai.inventory.ShulkerPort.ChestShulker;
import de.nexusai.inventory.ShulkerPort.Spot;
import de.nexusai.inventory.ShulkerPort.View;
import de.nexusai.inventory.SortPlanner.Entry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Phasen 1-6 gegen eine simulierte Welt mit Verzögerung und Ablehnungen. */
public final class ShulkerControllerTest {
    static final class Box {
        final int id;
        final List<Entry> inside;

        Box(int id, List<Entry> inside) {
            this.id = id;
            this.inside = inside;
        }

        Entry entry() {
            return new Entry(1000 + id, "shulker", 1, 1);
        }
    }

    /** Simulierter Server: Aktionen wirken erst nach "lag" Ticks, einzelne werden abgelehnt. */
    static final class World implements ShulkerPort {
        final Box[] chest = new Box[27];
        final Box[] inv = new Box[36];
        Box cursor;
        Box placed;
        Box ground;
        Box open;
        View view = View.ENDER_CHEST;
        int selected;
        int lag;
        long now;
        int breakCalls;
        int clickCounter;
        int restoreBreaks;
        int rejectClick = -1;
        int sortClickCounter;
        int rejectSortClick = -1;
        boolean rejectPlace;
        boolean rejectOpen;
        boolean rejectOpenChest;
        boolean dropLost;
        boolean noPlacement;
        String hazard;
        final List<Object[]> pending = new ArrayList<>();
        final List<ChestShulker> unused = new ArrayList<>();

        void later(Runnable action) {
            pending.add(new Object[]{now + lag, action});
        }

        void tick() {
            now++;
            for (Object[] item : new ArrayList<>(pending)) {
                if ((long) item[0] <= now) {
                    pending.remove(item);
                    ((Runnable) item[1]).run();
                }
            }
        }

        public View view() {
            return view;
        }

        public String hazard() {
            return hazard;
        }

        public String locateChest() {
            return null;
        }

        public List<ChestShulker> chestShulkers() {
            List<ChestShulker> list = new ArrayList<>();
            for (int i = 0; i < chest.length; i++) {
                if (chest[i] != null) {
                    list.add(new ChestShulker(i, ShulkerPort.totals(chest[i].inside),
                            !SortPlanner.plan(chest[i].inside).moves().isEmpty()));
                }
            }
            return list;
        }

        public int freeHotbarSlot() {
            for (int i = 0; i < 9; i++) {
                if (inv[i] == null) {
                    return i;
                }
            }
            return -1;
        }

        public int freeChestSlot() {
            for (int i = 0; i < chest.length; i++) {
                if (chest[i] == null) {
                    return i;
                }
            }
            return -1;
        }

        public int selectedHotbar() {
            return selected;
        }

        public void selectHotbar(int index) {
            selected = index;
        }

        public boolean mainHandHoldsShulker() {
            return inv[selected] != null;
        }

        public String findPlacement() {
            return noPlacement ? "Kein freier Platz neben dir." : null;
        }

        public Block placedBlock() {
            return placed != null ? Block.SHULKER : Block.AIR;
        }

        public void aim(Action action) {
        }

        public void act(Action action) {
            switch (action) {
                case PLACE -> {
                    Box held = inv[selected];
                    if (held != null && !rejectPlace && placed == null) {
                        inv[selected] = null;
                        later(() -> placed = held);
                    }
                }
                case OPEN_SHULKER -> {
                    if (placed != null && !rejectOpen) {
                        Box box = placed;
                        later(() -> {
                            view = View.SHULKER;
                            open = box;
                        });
                    }
                }
                case OPEN_CHEST -> {
                    if (!rejectOpenChest) {
                        later(() -> view = View.ENDER_CHEST);
                    }
                }
                case BREAK -> {
                    if (placed != null && ++breakCalls >= 20) {
                        Box box = placed;
                        placed = null;
                        breakCalls = 0;
                        if (restoreBreaks > 0) {
                            restoreBreaks--;
                            later(() -> placed = box); // Server lehnt ab und stellt den Block wieder her
                            return;
                        }
                        ground = box;
                        later(() -> {
                            if (!dropLost) {
                                for (int i = 0; i < inv.length; i++) {
                                    if (inv[i] == null) {
                                        inv[i] = box;
                                        ground = null;
                                        return;
                                    }
                                }
                            }
                        });
                    }
                }
            }
        }

        public void stopBreaking() {
            breakCalls = 0;
        }

        public List<Integer> inventoryShulkers() {
            List<Integer> list = new ArrayList<>();
            for (int i = 0; i < inv.length; i++) {
                if (inv[i] != null) {
                    list.add(i);
                }
            }
            return list;
        }

        public Map<Integer, Integer> inventoryShulkerContents(int index) {
            return ShulkerPort.totals(inv[index].inside);
        }

        private Box get(Spot spot) {
            return spot.area() == Area.CHEST ? chest[spot.index()] : inv[spot.index()];
        }

        private void set(Spot spot, Box box) {
            if (spot.area() == Area.CHEST) {
                chest[spot.index()] = box;
            } else {
                inv[spot.index()] = box;
            }
        }

        public SortExecutor.Port clicks(List<Spot> spots) {
            return new SortExecutor.Port() {
                public boolean stillOpen() {
                    return view == View.ENDER_CHEST;
                }

                public List<Entry> slots() {
                    List<Entry> list = new ArrayList<>();
                    for (Spot spot : spots) {
                        list.add(get(spot) == null ? null : get(spot).entry());
                    }
                    return list;
                }

                public Entry cursor() {
                    return cursor == null ? null : cursor.entry();
                }

                public void click(int index) {
                    if (++clickCounter == rejectClick) {
                        return;
                    }
                    Spot spot = spots.get(index);
                    Box there = get(spot);
                    if (cursor == null) {
                        cursor = there;
                        set(spot, null);
                    } else {
                        set(spot, cursor);
                        cursor = there;
                    }
                }
            };
        }

        public SortExecutor.Port sortPort() {
            return new SortExecutor.Port() {
                Entry held;

                public boolean stillOpen() {
                    return view == View.SHULKER;
                }

                public List<Entry> slots() {
                    return new ArrayList<>(open.inside);
                }

                public Entry cursor() {
                    return held;
                }

                public void click(int slot) {
                    if (++sortClickCounter == rejectSortClick) {
                        return;
                    }
                    Entry there = open.inside.get(slot);
                    if (held == null) {
                        held = there;
                        open.inside.set(slot, null);
                    } else if (there == null) {
                        open.inside.set(slot, held);
                        held = null;
                    } else if (there.group() == held.group()) {
                        int moved = Math.min(held.count(), there.maxCount() - there.count());
                        open.inside.set(slot, new Entry(there.group(), there.sortKey(), there.count() + moved, there.maxCount()));
                        held = moved == held.count() ? null
                                : new Entry(held.group(), held.sortKey(), held.count() - moved, held.maxCount());
                    } else {
                        open.inside.set(slot, held);
                        held = there;
                    }
                }
            };
        }

        public Set<Integer> sortBundleGroups() {
            return Set.of();
        }

        public String sortBlockReason() {
            return null;
        }

        public void closeContainer() {
            view = View.NONE;
            open = null;
        }

        /** Jede Shulker existiert genau einmal und der Mauszeiger ist leer. */
        void checkInvariants(int expectedBoxes, Map<Integer, Map<Integer, Integer>> contents) {
            Set<Integer> seen = new HashSet<>();
            List<Box> all = new ArrayList<>(Arrays.asList(chest));
            all.addAll(Arrays.asList(inv));
            all.add(placed);
            all.add(ground);
            all.add(cursor);
            for (Box box : all) {
                if (box != null) {
                    check(seen.add(box.id), "Shulker doppelt: " + box.id);
                    check(ShulkerPort.totals(box.inside).equals(contents.get(box.id)), "Inhalt verändert: " + box.id);
                }
            }
            check(seen.size() == expectedBoxes, "Shulker verloren: " + seen.size() + "/" + expectedBoxes);
            check(cursor == null, "Mauszeiger nicht leer");
        }
    }

    static List<Entry> messy(int seed) {
        List<Entry> inside = new ArrayList<>(Arrays.asList(new Entry[27]));
        Entry[] items = {new Entry(1, "b", 30, 64), new Entry(2, "a", 64, 64), new Entry(1, "b", 20, 64),
                new Entry(3, "c", 1, 1), new Entry(2, "a", 10, 64), new Entry(4, "d", 5, 16)};
        for (int i = 0; i < items.length; i++) {
            inside.set((i * 5 + seed) % 27, items[i]);
        }
        return inside;
    }

    static World world(int lag) {
        World w = new World();
        w.lag = lag;
        w.chest[0] = new Box(1, messy(0));
        w.chest[1] = new Box(2, new ArrayList<>(Arrays.asList(new Entry[27])));   // leer
        w.chest[4] = new Box(3, messy(3));
        List<Entry> sorted = new ArrayList<>(Arrays.asList(new Entry[27]));
        sorted.set(0, new Entry(2, "a", 64, 64));
        w.chest[7] = new Box(4, sorted);                                          // schon sortiert
        w.inv[3] = null;
        return w;
    }

    static Map<Integer, Map<Integer, Integer>> contents(World w) {
        Map<Integer, Map<Integer, Integer>> map = new HashMap<>();
        for (Box box : w.chest) {
            if (box != null) {
                map.put(box.id, ShulkerPort.totals(box.inside));
            }
        }
        return map;
    }

    static ShulkerController run(World w, int limit, int ticks, boolean single) {
        ShulkerController controller = new ShulkerController(w, 2, limit);
        if (single) {
            controller.startSingle(0);
        } else {
            controller.startAll();
        }
        for (int i = 0; i < ticks && controller.running(); i++) {
            controller.tick();
            w.tick();
        }
        return controller;
    }

    public static void main(String[] args) {
        for (int lag : new int[]{0, 3}) {
            // Phase 6: alle nötigen Shulker, Leere und schon Sortierte werden übersprungen
            World w = world(lag);
            Map<Integer, Map<Integer, Integer>> before = contents(w);
            ShulkerController c = run(w, 6, 200_000, false);
            check(c.phase() == ShulkerController.Phase.DONE, "Phase 6: " + c.phase() + " " + c.message());
            check(c.processed() == 2 && c.total() == 2, "zwei Shulker bearbeitet");
            w.checkInvariants(4, before);
            check(w.chest[0] != null && w.chest[4] != null && w.placed == null, "zurück in der Truhe");
            check(SortPlanner.plan(w.chest[0].inside).moves().isEmpty(), "Shulker 1 sortiert");
            check(SortPlanner.plan(w.chest[4].inside).moves().isEmpty(), "Shulker 3 sortiert");
            check(Arrays.stream(w.inv).allMatch(b -> b == null), "Inventar leer");

            // Testmodus: Abbruch nach Phase 1-5, nichts geht verloren
            for (int limit = 1; limit <= 5; limit++) {
                World t = world(lag);
                Map<Integer, Map<Integer, Integer>> contents = contents(t);
                ShulkerController tc = run(t, limit, 200_000, true);
                check(tc.phase() == ShulkerController.Phase.DONE, "Limit " + limit + ": " + tc.message());
                t.checkInvariants(4, contents);
                check((limit >= 2 && limit <= 4) == (t.placed != null), "Platzierung bei Limit " + limit);
            }
            // Phase 1: Shulker liegt in der Hotbar, Truhe geschlossen
            World one = world(lag);
            run(one, 1, 10_000, true);
            check(one.chest[0] == null && one.inv[0] != null && one.view == View.NONE, "Phase 1");
            // Phase 3: Shulker steht und ist geöffnet
            World three = world(lag);
            run(three, 3, 10_000, true);
            check(three.placed != null && three.view == View.SHULKER, "Phase 3");

            // Fehlerfälle: jede Ablehnung endet kontrolliert, nichts geht verloren
            for (int restores : new int[]{1, 3}) {
                World r = world(lag);
                Map<Integer, Map<Integer, Integer>> contents = contents(r);
                r.restoreBreaks = restores;
                ShulkerController rc = run(r, 6, 200_000, false);
                check(rc.phase() == ShulkerController.Phase.DONE, "Abbau-Wiederholung " + restores + ": " + rc.message());
                r.checkInvariants(4, contents);
            }
            // Der Server lehnt das Abbauen dauerhaft ab: kontrolliert beenden, Ort der Shulker melden
            World stubborn = world(lag);
            Map<Integer, Map<Integer, Integer>> stubbornContents = contents(stubborn);
            stubborn.restoreBreaks = 100_000;
            ShulkerController sc2 = run(stubborn, 6, 200_000, false);
            for (int i = 0; i < 10; i++) {
                stubborn.tick();
            }
            check(sc2.phase() == ShulkerController.Phase.FAILED && stubborn.placed != null,
                    "dauerhafte Ablehnung: " + sc2.phase() + " " + sc2.message());
            check(sc2.message().contains("steht noch in der Welt"), "Meldung nennt den Ort: " + sc2.message());
            stubborn.checkInvariants(4, stubbornContents);

            String[] cases = {"place", "open", "dropLost", "noPlacement", "openChest", "take1", "take2", "sort1", "sort3", "return1", "return2"};
            for (String name : cases) {
                World f = world(lag);
                Map<Integer, Map<Integer, Integer>> contents = contents(f);
                switch (name) {
                    case "place" -> f.rejectPlace = true;
                    case "open" -> f.rejectOpen = true;
                    case "dropLost" -> f.dropLost = true;
                    case "noPlacement" -> f.noPlacement = true;
                    case "openChest" -> f.rejectOpenChest = true;
                    case "take1" -> f.rejectClick = 1;
                    case "take2" -> f.rejectClick = 2;
                    case "sort1" -> f.rejectSortClick = 1;
                    case "sort3" -> f.rejectSortClick = 3;
                    case "return1" -> f.rejectClick = 3;
                    case "return2" -> f.rejectClick = 4;
                    default -> throw new AssertionError(name);
                }
                ShulkerController fc = run(f, 6, 200_000, false);
                check(fc.phase() == ShulkerController.Phase.FAILED, name + ": erwartet FAILED, war " + fc.phase());
                check(!fc.message().isEmpty(), name + ": Meldung fehlt");
                if (!name.equals("dropLost")) {
                    f.checkInvariants(4, contents);
                } else {
                    check(f.ground != null && f.cursor == null, "dropLost: Shulker am Boden gemeldet");
                }
                if (name.equals("open") || name.startsWith("sort")) {
                    check(f.placed == null && Arrays.stream(f.inv).anyMatch(b -> b != null), name + ": wieder aufgenommen");
                }
            }

            // Gefahr oder Abbruch zu jedem beliebigen Zeitpunkt
            for (int stop = 0; stop < 700; stop += 1) {
                for (boolean cancel : new boolean[]{false, true}) {
                    World s = world(lag);
                    Map<Integer, Map<Integer, Integer>> contents = contents(s);
                    ShulkerController sc = new ShulkerController(s, 2, 6);
                    sc.startAll();
                    for (int i = 0; i < 200_000 && sc.running(); i++) {
                        if (i == stop) {
                            if (cancel) {
                                sc.requestCancel();
                            } else {
                                s.hazard = "Gefahr";
                            }
                        }
                        sc.tick();
                        s.tick();
                    }
                    check(!sc.running(), "läuft noch bei stop=" + stop);
                    for (int i = 0; i < 20; i++) {
                        s.tick(); // Server verarbeitet bereits gesendete Aktionen weiter
                    }
                    if (!cancel || sc.phase() != ShulkerController.Phase.DONE) {
                        s.checkInvariants(4, contents);
                    }
                }
            }
        }
        System.out.println("Shulker-Zustandsmaschine (Phasen 1-6, Fehlerfaelle, Abbruch): alle Tests bestanden");
    }

    static void check(boolean ok, String message) {
        if (!ok) {
            throw new AssertionError(message);
        }
    }
}
