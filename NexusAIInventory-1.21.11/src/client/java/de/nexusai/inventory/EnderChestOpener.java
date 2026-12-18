package de.nexusai.inventory;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/**
 * Öffnet die Endertruhe vor dir mit einem regulären Rechtsklick ({@code useItemOn}) und zeigt danach
 * die gewünschte Nexus-Oberfläche. Unabhängig davon, wie der Server die Truhe nennt.
 */
final class EnderChestOpener {
    enum Then { SORT, SHULKER }

    private static MinecraftShulkerPort port;
    private static Then then;
    private static int step;
    private static int ticks;
    private static String status = "";

    private EnderChestOpener() {
    }

    static boolean running() {
        return port != null;
    }

    static String status() {
        return running() ? "Öffne die Endertruhe ..." : status;
    }

    /** @return Problem oder null; bei null bitte das Fenster schließen, die Mod übernimmt */
    static String start(Then next) {
        if (running() || NexusShulkerRunner.running()) {
            return "Es läuft bereits eine Aktion.";
        }
        if (Minecraft.getInstance().player == null) {
            return "Du bist nicht in einer Welt.";
        }
        MinecraftShulkerPort candidate = new MinecraftShulkerPort(NexusClient.config());
        String problem = candidate.preflightOpenChest();
        if (problem != null) {
            return problem;
        }
        port = candidate;
        then = next;
        step = 0;
        ticks = 0;
        status = "";
        return null;
    }

    static void cancel() {
        if (running()) {
            finish("Abgebrochen.");
        }
    }

    static void tick(Minecraft client) {
        if (port == null) {
            return;
        }
        LocalPlayer player = client.player;
        if (player == null || !player.isAlive()) {
            port = null;
            return;
        }
        if (port.moved()) {
            finish("Abgebrochen: du hast dich bewegt.");
            return;
        }
        if (client.screen instanceof ContainerScreen chest && step >= 2) {
            // Der Server hat auf unseren Rechtsklick geantwortet: das ist die Endertruhe
            NexusContainerIntegration.trust(chest);
            Screen next = then == Then.SORT ? new NexusSortPreviewScreen(chest, false) : new NexusShulkerScreen(chest);
            finish("");
            client.setScreen(next);
            return;
        }
        if (client.screen != null) {
            finish("Abgebrochen: ein anderes Fenster wurde geöffnet.");
            return;
        }
        ticks++;
        if (step == 0) {
            port.aim(ShulkerPort.Action.OPEN_CHEST);
            step = 1;
            ticks = 0;
        } else if (step == 1) {
            if (ticks >= 2) {
                port.act(ShulkerPort.Action.OPEN_CHEST);
                step = 2;
                ticks = 0;
            }
        } else if (ticks > 60) {
            finish("Die Endertruhe ließ sich nicht öffnen (Server lehnt ab oder Schutzgebiet).");
        }
    }

    private static void finish(String text) {
        port = null;
        status = text;
        Minecraft client = Minecraft.getInstance();
        if (!text.isEmpty() && client.player != null) {
            client.player.displayClientMessage(Component.literal("[Nexus] " + text), false);
        }
    }
}
