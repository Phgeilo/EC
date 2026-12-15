package de.nexusai.inventory;

import de.nexusai.inventory.ClickPlanner.Step;
import de.nexusai.inventory.SortPlanner.Entry;

import java.util.List;
import java.util.Objects;

/**
 * Führt höchstens einen Klick aus, wartet, vergleicht und klickt erst dann weiter.
 * Der Server quittiert korrekte Klicks nicht: geprüft wird, ob nach der Wartezeit
 * eine Korrektur den erwarteten Zustand verändert hat.
 */
public final class SortExecutor {
    /** Zugriff auf das geöffnete Inventar. */
    public interface Port {
        boolean stillOpen();

        List<Entry> slots();

        Entry cursor();

        void click(int slot);
    }

    public enum State { RUNNING, DONE, CANCELLED, FAILED }

    private final Port port;
    private final List<Step> steps;
    private final int delay;
    private List<Entry> expectedSlots;
    private Entry expectedCursor;
    private int next;
    private int wait;
    private boolean cancelRequested;
    private State state = State.RUNNING;
    private String message = "";

    public SortExecutor(Port port, List<Entry> start, List<Step> steps, int delay) {
        this.port = port;
        this.expectedSlots = start;
        this.steps = steps;
        this.delay = delay;
    }

    public void tick() {
        if (state != State.RUNNING) {
            return;
        }
        if (!port.stillOpen()) {
            finish(State.FAILED, "Container geschlossen. Bitte Inventar prüfen.");
        } else if (wait > 0) {
            wait--;
        } else if (!expectedSlots.equals(port.slots()) || !Objects.equals(expectedCursor, port.cursor())) {
            String cursorNote = park();
            finish(State.FAILED, "Abgebrochen: unerwartete Änderung oder Klick abgelehnt." + cursorNote);
        } else if (cancelRequested && expectedCursor == null) {
            finish(State.CANCELLED, "Abgebrochen. Bereits verschobene Items bleiben, wo sie sind.");
        } else if (next == steps.size()) {
            finish(State.DONE, "Fertig. Zur Kontrolle Inventar neu öffnen.");
        } else {
            Step step = steps.get(next++);
            port.click(step.slot());
            expectedSlots = step.slots();
            expectedCursor = step.cursor();
            // Nach dem letzten Klick länger auf Korrekturen warten
            wait = next == steps.size() ? delay * 3 : delay;
        }
    }

    /** Geordneter Abbruch: der laufende Vorgang wird beendet, bis der Mauszeiger leer ist. */
    public void requestCancel() {
        cancelRequested = true;
    }

    /** Sofortiger Abbruch, wenn der Bildschirm verschwindet. */
    public void abortNow() {
        if (state == State.RUNNING) {
            String cursorNote = port.stillOpen() ? park() : "";
            finish(State.CANCELLED, "Sofort abgebrochen." + cursorNote);
        }
    }

    /** Ein einziger Versuch, das Item am Mauszeiger auf einen leeren Slot zu legen. */
    private String park() {
        if (port.cursor() == null) {
            return "";
        }
        int empty = port.slots().indexOf(null);
        if (empty < 0) {
            return " Item am Mauszeiger: bitte selbst ablegen.";
        }
        port.click(empty);
        return " Mauszeiger-Item wurde auf einen freien Slot gelegt.";
    }

    private void finish(State result, String text) {
        state = result;
        message = text;
    }

    public State state() {
        return state;
    }

    public String message() {
        return message;
    }

    public int clicksDone() {
        return next;
    }

    public int clicksTotal() {
        return steps.size();
    }
}
