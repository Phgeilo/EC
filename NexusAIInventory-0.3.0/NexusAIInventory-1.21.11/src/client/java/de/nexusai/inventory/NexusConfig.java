package de.nexusai.inventory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

/** Einstellungen in config/nexus_ai_inventory.properties. */
public final class NexusConfig {
    private static final String DEFAULT_CUSTOM =
            "minecraft:totem_of_undying,WEAPONS,ARMOR,TOOLS,FOOD,POTIONS,PVP,BLOCKS,ORES,REDSTONE,STORAGE,MISC";

    private final Path file;
    private SortProfile profile = SortProfile.SURVIVAL;
    private String customOrder = DEFAULT_CUSTOM;
    private boolean includeHotbar;
    private int clickDelayTicks = 8;
    private String error = "";

    public NexusConfig(Path file) {
        this.file = file;
        reload();
    }

    public void reload() {
        error = "";
        if (!Files.exists(file)) {
            save();
            return;
        }
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
            profile = SortProfile.valueOf(properties.getProperty("profile", profile.name()).trim());
            customOrder = properties.getProperty("custom_order", customOrder);
            includeHotbar = Boolean.parseBoolean(properties.getProperty("include_hotbar", "false").trim());
            int delay = Integer.parseInt(properties.getProperty("click_delay_ticks", "8").trim());
            clickDelayTicks = Math.max(4, Math.min(60, delay));
        } catch (IOException | IllegalArgumentException e) {
            error = "Konfiguration fehlerhaft: " + e.getMessage();
        }
    }

    public void save() {
        Properties properties = new Properties();
        properties.setProperty("profile", profile.name());
        properties.setProperty("custom_order", customOrder);
        properties.setProperty("include_hotbar", Boolean.toString(includeHotbar));
        properties.setProperty("click_delay_ticks", Integer.toString(clickDelayTicks));
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            properties.store(writer, "Nexus AI Inventory - custom_order: Kategorien oder Item-IDs, mit Komma");
        } catch (IOException e) {
            error = "Konfiguration nicht gespeichert: " + e.getMessage();
        }
    }

    public SortProfile profile() {
        return profile;
    }

    public void setProfile(SortProfile value) {
        profile = value;
        save();
    }

    public List<String> order() {
        return profile.order(SortProfile.parseOrder(customOrder));
    }

    public boolean includeHotbar() {
        return includeHotbar;
    }

    public void toggleHotbar() {
        includeHotbar = !includeHotbar;
        save();
    }

    public int clickDelayTicks() {
        return clickDelayTicks;
    }

    public String error() {
        return error;
    }
}
