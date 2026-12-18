package de.nexusai.inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Bearbeitungsstand des Sortierlogik-Editors im Dashboard. Reines Java. */
public final class LogicEditor {
    private final List<String> tokens = new ArrayList<>();
    private String original;
    private String message = "";
    private int revision;

    public List<String> tokens() {
        return tokens;
    }

    public String original() {
        return original;
    }

    public String message() {
        return message;
    }

    /** Zählt hoch, wenn ein anderes Profil geladen wurde (die Oberfläche übernimmt dann den Namen). */
    public int revision() {
        return revision;
    }

    public void startNew(List<String> basedOn) {
        tokens.clear();
        tokens.addAll(basedOn);
        original = null;
        message = "";
        revision++;
    }

    public void load(String name, String order) {
        tokens.clear();
        tokens.addAll(SortProfile.parseOrder(order));
        original = name;
        message = "";
        revision++;
    }

    public void move(int index, int delta) {
        int target = index + delta;
        if (index >= 0 && index < tokens.size() && target >= 0 && target < tokens.size()) {
            tokens.add(target, tokens.remove(index));
        }
    }

    public void remove(int index) {
        if (index >= 0 && index < tokens.size()) {
            tokens.remove(index);
        }
    }

    public void toggleBack(int index) {
        if (index >= 0 && index < tokens.size()) {
            SortRule rule = SortRule.parse(tokens.get(index));
            tokens.set(index, new SortRule(rule.kind(), rule.value(), !rule.back()).token());
        }
    }

    public boolean addCategory(ItemCategory category) {
        return add(category.name());
    }

    /** Item-ID; ohne Namensraum wird "minecraft:" ergänzt. */
    public boolean addItem(String raw) {
        String id = raw.trim().toLowerCase(Locale.ROOT);
        if (!id.contains(":")) {
            id = "minecraft:" + id;
        }
        if (!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")) {
            message = "Ungültige Item-ID.";
            return false;
        }
        return add(id);
    }

    /** Textteil der ID, z. B. "sword" trifft alle Schwerter. */
    public boolean addContains(String raw) {
        String text = raw.trim().toLowerCase(Locale.ROOT);
        if (text.startsWith("~")) {
            text = text.substring(1);
        }
        if (!text.matches("[a-z0-9_]{1,30}")) {
            message = "Textteil: 1-30 Zeichen (a-z, 0-9, _).";
            return false;
        }
        return add("~" + text);
    }

    private boolean add(String token) {
        if (tokens.contains(token)) {
            message = "Diese Regel gibt es schon.";
            return false;
        }
        tokens.add(token);
        message = "";
        return true;
    }

    /** Ersetzt alle Regeln durch eine kommagetrennte Liste. @return Anzahl übernommener Regeln */
    public int importList(String text) {
        List<String> parsed = SortProfile.parseOrder(text);
        if (parsed.isEmpty()) {
            message = "Im Feld steht keine Regelliste.";
            return 0;
        }
        tokens.clear();
        tokens.addAll(parsed);
        message = parsed.size() + " Regeln importiert.";
        return parsed.size();
    }

    public String exportList() {
        return String.join(",", tokens);
    }

    public boolean save(NexusConfig config, String rawName) {
        String name = NexusConfig.cleanName(rawName);
        if (name == null) {
            message = "Ungültiger oder reservierter Name (1-20 Zeichen).";
            return false;
        }
        boolean renamed = original == null || !original.equalsIgnoreCase(name);
        if (renamed && config.userProfileNames().stream().anyMatch(n -> n.equalsIgnoreCase(name))) {
            message = "Ein Profil mit diesem Namen gibt es schon.";
            return false;
        }
        if (original != null && renamed) {
            config.deleteUserProfile(original);
        }
        config.saveUserProfile(name, exportList());
        original = name;
        message = "Gespeichert und ausgewählt.";
        return true;
    }

    public void delete(NexusConfig config) {
        if (original != null) {
            config.deleteUserProfile(original);
            message = "Profil gelöscht.";
            original = null;
            revision++;
        }
    }
}
