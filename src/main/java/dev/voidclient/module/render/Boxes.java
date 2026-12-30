package dev.voidclient.module.render;

import dev.voidclient.setting.ColorSetting;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.util.math.Box;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

/** Through-wall boxes. Only valid inside the gizmo collector scope (onWorldRender). */
public final class Boxes {
    private Boxes() {
    }

    /** opacity 0 disables the fill, lineWidth 0 disables the outline. */
    public static void draw(Box box, ColorSetting color, float opacity, float lineWidth) {
        boolean fill = opacity > 0.0F;
        boolean line = lineWidth > 0.0F;
        if (!fill && !line) return;
        DrawStyle style;
        if (fill && line) style = DrawStyle.filledAndStroked(color.argb(1.0F), lineWidth, color.argb(opacity));
        else if (fill) style = DrawStyle.filled(color.argb(opacity));
        else style = DrawStyle.stroked(color.argb(1.0F), lineWidth);
        GizmoDrawing.box(box, style).ignoreOcclusion();
    }
}
