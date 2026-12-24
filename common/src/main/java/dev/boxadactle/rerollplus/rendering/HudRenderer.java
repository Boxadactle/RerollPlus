package dev.boxadactle.rerollplus.rendering;

import dev.boxadactle.boxlib.util.ClientUtils;
import dev.boxadactle.boxlib.util.WorldUtils;
import dev.boxadactle.rerollplus.RerollPlus;
import dev.boxadactle.rerollplus.macro.RerollMacro;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class HudRenderer {

    public static void renderSelection(GuiGraphicsExtractor graphics) {
        if (WorldUtils.getWorld() == null) return;

        if (RerollMacro.running()) {
            graphics.textRenderer().accept(TextAlignment.CENTER, graphics.guiWidth() / 2, graphics.guiHeight() / 2 + 20,
                    Component.translatable("rerollplus.macro.running"));
        }
        if (RerollPlus.isSelectingVillager || RerollPlus.isSelectingWorkbench) {
            graphics.textRenderer().accept(TextAlignment.CENTER, graphics.guiWidth() / 2, graphics.guiHeight() / 2 - 30, Component.translatable("rerollplus.hud.selection"));
            graphics.textRenderer().accept(TextAlignment.CENTER, graphics.guiWidth() / 2, graphics.guiHeight() / 2 + 20, Component.translatable("rerollplus.hud.leave"));

            if (RerollPlus.isSelectingVillager) {
                graphics.textRenderer().accept(TextAlignment.CENTER, graphics.guiWidth() / 2, graphics.guiHeight() / 2 + 10, Component.translatable("rerollplus.hud.villager"));
                RerollPlus.MACRO_STATE.entity = null;

                if (!(ClientUtils.getClient().hitResult instanceof EntityHitResult hit)) return;
                if (hit.getType() != HitResult.Type.ENTITY) return;

                Entity target = hit.getEntity();
                if (!(target instanceof Villager)) return;

                RerollPlus.MACRO_STATE.entity = target.getUUID();
            } else {
                graphics.textRenderer().accept(TextAlignment.CENTER, graphics.guiWidth() / 2, graphics.guiHeight() / 2 + 10, Component.translatable("rerollplus.hud.workbench"));
                RerollPlus.MACRO_STATE.workbench = null;

                if (!(ClientUtils.getClient().hitResult instanceof BlockHitResult hit)) return;

                if (hit.getType() != HitResult.Type.BLOCK) return;

                BlockPlaceContext context = new BlockPlaceContext(
                        WorldUtils.getPlayer(),
                        InteractionHand.MAIN_HAND,
                        WorldUtils.getPlayer().getMainHandItem(),
                        hit
                );

                BlockPos pos = context.getClickedPos();

                if (!WorldUtils.getWorld().getBlockState(pos).isAir()) return;

                RerollPlus.MACRO_STATE.workbench = pos;
            }
        }
    }

}
