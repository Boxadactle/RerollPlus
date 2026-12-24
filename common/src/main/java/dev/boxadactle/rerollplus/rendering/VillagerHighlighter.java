package dev.boxadactle.rerollplus.rendering;

import dev.boxadactle.boxlib.math.geometry.Box;
import dev.boxadactle.boxlib.rendering.Renderer3D;
import dev.boxadactle.boxlib.rendering.renderers.BoxRenderer;
import dev.boxadactle.boxlib.util.WorldUtils;
import dev.boxadactle.rerollplus.RerollPlus;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.debug.DebugValueAccess;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public class VillagerHighlighter extends Renderer3D<VillagerHighlighter> {

    public VillagerHighlighter() {
        super(false);
    }

    @Override
    public void render(double var1, double var3, double var5, DebugValueAccess debugValueAccess, Frustum frustum, float delta) {
        if (RerollPlus.MACRO_STATE == null) return;

        if (RerollPlus.MACRO_STATE.entity != null) {
            Level level = WorldUtils.getWorld();
            Entity entity = level.getEntity(RerollPlus.MACRO_STATE.entity);

            if (entity == null) return;

            AABB bb = entity.getBoundingBox();
            AABB doubled = new AABB(bb.minX * 2, bb.minY * 2, bb.minZ * 2, bb.maxX * 2, bb.maxY * 2, bb.maxZ * 2);

            BoxRenderer renderer = new BoxRenderer(true)
                    .setCube(doubled)
                    .setColor(92, 220, 255, 0.6F)
                    .setOutlineWidth(2.0F)
                    .setOutline(true)
                    .setXRay(true);
            renderer.render(var1, var3, var5, debugValueAccess, frustum, delta);
        }
    }
}
