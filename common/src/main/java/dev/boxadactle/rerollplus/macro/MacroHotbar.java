package dev.boxadactle.rerollplus.macro;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.Set;
import java.util.function.Predicate;

/** Inventory indices are not menu slot numbers. Use menu SWAP clicks so the server owns every move. */
final class MacroHotbar {
    private final Minecraft client;
    private final LocalPlayer player;
    final Block station;
    private int stationSlot;
    private int toolSlot;

    private MacroHotbar(Minecraft client, Block station) {
        this.client = client;
        player = client.player;
        this.station = station;
    }

    static @Nullable MacroHotbar prepare(Minecraft client, Set<Block> stations, BlockState placed) {
        var player = client.player;
        var inventory = player.getInventory();
        boolean alreadyPlaced = stations.contains(placed.getBlock());
        int source = find(inventory, stack -> alreadyPlaced ? stack.is(placed.getBlock().asItem())
                : stations.stream().anyMatch(block -> stack.is(block.asItem())));
        // Survival can recover an existing station. Creative mining produces no drop.
        if (source < 0 && (!alreadyPlaced || player.hasInfiniteMaterials())) {
            player.sendSystemMessage(Component.translatable("rerollplus.macro.no_station"));
            return null;
        }
        Block station = alreadyPlaced ? placed.getBlock() : Block.byItem(inventory.getItem(source).getItem());
        var bar = new MacroHotbar(client, station);
        var state = station.defaultBlockState();
        int tool = bar.bestTool(state);
        if (tool < 0 && state.requiresCorrectToolForDrops() && !player.hasInfiniteMaterials()) {
            player.sendSystemMessage(Component.translatable("rerollplus.macro.no_tool", station.getName()));
            return null;
        }

        bar.stationSlot = bar.reserve(source, tool);
        if (source >= 0) bar.swap(source, bar.stationSlot);
        if (tool >= 0) {
            bar.toolSlot = bar.reserve(tool, bar.stationSlot);
            bar.swap(tool, bar.toolSlot);
        } else {
            // Blocks such as a lectern can be harvested by hand if the player owns no axe.
            bar.toolSlot = bar.stationSlot;
        }
        return bar;
    }

    private int bestTool(BlockState state) {
        var inventory = player.getInventory();
        int best = -1;
        double fastest = 0;
        for (int slot = 0; slot <= Inventory.SLOT_OFFHAND; slot++) {
            if (slot >= Inventory.INVENTORY_SIZE && slot != Inventory.SLOT_OFFHAND) continue;
            var stack = inventory.getItem(slot);
            if (stack.isEmpty() || stack.is(station.asItem())) continue;
            if (state.requiresCorrectToolForDrops() && !stack.isCorrectToolForDrops(state)) continue;
            double speed = stack.getDestroySpeed(state);
            if (speed <= 1 && !stack.isCorrectToolForDrops(state)) continue;
            if (speed > 1) {
                var efficiency = new AttributeInstance(Attributes.MINING_EFFICIENCY, ignored -> {});
                stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
                    if (attribute.equals(Attributes.MINING_EFFICIENCY)) efficiency.addOrUpdateTransientModifier(modifier);
                });
                speed += efficiency.getValue();
            }
            if (speed > fastest) {
                best = slot;
                fastest = speed;
            }
        }
        return best;
    }

    private int reserve(int source, int avoid) {
        if (Inventory.isHotbarSlot(source)) return source;
        var inventory = player.getInventory();
        for (int i = 0; i < Inventory.getSelectionSize(); i++) {
            if (i != avoid && inventory.getItem(i).isEmpty()) return i;
        }
        return avoid == inventory.getSelectedSlot() ? (avoid + 1) % Inventory.getSelectionSize() : inventory.getSelectedSlot();
    }

    private static int find(Inventory inventory, Predicate<ItemStack> predicate) {
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            if (predicate.test(inventory.getItem(i))) return i;
        }
        return predicate.test(inventory.getItem(Inventory.SLOT_OFFHAND)) ? Inventory.SLOT_OFFHAND : -1;
    }

    private int stationSource() {
        return find(player.getInventory(), stack -> stack.is(station.asItem()));
    }

    private void swap(int source, int target) {
        if (source == target) return;
        int slot = player.inventoryMenu.findSlot(player.getInventory(), source).orElseThrow();
        client.gameMode.handleContainerInput(player.inventoryMenu.containerId, slot, target, ContainerInput.SWAP, player);
    }

    boolean equipStation() {
        var inventory = player.getInventory();
        if (!inventory.getItem(stationSlot).is(station.asItem())) {
            int source = stationSource();
            if (source < 0) return false;
            swap(source, stationSlot);
        }
        inventory.setSelectedSlot(stationSlot);
        return inventory.getSelectedItem().is(station.asItem());
    }

    boolean equipTool(BlockState state) {
        var inventory = player.getInventory();
        var stack = inventory.getItem(toolSlot);
        if (toolSlot != stationSlot && stack.isEmpty()) {
            int spare = bestTool(state);
            if (spare >= 0) swap(spare, toolSlot);
            stack = inventory.getItem(toolSlot);
        }
        if (!player.hasInfiniteMaterials() && state.requiresCorrectToolForDrops() && !stack.isCorrectToolForDrops(state)) return false;
        inventory.setSelectedSlot(toolSlot);
        return true;
    }

    int stationCount() {
        return player.getInventory().countItem(station.asItem());
    }
}
