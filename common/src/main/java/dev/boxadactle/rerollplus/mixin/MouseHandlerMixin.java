package dev.boxadactle.rerollplus.mixin;

import dev.boxadactle.boxlib.util.ClientUtils;
import dev.boxadactle.boxlib.util.WorldUtils;
import dev.boxadactle.rerollplus.RerollPlus;
import dev.boxadactle.rerollplus.gui.MacroScreen;
import dev.boxadactle.rerollplus.macro.RerollMacro;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
    @Inject(method = {"onMove", "onScroll", "turnPlayer", "grabMouse"}, at = @At("HEAD"), cancellable = true)
    private void blockMouseInput(CallbackInfo ci) {
        if (RerollMacro.running()) ci.cancel();
    }

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    public void consumeSelectionClick(long handle, MouseButtonInfo rawButtonInfo, int action, CallbackInfo ci) {
        if (RerollMacro.running()) {
            ci.cancel();
            return;
        }
        if (action == 1 && rawButtonInfo.isLeftMouse() && (RerollPlus.isSelectingVillager || RerollPlus.isSelectingWorkbench)) {
            RerollPlus.LOGGER.info("Blocking left click in selection!");

            if (RerollPlus.isSelectingVillager) {
                if (RerollPlus.MACRO_STATE.entity == null) {
                    RerollPlus.LOGGER.player.chat(Component.translatable("rerollplus.chat.noselectvillager"));
                } else {
                    if (!(WorldUtils.getWorld().getEntity(RerollPlus.MACRO_STATE.entity) instanceof Villager entity)
                            || entity.isBaby() || entity.isDeadOrDying() || !entity.getVillagerData().profession().is(VillagerProfession.NONE)) {
                        RerollPlus.LOGGER.player.chat(Component.translatable("rerollplus.chat.invalidvillager"));
                    } else {
                        RerollPlus.isSelectingVillager = false;
                        ClientUtils.setScreen(new MacroScreen(WorldUtils.getWorld()));
                    }
                }
            } else {
                if (RerollPlus.MACRO_STATE.workbench == null) {
                    RerollPlus.LOGGER.player.chat(Component.translatable("rerollplus.chat.noselectworkbench"));
                } else {
                    RerollPlus.isSelectingWorkbench = false;
                    ClientUtils.setScreen(new MacroScreen(WorldUtils.getWorld()));
                }
            }

            ci.cancel();
        }
    }
}
