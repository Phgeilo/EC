package de.nexusai.inventory;

import java.util.Locale;

/**
 * Eine Sortierregel als Text-Token (so steht sie auch in der Konfigurationsdatei):
 * {@code FOOD} = Kategorie, {@code minecraft:totem_of_undying} = Item, {@code ~sword} = ID enthält Text,
 * ein vorangestelltes {@code !} schiebt die Treffer ans Ende. Reines Java.
 */
public record SortRule(Kind kind, String value, boolean back) {
    public enum Kind { CATEGORY, ITEM, CONTAINS }

    public static SortRule parse(String token) {
        boolean back = token.startsWith("!");
        String text = back ? token.substring(1) : token;
        if (text.startsWith("~")) {
            return new SortRule(Kind.CONTAINS, text.substring(1), back);
        }
        return new SortRule(text.contains(":") ? Kind.ITEM : Kind.CATEGORY, text, back);
    }

    public String token() {
        return (back ? "!" : "") + (kind == Kind.CONTAINS ? "~" : "") + value;
    }

    /** Vereinheitlicht Schreibweise; leere oder wertlose Tokens werden zu "". */
    public static String normalize(String raw) {
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        SortRule rule = parse(trimmed);
        if (rule.value().isBlank()) {
            return "";
        }
        String value = rule.kind() == Kind.CATEGORY ? rule.value().toUpperCase(Locale.ROOT)
                : rule.value().toLowerCase(Locale.ROOT);
        return new SortRule(rule.kind(), value, rule.back()).token();
    }

    public boolean matches(String itemId, String path, ItemCategory category) {
        return switch (kind) {
            case CATEGORY -> value.equals(category.name());
            case ITEM -> value.equals(itemId);
            case CONTAINS -> !value.isEmpty() && path.contains(value);
        };
    }

    /** Lesbare Beschreibung für die Oberfläche. */
    public String describe() {
        String text;
        switch (kind) {
            case CATEGORY -> {
                String label = value;
                for (ItemCategory category : ItemCategory.values()) {
                    if (category.name().equals(value)) {
                        label = category.label();
                    }
                }
                text = "Kategorie " + label;
            }
            case ITEM -> text = "Item " + value;
            default -> text = "ID enthält '" + value + "'";
        }
        return text;
    }
}
