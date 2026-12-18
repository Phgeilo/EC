package de.nexusai.inventory;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Fügt die Nexus-Schaltflächen in Endertruhe und Spielerinventar ein. */
final class NexusContainerIntegration {
    // Vanilla-Maße: Kiste (114 + 18 je Reihe) und Spielerinventar
    private static final int CONTAINER_WIDTH = 176;
    private static final int INVENTORY_HEIGHT = 166;
    private static final int BUTTON_WIDTH = 50;

    private static AbstractContainerMenu trustedMenu;
    private static String lastInfo = "Noch kein Fenster geöffnet.";

    private NexusContainerIntegration() {
    }

    /** Was beim letzten geöffneten Container erkannt wurde (für die Diagnose im Dashboard). */
    static String lastInfo() {
        return lastInfo;
    }

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof ContainerScreen chest) {
                EnderChestDetector.Verdict verdict = verdict(chest);
                lastInfo = "Kiste mit " + chestSlots(chest) + " Slots, Titel '" + chest.getTitle().getString()
                        + "' (" + titleKey(chest) + "): "
                        + (verdict.enderChest() ? "Endertruhe erkannt" : "nicht erkannt") + " - " + verdict.reason();
                if (verdict.enderChest()) {
                    addChestButtons(chest, width, height);
                }
            } else if (screen instanceof InventoryScreen inventory) {
                // Oberhalb des Fensters, damit das Rezeptbuch nicht stört
                Screens.getButtons(screen).add(button(inventory, true,
                        width / 2 - BUTTON_WIDTH / 2, Math.max(2, (height - INVENTORY_HEIGHT) / 2 - 22)));
            } else if (screen instanceof AbstractContainerScreen<?>) {
                lastInfo = screen.getClass().getSimpleName() + ": nicht unterstützt";
            }
        });
    }

    private static void addChestButtons(ContainerScreen chest, int width, int height) {
        int guiHeight = 114 + chestSlots(chest) / 9 * 18;
        int y = Math.max(2, (height - guiHeight) / 2);
        // Rechts neben dem Fenster, sonst links, sonst am Rand (Schaltflächen bleiben immer sichtbar)
        int right = (width + CONTAINER_WIDTH) / 2 + 4;
        int left = (width - CONTAINER_WIDTH) / 2 - BUTTON_WIDTH - 4;
        int x = right + BUTTON_WIDTH <= width - 2 ? right : left >= 2 ? left : width - BUTTON_WIDTH - 2;
        Screens.getButtons(chest).add(button(chest, false, x, y));
        Screens.getButtons(chest).add(Button.builder(Component.literal("Shulker"),
                        b -> Minecraft.getInstance().setScreen(new NexusShulkerScreen(chest)))
                .bounds(x, y + 24, BUTTON_WIDTH, 20).build());
    }

    private static Button button(AbstractContainerScreen<?> parent, boolean inventory, int x, int y) {
        return Button.builder(Component.literal("Nexus"),
                        b -> Minecraft.getInstance().setScreen(new NexusSortPreviewScreen(parent, inventory)))
                .bounds(x, y, BUTTON_WIDTH, 20)
                .build();
    }

    static int chestSlots(ContainerScreen screen) {
        return screen.getMenu().getContainer().getContainerSize();
    }

    private static String titleKey(ContainerScreen screen) {
        return screen.getTitle().getContents() instanceof TranslatableContents title ? title.getKey() : "";
    }

    /**
     * Der Client erfährt nur Größe und Titel des Containers. Erkannt wird deshalb der Vanilla-Titel,
     * ein Rechtsklick auf eine Endertruhe kurz vorher oder ein Titel-Stichwort aus der Konfiguration.
     */
    static EnderChestDetector.Verdict verdict(ContainerScreen screen) {
        AbstractContainerMenu menu = screen.getMenu();
        if (menu == trustedMenu) {
            return new EnderChestDetector.Verdict(true, "bereits erkannt");
        }
        EnderChestDetector.Verdict verdict = EnderChestDetector.detect(true, chestSlots(screen), titleKey(screen),
                screen.getTitle().getString(), NexusClient.millisSinceEnderChestClick(),
                NexusClient.config().enderChestKeywords());
        if (verdict.enderChest()) {
            trustedMenu = menu;
            NexusClient.consumeEnderChestClick();
        }
        return verdict;
    }

    static boolean isEnderChest(ContainerScreen screen) {
        return verdict(screen).enderChest();
    }

    /** Das Fenster wurde durch unseren eigenen Rechtsklick auf die Endertruhe geöffnet. */
    static void trust(ContainerScreen screen) {
        trustedMenu = screen.getMenu();
    }
}
