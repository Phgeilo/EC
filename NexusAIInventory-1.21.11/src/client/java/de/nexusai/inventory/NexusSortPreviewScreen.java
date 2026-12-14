package de.nexusai.inventory;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Reine Anzeige: liest Kopien der Slots und sendet keine Klicks oder Pakete für Items. */
final class NexusSortPreviewScreen extends Screen {
    private static final int PANEL_WIDTH = 240;
    private static final int PANEL_HEIGHT = 232;
    private static final int ROWS_PER_PAGE = 4;

    private final ContainerScreen parent;
    private List<ItemStack> current = List.of();
    private final List<ItemStack> target = new ArrayList<>();
    private List<SortPlanner.Move> moves = List.of();
    private int page;
    private Button previousButton;
    private Button nextButton;

    NexusSortPreviewScreen(ContainerScreen parent) {
        super(Component.literal("Nexus Sortiervorschau"));
        this.parent = parent;
        rebuild(readContainer());
    }

    @Override
    protected void init() {
        int left = (this.width - PANEL_WIDTH) / 2;
        int y = (this.height - PANEL_HEIGHT) / 2 + 208;

        previousButton = addRenderableWidget(Button.builder(Component.literal("<"), b -> turnPage(-1))
                .bounds(left + 10, y, 30, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück zur Kiste"), b -> onClose())
                .bounds(left + 60, y, 120, 20).build());
        nextButton = addRenderableWidget(Button.builder(Component.literal(">"), b -> turnPage(1))
                .bounds(left + PANEL_WIDTH - 40, y, 30, 20).build());
        turnPage(0);
    }

    private int pageCount() {
        return Math.max(1, (moves.size() + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE);
    }

    private void turnPage(int delta) {
        page = Math.max(0, Math.min(page + delta, pageCount() - 1));
        if (previousButton != null) {
            previousButton.active = page > 0;
            nextButton.active = page < pageCount() - 1;
        }
    }

    private List<ItemStack> readContainer() {
        Container container = parent.getMenu().getContainer();
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < container.getContainerSize(); i++) {
            stacks.add(container.getItem(i).copy());
        }
        return stacks;
    }

    private void rebuild(List<ItemStack> stacks) {
        current = stacks;
        List<ItemStack> kinds = new ArrayList<>();
        List<SortPlanner.Entry> entries = new ArrayList<>();
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) {
                entries.add(null);
                continue;
            }
            int group = 0;
            while (group < kinds.size() && !ItemStack.isSameItemSameComponents(kinds.get(group), stack)) {
                group++;
            }
            if (group == kinds.size()) {
                kinds.add(stack);
            }
            // Sortierregel: Item-ID, danach Anzeigename
            String sortKey = BuiltInRegistries.ITEM.getKey(stack.getItem()) + " " + stack.getHoverName().getString();
            entries.add(new SortPlanner.Entry(group, sortKey, stack.getCount(), stack.getMaxStackSize()));
        }

        SortPlanner.Plan plan = SortPlanner.plan(entries);
        target.clear();
        for (SortPlanner.Entry entry : plan.target()) {
            target.add(entry == null ? ItemStack.EMPTY : kinds.get(entry.group()).copyWithCount(entry.count()));
        }
        moves = plan.moves();
        turnPage(0);
    }

    private boolean containerStillOpen() {
        Minecraft client = Minecraft.getInstance();
        return client.player != null && client.player.containerMenu == parent.getMenu();
    }

    @Override
    public void tick() {
        if (!containerStillOpen()) {
            Minecraft.getInstance().setScreen(null);
            return;
        }
        // Inhalt kann sich durch den Server ändern: Vorschau aktuell halten
        List<ItemStack> now = readContainer();
        for (int i = 0; i < now.size(); i++) {
            if (!ItemStack.matches(now.get(i), current.get(i))) {
                rebuild(now);
                return;
            }
        }
    }

    /** Zurück zum Kisten-Bildschirm, damit der Container regulär geschlossen werden kann. */
    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(containerStillOpen() ? parent : null);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int gridLeft = left + (PANEL_WIDTH - 162) / 2;

        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xE91A2230);
        graphics.fill(left, top, left + PANEL_WIDTH, top + 2, 0xFF35C9FF);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, top + 7, 0xFFFFFFFF);

        // Zeile unter der Maus hebt Quelle und Ziel in den Rastern hervor
        int first = page * ROWS_PER_PAGE;
        int shown = Math.min(ROWS_PER_PAGE, moves.size() - first);
        int hovered = -1;
        for (int row = 0; row < shown; row++) {
            int y = top + 166 + row * 10;
            if (mouseX >= left && mouseX < left + PANEL_WIDTH && mouseY >= y && mouseY < y + 10) {
                hovered = first + row;
            }
        }

        graphics.drawString(this.font, "Jetzt", gridLeft, top + 18, 0xFF7EDFFF, false);
        drawGrid(graphics, current, gridLeft, top + 28,
                hovered < 0 ? -1 : moves.get(hovered).from(), 0xFFE0A030);
        graphics.drawString(this.font, "Nach Sortierung", gridLeft, top + 86, 0xFF7EDFFF, false);
        drawGrid(graphics, target, gridLeft, top + 96,
                hovered < 0 ? -1 : moves.get(hovered).to(), 0xFF3CCB7F);

        String status = !parent.getMenu().getCarried().isEmpty() ? "Item am Mauszeiger ist nicht enthalten!"
                : moves.isEmpty() ? "Nichts zu verschieben."
                : "Nur Vorschau - " + moves.size() + " Schritte - Seite " + (page + 1) + "/" + pageCount();
        graphics.drawString(this.font, status, left + 10, top + 154, 0xFFFFD37A, false);

        for (int row = 0; row < shown; row++) {
            SortPlanner.Move move = moves.get(first + row);
            String text = position(move.from()) + " → " + position(move.to()) + ": " + move.count() + "× "
                    + current.get(move.from()).getHoverName().getString();
            graphics.drawString(this.font, this.font.plainSubstrByWidth(text, PANEL_WIDTH - 20),
                    left + 10, top + 166 + row * 10, first + row == hovered ? 0xFFFFFFFF : 0xFFB8C4D4, false);
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private static String position(int slot) {
        return "R" + (slot / 9 + 1) + " S" + (slot % 9 + 1);
    }

    private void drawGrid(GuiGraphics graphics, List<ItemStack> stacks, int left, int top,
                          int highlighted, int highlightColor) {
        for (int i = 0; i < stacks.size(); i++) {
            int x = left + (i % 9) * 18;
            int y = top + (i / 9) * 18;
            graphics.fill(x, y, x + 17, y + 17, i == highlighted ? highlightColor : 0xFF2A3447);
            ItemStack stack = stacks.get(i);
            if (!stack.isEmpty()) {
                graphics.renderItem(stack, x, y);
                graphics.renderItemDecorations(this.font, stack, x, y);
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
