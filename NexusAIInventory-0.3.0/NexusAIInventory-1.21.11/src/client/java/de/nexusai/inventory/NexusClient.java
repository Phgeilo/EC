package de.nexusai.inventory;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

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
        openDashboardKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.nexus_ai_inventory.open_dashboard",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_O,
                CATEGORY
        ));

        config = new NexusConfig(FabricLoader.getInstance().getConfigDir().resolve("nexus_ai_inventory.properties"));
        NexusContainerIntegration.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openDashboardKey.consumeClick()) {
                client.setScreen(new NexusDashboardScreen());
            }
        });
    }
}
