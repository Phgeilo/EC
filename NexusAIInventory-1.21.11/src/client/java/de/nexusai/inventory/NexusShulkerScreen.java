package de.nexusai.inventory;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Liste der Shulker in der Endertruhe. Startet die Verarbeitung; geklickt wird erst danach im Spiel. */
final class NexusShulkerScreen extends Screen {
    private static final int PANEL_WIDTH = 316;
    private static final int PANEL_HEIGHT = 232;
    private static final int ROWS = 5;

    private final ContainerScreen parent;
    private final MinecraftShulkerPort port = new MinecraftShulkerPort(NexusClient.config());
    private List<ShulkerPort.ChestShulker> shulkers = new ArrayList<>();
    private final List<Button> rowButtons = new ArrayList<>();
    private Button automationButton;
    private Button phaseButton;
    private Button allButton;
    private Button previousButton;
    private Button nextButton;
    private int page;
    private String message = "";

    NexusShulkerScreen(ContainerScreen parent) {
        super(Component.literal("NEXUS  •  Shulker-Automatik"));
        this.parent = parent;
        reload();
    }

    private void reload() {
        shulkers = port.chestShulkers();
        page = Math.max(0, Math.min(page, pageCount() - 1));
    }

    private int pageCount() {
        return Math.max(1, (shulkers.size() + ROWS - 1) / ROWS);
    }

    @Override
    protected void init() {
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        rowButtons.clear();

        automationButton = addRenderableWidget(Button.builder(Component.literal("Automatik"), b -> {
            NexusConfig config = NexusClient.config();
            config.setShulkerAutomation(!config.shulkerAutomation());
            updateButtons();
        }).bounds(left + 8, top + 18, 150, 20).build());
        phaseButton = addRenderableWidget(Button.builder(Component.literal("Phase"), b -> {
            NexusConfig config = NexusClient.config();
            config.setShulkerPhaseLimit(config.shulkerPhaseLimit() % 6 + 1);
            updateButtons();
        }).bounds(left + 162, top + 18, 146, 20).build());

        for (int row = 0; row < ROWS; row++) {
            int index = row;
            rowButtons.add(addRenderableWidget(Button.builder(Component.literal("Bearbeiten"), b -> start(index))
                    .bounds(left + 228, top + 44 + row * 24, 80, 20).build()));
        }
        previousButton = addRenderableWidget(Button.builder(Component.literal("<"), b -> turnPage(-1))
                .bounds(left + 8, top + 208, 20, 20).build());
        allButton = addRenderableWidget(Button.builder(Component.literal("Alle bearbeiten"), b -> startAll())
                .bounds(left + 32, top + 208, 130, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"), b -> onClose())
                .bounds(left + 166, top + 208, 118, 20).build());
        nextButton = addRenderableWidget(Button.builder(Component.literal(">"), b -> turnPage(1))
                .bounds(left + 288, top + 208, 20, 20).build());
        updateButtons();
    }

    private void turnPage(int delta) {
        page = Math.max(0, Math.min(page + delta, pageCount() - 1));
        updateButtons();
    }

    private void updateButtons() {
        if (allButton == null) {
            return;
        }
        NexusConfig config = NexusClient.config();
        boolean ready = config.shulkerAutomation() && !NexusShulkerRunner.running();
        automationButton.setMessage(Component.literal("Automatik: " + (config.shulkerAutomation() ? "an" : "aus")));
        phaseButton.setMessage(Component.literal("Phasen-Limit: " + config.shulkerPhaseLimit() + "/6"));
        allButton.active = ready && !shulkers.isEmpty();
        previousButton.active = page > 0;
        nextButton.active = page < pageCount() - 1;
        for (int row = 0; row < ROWS; row++) {
            int index = page * ROWS + row;
            rowButtons.get(row).visible = index < shulkers.size();
            rowButtons.get(row).active = ready && index < shulkers.size()
                    && !shulkers.get(index).contents().isEmpty();
        }
    }

    private void start(int row) {
        begin(shulkers.get(page * ROWS + row).slot());
    }

    private void startAll() {
        begin(-1);
    }

    private void begin(int slot) {
        String problem = NexusShulkerRunner.start(slot);
        if (problem != null) {
            message = problem;
        } else {
            // Zurück in den Kisten-Bildschirm: von dort aus beginnt die Verarbeitung
            Minecraft.getInstance().setScreen(parent);
        }
    }

    @Override
    public void tick() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.player.containerMenu != parent.getMenu()) {
            client.setScreen(null);
        }
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xF00E1A30);
        graphics.fill(left, top, left + PANEL_WIDTH, top + 2, 0xFF35C9FF);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, top + 6, 0xFF7EDFFF);

        for (int row = 0; row < ROWS; row++) {
            int index = page * ROWS + row;
            if (index >= shulkers.size()) {
                break;
            }
            ShulkerPort.ChestShulker shulker = shulkers.get(index);
            int y = top + 44 + row * 24;
            graphics.fill(left + 8, y, left + 224, y + 20, 0xFF1D3358);
            String text = "R" + (shulker.slot() / 9 + 1) + " S" + (shulker.slot() % 9 + 1) + "  "
                    + ContainerPort.describe(parent.getMenu().getSlot(shulker.slot()).getItem())
                    .replaceFirst("^1× ", "") + (shulker.contents().isEmpty() ? ""
                    : shulker.needsSort() ? "  [unsortiert]" : "  [sortiert]");
            graphics.drawString(this.font, this.font.plainSubstrByWidth(text, 212), left + 12, y + 6, 0xFFE7EDF5, false);
        }

        String status = !message.isEmpty() ? message
                : NexusShulkerRunner.running() ? NexusShulkerRunner.status()
                : shulkers.isEmpty() ? "Keine Shulker in dieser Endertruhe."
                : "Seite " + (page + 1) + "/" + pageCount() + " - Profil: " + NexusClient.config().profile().label();
        graphics.drawWordWrap(this.font, Component.literal(status), left + 8, top + 170, PANEL_WIDTH - 16,
                0xFFFFD37A, false);
        graphics.drawWordWrap(this.font, Component.literal(
                        "Nicht bewegen, nicht sneaken. Abbrechen: Taste K (Esc stoppt sofort ohne Aufräumen)."),
                left + 8, top + 192, PANEL_WIDTH - 16, 0xFFB8C4D4, false);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
