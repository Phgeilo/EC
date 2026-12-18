package de.nexusai.inventory;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * Setzt {@link ShulkerPort} mit regulären Minecraft-Client-Interaktionen um:
 * Inventarklicks, {@code useItemOn} (Platzieren und Öffnen) und {@code startDestroyBlock} (Abbauen).
 * Nichts wird lokal überschrieben; der Server entscheidet über jede Aktion.
 */
final class MinecraftShulkerPort implements ShulkerPort {
    /** Sicherer Abstand zur Trefferstelle; Vanilla erlaubt etwa 4,5 Blöcke. */
    private static final double REACH = 4.0;
    private static final String[] INTERACTIVE = {"crafting_table", "anvil", "grindstone", "loom", "stonecutter",
            "cartography_table", "fletching_table", "smithing_table", "note_block", "composter", "cauldron",
            "respawn_anchor", "trapdoor", "door", "fence_gate", "bell", "daylight_detector", "lectern", "bed",
            "sign", "candle", "cake", "pot", "vault", "crafter", "command_block", "structure_block", "jigsaw"};

    private record Sight(BlockHitResult hit, double x, double y, double z) {
    }

    private final Minecraft client = Minecraft.getInstance();
    private final NexusConfig config;
    private final StackBook book;
    private final BlockPos startFeet;
    private BlockPos chestPos;
    private BlockPos target;
    private BlockHitResult placeHit;
    private double placeX;
    private double placeY;
    private double placeZ;

    MinecraftShulkerPort(NexusConfig config) {
        this.config = config;
        this.book = new StackBook(config.order());
        this.startFeet = client.player.blockPosition().immutable();
    }

    /** Prüfungen vor dem Start (das Fenster darf dabei beliebig sein). @return Problem oder null */
    String preflight() {
        String problem = basicHazard();
        if (problem == null) {
            problem = locateChest();
        }
        if (problem == null && freeHotbarSlot() < 0) {
            problem = "Mache einen Hotbar-Slot frei.";
        }
        return problem == null ? findPlacement() : problem;
    }

    private AbstractContainerMenu menu() {
        return client.player.containerMenu;
    }

    private Level level() {
        return client.level;
    }

    @Override
    public View view() {
        LocalPlayer player = client.player;
        if (player == null) {
            return View.OTHER;
        }
        if (client.screen instanceof NexusDashboardScreen) {
            return View.PAUSED;
        }
        AbstractContainerMenu menu = menu();
        if (menu == player.inventoryMenu) {
            return client.screen == null ? View.NONE : View.OTHER;
        }
        if (menu instanceof ShulkerBoxMenu && client.screen instanceof ShulkerBoxScreen) {
            return View.SHULKER;
        }
        if (menu instanceof ChestMenu && client.screen instanceof ContainerScreen chest
                && NexusContainerIntegration.isEnderChest(chest)) {
            return View.ENDER_CHEST;
        }
        return View.OTHER;
    }

    private String basicHazard() {
        LocalPlayer player = client.player;
        if (player == null || client.level == null || client.gameMode == null) {
            return "Die Verbindung wurde getrennt.";
        }
        if (!player.isAlive()) {
            return "Der Spieler ist gestorben.";
        }
        if (player.isSpectator()) {
            return "Im Zuschauermodus nicht möglich.";
        }
        if (player.isCreative()) {
            return "Im Creative-Modus nicht unterstützt (Shulker würden dupliziert).";
        }
        if (player.isShiftKeyDown()) {
            return "Bitte nicht sneaken: Rechtsklicks würden anders wirken.";
        }
        if (!player.blockPosition().equals(startFeet)) {
            return "Du hast dich bewegt.";
        }
        return null;
    }

    @Override
    public String hazard() {
        String problem = basicHazard();
        if (problem == null && view() == View.OTHER) {
            return "Ein unerwartetes Fenster wurde geöffnet.";
        }
        return problem;
    }

    @Override
    public String locateChest() {
        Level level = level();
        // 1. Endertruhe unter dem Fadenkreuz
        if (client.hitResult instanceof BlockHitResult aimed && aimed.getType() == HitResult.Type.BLOCK
                && level.getBlockState(aimed.getBlockPos()).getBlock() instanceof EnderChestBlock
                && distance(aimed.getBlockPos()) <= 6.0) {
            chestPos = aimed.getBlockPos().immutable();
            return null;
        }
        // 2. zuletzt per Rechtsklick geöffnet
        BlockPos recorded = NexusClient.lastEnderChest();
        if (recorded != null && level.getBlockState(recorded).getBlock() instanceof EnderChestBlock
                && distance(recorded) <= 6.0) {
            chestPos = recorded;
            return null;
        }
        // 3. die nächste Endertruhe, wenn sie deutlich näher ist als die übrigen
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(startFeet.offset(-5, -3, -5), startFeet.offset(5, 3, 5))) {
            if (level.getBlockState(pos).getBlock() instanceof EnderChestBlock) {
                found.add(pos.immutable());
            }
        }
        if (found.isEmpty()) {
            return "Keine Endertruhe in der Nähe. Stelle dich direkt davor.";
        }
        found.sort(Comparator.comparingDouble(this::distance));
        if (found.size() > 1 && distance(found.get(1)) - distance(found.get(0)) < 1.5) {
            return "Mehrere Endertruhen in der Nähe: schaue die gewünschte direkt an.";
        }
        chestPos = found.get(0);
        return null;
    }

    /** Vorabprüfung für "Endertruhe öffnen" über das Dashboard. @return Problem oder null */
    String preflightOpenChest() {
        LocalPlayer player = client.player;
        if (player == null || client.level == null || client.gameMode == null) {
            return "Die Verbindung wurde getrennt.";
        }
        if (!player.isAlive() || player.isSpectator()) {
            return "Im Zuschauermodus oder tot nicht möglich.";
        }
        if (player.isShiftKeyDown()) {
            return "Bitte nicht sneaken: Rechtsklicks würden anders wirken.";
        }
        String problem = locateChest();
        if (problem != null) {
            return problem;
        }
        return sight(chestPos) == null ? "Die Endertruhe ist verdeckt oder weiter als 4 Blöcke entfernt." : null;
    }

    boolean moved() {
        return !client.player.blockPosition().equals(startFeet);
    }

    private int chestSize() {
        return menu() instanceof ChestMenu chest ? chest.getContainer().getContainerSize() : 27;
    }

    private double distance(BlockPos pos) {
        LocalPlayer p = client.player;
        double dx = pos.getX() + 0.5 - p.getX();
        double dy = pos.getY() + 0.5 - p.getEyeY();
        double dz = pos.getZ() + 0.5 - p.getZ();
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    @Override
    public List<ChestShulker> chestShulkers() {
        List<ChestShulker> list = new ArrayList<>();
        if (client.player == null || !(menu() instanceof ChestMenu)) {
            return list;
        }
        for (int i = 0; i < chestSize(); i++) {
            ItemStack stack = menu().getSlot(i).getItem();
            if (StackBook.isShulker(stack)) {
                boolean needsSort;
                try {
                    needsSort = !SortPlanner.plan(book.contentSlots(stack)).moves().isEmpty();
                } catch (RuntimeException e) {
                    needsSort = true; // im Zweifel nicht überspringen
                }
                list.add(new ChestShulker(i, book.contentTotals(stack), needsSort));
            }
        }
        return list;
    }

    @Override
    public int freeHotbarSlot() {
        for (int i = 0; i < 9; i++) {
            if (client.player.getInventory().getItem(i).isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public int freeChestSlot() {
        for (int i = 0; i < chestSize(); i++) {
            if (menu().getSlot(i).getItem().isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public int selectedHotbar() {
        return client.player.getInventory().getSelectedSlot();
    }

    @Override
    public void selectHotbar(int index) {
        client.player.getInventory().setSelectedSlot(index);
    }

    @Override
    public boolean mainHandHoldsShulker() {
        return StackBook.isShulker(client.player.getMainHandItem());
    }

    // ---- Welt ----

    @Override
    public String findPlacement() {
        LocalPlayer player = client.player;
        Level level = level();
        Vec3 eye = new Vec3(player.getX(), player.getEyeY(), player.getZ());
        BlockPos feet = player.blockPosition();
        double best = Double.MAX_VALUE;
        target = null;
        // Nur direkt angrenzende Felder: dort landet das Item beim Abbauen sicher in Pickup-Reichweite
        for (Direction side : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            BlockPos spot = feet.relative(side);
            BlockPos floor = spot.below();
            if (!level.getBlockState(spot).isAir() || !level.getBlockState(spot.above()).isAir()
                    || !level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)
                    || level.getBlockEntity(floor) != null || interactive(level.getBlockState(floor))) {
                continue;
            }
            if (!level.getEntities((Entity) null, new AABB(spot),
                    e -> !e.isSpectator() && !(e instanceof ItemEntity)).isEmpty()) {
                continue;
            }
            double x = floor.getX() + 0.5;
            double y = floor.getY() + 0.99;
            double z = floor.getZ() + 0.5;
            BlockHitResult hit = level.clip(new ClipContext(eye, new Vec3(x, y, z),
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
            if (hit.getType() == HitResult.Type.MISS || !hit.getBlockPos().equals(floor)
                    || hit.getDirection() != Direction.UP) {
                continue;
            }
            double distance = hit.getLocation().distanceTo(eye);
            if (distance <= REACH && distance < best) {
                best = distance;
                target = spot;
                placeHit = hit;
                placeX = x;
                placeY = y;
                placeZ = z;
            }
        }
        return target == null
                ? "Kein Platz: direkt neben dir muss ein Feld frei sein (2 Blöcke Luft, fester Boden, freie Sicht)."
                : null;
    }

    private static boolean interactive(BlockState state) {
        String id = StackBook.idOf(state);
        for (String word : INTERACTIVE) {
            if (id.contains(word)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public Block placedBlock() {
        if (target == null) {
            return Block.AIR;
        }
        BlockState state = level().getBlockState(target);
        return state.getBlock() instanceof ShulkerBoxBlock ? Block.SHULKER : state.isAir() ? Block.AIR : Block.OTHER;
    }

    /** Sucht einen Zielpunkt im Block, den man vom Auge aus direkt sieht (wie ein Fadenkreuz-Treffer). */
    private Sight sight(BlockPos pos) {
        if (pos == null) {
            return null;
        }
        LocalPlayer player = client.player;
        Vec3 eye = new Vec3(player.getX(), player.getEyeY(), player.getZ());
        double[][] points = {{.5, .5, .5}, {.5, .85, .5}, {.5, .15, .5}, {.15, .5, .5}, {.85, .5, .5},
                {.5, .5, .15}, {.5, .5, .85}};
        Sight best = null;
        double bestDistance = Double.MAX_VALUE;
        for (double[] p : points) {
            double x = pos.getX() + p[0];
            double y = pos.getY() + p[1];
            double z = pos.getZ() + p[2];
            BlockHitResult hit = level().clip(new ClipContext(eye, new Vec3(x, y, z),
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
            if (hit.getType() == HitResult.Type.MISS || !hit.getBlockPos().equals(pos)) {
                continue;
            }
            double distance = hit.getLocation().distanceTo(eye);
            if (distance <= REACH && distance < bestDistance) {
                best = new Sight(hit, x, y, z);
                bestDistance = distance;
            }
        }
        return best;
    }

    private void lookAt(double x, double y, double z) {
        if (!config.lookAtTarget()) {
            return;
        }
        LocalPlayer player = client.player;
        double dx = x - player.getX();
        double dy = y - player.getEyeY();
        double dz = z - player.getZ();
        player.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
        player.setXRot((float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
    }

    private BlockPos blockFor(Action action) {
        return action == Action.OPEN_CHEST ? chestPos : target;
    }

    @Override
    public void aim(Action action) {
        if (action == Action.PLACE) {
            lookAt(placeX, placeY, placeZ);
            return;
        }
        Sight sight = sight(blockFor(action));
        if (sight != null) {
            lookAt(sight.x(), sight.y(), sight.z());
        }
    }

    @Override
    public void act(Action action) {
        LocalPlayer player = client.player;
        if (action == Action.PLACE) {
            if (target != null && placeHit != null && level().getBlockState(target).isAir()) {
                client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, placeHit);
                player.swing(InteractionHand.MAIN_HAND);
            }
            return;
        }
        Sight sight = sight(blockFor(action));
        if (sight == null) {
            return; // nicht erreichbar oder verdeckt: die Prüfung im Controller meldet es
        }
        if (action == Action.BREAK) {
            Direction face = sight.hit().getDirection();
            if (client.gameMode.isDestroying()) {
                client.gameMode.continueDestroyBlock(target, face);
            } else {
                client.gameMode.startDestroyBlock(target, face);
            }
            player.swing(InteractionHand.MAIN_HAND);
        } else {
            client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, sight.hit());
        }
    }

    @Override
    public void stopBreaking() {
        if (client.gameMode != null && client.gameMode.isDestroying()) {
            client.gameMode.stopDestroyBlock();
        }
    }

    // ---- Inventar ----

    @Override
    public List<Integer> inventoryShulkers() {
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i < 36; i++) {
            if (StackBook.isShulker(client.player.getInventory().getItem(i))) {
                list.add(i);
            }
        }
        return list;
    }

    @Override
    public Map<Integer, Integer> inventoryShulkerContents(int index) {
        return book.contentTotals(client.player.getInventory().getItem(index));
    }

    /** Slot-Zuordnung (n = Kistengröße): 0 bis n-1 Container, danach 27 Plätze Hauptinventar, danach 9 Hotbar. */
    @Override
    public SortExecutor.Port clicks(List<Spot> spots) {
        int[] ids = new int[spots.size()];
        for (int i = 0; i < ids.length; i++) {
            Spot spot = spots.get(i);
            int size = chestSize();
            ids[i] = spot.area() == Area.CHEST ? spot.index()
                    : spot.index() < 9 ? size + 27 + spot.index() : size + spot.index() - 9;
        }
        return new ContainerPort(menu(), ids, book);
    }

    private ContainerPort shulkerPort() {
        return new ContainerPort(menu(), IntStream.range(0, 27).toArray(), book);
    }

    @Override
    public SortExecutor.Port sortPort() {
        return shulkerPort();
    }

    @Override
    public Set<Integer> sortBundleGroups() {
        return book.bundleGroups();
    }

    @Override
    public String sortBlockReason() {
        return shulkerPort().blockReason();
    }

    @Override
    public void closeContainer() {
        client.player.closeContainer();
    }
}
