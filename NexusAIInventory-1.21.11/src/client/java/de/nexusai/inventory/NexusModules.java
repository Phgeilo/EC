package de.nexusai.inventory;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;

/** Die Module des Dashboards. Jedes gibt ein Problem als Text zurück oder null bei Erfolg. */
final class NexusModules {
    private NexusModules() {
    }

    /** Öffnet die Endertruhe vor dem Spieler per Rechtsklick und zeigt danach die gewählte Oberfläche. */
    static String openEnderChest(EnderChestOpener.Then then) {
        String problem = EnderChestOpener.start(then);
        if (problem == null) {
            Minecraft.getInstance().setScreen(null);
        }
        return problem;
    }

    static String sortInventory() {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null) {
            return "Du bist nicht in einer Welt.";
        }
        if (player.isCreative() || player.isSpectator()) {
            return "Im Creative- und Zuschauermodus nicht unterstützt.";
        }
        client.setScreen(new NexusSortPreviewScreen(new InventoryScreen(player), true));
        return null;
    }
}
