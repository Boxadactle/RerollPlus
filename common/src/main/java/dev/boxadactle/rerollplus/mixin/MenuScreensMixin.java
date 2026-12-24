package dev.boxadactle.rerollplus.mixin;

import dev.boxadactle.rerollplus.macro.RerollMacro;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MenuScreens.class)
public class MenuScreensMixin {
    @Inject(method = "create", at = @At("HEAD"), cancellable = true)
    private static void openMacroMerchant(MenuType<?> type, Minecraft client, int id, Component title, CallbackInfo ci) {
        if (type == MenuType.MERCHANT && RerollMacro.openMerchant(client, id)) ci.cancel();
    }
}
