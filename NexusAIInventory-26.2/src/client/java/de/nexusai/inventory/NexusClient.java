package de.nexusai.inventory;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
// 26.x: KeyBindingHelper -> KeyMappingHelper (Modul fabric-key-mapping-api-v1)
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class NexusClient implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("nexus_ai_inventory", "main"));

    private static KeyMapping openDashboardKey;
    private static NexusConfig config;

    static NexusConfig config() {
        return config;
    }

    @Override
    public void onInitializeClient() {
        openDashboardKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.nexus_ai_inventory.open_dashboard",
                InputConstants.Type.KEYSYM,
                InputConstants.KEY_O,
                CATEGORY
        ));

        config = new NexusConfig(FabricLoader.getInstance().getConfigDir().resolve("nexus_ai_inventory.properties"));
        NexusContainerIntegration.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openDashboardKey.consumeClick()) {
                // 26.x: Screen-Verwaltung liegt in Gui (vorher Minecraft#setScreen)
                client.gui.setScreen(new NexusDashboardScreen());
            }
        });
    }
}
