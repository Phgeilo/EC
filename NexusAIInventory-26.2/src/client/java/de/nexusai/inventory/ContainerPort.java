package de.nexusai.inventory;

import de.nexusai.inventory.SortPlanner.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Verbindung zum geöffneten Inventar. Die einzige Stelle, die klickt; Slots werden sonst nur gelesen. */
final class ContainerPort implements SortExecutor.Port {
    private final AbstractContainerMenu menu;
    private final int[] slotIds;
    private final List<String> order;
    private final List<ItemStack> kinds = new ArrayList<>();
    private final List<String> sortKeys = new ArrayList<>();

    ContainerPort(AbstractContainerMenu menu, int[] slotIds, List<String> order) {
        this.menu = menu;
        this.slotIds = slotIds;
        this.order = order;
    }

    int size() {
        return slotIds.length;
    }

    ItemStack stack(int index) {
        return menu.getSlot(slotIds[index]).getItem();
    }

    ItemStack carried() {
        return menu.getCarried();
    }

    /** Kopie nur für die Anzeige. */
    ItemStack preview(Entry entry) {
        return entry == null ? ItemStack.EMPTY : kinds.get(entry.group()).copyWithCount(entry.count());
    }

    @Override
    public boolean stillOpen() {
        Minecraft client = Minecraft.getInstance();
        return client.player != null && client.gameMode != null && client.player.isAlive()
                && client.player.containerMenu == menu;
    }

    @Override
    public List<Entry> slots() {
        List<Entry> entries = new ArrayList<>();
        for (int i = 0; i < slotIds.length; i++) {
            entries.add(entry(stack(i)));
        }
        return entries;
    }

    @Override
    public Entry cursor() {
        return entry(menu.getCarried());
    }

    /** Regulärer Linksklick wie mit der Maus; Minecraft sendet ihn selbst an den Server. */
    @Override
    public void click(int index) {
        Minecraft client = Minecraft.getInstance();
        client.gameMode.handleContainerInput(menu.containerId, slotIds[index],
                0, ContainerInput.PICKUP, client.player);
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

    /** @return Grund, warum nicht sortiert werden darf, sonst null */
    String blockReason() {
        if (!stillOpen()) {
            return "Inventar ist nicht mehr geöffnet.";
        }
        Player player = Minecraft.getInstance().player;
        if (player.isSpectator()) {
            return "Im Zuschauermodus nicht möglich.";
        }
        if (!menu.getCarried().isEmpty()) {
            return "Lege zuerst das Item vom Mauszeiger ab.";
        }
        boolean free = false;
        for (int i = 0; i < 36; i++) {
            free |= player.getInventory().getItem(i).isEmpty();
        }
        if (!free) {
            return "Halte aus Sicherheit einen Platz im Spielerinventar frei.";
        }
        for (int id : slotIds) {
            Slot slot = menu.getSlot(id);
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) {
                continue;
            }
            if (!slot.mayPickup(player) || !slot.mayPlace(stack)) {
                return "Ein Slot lässt keine normalen Klicks zu.";
            }
            if (stack.getCount() > slot.getMaxStackSize(stack)) {
                return "Übergroße Stapel: auf diesem Server nicht sicher sortierbar.";
            }
        }
        return null;
    }

    private Entry entry(ItemStack stack) {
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

    private static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static ItemCategory category(ItemStack stack) {
        return ItemCategory.of(id(stack), stack.has(DataComponents.FOOD), stack.getItem() instanceof BlockItem);
    }

    /** Liest den Inhalt einer Shulker-Box (Items je Kategorie). Verändert nichts. */
    private static Map<ItemCategory, Integer> contents(ItemStack stack) {
        Map<ItemCategory, Integer> counts = new EnumMap<>(ItemCategory.class);
        ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
        if (contents != null) {
            // 26.x: nonEmptyItems() liefert ItemStackTemplate; Kopien als ItemStack kommen von nonEmptyItemCopyStream()
            contents.nonEmptyItemCopyStream().forEach(inner ->
                    counts.merge(category(inner), inner.getCount(), Integer::sum));
        }
        return counts;
    }

    private static ItemCategory mainContent(ItemStack stack) {
        if (!id(stack).endsWith("shulker_box")) {
            return null;
        }
        return contents(stack).entrySet().stream().max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey).orElse(null);
    }

    static String describe(ItemStack stack) {
        String text = stack.getCount() + "× " + stack.getHoverName().getString() + " - ";
        if (!id(stack).endsWith("shulker_box")) {
            return text + category(stack).label();
        }
        int total = contents(stack).values().stream().mapToInt(Integer::intValue).sum();
        ItemCategory main = mainContent(stack);
        return text + (main == null ? "leer" : total + " Items, v. a. " + main.label());
    }
}
