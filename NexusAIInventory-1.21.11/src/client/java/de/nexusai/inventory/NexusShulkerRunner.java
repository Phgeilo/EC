package de.nexusai.inventory;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Hält den laufenden Vorgang und treibt ihn pro Client-Tick an. Immer nur ein Vorgang gleichzeitig. */
final class NexusShulkerRunner {
    private static ShulkerController controller;
    private static int ticks;

    private NexusShulkerRunner() {
    }

    static boolean running() {
        return controller != null && controller.running();
    }

    static String status() {
        return controller == null ? "Keine Shulker-Verarbeitung aktiv." : controller.progressText();
    }

    /** @param slot Truhen-Slot einer einzelnen Shulker oder -1 für alle. @return Problem oder null */
    static String start(int slot) {
        NexusConfig config = NexusClient.config();
        if (running()) {
            return "Es läuft bereits eine Verarbeitung.";
        }
        if (!config.shulkerAutomation()) {
            return "Shulker-Automatik ist aus (Dashboard: 'shulker an').";
        }
        MinecraftShulkerPort port = new MinecraftShulkerPort(config);
        String problem = port.preflight();
        if (problem != null) {
            return problem;
        }
        controller = new ShulkerController(port, config.clickDelayTicks(), config.shulkerPhaseLimit());
        if (slot < 0) {
            controller.startAll();
        } else {
            controller.startSingle(slot);
        }
        ticks = 0;
        return null;
    }

    static void cancel() {
        if (running()) {
            controller.requestCancel();
        }
    }

    static void tick(Minecraft client) {
        if (controller == null) {
            return;
        }
        if (client.player == null) {
            controller = null;
            return;
        }
        controller.tick();
        if (controller.running()) {
            if (++ticks % 20 == 1) {
                client.player.displayClientMessage(Component.literal("[Nexus] " + controller.progressText()), true);
            }
        } else {
            client.player.displayClientMessage(Component.literal("[Nexus] " + controller.phase() + ": "
                    + controller.message()), false);
            NexusHistory.add("Shulker-Automatik", controller.phase() + ": " + controller.message());
            controller = null;
        }
    }
}
