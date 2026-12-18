package de.nexusai.inventory;

import java.util.Locale;

/** Die bisherige Befehlszeile (0.1.0 bis 0.4.0), jetzt als Abschnitt "Befehle" im Dashboard. */
final class NexusCommands {
    static final String HELP = "hilfe | status | sortiere ec | sortiere inventar | profil <name> | "
            + "shulker an/aus | shulker phase <1-6> | shulker status | tempo <4-40> | thema <farbe> | abbrechen";

    private NexusCommands() {
    }

    static String run(String raw) {
        String command = raw.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        NexusConfig config = NexusClient.config();
        switch (command) {
            case "" -> {
                return "Befehl eingeben, z. B. 'hilfe'.";
            }
            case "hilfe" -> {
                return HELP;
            }
            case "status" -> {
                return "Profil: " + config.profileLabel() + ". Shulker-Automatik: "
                        + (config.shulkerAutomation() ? "an" : "aus") + ". " + NexusShulkerRunner.status();
            }
            case "sortiere ec" -> {
                String problem = NexusModules.openEnderChest(EnderChestOpener.Then.SORT);
                return problem != null ? problem : "Öffne die Endertruhe ...";
            }
            case "sortiere inventar" -> {
                String problem = NexusModules.sortInventory();
                return problem != null ? problem : "Inventar-Vorschau geöffnet.";
            }
            case "shulker an", "shulker aus" -> {
                config.setShulkerAutomation(command.endsWith("an"));
                return "Shulker-Automatik: " + (command.endsWith("an") ? "an" : "aus") + ".";
            }
            case "shulker status" -> {
                return NexusShulkerRunner.status();
            }
            case "abbrechen" -> {
                NexusShulkerRunner.cancel();
                EnderChestOpener.cancel();
                return "Abbruch angefordert.";
            }
            default -> {
            }
        }
        if (command.startsWith("shulker phase ")) {
            try {
                config.setShulkerPhaseLimit(Integer.parseInt(command.substring(14)));
                return "Phasen-Limit: " + config.shulkerPhaseLimit() + " von 6.";
            } catch (NumberFormatException e) {
                return "Bitte eine Zahl von 1 bis 6 angeben.";
            }
        }
        if (command.startsWith("tempo ")) {
            try {
                config.setClickDelayTicks(Integer.parseInt(command.substring(6)));
                return "Wartezeit: " + config.clickDelayTicks() + " Ticks pro Klick.";
            } catch (NumberFormatException e) {
                return "Bitte eine Zahl von 4 bis 40 angeben.";
            }
        }
        if (command.startsWith("thema ")) {
            config.setTheme(UiTheme.Accent.byName(command.substring(6)));
            return "Design: " + config.theme().label();
        }
        if (command.startsWith("profil ")) {
            String name = command.substring(7);
            if (name.equals("crystal")) {
                name = "crystal pvp";
            }
            return config.selectByName(name) ? "Profil gewählt: " + config.profileLabel()
                    : "Unbekanntes Profil: " + name;
        }
        return "Befehl nicht erkannt. Tippe 'hilfe'.";
    }
}
