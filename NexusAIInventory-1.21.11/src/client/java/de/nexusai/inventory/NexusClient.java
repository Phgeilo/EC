package de.nexusai.inventory;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.EnderChestBlock;
import org.lwjgl.glfw.GLFW;

public final class NexusClient implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("nexus_ai_inventory", "main"));

    private static KeyMapping openDashboardKey;
    private static KeyMapping cancelKey;
    private static BlockPos lastEnderChest;
    private static volatile long enderChestClickMillis = -1;

    /** Millisekunden seit dem letzten Rechtsklick auf eine Endertruhe, -1 wenn keiner (mehr) gilt. */
    static long millisSinceEnderChestClick() {
        long time = enderChestClickMillis;
        return time < 0 ? -1 : System.currentTimeMillis() - time;
    }

    static void consumeEnderChestClick() {
        enderChestClickMillis = -1;
    }

    /** Zuletzt per Rechtsklick geöffnete Endertruhe (nur Hinweis, wird vor der Nutzung geprüft). */
    static BlockPos lastEnderChest() {
        return lastEnderChest;
    }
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

        cancelKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.nexus_ai_inventory.cancel_shulker",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                CATEGORY
        ));

        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player instanceof LocalPlayer
                    && level.getBlockState(hit.getBlockPos()).getBlock() instanceof EnderChestBlock) {
                lastEnderChest = hit.getBlockPos().immutable();
                enderChestClickMillis = System.currentTimeMillis();
            }
            return InteractionResult.PASS;
        });

        config = new NexusConfig(FabricLoader.getInstance().getConfigDir().resolve("nexus_ai_inventory.properties"));
        NexusContainerIntegration.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openDashboardKey.consumeClick()) {
                client.setScreen(new NexusDashboardScreen());
            }
            while (cancelKey.consumeClick()) {
                NexusShulkerRunner.cancel();
            }
            NexusShulkerRunner.tick(client);
            EnderChestOpener.tick(client);
        });
    }
}
