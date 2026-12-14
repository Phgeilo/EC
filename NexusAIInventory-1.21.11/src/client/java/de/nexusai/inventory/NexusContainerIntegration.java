package de.nexusai.inventory;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/** Fügt die Nexus-Schaltfläche in den Enderchest-Bildschirm ein. */
final class NexusContainerIntegration {
    private static final int ENDER_CHEST_SLOTS = 27;
    // Vanilla-Maße einer dreireihigen Kiste
    private static final int CHEST_WIDTH = 176;
    private static final int CHEST_HEIGHT = 168;

    private NexusContainerIntegration() {
    }

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof ContainerScreen chest && isEnderChest(chest)) {
                Screens.getButtons(screen).add(Button.builder(Component.literal("Nexus"),
                                button -> client.setScreen(new NexusSortPreviewScreen(chest)))
                        .bounds((width + CHEST_WIDTH) / 2 + 4, (height - CHEST_HEIGHT) / 2, 50, 20)
                        .build());
            }
        });
    }

    /**
     * Der Client erfährt nur Größe und Titel des Containers. Erkannt wird deshalb der
     * Vanilla-Titel "container.enderchest" mit 27 Slots, in jeder Spielsprache.
     */
    private static boolean isEnderChest(ContainerScreen screen) {
        return screen.getMenu().getContainer().getContainerSize() == ENDER_CHEST_SLOTS
                && screen.getTitle().getContents() instanceof TranslatableContents title
                && title.getKey().equals("container.enderchest");
    }
}
