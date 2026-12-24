package dev.boxadactle.rerollplus.neoforge;

import dev.boxadactle.boxlib.gui.auto.AutoConfigGui;
import dev.boxadactle.boxlib.gui.config.BOptionHelper;
import dev.boxadactle.boxlib.util.ClientUtils;
import dev.boxadactle.rerollplus.rendering.HudRenderer;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;

import dev.boxadactle.rerollplus.RerollPlus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(RerollPlus.MOD_ID)
public final class RerollNeoForge implements BOptionHelper {
    public RerollNeoForge() {
        ModLoadingContext.get().registerExtensionPoint(IConfigScreenFactory.class, () ->
                (minecraft, screen) -> AutoConfigGui.start(RerollPlus.CONFIG.get(), screen).setFooterProvider((d) -> createDoneButton(b -> {
                    RerollPlus.CONFIG.save();
                    ClientUtils.setScreen(d);
                })).build()
        );
    }

    @EventBusSubscriber(modid = RerollPlus.MOD_ID, value = Dist.CLIENT)
    public static class ModEvents {
        @SubscribeEvent
        public static void registerHud(RegisterHudLayersEvent event) {
            event.registerAboveAll(Identifier.fromNamespaceAndPath(RerollPlus.MOD_ID, "hud_element"), HudRenderer::renderSelection);
        }

        @SubscribeEvent
        public static void init(FMLClientSetupEvent e) {
            RerollPlus.init();
        }
    }
}
