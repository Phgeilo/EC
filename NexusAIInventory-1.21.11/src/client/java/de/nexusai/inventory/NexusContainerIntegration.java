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

/** Fügt die Nexus-Schaltfläche in Endertruhe und Spielerinventar ein. */
final class NexusContainerIntegration {
    private static final int ENDER_CHEST_SLOTS = 27;
    // Vanilla-Maße: dreireihige Kiste und Spielerinventar
    private static final int CONTAINER_WIDTH = 176;
    private static final int CHEST_HEIGHT = 168;
    private static final int INVENTORY_HEIGHT = 166;

    private NexusContainerIntegration() {
    }

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof ContainerScreen chest && isEnderChest(chest)) {
                int x = (width + CONTAINER_WIDTH) / 2 + 4;
                int y = (height - CHEST_HEIGHT) / 2;
                Screens.getButtons(screen).add(button(chest, false, x, y));
                Screens.getButtons(screen).add(Button.builder(Component.literal("Shulker"),
                                b -> Minecraft.getInstance().setScreen(new NexusShulkerScreen(chest)))
                        .bounds(x, y + 24, 50, 20).build());
            } else if (screen instanceof InventoryScreen inventory) {
                // Oberhalb des Fensters, damit das Rezeptbuch nicht stört
                Screens.getButtons(screen).add(button(inventory, true,
                        width / 2 - 25, (height - INVENTORY_HEIGHT) / 2 - 22));
            }
        });
    }

    private static Button button(AbstractContainerScreen<?> parent, boolean inventory, int x, int y) {
        return Button.builder(Component.literal("Nexus"),
                        b -> Minecraft.getInstance().setScreen(new NexusSortPreviewScreen(parent, inventory)))
                .bounds(x, y, 50, 20)
                .build();
    }

    /**
     * Der Client erfährt nur Größe und Titel des Containers. Erkannt wird deshalb der
     * Vanilla-Titel "container.enderchest" mit 27 Slots, in jeder Spielsprache.
     */
    static boolean isEnderChest(ContainerScreen screen) {
        return screen.getMenu().getContainer().getContainerSize() == ENDER_CHEST_SLOTS
                && screen.getTitle().getContents() instanceof TranslatableContents title
                && title.getKey().equals("container.enderchest");
    }
}
