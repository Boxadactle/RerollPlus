package dev.boxadactle.rerollplus.gui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import dev.boxadactle.rerollplus.macro.MacroState;
import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.item.trading.VillagerTrade;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

final class NoviceTrades {
    private static final Logger LOGGER = LogUtils.getLogger();
    final List<TradeChoice> choices = new ArrayList<>();
    boolean needsVillager;
    boolean incomplete;

    static NoviceTrades load(Minecraft client, MacroState state) {
        var catalog = new NoviceTrades();
        var key = state.profession.tradeSetsByLevel().get(1);
        if (key == null) return catalog;

        var level = client.level;
        var type = state.entity != null && level.getEntity(state.entity) instanceof Villager villager
                ? villager.getVillagerData().type().unwrapKey().orElseThrow().identifier() : null;
        try {
            var server = client.getSingleplayerServer();
            if (server != null) {
                var ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE);
                for (var trade : server.registryAccess().getOrThrow(key).value().trades()) {
                    var data = VillagerTrade.CODEC.encodeStart(ops, trade.value()).getOrThrow().getAsJsonObject();
                    catalog.add(data, trade.getRegisteredName(), type, level.registryAccess());
                }
            } else {
                // Trade registries are server-only. Open the built-in packs for the negotiated
                // features, so a multiplayer client can still show vanilla novice offers.
                var packs = ServerPacksSource.createVanillaTrustedRepository();
                packs.reload();
                packs.setSelected(level.enabledFeatures().contains(FeatureFlags.TRADE_REBALANCE)
                        ? List.of("vanilla", "trade_rebalance") : List.of("vanilla"));
                try (var resources = new MultiPackResourceManager(PackType.SERVER_DATA, packs.openAllSelected())) {
                    for (var id : bundledIds(resources, key)) {
                        catalog.add(read(resources, "villager_trade", id), id.toString(), type, level.registryAccess());
                    }
                }
            }
        } catch (IOException | RuntimeException ex) {
            LOGGER.warn("Cannot load novice trade set {}", key.identifier(), ex);
            catalog.incomplete = true;
        }
        return catalog;
    }

    private void add(JsonObject data, String id, @Nullable Identifier type, RegistryAccess registries) {
        try {
            var types = villagerTypes(data);
            if (!types.isEmpty() && (type == null || !types.contains(type))) {
                if (type == null) needsVillager = true;
                return;
            }
            TradeChoice.read(data, registries, types).ifPresent(choices::add);
        } catch (RuntimeException ex) {
            LOGGER.warn("Cannot describe novice trade {}", id, ex);
            incomplete = true;
        }
    }

    private static Set<Identifier> villagerTypes(JsonObject data) {
        if (!data.has("merchant_predicate")) return Set.of();
        JsonObject condition = data.getAsJsonObject("merchant_predicate");
        if ("minecraft:entity_properties".equals(condition.get("type").getAsString())
                && "this".equals(condition.get("entity").getAsString())) {
            JsonObject predicate = condition.getAsJsonObject("predicate");
            JsonObject components = predicate.getAsJsonObject("minecraft:predicates");
            if (predicate.size() == 1 && components != null && components.size() == 1
                    && components.has("minecraft:villager/variant")) {
                JsonElement types = components.get("minecraft:villager/variant");
                if (types.isJsonPrimitive()) return Set.of(Identifier.parse(types.getAsString()));
                return types.getAsJsonArray().asList().stream()
                        .map(value -> Identifier.parse(value.getAsString())).collect(Collectors.toUnmodifiableSet());
            }
        }
        throw new IllegalArgumentException("Unsupported merchant condition");
    }

    static List<Identifier> bundledIds(ResourceManager resources, ResourceKey<TradeSet> key) throws IOException {
        var trades = read(resources, "trade_set", key.identifier()).get("trades");
        if (trades.isJsonArray()) {
            return trades.getAsJsonArray().asList().stream().map(entry -> Identifier.parse(entry.getAsString())).toList();
        }
        String name = trades.getAsString();
        if (!name.startsWith("#")) return List.of(Identifier.parse(name));
        var loader = new TagLoader<Identifier>((id, required) -> Optional.of(id), "tags/villager_trade");
        var tags = loader.build(loader.load(resources));
        return tags.getOrDefault(Identifier.parse(name.substring(1)), List.of());
    }

    private static JsonObject read(ResourceManager resources, String directory, Identifier id) throws IOException {
        try (var reader = resources.openAsReader(id.withPrefix(directory + "/").withSuffix(".json"))) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
