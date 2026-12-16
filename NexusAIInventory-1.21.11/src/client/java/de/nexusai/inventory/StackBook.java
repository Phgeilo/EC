package de.nexusai.inventory;

import de.nexusai.inventory.SortPlanner.Entry;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Ordnet ItemStacks stabile Gruppen-Nummern zu (gleiches Item und gleiche Komponenten = gleiche Gruppe).
 * Ein Buch gilt für einen ganzen Vorgang, damit Gruppen zwischen Truhe, Shulker und Inventar vergleichbar bleiben.
 */
final class StackBook {
    private final List<String> order;
    private final List<ItemStack> kinds = new ArrayList<>();
    private final List<String> sortKeys = new ArrayList<>();

    StackBook(List<String> order) {
        this.order = order;
    }

    Entry entry(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        int group = 0;
        while (group < kinds.size() && !ItemStack.isSameItemSameComponents(kinds.get(group), stack)) {
            group++;
        }
        if (group == kinds.size()) {
            kinds.add(stack.copy());
            sortKeys.add(SortProfile.sortKey(order, id(stack), category(stack), mainContent(stack),
                    stack.getHoverName().getString()));
        }
        return new Entry(group, sortKeys.get(group), stack.getCount(), stack.getMaxStackSize());
    }

    /** Kopie nur für die Anzeige. */
    ItemStack preview(Entry entry) {
        return entry == null ? ItemStack.EMPTY : kinds.get(entry.group()).copyWithCount(entry.count());
    }

    Set<Integer> bundleGroups() {
        Set<Integer> groups = new HashSet<>();
        for (int i = 0; i < kinds.size(); i++) {
            if (kinds.get(i).has(DataComponents.BUNDLE_CONTENTS)) {
                groups.add(i);
            }
        }
        return groups;
    }

    static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    static String idOf(net.minecraft.world.level.block.state.BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
    }

    static boolean isShulker(ItemStack stack) {
        return !stack.isEmpty() && id(stack).endsWith("shulker_box");
    }

    static ItemCategory category(ItemStack stack) {
        return ItemCategory.of(id(stack), stack.has(DataComponents.FOOD), stack.getItem() instanceof BlockItem);
    }

    /** Liest den Inhalt einer Shulker-Box (Items je Kategorie). Verändert nichts. */
    private static Map<ItemCategory, Integer> categoryCounts(ItemStack stack) {
        Map<ItemCategory, Integer> counts = new EnumMap<>(ItemCategory.class);
        ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
        if (contents != null) {
            for (ItemStack inner : contents.nonEmptyItems()) {
                counts.merge(category(inner), inner.getCount(), Integer::sum);
            }
        }
        return counts;
    }

    private static ItemCategory mainContent(ItemStack stack) {
        if (!isShulker(stack)) {
            return null;
        }
        return categoryCounts(stack).entrySet().stream().max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey).orElse(null);
    }

    /** Inhalt einer Shulker als Summe je Gruppe (Grundlage für die Prüfung "nichts verloren"). */
    Map<Integer, Integer> contentTotals(ItemStack box) {
        Map<Integer, Integer> totals = new HashMap<>();
        ItemContainerContents contents = box.get(DataComponents.CONTAINER);
        if (contents != null) {
            for (ItemStack inner : contents.nonEmptyItems()) {
                Entry entry = entry(inner);
                totals.merge(entry.group(), inner.getCount(), Integer::sum);
            }
        }
        return totals;
    }

    /** Inhalt einer Shulker mit Slot-Positionen (27 Plätze), oder null wenn nicht lesbar. */
    List<Entry> contentSlots(ItemStack box) {
        ItemContainerContents contents = box.get(DataComponents.CONTAINER);
        List<Entry> slots = new ArrayList<>();
        NonNullList<ItemStack> list = NonNullList.withSize(27, ItemStack.EMPTY);
        if (contents != null) {
            contents.copyInto(list);
        }
        for (ItemStack stack : list) {
            slots.add(entry(stack));
        }
        return slots;
    }

    static String describe(ItemStack stack) {
        String text = stack.getCount() + "× " + stack.getHoverName().getString() + " - ";
        if (!isShulker(stack)) {
            return text + category(stack).label();
        }
        int total = categoryCounts(stack).values().stream().mapToInt(Integer::intValue).sum();
        ItemCategory main = mainContent(stack);
        return text + (main == null ? "leer" : total + " Items, v. a. " + main.label());
    }
}
