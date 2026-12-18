package de.nexusai.inventory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/** Einstellungen und eigene Profile in config/nexus_ai_inventory.properties. */
public final class NexusConfig {
    private static final String DEFAULT_CUSTOM =
            "minecraft:totem_of_undying,WEAPONS,ARMOR,TOOLS,FOOD,POTIONS,PVP,BLOCKS,ORES,REDSTONE,STORAGE,MISC";
    private static final String DEFAULT_KEYWORDS = "ender chest,enderchest,endertruhe";
    private static final String USER_PREFIX = "userprofile.";

    private final Path file;
    private SortProfile profile = SortProfile.SURVIVAL;
    private String activeUser = "";
    private final Map<String, String> userProfiles = new LinkedHashMap<>();
    private String customOrder = DEFAULT_CUSTOM;
    private String enderKeywords = DEFAULT_KEYWORDS;
    private boolean includeHotbar;
    private int clickDelayTicks = 8;
    private boolean shulkerAutomation;
    private int shulkerPhaseLimit = 6;
    private boolean lookAtTarget = true;
    private String theme = "CYAN";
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
            enderKeywords = properties.getProperty("ender_chest_title_keywords", enderKeywords);
            includeHotbar = Boolean.parseBoolean(properties.getProperty("include_hotbar", "false").trim());
            int delay = Integer.parseInt(properties.getProperty("click_delay_ticks", "8").trim());
            clickDelayTicks = Math.max(4, Math.min(60, delay));
            shulkerAutomation = Boolean.parseBoolean(properties.getProperty("shulker_automation", "false").trim());
            shulkerPhaseLimit = Math.max(1, Math.min(6,
                    Integer.parseInt(properties.getProperty("shulker_phase_limit", "6").trim())));
            lookAtTarget = Boolean.parseBoolean(properties.getProperty("look_at_target", "true").trim());
            theme = UiTheme.Accent.byName(properties.getProperty("ui_theme", "CYAN").trim()).name();
            userProfiles.clear();
            for (String key : properties.stringPropertyNames()) {
                String name = key.startsWith(USER_PREFIX) ? cleanName(key.substring(USER_PREFIX.length())) : null;
                if (name != null) {
                    userProfiles.put(name, properties.getProperty(key));
                }
            }
            activeUser = properties.getProperty("active_user_profile", "").trim();
            if (!userProfiles.containsKey(activeUser)) {
                activeUser = "";
            }
        } catch (IOException | IllegalArgumentException e) {
            error = "Konfiguration fehlerhaft: " + e.getMessage();
        }
    }

    public void save() {
        Properties properties = new Properties();
        properties.setProperty("profile", profile.name());
        properties.setProperty("active_user_profile", activeUser);
        properties.setProperty("custom_order", customOrder);
        properties.setProperty("ender_chest_title_keywords", enderKeywords);
        properties.setProperty("include_hotbar", Boolean.toString(includeHotbar));
        properties.setProperty("click_delay_ticks", Integer.toString(clickDelayTicks));
        properties.setProperty("shulker_automation", Boolean.toString(shulkerAutomation));
        properties.setProperty("shulker_phase_limit", Integer.toString(shulkerPhaseLimit));
        properties.setProperty("look_at_target", Boolean.toString(lookAtTarget));
        properties.setProperty("ui_theme", theme);
        userProfiles.forEach((name, order) -> properties.setProperty(USER_PREFIX + name, order));
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            properties.store(writer, "Nexus AI Inventory - Reihenfolgen: Kategorien oder Item-IDs, mit Komma");
        } catch (IOException e) {
            error = "Konfiguration nicht gespeichert: " + e.getMessage();
        }
    }

    // ---- Profile ----

    /** Gültiger Profilname (1-20 Zeichen) oder null. Standardprofile sind reserviert. */
    public static String cleanName(String raw) {
        String name = raw == null ? "" : raw.trim().replaceAll("\\s+", " ");
        if (!name.matches("[\\p{L}\\p{N} _-]{1,20}")) {
            return null;
        }
        for (SortProfile builtIn : SortProfile.values()) {
            if (builtIn.label().equalsIgnoreCase(name)) {
                return null;
            }
        }
        return name;
    }

    public SortProfile profile() {
        return profile;
    }

    /** Wählt ein Standardprofil. */
    public void setProfile(SortProfile value) {
        profile = value;
        activeUser = "";
        save();
    }

    public String profileLabel() {
        return activeUser.isEmpty() ? profile.label() : activeUser;
    }

    public List<String> order() {
        return activeUser.isEmpty() ? profile.order(SortProfile.parseOrder(customOrder))
                : SortProfile.parseOrder(userProfiles.get(activeUser));
    }

    /** Standardprofile zuerst, danach eigene Profile. */
    public List<String> profileNames() {
        List<String> names = new ArrayList<>();
        Arrays.stream(SortProfile.values()).forEach(p -> names.add(p.label()));
        names.addAll(userProfiles.keySet());
        return names;
    }

    public List<String> userProfileNames() {
        return new ArrayList<>(userProfiles.keySet());
    }

    public boolean isUserProfile(String name) {
        return userProfiles.containsKey(name);
    }

    public String userProfileOrder(String name) {
        return userProfiles.getOrDefault(name, "");
    }

    /** Wählt ein Profil nach Anzeigename (Standard oder eigenes, Groß-/Kleinschreibung egal). */
    public boolean selectByName(String name) {
        for (SortProfile builtIn : SortProfile.values()) {
            if (builtIn.label().equalsIgnoreCase(name)) {
                setProfile(builtIn);
                return true;
            }
        }
        for (String user : userProfiles.keySet()) {
            if (user.equalsIgnoreCase(name)) {
                activeUser = user;
                save();
                return true;
            }
        }
        return false;
    }

    public void cycleProfile() {
        List<String> names = profileNames();
        int next = (names.indexOf(profileLabel()) + 1) % names.size();
        selectByName(names.get(next));
    }

    /** @return false bei ungültigem Namen */
    public boolean saveUserProfile(String rawName, String order) {
        String name = cleanName(rawName);
        if (name == null) {
            return false;
        }
        userProfiles.keySet().removeIf(existing -> existing.equalsIgnoreCase(rawName.trim()));
        userProfiles.put(name, order);
        activeUser = name;
        save();
        return true;
    }

    public void deleteUserProfile(String name) {
        userProfiles.remove(name);
        if (activeUser.equals(name)) {
            activeUser = "";
        }
        save();
    }

    // ---- Einstellungen ----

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

    public void setClickDelayTicks(int value) {
        clickDelayTicks = Math.max(4, Math.min(60, value));
        save();
    }

    public boolean shulkerAutomation() {
        return shulkerAutomation;
    }

    public void setShulkerAutomation(boolean value) {
        shulkerAutomation = value;
        save();
    }

    public int shulkerPhaseLimit() {
        return shulkerPhaseLimit;
    }

    public void setShulkerPhaseLimit(int value) {
        shulkerPhaseLimit = Math.max(1, Math.min(6, value));
        save();
    }

    /** Dreht die Blickrichtung auf das Ziel, damit Server (und Anti-Cheat) eine stimmige Interaktion sehen. */
    public boolean lookAtTarget() {
        return lookAtTarget;
    }

    public void setLookAtTarget(boolean value) {
        lookAtTarget = value;
        save();
    }

    public UiTheme.Accent theme() {
        return UiTheme.Accent.byName(theme);
    }

    public void setTheme(UiTheme.Accent accent) {
        theme = accent.name();
        save();
    }

    /** Titel-Stichwörter für Server mit eigenem Endertruhen-Titel. */
    public List<String> enderChestKeywords() {
        return SortProfile.parseOrder(enderKeywords).stream().map(String::toLowerCase).toList();
    }

    public String error() {
        return error;
    }
}
