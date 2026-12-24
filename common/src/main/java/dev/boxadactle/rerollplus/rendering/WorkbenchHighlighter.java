package dev.boxadactle.rerollplus.rendering;

import dev.boxadactle.boxlib.rendering.Renderer3D;
import dev.boxadactle.boxlib.rendering.renderers.BoxRenderer;
import dev.boxadactle.rerollplus.RerollPlus;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.debug.DebugValueAccess;

public class WorkbenchHighlighter extends Renderer3D<WorkbenchHighlighter> {
    public WorkbenchHighlighter() {
        super(false);
    }

    @Override
    public void render(double var1, double var3, double var5, DebugValueAccess debugValueAccess, Frustum frustum, float delta) {
        if (RerollPlus.MACRO_STATE == null) return;

        if (RerollPlus.MACRO_STATE.workbench != null) {
            BoxRenderer renderer = new BoxRenderer(true)
                    .setCube(RerollPlus.MACRO_STATE.workbench)
                    .setColor(193, 227, 70, 0.8F)
                    .setOutline(true)
                    .setOutlineWidth(4.0f)
                    .setXRay(true);
            renderer.render(var1, var3, var5, debugValueAccess, frustum, delta);
        }
    }
}
