package de.nexusai.inventory;

import de.nexusai.inventory.ClickPlanner.Step;
import de.nexusai.inventory.ShulkerPort.Action;
import de.nexusai.inventory.ShulkerPort.Area;
import de.nexusai.inventory.ShulkerPort.Block;
import de.nexusai.inventory.ShulkerPort.ChestShulker;
import de.nexusai.inventory.ShulkerPort.Spot;
import de.nexusai.inventory.ShulkerPort.View;
import de.nexusai.inventory.SortPlanner.Entry;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Zustandsmaschine für die Shulker-Verarbeitung. Jeder Schritt wird gegen den vom Server
 * korrigierten Client-Zustand geprüft, bevor der nächste beginnt. Reines Java, ohne Minecraft-Klassen.
 */
public final class ShulkerController {
    public enum Phase {
        IDLE, FIND_ENDERCHEST, DETECT_SHULKER, ANALYZE_CONTENTS, TAKE_SHULKER, FIND_PLACEMENT, PLACE_SHULKER,
        VERIFY_PLACEMENT, OPEN_SHULKER, VERIFY_OPEN, SORT_CONTENTS, VERIFY_SORTING, CLOSE_SHULKER, PICKUP_SHULKER,
        VERIFY_PICKUP, RETURN_TO_ENDERCHEST, VERIFY_RETURN, NEXT_SHULKER, DONE, FAILED, CANCELLED
    }

    /** Wo die aktuelle Shulker nach dem letzten gesicherten Schritt liegt. */
    private enum Where { CHEST, UNSURE, INVENTORY, WORLD, GROUND }

    private final ShulkerPort port;
    private final int delay;
    private final int phaseLimit;
    private final Deque<Integer> queue = new ArrayDeque<>();
    private Phase phase = Phase.IDLE;
    private Where where = Where.CHEST;
    private SortExecutor executor;
    private SortExecutor.Port sortPort;
    private List<Entry> sortTarget;
    private Map<Integer, Integer> before;
    private Set<Integer> baseline;
    private boolean cancelRequested;
    private boolean recovering;
    private int singleSlot = -1;
    private int sub;
    private int wait;
    private int phaseTicks;
    private int stable;
    private int total;
    private int processed;
    private int current = -1;
    private int hotbar = -1;
    private int originalHotbar;
    private int newSlot;
    private int pickupRetries;
    private String message = "";

    /** @param phaseLimit 1-6: nach dieser Entwicklungsphase stoppen (Testmodus), 6 = vollständig */
    public ShulkerController(ShulkerPort port, int delayTicks, int phaseLimit) {
        this.port = port;
        this.delay = delayTicks;
        this.phaseLimit = phaseLimit;
    }

    public void startAll() {
        singleSlot = -1;
        enter(Phase.FIND_ENDERCHEST);
    }

    public void startSingle(int chestSlot) {
        singleSlot = chestSlot;
        enter(Phase.FIND_ENDERCHEST);
    }

    /** Geordneter Abbruch beim nächsten sicheren Punkt; eine platzierte Shulker wird wieder aufgenommen. */
    public void requestCancel() {
        cancelRequested = true;
    }

    public boolean running() {
        return phase != Phase.IDLE && phase != Phase.DONE && phase != Phase.FAILED && phase != Phase.CANCELLED;
    }

    public Phase phase() {
        return phase;
    }

    public String message() {
        return message;
    }

    public int processed() {
        return processed;
    }

    public int total() {
        return total;
    }

    public String progressText() {
        String clicks = executor == null ? "" : " (Klick " + executor.clicksDone() + "/" + executor.clicksTotal() + ")";
        String which = current < 0 ? "" : "Truhen-Slot R" + (current / 9 + 1) + " S" + (current % 9 + 1) + " - ";
        return "Shulker " + Math.min(processed + 1, Math.max(total, 1)) + "/" + total + " - " + which
                + "Schritt: " + phase + clicks;
    }

    public void tick() {
        if (!running()) {
            return;
        }
        String hazard = port.hazard();
        if (hazard != null) {
            stopHard(hazard);
            return;
        }
        if (port.view() == View.PAUSED) {
            return;
        }
        if (cancelRequested && executor == null && !recovering) {
            fail("Abgebrochen.");
            return;
        }
        if (wait > 0) {
            wait--;
            return;
        }
        if (++phaseTicks > timeout()) {
            if (phase == Phase.VERIFY_PLACEMENT) {
                where = port.placedBlock() == Block.SHULKER ? Where.WORLD : Where.INVENTORY;
            }
            fail("Zeitüberschreitung im Schritt " + phase + ".");
            return;
        }
        switch (phase) {
            case FIND_ENDERCHEST -> findEnderChest();
            case DETECT_SHULKER -> detect();
            case ANALYZE_CONTENTS -> analyze();
            case TAKE_SHULKER -> take();
            case FIND_PLACEMENT -> findPlacement();
            case PLACE_SHULKER -> place();
            case VERIFY_PLACEMENT -> verifyPlacement();
            case OPEN_SHULKER -> open();
            case VERIFY_OPEN -> verifyOpen();
            case SORT_CONTENTS -> sort();
            case VERIFY_SORTING -> verifySorting();
            case CLOSE_SHULKER -> close();
            case PICKUP_SHULKER -> pickup();
            case VERIFY_PICKUP -> verifyPickup();
            case RETURN_TO_ENDERCHEST -> returnToChest();
            case VERIFY_RETURN -> verifyReturn();
            case NEXT_SHULKER -> next();
            default -> { }
        }
    }

    // ---- Schritte ----

    private void findEnderChest() {
        if (port.view() != View.ENDER_CHEST) {
            if (phaseTicks > 20) {
                fail("Endertruhe ist nicht geöffnet.");
            }
            return;
        }
        String problem = port.locateChest();
        if (problem != null) {
            fail(problem);
        } else {
            enter(Phase.DETECT_SHULKER);
        }
    }

    private void detect() {
        List<ChestShulker> shulkers = port.chestShulkers();
        queue.clear();
        for (ChestShulker shulker : shulkers) {
            boolean wanted = singleSlot >= 0 ? shulker.slot() == singleSlot
                    : !shulker.contents().isEmpty() && shulker.needsSort();
            if (wanted) {
                queue.add(shulker.slot());
            }
        }
        total = queue.size();
        if (queue.isEmpty()) {
            finish(Phase.DONE, "Keine Shulker zu sortieren (leer, schon sortiert oder nicht gefunden).");
        } else {
            enter(Phase.ANALYZE_CONTENTS);
        }
    }

    private void analyze() {
        current = queue.poll();
        ChestShulker shulker = chestShulker(current);
        if (shulker == null || shulker.contents().isEmpty()) {
            fail("Die gewählte Shulker ist nicht (mehr) in der Endertruhe oder leer.");
            return;
        }
        before = shulker.contents();
        hotbar = port.freeHotbarSlot();
        if (hotbar < 0) {
            fail("Mache einen Hotbar-Slot frei.");
            return;
        }
        String problem = port.findPlacement();
        if (problem != null) {
            fail(problem);
            return;
        }
        enter(Phase.TAKE_SHULKER);
    }

    private void take() {
        if (sub == 0) {
            List<Spot> spots = List.of(new Spot(Area.CHEST, current), new Spot(Area.INVENTORY, hotbar));
            SortExecutor.Port clicks = port.clicks(spots);
            List<Entry> start = clicks.slots();
            if (start.get(0) == null || start.get(1) != null || clicks.cursor() != null) {
                fail("Zustand von Truhe, Hotbar oder Mauszeiger passt nicht.");
                return;
            }
            Entry box = start.get(0);
            executor = new SortExecutor(clicks, start, List.of(
                    new Step(0, java.util.Arrays.asList(null, null), box),
                    new Step(1, java.util.Arrays.asList(null, box), null)), delay);
            where = Where.UNSURE;
            sub = 1;
        }
        if (sub == 1) {
            if (!runExecutor()) {
                return;
            }
            where = Where.INVENTORY;
            originalHotbar = port.selectedHotbar();
            port.closeContainer();
            sub = 2;
            wait = delay;
        } else if (port.view() == View.NONE) {
            checkpoint(1);
            if (running()) {
                enter(Phase.FIND_PLACEMENT);
            }
        } else if (phaseTicks > 60) {
            fail("Die Endertruhe ließ sich nicht schließen.");
        }
    }

    private void findPlacement() {
        String problem = port.findPlacement();
        if (problem != null) {
            fail(problem);
        } else {
            enter(Phase.PLACE_SHULKER);
        }
    }

    private void place() {
        if (sub == 0) {
            port.selectHotbar(hotbar);
            sub = 1;
            wait = 2;
        } else if (sub == 1) {
            if (!port.mainHandHoldsShulker()) {
                fail("Die Hotbar-Auswahl wurde nicht übernommen.");
                return;
            }
            port.aim(Action.PLACE);
            sub = 2;
            wait = 2;
        } else {
            // Ob der Server die Platzierung annimmt, ist erst nach der Prüfung bekannt
            where = Where.UNSURE;
            port.act(Action.PLACE);
            enter(Phase.VERIFY_PLACEMENT);
        }
    }

    private void verifyPlacement() {
        if (port.placedBlock() == Block.SHULKER && !port.mainHandHoldsShulker()) {
            if (++stable >= stableNeeded()) {
                where = Where.WORLD;
                baseline = new HashSet<>(port.inventoryShulkers());
                checkpoint(2);
                if (running()) {
                    enter(Phase.OPEN_SHULKER);
                }
            }
        } else {
            stable = 0;
        }
    }

    private void open() {
        if (sub == 0) {
            port.aim(Action.OPEN_SHULKER);
            sub = 1;
            wait = 2;
        } else {
            port.act(Action.OPEN_SHULKER);
            enter(Phase.VERIFY_OPEN);
        }
    }

    private void verifyOpen() {
        if (port.view() == View.SHULKER) {
            if (++stable >= 4) {
                checkpoint(3);
                if (running()) {
                    enter(Phase.SORT_CONTENTS);
                }
            }
        } else {
            stable = 0;
        }
    }

    private void sort() {
        if (sub == 0) {
            String problem = port.sortBlockReason();
            if (problem != null) {
                fail(problem);
                return;
            }
            sortPort = port.sortPort();
            List<Entry> now = sortPort.slots();
            if (!ShulkerPort.totals(now).equals(before)) {
                fail("Der geöffnete Inhalt weicht von der Analyse ab.");
                return;
            }
            SortPlanner.Plan plan = SortPlanner.plan(now);
            sortTarget = plan.target();
            if (plan.moves().isEmpty()) {
                enter(Phase.VERIFY_SORTING);
                return;
            }
            try {
                List<Step> steps = ClickPlanner.plan(now, sortTarget, port.sortBundleGroups());
                executor = new SortExecutor(sortPort, now, steps, delay);
            } catch (IllegalStateException e) {
                fail(e.getMessage());
                return;
            }
            sub = 1;
        }
        if (sub == 1 && runExecutor()) {
            enter(Phase.VERIFY_SORTING);
        }
    }

    private void verifySorting() {
        if (sortPort == null) {
            sortPort = port.sortPort();
            sortTarget = SortPlanner.plan(sortPort.slots()).target();
        }
        List<Entry> now = sortPort.slots();
        if (!now.equals(sortTarget) || !ShulkerPort.totals(now).equals(before)) {
            fail("Die Sortierung stimmt nach der Prüfung nicht mit dem Plan überein.");
            return;
        }
        checkpoint(4);
        if (running()) {
            enter(Phase.CLOSE_SHULKER);
        }
    }

    private void close() {
        if (sub == 0) {
            if (port.view() == View.SHULKER) {
                port.closeContainer();
            }
            sub = 1;
            wait = delay;
        } else if (port.view() == View.NONE) {
            enter(Phase.PICKUP_SHULKER);
        }
    }

    private void pickup() {
        if (sub == 0) {
            port.aim(Action.BREAK);
            sub = 1;
            wait = 2;
        } else if (port.placedBlock() != Block.SHULKER) {
            port.stopBreaking();
            where = Where.GROUND;
            enter(Phase.VERIFY_PICKUP);
        } else {
            port.act(Action.BREAK);
        }
    }

    private void verifyPickup() {
        if (port.placedBlock() == Block.SHULKER) {
            // Der Server hat das Abbauen abgelehnt und den Block wiederhergestellt
            where = Where.WORLD;
            if (++pickupRetries > 3) {
                stopHard("Der Server lehnt das Abbauen der Shulker ab.");
            } else {
                enter(Phase.PICKUP_SHULKER);
            }
            return;
        }
        Set<Integer> added = new HashSet<>(port.inventoryShulkers());
        added.removeAll(baseline);
        if (added.size() > 1) {
            stopHard("Unerwartet mehrere neue Shulker im Inventar.");
        } else if (added.size() == 1) {
            newSlot = added.iterator().next();
            if (!port.inventoryShulkerContents(newSlot).equals(before)) {
                where = Where.INVENTORY;
                stopHard("Der Inhalt der aufgenommenen Shulker weicht vom Original ab.");
            } else if (++stable >= stableNeeded()) {
                where = Where.INVENTORY;
                if (recovering) {
                    finish(cancelRequested ? Phase.CANCELLED : Phase.FAILED,
                            message + " Die Shulker wurde wieder aufgenommen." + where());
                } else {
                    enter(Phase.RETURN_TO_ENDERCHEST);
                }
            }
        } else {
            stable = 0;
        }
    }

    private void returnToChest() {
        if (sub == 0) {
            port.aim(Action.OPEN_CHEST);
            sub = 1;
            wait = 2;
        } else if (sub == 1) {
            port.act(Action.OPEN_CHEST);
            sub = 2;
        } else if (sub == 2) {
            if (port.view() == View.ENDER_CHEST) {
                if (++stable >= 4) {
                    sub = 3;
                }
            } else if (phaseTicks > 80) {
                stopHard("Die Endertruhe ließ sich nicht öffnen.");
            } else {
                stable = 0;
            }
        } else if (sub == 3) {
            // Bevorzugt der ursprüngliche Slot, sonst der erste freie
            int target = current;
            if (port.clicks(List.of(new Spot(Area.INVENTORY, newSlot), new Spot(Area.CHEST, target)))
                    .slots().get(1) != null) {
                target = port.freeChestSlot();
            }
            if (target < 0) {
                stopHard("Die Endertruhe hat keinen freien Platz für die Shulker.");
                return;
            }
            SortExecutor.Port clicks = port.clicks(List.of(new Spot(Area.INVENTORY, newSlot), new Spot(Area.CHEST, target)));
            List<Entry> start = clicks.slots();
            if (start.get(0) == null || start.get(1) != null || clicks.cursor() != null) {
                stopHard("Zustand von Inventar, Truhe oder Mauszeiger passt nicht.");
                return;
            }
            Entry box = start.get(0);
            executor = new SortExecutor(clicks, start, List.of(
                    new Step(0, java.util.Arrays.asList(null, null), box),
                    new Step(1, java.util.Arrays.asList(null, box), null)), delay);
            where = Where.UNSURE;
            current = target;
            sub = 4;
        }
        if (sub == 4 && runExecutor()) {
            enter(Phase.VERIFY_RETURN);
        }
    }

    private void verifyReturn() {
        ChestShulker back = chestShulker(current);
        if (back == null || !back.contents().equals(before)) {
            stopHard("Die Shulker wurde in der Endertruhe nicht wie erwartet gefunden.");
            return;
        }
        where = Where.CHEST;
        port.selectHotbar(originalHotbar);
        processed++;
        enter(Phase.NEXT_SHULKER);
    }

    private void next() {
        if (phaseLimit >= 6 && !queue.isEmpty() && !cancelRequested) {
            enter(Phase.ANALYZE_CONTENTS);
        } else if (phaseLimit < 6) {
            finish(Phase.DONE, "Testmodus: Phase 5 abgeschlossen (eine Shulker sortiert und zurückgelegt).");
        } else {
            finish(cancelRequested ? Phase.CANCELLED : Phase.DONE, processed + " von " + total + " Shulker bearbeitet.");
        }
    }

    // ---- Hilfen ----

    private boolean runExecutor() {
        if (cancelRequested) {
            executor.requestCancel();
        }
        executor.tick();
        switch (executor.state()) {
            case RUNNING:
                return false;
            case DONE:
                executor = null;
                return true;
            default:
                String text = executor.message();
                executor = null;
                if (phase == Phase.TAKE_SHULKER || phase == Phase.RETURN_TO_ENDERCHEST) {
                    stopHard(text);
                } else {
                    fail(text);
                }
                return false;
        }
    }

    private ChestShulker chestShulker(int slot) {
        return port.view() != View.ENDER_CHEST ? null : port.chestShulkers().stream()
                .filter(s -> s.slot() == slot).findFirst().orElse(null);
    }

    private void checkpoint(int number) {
        if (phaseLimit == number) {
            finish(Phase.DONE, "Testmodus: Phase " + number + " abgeschlossen." + where());
        }
    }

    private int stableNeeded() {
        return Math.max(6, delay);
    }

    private int timeout() {
        return switch (phase) {
            case TAKE_SHULKER, SORT_CONTENTS, RETURN_TO_ENDERCHEST -> 200_000;
            case PICKUP_SHULKER -> 800;
            case VERIFY_PICKUP -> 160 + 3 * delay;
            case VERIFY_PLACEMENT, VERIFY_OPEN -> 60 + 3 * delay;
            default -> 60 + 3 * delay;
        };
    }

    private void enter(Phase next) {
        phase = next;
        sub = 0;
        wait = 0;
        phaseTicks = 0;
        stable = 0;
    }

    /** Fehler, bei dem eine platzierte Shulker zuerst sicher wieder aufgenommen wird. */
    private void fail(String text) {
        stopExecutor();
        Phase end = cancelRequested ? Phase.CANCELLED : Phase.FAILED;
        if (recovering || where != Where.WORLD) {
            finish(end, text + where());
            return;
        }
        recovering = true;
        message = text;
        enter(port.view() == View.SHULKER ? Phase.CLOSE_SHULKER : Phase.PICKUP_SHULKER);
    }

    /** Sofortiger Stopp ohne weitere Aktionen. */
    private void stopHard(String text) {
        stopExecutor();
        finish(cancelRequested ? Phase.CANCELLED : Phase.FAILED, text + where());
    }

    private void stopExecutor() {
        if (executor != null && executor.state() == SortExecutor.State.RUNNING) {
            executor.abortNow();
        }
        executor = null;
    }

    private void finish(Phase end, String text) {
        port.stopBreaking();
        phase = end;
        message = text;
    }

    private String where() {
        return switch (where) {
            case CHEST -> " Die Shulker liegt in der Endertruhe.";
            case UNSURE -> " Der genaue Ort ist unsicher: prüfe Endertruhe, Hotbar und Umgebung.";
            case INVENTORY -> " Die Shulker liegt in deinem Inventar.";
            case WORLD -> " Die Shulker steht noch in der Welt: bitte selbst abbauen.";
            case GROUND -> " Die Shulker liegt womöglich als Item am Boden neben dir.";
        };
    }
}
