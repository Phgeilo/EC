package de.nexusai.inventory;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Vorschau und Steuerung. Geklickt wird erst nach "Sortieren" und "Bestätigen". */
final class NexusSortPreviewScreen extends Screen {
    private static final int PANEL_WIDTH = 316;
    private static final int PANEL_HEIGHT = 232;
    private static final int PITCH = 17;

    private final AbstractContainerScreen<?> parent;
    private final boolean inventory;
    private ContainerPort port;
    private List<ItemStack> snapshot;
    private List<SortPlanner.Entry> current;
    private List<SortPlanner.Entry> target;
    private List<SortPlanner.Move> moves;
    private SortExecutor executor;
    private String message = "";
    private int estimatedClicks = -1;
    private boolean confirm;
    private int confirmWait;
    private int page;
    private Button profileButton;
    private Button hotbarButton;
    private Button refreshButton;
    private Button sortButton;
    private Button backButton;
    private Button previousButton;
    private Button nextButton;

    NexusSortPreviewScreen(AbstractContainerScreen<?> parent, boolean inventory) {
        super(Component.literal(inventory ? "NEXUS  •  Inventar sortieren" : "NEXUS  •  Endertruhe sortieren"));
        this.parent = parent;
        this.inventory = inventory;
        refresh("");
    }

    @Override
    protected void init() {
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int bottom = top + 208;

        profileButton = addRenderableWidget(Button.builder(Component.literal("Profil"), b -> {
            NexusConfig config = NexusClient.config();
            config.cycleProfile();
            refresh("");
        }).bounds(left + 8, top + 18, 160, 20).build());
        hotbarButton = null;
        if (inventory) {
            hotbarButton = addRenderableWidget(Button.builder(Component.literal("Hotbar"), b -> {
                NexusClient.config().toggleHotbar();
                refresh("");
            }).bounds(left + 208, top + 18, 100, 20).build());
        }
        previousButton = addRenderableWidget(Button.builder(Component.literal("<"), b -> turnPage(-1))
                .bounds(left + 8, bottom, 20, 20).build());
        refreshButton = addRenderableWidget(Button.builder(Component.literal("Aktualisieren"), b -> {
            NexusClient.config().reload();
            refresh("");
        }).bounds(left + 32, bottom, 88, 20).build());
        sortButton = addRenderableWidget(Button.builder(Component.literal("Sortieren"), b -> onSortButton())
                .bounds(left + 124, bottom, 96, 20).build());
        backButton = addRenderableWidget(Button.builder(Component.literal("Zurück"), b -> onClose())
                .bounds(left + 224, bottom, 60, 20).build());
        nextButton = addRenderableWidget(Button.builder(Component.literal(">"), b -> turnPage(1))
                .bounds(left + 288, bottom, 20, 20).build());
        updateButtons();
    }

    /** Kistengröße: 27 bei der Vanilla-Endertruhe, 54 bei größeren Endertruhen auf Servern. */
    private int chestSize() {
        return parent instanceof ContainerScreen chest ? chest.getMenu().getContainer().getContainerSize() : 27;
    }

    // Layout: Raster-Höhe hängt von der Zeilenzahl ab, der Rest rückt nach
    private int gridRows() {
        return (port.size() + 8) / 9;
    }

    private int statusTop() {
        return 50 + gridRows() * 17 + 4;
    }

    private int listTop() {
        return statusTop() + 22;
    }

    private int rowsPerPage() {
        return Math.max(2, (205 - listTop()) / 10);
    }

    private int[] slotIds() {
        return SlotLayout.ids(inventory, chestSize(), NexusClient.config().includeHotbar());
    }

    private void refresh(String note) {
        NexusConfig config = NexusClient.config();
        port = new ContainerPort(parent.getMenu(), slotIds(), config.order());
        snapshot = readStacks();
        current = port.slots();
        SortPlanner.Plan plan = SortPlanner.plan(current);
        target = plan.target();
        moves = plan.moves();
        estimatedClicks = -1;
        try {
            estimatedClicks = ClickPlanner.plan(current, target, port.bundleGroups()).size();
        } catch (IllegalStateException e) {
            // Wird beim Start der Sortierung mit Begründung gemeldet
        }
        confirm = false;
        message = note.isEmpty() ? config.error() : note;
        turnPage(0);
    }

    private List<ItemStack> readStacks() {
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < port.size(); i++) {
            stacks.add(port.stack(i).copy());
        }
        return stacks;
    }

    private boolean changed() {
        for (int i = 0; i < snapshot.size(); i++) {
            if (!ItemStack.matches(snapshot.get(i), port.stack(i))) {
                return true;
            }
        }
        return false;
    }

    private void onSortButton() {
        if (executor != null) {
            executor.requestCancel();
            message = "Breche nach diesem Vorgang ab ...";
            return;
        }
        if (changed()) {
            refresh("Inhalt geändert - bitte Vorschau erneut prüfen.");
            return;
        }
        String reason = port.blockReason();
        if (reason != null) {
            confirm = false;
            message = reason;
        } else if (!confirm) {
            confirm = true;
            confirmWait = 10; // schützt vor versehentlichem Doppelklick
            message = "Mit 'Bestätigen' werden echte Inventarklicks ausgeführt.";
        } else {
            confirm = false;
            try {
                List<ClickPlanner.Step> steps = ClickPlanner.plan(current, target, port.bundleGroups());
                executor = new SortExecutor(port, current, steps, NexusClient.config().clickDelayTicks());
                message = "";
            } catch (IllegalStateException e) {
                message = e.getMessage();
            }
        }
        updateButtons();
    }

    private int pageCount() {
        return Math.max(1, (moves.size() + rowsPerPage() - 1) / rowsPerPage());
    }

    private void turnPage(int delta) {
        page = Math.max(0, Math.min(page + delta, pageCount() - 1));
        updateButtons();
    }

    private void updateButtons() {
        if (sortButton == null) {
            return;
        }
        boolean idle = executor == null;
        profileButton.setMessage(Component.literal("Profil: " + NexusClient.config().profileLabel()));
        profileButton.active = idle;
        if (hotbarButton != null) {
            hotbarButton.setMessage(Component.literal(
                    "Hotbar: " + (NexusClient.config().includeHotbar() ? "an" : "aus")));
            hotbarButton.active = idle;
        }
        sortButton.setMessage(Component.literal(!idle ? "Abbrechen" : confirm ? "Bestätigen" : "Sortieren"));
        sortButton.active = !idle || (!moves.isEmpty() && confirmWait == 0);
        refreshButton.active = idle;
        backButton.active = idle;
        previousButton.active = page > 0;
        nextButton.active = page < pageCount() - 1;
    }

    @Override
    public void tick() {
        if (executor != null) {
            executor.tick();
            if (executor.state() != SortExecutor.State.RUNNING) {
                String result = executor.message();
                NexusHistory.add("Sortierung " + (inventory ? "Inventar" : "Endertruhe"),
                        NexusClient.config().profileLabel() + ": " + executor.clicksDone() + " Klicks. " + result);
                executor = null;
                if (port.stillOpen()) {
                    refresh(result);
                } else {
                    tellPlayer(result);
                    Minecraft.getInstance().setScreen(null);
                }
            }
            return;
        }
        if (!port.stillOpen()) {
            Minecraft.getInstance().setScreen(null);
        } else if (changed()) {
            refresh("Inhalt geändert - Vorschau aktualisiert.");
        } else if (confirmWait > 0 && --confirmWait == 0) {
            updateButtons();
        }
    }

    /** Während der Ausführung bricht Esc geordnet ab, statt das Fenster zu schließen. */
    @Override
    public void onClose() {
        if (executor != null) {
            executor.requestCancel();
            message = "Breche nach diesem Vorgang ab ...";
            return;
        }
        Minecraft.getInstance().setScreen(port.stillOpen() ? parent : null);
    }

    /** Bildschirm wird von außen ersetzt (Server, Tod): nicht weiterklicken. */
    @Override
    public void removed() {
        if (executor != null) {
            executor.abortNow();
            tellPlayer(executor.message());
            executor = null;
        }
    }

    private static void tellPlayer(String text) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            client.player.displayClientMessage(Component.literal("[Nexus] " + text), false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int targetLeft = left + PANEL_WIDTH - 3 - 9 * PITCH;

        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xF00E1A30);
        graphics.fill(left, top, left + PANEL_WIDTH, top + 2, 0xFF35C9FF);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, top + 6, 0xFF7EDFFF);

        int first = page * rowsPerPage();
        int shown = Math.min(rowsPerPage(), moves.size() - first);
        SortPlanner.Move hovered = null;
        for (int row = 0; row < shown; row++) {
            int y = top + listTop() + row * 10;
            if (mouseX >= left && mouseX < left + PANEL_WIDTH && mouseY >= y && mouseY < y + 10) {
                hovered = moves.get(first + row);
            }
        }

        graphics.drawString(this.font, "Jetzt", left + 3, top + 40, 0xFF35C9FF, false);
        graphics.drawString(this.font, "Nach Sortierung", targetLeft, top + 40, 0xFF35C9FF, false);
        String info = null;
        for (int i = 0; i < port.size(); i++) {
            ItemStack now = port.stack(i);
            ItemStack then = port.preview(target.get(i));
            if (drawCell(graphics, now, left + 3, top + 50, i, mouseX, mouseY,
                    hovered != null && hovered.from() == i ? 0xFFE0A030 : 0xFF1D3358)) {
                info = ContainerPort.describe(now);
            }
            if (drawCell(graphics, then, targetLeft, top + 50, i, mouseX, mouseY,
                    hovered != null && hovered.to() == i ? 0xFF3CCB7F : 0xFF1D3358)) {
                info = ContainerPort.describe(then);
            }
        }

        String status;
        if (executor != null) {
            status = "Sortiere ... Klick " + executor.clicksDone() + "/" + executor.clicksTotal()
                    + (message.isEmpty() ? " (Esc: abbrechen)" : " - " + message);
        } else if (info != null) {
            status = info;
        } else if (!port.carried().isEmpty()) {
            status = "Am Mauszeiger: " + port.carried().getHoverName().getString();
        } else if (!message.isEmpty()) {
            status = message;
        } else if (moves.isEmpty()) {
            status = "Bereits sortiert - nichts zu verschieben.";
        } else {
            int seconds = estimatedClicks * NexusClient.config().clickDelayTicks() / 20;
            status = "Vorschau: " + moves.size() + " Bewegungen"
                    + (estimatedClicks < 0 ? "" : ", ca. " + estimatedClicks + " Klicks / " + seconds + " s")
                    + ", Seite " + (page + 1) + "/" + pageCount();
        }
        graphics.drawWordWrap(this.font, Component.literal(status), left + 8, top + statusTop(),
                PANEL_WIDTH - 16, 0xFFFFD37A, false);

        for (int row = 0; row < shown; row++) {
            SortPlanner.Move move = moves.get(first + row);
            String text = position(move.from()) + " → " + position(move.to()) + ": " + move.count() + "× "
                    + port.preview(current.get(move.from())).getHoverName().getString();
            graphics.drawString(this.font, this.font.plainSubstrByWidth(text, PANEL_WIDTH - 16),
                    left + 8, top + listTop() + row * 10, move.equals(hovered) ? 0xFFFFFFFF : 0xFFB8C4D4, false);
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    /** Reihe/Spalte; bei sortierter Hotbar ist sie Reihe 4. */
    private static String position(int index) {
        return "R" + (index / 9 + 1) + " S" + (index % 9 + 1);
    }

    private boolean drawCell(GuiGraphics graphics, ItemStack stack, int left, int top, int index,
                             int mouseX, int mouseY, int color) {
        int x = left + (index % 9) * PITCH;
        int y = top + (index / 9) * PITCH;
        graphics.fill(x, y, x + 16, y + 16, color);
        if (stack.isEmpty()) {
            return false;
        }
        graphics.renderItem(stack, x, y);
        graphics.renderItemDecorations(this.font, stack, x, y);
        return mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
