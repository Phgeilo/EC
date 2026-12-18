package de.nexusai.inventory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Erkennung der Endertruhe und eigene Profile. */
public final class ConfigAndDetectorTest {
    public static void main(String[] args) throws IOException {
        detector();
        profiles();
        slots();
        System.out.println("Endertruhen-Erkennung und Profilverwaltung: alle Tests bestanden");
    }

    private static void detector() {
        List<String> words = List.of("ender chest", "endertruhe");
        check(EnderChestDetector.detect(true, 27, "container.enderchest", "Ender Chest", -1, words).enderChest(), "Vanilla");
        check(EnderChestDetector.detect(true, 54, "container.enderchest", "Ender Chest", -1, words).enderChest(), "54 Slots");
        check(EnderChestDetector.detect(true, 27, "", "Mein Spezialtitel", 1200, words).enderChest(), "Rechtsklick");
        check(!EnderChestDetector.detect(true, 27, "", "Mein Spezialtitel", 3001, words).enderChest(), "Rechtsklick zu alt");
        check(!EnderChestDetector.detect(true, 27, "", "Mein Spezialtitel", -1, words).enderChest(), "Normale Kiste");
        check(EnderChestDetector.detect(true, 27, "", "§bEnder Chest §7(Rang)", -1, words).enderChest(), "Stichwort");
        check(!EnderChestDetector.detect(true, 27, "", "Enderman-Shop", -1, words).enderChest(), "Enderman-Shop");
        check(!EnderChestDetector.detect(false, 27, "container.enderchest", "", 0, words).enderChest(), "kein Kistenmenü");
        check(!EnderChestDetector.detect(true, 5, "container.enderchest", "", 0, words).enderChest(), "ungültige Größe");
        check(!EnderChestDetector.detect(true, 63, "container.enderchest", "", 0, words).enderChest(), "zu groß");
    }

    private static void profiles() throws IOException {
        Path file = Files.createTempFile("nexus", ".properties");
        Files.delete(file);
        NexusConfig config = new NexusConfig(file);
        check(config.profileNames().size() == 5, "5 Standardprofile");
        check(NexusConfig.cleanName("  Mein   PvP-Set ").equals("Mein PvP-Set"), "Name bereinigt");
        check(NexusConfig.cleanName("survival") == null, "Standardname reserviert");
        check(NexusConfig.cleanName("") == null && NexusConfig.cleanName("a=b") == null
                && NexusConfig.cleanName("x".repeat(21)) == null, "ungültige Namen");

        check(config.saveUserProfile("Mein PvP-Set", "PVP,FOOD,MISC"), "speichern");
        check(config.profileLabel().equals("Mein PvP-Set") && config.order().get(0).equals("PVP"), "aktiv");
        check(!config.saveUserProfile("mining", "PVP"), "Standardname abgelehnt");

        NexusConfig reloaded = new NexusConfig(file);
        check(reloaded.profileLabel().equals("Mein PvP-Set") && reloaded.userProfileOrder("Mein PvP-Set").equals("PVP,FOOD,MISC"),
                "Neustart");
        check(reloaded.profileNames().size() == 6, "6 Profile");

        reloaded.saveUserProfile("mein pvp-set", "MISC,FOOD"); // gleicher Name, andere Schreibweise: ersetzt
        check(reloaded.userProfileNames().equals(List.of("mein pvp-set")), "ersetzt statt doppelt");

        reloaded.cycleProfile();
        check(reloaded.profileLabel().equals("Crystal PvP"), "Wechsel nach dem letzten Profil: " + reloaded.profileLabel());
        for (int i = 0; i < 5; i++) {
            reloaded.cycleProfile();
        }
        check(reloaded.profileLabel().equals("mein pvp-set"), "Rundlauf");
        check(reloaded.selectByName("SURVIVAL") && reloaded.profile() == SortProfile.SURVIVAL, "Standard per Name");

        reloaded.selectByName("mein pvp-set");
        reloaded.deleteUserProfile("mein pvp-set");
        check(reloaded.profileLabel().equals("Survival") && reloaded.userProfileNames().isEmpty(), "gelöscht");
        check(new NexusConfig(file).userProfileNames().isEmpty(), "Löschen gespeichert");

        Files.writeString(file, "profile=SURVIVAL\nactive_user_profile=Gibtsnicht\nuserprofile.Ok=PVP\nuserprofile.a=b=c\n");
        NexusConfig odd = new NexusConfig(file);
        check(odd.profileLabel().equals("Survival") && odd.userProfileNames().contains("Ok"), "unbekanntes aktives Profil");
        check(odd.enderChestKeywords().contains("endertruhe"), "Stichwörter");
        Files.delete(file);
    }

    private static void slots() {
        int[] chest = SlotLayout.ids(false, 27, true);
        check(chest.length == 27 && chest[0] == 0 && chest[26] == 26, "Endertruhe 27");
        check(SlotLayout.ids(false, 54, false).length == 54, "Endertruhe 54");
        int[] main = SlotLayout.ids(true, 27, false);
        check(main.length == 27 && main[0] == 9 && main[26] == 35, "Inventar ohne Hotbar");
        int[] withHotbar = SlotLayout.ids(true, 27, true);
        check(withHotbar.length == 36 && withHotbar[35] == 44, "Inventar mit Hotbar");
        for (int id : withHotbar) {
            check(id >= 9 && id <= 44, "Rüstung, Handwerk und Zweithand bleiben unberührt");
        }
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new AssertionError(message);
        }
    }
}
