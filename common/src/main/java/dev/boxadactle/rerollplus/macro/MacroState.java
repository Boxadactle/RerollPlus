package dev.boxadactle.rerollplus.macro;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentExactPredicate;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.TradeCost;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class MacroState {
    public UUID entity;
    public BlockPos workbench;
    public VillagerProfession profession;
    // Unspecified result components (for example, any dyed color) are unconstrained.
    public ItemStackTemplate item;
    // Maximum accepted base price in the primary slot, before discounts.
    public TradeCost suggestedCost;
    public Optional<TradeCost> additional;
    public Set<Identifier> tradeVillagerTypes = Set.of();

    public MacroState(UUID entity, BlockPos workbench, VillagerProfession profession, ItemStackTemplate item, TradeCost suggestedCost, Optional<TradeCost> additional) {
        this.entity = entity;
        this.workbench = workbench;
        this.profession = profession;
        this.item = item;
        this.suggestedCost = suggestedCost;
        this.additional = additional;
    }

    public MacroState() {
        entity = null;
        workbench = null;
        profession = null;
        clearTrade();
    }

    public boolean matches(MerchantOffer offer) {
        ItemStack result = offer.getResult();
        if (item == null || !result.is(item.item()) || result.getCount() != item.count()
                || !matchesCost(suggestedCost, offer.getBaseCostA(), true)) return false;
        var patch = item.components().split();
        if (!DataComponentExactPredicate.allOf(patch.added()).test(result)
                || patch.removed().stream().anyMatch(result::has)) return false;
        return additional.isEmpty() ? offer.getCostB().isEmpty() : matchesCost(additional.get(), offer.getCostB(), false);
    }

    private static boolean matchesCost(TradeCost cost, ItemStack stack, boolean maximum) {
        return cost != null && cost.count().value() instanceof ConstantValue count && stack.is(cost.item())
                && cost.components().test(stack) && (maximum ? stack.getCount() <= count.value() : stack.getCount() == count.value());
    }

    public void clearTrade() {
        item = null;
        suggestedCost = null;
        additional = Optional.empty();
        tradeVillagerTypes = Set.of();
    }
}
