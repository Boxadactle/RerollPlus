package dev.boxadactle.rerollplus.macro;

import dev.boxadactle.rerollplus.RerollPlus;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class RerollMacro {
    private enum Phase { PLACE, CLAIM, OFFERS, EQUIP_TOOL, BREAK, COLLECT, RETURN, LOSE_JOB }

    private static @Nullable RerollMacro active;
    private static @Nullable ClientPacketListener cancelledInteraction;
    private static int cancelledTicks;
    private final Minecraft client;
    private final LocalPlayer player;
    private final ClientLevel level;
    private final MacroState setup;
    private final BlockPos bench;
    private final MacroHotbar hotbar;
    private final Vec3 origin;
    private final float yaw, pitch;
    private final int originalSlot;
    private final ClientInput originalInput;
    private final PickupWalk walk;
    private final int jobTimeout, pickupDelay;
    private Phase phase;
    private int ticks;
    private int beforeBreak;
    private final Map<UUID, Integer> oldDrops = new HashMap<>();
    private boolean leftOrigin;
    private @Nullable MerchantMenu merchant;

    private RerollMacro(Minecraft client, MacroState setup, MacroHotbar hotbar) {
        this.client = client;
        player = client.player;
        level = client.level;
        this.setup = setup;
        bench = setup.workbench;
        this.hotbar = hotbar;
        origin = player.position();
        yaw = player.getYRot();
        pitch = player.getXRot();
        originalSlot = player.getInventory().getSelectedSlot();
        originalInput = player.input;
        walk = new PickupWalk(player);
        jobTimeout = Math.clamp(RerollPlus.CONFIG.get().awaitInterval, 10, 60) * 20;
        pickupDelay = Math.clamp(RerollPlus.CONFIG.get().pickupWait, 1, 10) * 20;
        phase = level.getBlockState(bench).is(hotbar.station) ? Phase.CLAIM : Phase.PLACE;
    }

    public static void start() {
        if (active != null) return;
        var client = Minecraft.getInstance();
        var state = RerollPlus.MACRO_STATE;
        var player = client.player;
        if (player == null || client.level == null || client.gameMode == null) return;
        client.gui.setScreen(null);
        if (state == null || state.item == null || state.suggestedCost == null || state.entity == null
                || state.profession == null || state.workbench == null || player.containerMenu != player.inventoryMenu
                || !player.inventoryMenu.getCarried().isEmpty() || player.isSpectator() || player.isPassenger()) {
            message(player, "setup");
            return;
        }
        if (!(client.level.getEntity(state.entity) instanceof Villager villager) || !villager.isAlive() || villager.isBaby()
                || villager.getVillagerData().level() != 1 || !validProfession(villager, state)
                || !state.tradeVillagerTypes.isEmpty() && !villager.getVillagerData().type().is(k -> state.tradeVillagerTypes.contains(k.identifier()))) {
            message(player, "villager");
            return;
        }
        if (!player.isWithinBlockInteractionRange(state.workbench, 0) || !player.isWithinEntityInteractionRange(villager, 0)) {
            message(player, "reach");
            return;
        }
        var stations = RerollPlus.getWorkstations(state.profession);
        var placed = client.level.getBlockState(state.workbench);
        if (!placed.isAir() && !stations.contains(placed.getBlock())) {
            message(player, "occupied");
            return;
        }
        var hotbar = MacroHotbar.prepare(client, stations, placed);
        if (hotbar == null) return;
        active = new RerollMacro(client, state, hotbar);
        client.mouseHandler.releaseMouse();
        KeyMapping.releaseAll();
        player.input = active.walk;
        message(player, "started");
    }

    public static boolean running() {
        return active != null;
    }

    public static void cancel() {
        if (active == null) return;
        var client = active.client;
        active.stop("cancelled");
        if (client.isWindowActive() && client.gui.screen() == null) client.mouseHandler.grabMouse();
    }

    public static void tick() {
        if (cancelledInteraction != null && (--cancelledTicks <= 0 || cancelledInteraction != Minecraft.getInstance().getConnection())) {
            cancelledInteraction = null;
        }
        if (active != null) active.advance();
    }

    public static void manualUse() {
        cancelledInteraction = null;
    }

    /** Called on the client thread, in place of constructing the requested merchant screen. */
    public static boolean openMerchant(Minecraft client, int id) {
        // Escape can arrive between our interaction and the server's open-menu reply.
        if (cancelledInteraction != null && cancelledInteraction == client.getConnection()) {
            cancelledInteraction.send(new ServerboundContainerClosePacket(id));
            cancelledInteraction = null;
            return true;
        }
        if (active == null || active.phase != Phase.OFFERS || active.merchant != null
                || client.level != active.level || client.player != active.player
                || client.player.containerMenu != client.player.inventoryMenu || client.gui.screen() != null) return false;
        active.merchant = new MerchantMenu(id, client.player.getInventory());
        client.player.containerMenu = active.merchant;
        return true;
    }

    private static boolean validProfession(Villager villager, MacroState state) {
        var profession = villager.getVillagerData().profession();
        return profession.is(VillagerProfession.NONE) || profession.value() == state.profession;
    }

    private void advance() {
        if (client.level != level || client.player != player || client.gameMode == null || !player.isAlive()
                || player.isPassenger() || player.isSpectator() || client.gui.screen() != null
                || player.containerMenu != (merchant == null ? player.inventoryMenu : merchant)) {
            stop("interrupted");
            return;
        }
        if (!(level.getEntity(setup.entity) instanceof Villager villager) || !villager.isAlive() || villager.isBaby()
                || !validProfession(villager, setup) || villager.getVillagerData().level() != 1) {
            stop("villager");
            return;
        }
        ticks++;
        BlockState block = level.getBlockState(bench);
        switch (phase) {
            case PLACE -> place(block);
            case CLAIM -> {
                if (!block.is(hotbar.station)) {
                    if (!block.isAir() || ticks >= 60) stop("placement");
                } else if (villager.getVillagerData().profession().value() == setup.profession) {
                    inspect(villager);
                } else if (ticks >= jobTimeout) enter(Phase.EQUIP_TOOL);
            }
            case OFFERS -> {
                if (merchant != null && !merchant.getOffers().isEmpty()) {
                    if (merchant.getOffers().stream().anyMatch(setup::matches)) {
                        stop("matched");
                    } else if (merchant.getTraderXp() > 0 || merchant.getTraderLevel() > 1) {
                        stop("locked");
                    } else {
                        closeMerchant();
                        enter(Phase.EQUIP_TOOL);
                    }
                } else if (ticks >= jobTimeout) stop("no_offers");
            }
            case EQUIP_TOOL -> {
                if (!block.is(hotbar.station) || !hotbar.equipTool(block)) stop("equipment");
                else {
                    beforeBreak = hotbar.stationCount();
                    oldDrops.clear();
                    for (var drop : nearbyStations()) oldDrops.put(drop.getUUID(), drop.getItem().getCount());
                    enter(Phase.BREAK);
                }
            }
            case BREAK -> mine(block);
            case COLLECT -> collect(block);
            case RETURN -> {
                if (player.position().closerThan(origin, 0.07, 0.45) && player.getDeltaMovement().horizontalDistance() < 0.035) {
                    walk.idle();
                    player.setYRot(yaw);
                    player.setXRot(pitch);
                    enter(Phase.LOSE_JOB);
                } else if (ticks > 240) stop("path");
                else walk.toward(origin, false);
            }
            case LOSE_JOB -> {
                if (!block.isAir()) stop("occupied");
                else if (villager.getVillagerData().profession().is(VillagerProfession.NONE)) enter(Phase.PLACE);
                else if (ticks >= jobTimeout) stop("kept_job");
            }
        }
    }

    private void place(BlockState block) {
        if (!block.isAir()) {
            stop("occupied");
            return;
        }
        if (!hotbar.equipStation()) {
            stop("equipment");
            return;
        }
        if (ticks == 1) {
            // Let vanilla synchronize sneak before clicking a support that opens a menu.
            walk.keyPresses = new Input(false, false, false, false, false, true, false);
            return;
        }
        // Aim at an exposed face of a real adjacent block. The selection is the destination,
        // not the support clicked by useItemOn.
        for (var side : Direction.values()) {
            BlockPos support = bench.relative(side);
            var end = Vec3.atCenterOf(support).relative(side.getOpposite(), 0.499);
            var hit = trace(end);
            if (hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos().equals(support) || hit.getDirection() != side.getOpposite()) {
                // A slab's upper face, for example, can be below the full-block boundary.
                hit = trace(Vec3.atCenterOf(support).relative(side, 0.49));
            }
            if (hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos().equals(support) || hit.getDirection() != side.getOpposite()
                    || !withinReach(hit) || !new BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                    player.getMainHandItem(), hit).getClickedPos().equals(bench)) continue;
            player.lookAt(Anchor.EYES, hit.getLocation());
            if (!client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit).consumesAction()) break;
            player.swing(InteractionHand.MAIN_HAND, player.getMainHandItem().getInteractAnimation(), false);
            walk.idle();
            enter(Phase.CLAIM);
            return;
        }
        stop("placement");
    }

    private void inspect(Villager villager) {
        if (cancelledInteraction != null) return;
        if (!player.isWithinEntityInteractionRange(villager, 0) || !player.hasLineOfSight(villager)) {
            stop("reach");
            return;
        }
        Vec3 point = villager.getBoundingBox().getCenter();
        player.lookAt(Anchor.EYES, point);
        enter(Phase.OFFERS);
        client.gameMode.interact(player, villager, new EntityHitResult(villager, point), InteractionHand.MAIN_HAND);
    }

    private void mine(BlockState block) {
        if (block.isAir()) {
            client.gameMode.stopDestroyBlock();
            leftOrigin = false;
            enter(Phase.COLLECT);
            return;
        }
        if (!block.is(hotbar.station) || ticks > 600) {
            stop("mining");
            return;
        }
        for (var box : block.getShape(level, bench).toAabbs()) {
            var hit = trace(box.move(bench).getCenter());
            if (hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos().equals(bench) || !withinReach(hit)) continue;
            player.lookAt(Anchor.EYES, hit.getLocation());
            // The tool was selected a tick earlier so vanilla has sent the carried-slot update.
            boolean mining = client.gameMode.isDestroying()
                    ? client.gameMode.continueDestroyBlock(bench, hit.getDirection())
                    : client.gameMode.startDestroyBlock(bench, hit.getDirection());
            if (!mining) stop("mining");
            else player.swing(InteractionHand.MAIN_HAND, player.getMainHandItem().getAttackAnimation(), false);
            return;
        }
        stop("reach");
    }

    private BlockHitResult trace(Vec3 end) {
        return level.clip(new ClipContext(player.getEyePosition(), end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    }

    private boolean withinReach(BlockHitResult hit) {
        return player.getEyePosition().distanceTo(hit.getLocation()) <= player.blockInteractionRange();
    }

    private void collect(BlockState block) {
        if (!block.isAir()) {
            stop("mining");
            return;
        }
        if (player.hasInfiniteMaterials() || hotbar.stationCount() > beforeBreak) {
            walk.idle();
            enter(leftOrigin ? Phase.RETURN : Phase.LOSE_JOB);
            return;
        }
        if (ticks <= pickupDelay) return;
        if (ticks > pickupDelay + 240) {
            stop("pickup");
            return;
        }
        // A drop can become a new entity or merge with a stack that was already on the ground.
        var drop = nearbyStations().stream()
                .filter(item -> item.getItem().getCount() > oldDrops.getOrDefault(item.getUUID(), 0))
                .min(Comparator.comparingDouble(item -> item.distanceToSqr(Vec3.atCenterOf(bench))));
        if (drop.isPresent()) {
            leftOrigin = true;
            walk.toward(drop.get().position(), true);
        } else walk.idle();
    }

    private List<ItemEntity> nearbyStations() {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(bench).inflate(8),
                item -> item.isAlive() && item.getItem().is(hotbar.station.asItem()));
    }

    private void enter(Phase next) {
        phase = next;
        ticks = 0;
    }

    private void closeMerchant() {
        if (merchant != null && client.player == player && player.containerMenu == merchant) player.closeContainer();
        merchant = null;
    }

    private void stop(String reason) {
        walk.idle();
        if (player.input == walk) player.input = originalInput;
        if (client.player == player && client.level == level) {
            if (phase == Phase.OFFERS && merchant == null) {
                cancelledInteraction = client.getConnection();
                cancelledTicks = 60;
            }
            if (client.gameMode != null && client.gameMode.isDestroying()) client.gameMode.stopDestroyBlock();
            closeMerchant();
            player.getInventory().setSelectedSlot(originalSlot);
            player.setYRot(yaw);
            player.setXRot(pitch);
            message(player, reason);
        }
        // Closing the hidden merchant menu can request a mouse grab. Keep it blocked
        // through cleanup so an automatic stop leaves the desktop cursor alone.
        active = null;
        KeyMapping.releaseAll();
    }

    private static void message(LocalPlayer player, String reason) {
        player.sendSystemMessage(Component.translatable("rerollplus.macro." + reason));
    }
}
