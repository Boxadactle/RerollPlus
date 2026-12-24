package dev.boxadactle.rerollplus.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.boxadactle.boxlib.util.ClientUtils;
import dev.boxadactle.boxlib.util.WorldUtils;
import dev.boxadactle.rerollplus.RerollPlus;
import dev.boxadactle.rerollplus.gui.MacroScreen;
import dev.boxadactle.rerollplus.macro.RerollMacro;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public class KeyboardHandlerMixin {

    @Inject(method = {"charTyped", "textInput"}, at = @At("HEAD"), cancellable = true)
    private void blockMacroTextInput(CallbackInfo ci) {
        if (RerollMacro.running()) ci.cancel();
    }

    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    public void consumeSelectionCancel(long handle, int action, KeyEvent event, CallbackInfo ci) {
        if (RerollMacro.running()) {
            ci.cancel();
            if (action == 1 && event.key() == InputConstants.KEY_ESCAPE) RerollMacro.cancel();
            return;
        }
        if (event.key() == InputConstants.KEY_ESCAPE && (RerollPlus.isSelectingVillager || RerollPlus.isSelectingWorkbench)) {
            RerollPlus.LOGGER.info("Cancelling keyboard input to close selection!");
            ci.cancel();
            ClientUtils.setScreen(new MacroScreen(WorldUtils.getWorld()));
            RerollPlus.isSelectingVillager = false;
            RerollPlus.isSelectingWorkbench = false;
        }
    }

}
