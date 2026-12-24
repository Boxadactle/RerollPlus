package dev.boxadactle.rerollplus.mixin;

import dev.boxadactle.rerollplus.macro.RerollMacro;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void tickMacro(CallbackInfo ci) {
        RerollMacro.tick();
    }

    @Inject(method = "pauseIfInactive", at = @At("HEAD"), cancellable = true)
    private void keepRerollingInBackground(CallbackInfo ci) {
        if (RerollMacro.running()) ci.cancel();
    }

    // Vanilla aborts block breaking each tick when the physical attack key is up.
    @Inject(method = "handleKeybinds", at = @At("HEAD"), cancellable = true)
    private void skipGameplayKeys(CallbackInfo ci) {
        if (RerollMacro.running()) ci.cancel();
    }

    @Inject(method = "startUseItem", at = @At("HEAD"))
    private void allowManualInteraction(CallbackInfo ci) {
        RerollMacro.manualUse();
    }
}
