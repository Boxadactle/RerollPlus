package dev.boxadactle.rerollplus.fabric;

import dev.boxadactle.rerollplus.RerollPlus;
import dev.boxadactle.rerollplus.rendering.HudRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;

public final class RerollFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        RerollPlus.init();

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(RerollPlus.MOD_ID, "hud_element"), HudRenderer::renderSelection);
    }
}
