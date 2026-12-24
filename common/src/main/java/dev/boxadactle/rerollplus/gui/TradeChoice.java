package dev.boxadactle.rerollplus.gui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.trading.TradeCost;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** All selectable outcomes and base prices for one novice offer, before player discounts. */
record TradeChoice(TradeCost cost, Optional<TradeCost> additional, List<Outcome> outcomes, Set<Identifier> villagerTypes) {
    record Outcome(ItemStackTemplate result, Component name, int minPrice, int maxPrice) {}

    Outcome preview() {
        return outcomes.getFirst();
    }

    TradeCost withPrice(int count) {
        return new TradeCost(cost.item(), ContextIntProviders.exactly(count), cost.components());
    }

    static int fixedCount(TradeCost cost) {
        if (cost.count().value() instanceof ConstantValue count) return count.value();
        throw new IllegalArgumentException("Expected a fixed base cost");
    }

    static Optional<TradeChoice> read(JsonObject data, RegistryAccess registries, Set<Identifier> villagerTypes) {
        var ops = registries.createSerializationContext(JsonOps.INSTANCE);
        var cost = TradeCost.CODEC.parse(ops, data.get("wants")).getOrThrow();
        var extra = Optional.ofNullable(data.get("additional_wants")).map(json -> TradeCost.CODEC.parse(ops, json).getOrThrow());
        if (extra.isPresent() && fixedCount(extra.get()) < 1) return Optional.empty();
        var result = ItemStackTemplate.CODEC.parse(ops, data.get("gives")).getOrThrow();
        var rolls = new Rolls(result.create(), fixedCount(cost), cost.item().value().getDefaultMaxStackSize(), ops);
        JsonElement modifier = data.get("given_item_modifier");
        if (modifier == null) {
            rolls.add(rolls.stack, rolls.stack.getHoverName(), 0, 0);
        } else {
            var functions = modifier.isJsonArray() ? modifier.getAsJsonArray().asList() : List.of(modifier);
            var first = functions.getFirst().getAsJsonObject();
            if (first.has("conditions") || first.has("condition")) throw new IllegalArgumentException("Conditional modifier");
            switch (first.get("type").getAsString()) {
                case "minecraft:enchant_randomly" -> rolls.books(first, data.get("double_trade_price_enchantments"));
                case "minecraft:enchant_with_levels" -> rolls.equipment(first);
                case "minecraft:set_random_dyes" -> rolls.dyes(first);
                default -> throw new IllegalArgumentException("Unsupported trade modifier " + first.get("type"));
            }
            for (JsonElement tail : functions.subList(1, functions.size())) {
                var filter = tail.getAsJsonObject();
                if (!"minecraft:filtered".equals(filter.get("type").getAsString()) || filter.size() != 3
                        || !"minecraft:discard".equals(filter.getAsJsonObject("on_fail").get("type").getAsString())) {
                    throw new IllegalArgumentException("Unsupported trade modifier " + filter);
                }
                var predicate = ItemPredicate.CODEC.parse(ops, filter.get("item_filter")).getOrThrow();
                rolls.values.keySet().removeIf(item -> !predicate.test(item));
            }
        }

        if (rolls.values.isEmpty()) return Optional.empty();
        var outcomes = new ArrayList<>(rolls.values.values());
        outcomes.sort(Comparator.comparing(outcome -> outcome.name().getString(), String.CASE_INSENSITIVE_ORDER));
        if (modifier != null) {
            int min = outcomes.stream().mapToInt(Outcome::minPrice).min().orElseThrow();
            int max = outcomes.stream().mapToInt(Outcome::maxPrice).max().orElseThrow();
            outcomes.addFirst(new Outcome(result, Component.translatable("rerollplus.trade.any"), min, max));
        }
        return Optional.of(new TradeChoice(cost, extra, List.copyOf(outcomes), villagerTypes));
    }

    private record Range(int min, int max) {
        static Range read(JsonElement json) {
            if (json.isJsonPrimitive()) return new Range(json.getAsInt(), json.getAsInt());
            var object = json.getAsJsonObject();
            return switch (object.get("type").getAsString()) {
                case "minecraft:uniform" -> new Range(object.get("min").getAsInt(), object.get("max").getAsInt());
                case "minecraft:binomial" -> {
                    float p = object.get("p").getAsFloat();
                    int n = object.get("n").getAsInt();
                    yield new Range(p >= 1 ? n : 0, p <= 0 ? 0 : n);
                }
                case "minecraft:add" -> {
                    int min = 0, max = 0;
                    for (var input : object.getAsJsonArray("inputs")) {
                        Range term = read(input);
                        min += term.min;
                        max += term.max;
                    }
                    yield new Range(min, max);
                }
                default -> throw new IllegalArgumentException("Unsupported roll " + json);
            };
        }
    }

    private static class Rolls {
        final ItemStack stack;
        final int basePrice;
        final int priceLimit;
        final RegistryOps<JsonElement> ops;
        final Map<ItemStackTemplate, Outcome> values = new LinkedHashMap<>();

        Rolls(ItemStack stack, int basePrice, int priceLimit, RegistryOps<JsonElement> ops) {
            this.stack = stack;
            this.basePrice = basePrice;
            this.priceLimit = priceLimit;
            this.ops = ops;
        }

        void add(ItemStack stack, Component name, int minBonus, int maxBonus) {
            int min = Math.clamp(basePrice + minBonus, 1, priceLimit);
            int max = Math.min(basePrice + maxBonus, priceLimit);
            if (max < min) return;
            var template = ItemStackTemplate.fromNonEmptyStack(stack);
            var old = values.get(template);
            if (old != null) {
                min = Math.min(min, old.minPrice());
                max = Math.max(max, old.maxPrice());
                name = old.name();
            }
            values.put(template, new Outcome(template, name, min, max));
        }

        HolderSet<Enchantment> enchantments(JsonElement entries) {
            return RegistryCodecs.holderSet(Registries.ENCHANTMENT).parse(ops, entries).getOrThrow();
        }

        void books(JsonObject function, JsonElement doublePrice) {
            var doubled = doublePrice == null ? HolderSet.<Enchantment>empty() : enchantments(doublePrice);
            boolean surcharge = function.has("include_additional_cost_component") && function.get("include_additional_cost_component").getAsBoolean();
            boolean compatibleOnly = !function.has("only_compatible") || function.get("only_compatible").getAsBoolean();
            for (var enchantment : enchantments(function.get("options"))) {
                if (compatibleOnly && !stack.is(Items.BOOK) && !enchantment.value().canEnchant(stack)) continue;
                int multiplier = doubled.contains(enchantment) ? 2 : 1;
                for (int level = enchantment.value().getMinLevel(); level <= enchantment.value().getMaxLevel(); level++) {
                    var book = stack.is(Items.BOOK) ? new ItemStack(Items.ENCHANTED_BOOK) : stack.copy();
                    book.enchant(enchantment, level);
                    // EnchantRandomlyFunction adds 2 + 3L + random(0..4+10L), then the trade doubles and clamps it.
                    add(book, Enchantment.getFullname(enchantment, level), surcharge ? multiplier * (2 + 3 * level) : 0,
                            surcharge ? multiplier * (6 + 13 * level) : 0);
                }
            }
        }

        void equipment(JsonObject function) {
            Range levels = Range.read(function.get("levels"));
            var options = enchantments(function.get("options"));
            var enchantable = stack.get(DataComponents.ENCHANTABLE);
            if (enchantable == null) return;
            boolean surcharge = function.has("include_additional_cost_component") && function.get("include_additional_cost_component").getAsBoolean();
            // The price uses the unmodified roll. EnchantmentHelper adds the item's enchantability
            // bonus and +/-15% before choosing enchantments from one shared power level.
            Map<Integer, Range> pricesByPower = new LinkedHashMap<>();
            for (int roll = levels.min; roll <= levels.max; roll++) {
                int lowest = Math.max(1, Math.round((roll + 1) * 0.85F));
                int highest = Math.round((roll + 1 + 2 * (enchantable.value() / 4)) * 1.15F);
                int bonus = surcharge ? roll : 0;
                for (int power = lowest; power <= highest; power++) {
                    pricesByPower.merge(power, new Range(bonus, bonus), (a, b) -> new Range(a.min, b.max));
                }
            }
            for (var entry : pricesByPower.entrySet()) {
                var candidates = EnchantmentHelper.getAvailableEnchantmentResults(entry.getKey(), stack, options.stream());
                equipmentCombinations(candidates, 0, new ArrayList<>(), entry.getValue());
            }
        }

        void equipmentCombinations(List<EnchantmentInstance> candidates, int start, List<EnchantmentInstance> selected, Range prices) {
            for (int i = start; i < candidates.size(); i++) {
                var next = candidates.get(i);
                if (selected.stream().anyMatch(other -> !Enchantment.areCompatible(other.enchantment(), next.enchantment()))) continue;
                selected.add(next);
                var item = stack.copy();
                selected.forEach(e -> item.enchant(e.enchantment(), e.level()));
                add(item, ComponentUtils.formatList(selected, e -> Enchantment.getFullname(e.enchantment(), e.level())), prices.min, prices.max);
                equipmentCombinations(candidates, i + 1, selected, prices);
                selected.removeLast();
            }
        }

        void dyes(JsonObject function) {
            var count = Range.read(function.get("number_of_dyes"));
            if (count.min < 1 || count.max > 3) throw new IllegalArgumentException("Unsupported dye count " + count);
            dyeCombinations(new ArrayList<>(), 0, count);
        }

        void dyeCombinations(List<DyeColor> selected, int start, Range count) {
            if (selected.size() >= count.min) {
                var color = DyedItemColor.applyDyes(stack, selected);
                add(color, ComponentUtils.formatList(selected, dye -> Component.translatable("color.minecraft." + dye.getName())), 0, 0);
            }
            if (selected.size() == count.max) return;
            for (int i = start; i < DyeColor.VALUES.size(); i++) {
                selected.add(DyeColor.VALUES.get(i));
                dyeCombinations(selected, i, count);
                selected.removeLast();
            }
        }
    }
}
