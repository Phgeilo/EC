package de.nexusai.inventory;

import de.nexusai.inventory.SortPlanner.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Verbindung zum geöffneten Inventar. Die einzige Stelle, die klickt; Slots werden sonst nur gelesen. */
final class ContainerPort implements SortExecutor.Port {
    private final AbstractContainerMenu menu;
    private final int[] slotIds;
    private final StackBook book;

    ContainerPort(AbstractContainerMenu menu, int[] slotIds, List<String> order) {
        this(menu, slotIds, new StackBook(order));
    }

    ContainerPort(AbstractContainerMenu menu, int[] slotIds, StackBook book) {
        this.menu = menu;
        this.slotIds = slotIds;
        this.book = book;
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
        return book.preview(entry);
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
            entries.add(book.entry(stack(i)));
        }
        return entries;
    }

    @Override
    public Entry cursor() {
        return book.entry(menu.getCarried());
    }

    /** Regulärer Linksklick wie mit der Maus; Minecraft sendet ihn selbst an den Server. */
    @Override
    public void click(int index) {
        Minecraft client = Minecraft.getInstance();
        client.gameMode.handleInventoryMouseClick(menu.containerId, slotIds[index],
                0, ClickType.PICKUP, client.player);
    }

    Set<Integer> bundleGroups() {
        return book.bundleGroups();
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

    static String describe(ItemStack stack) {
        return StackBook.describe(stack);
    }
}
