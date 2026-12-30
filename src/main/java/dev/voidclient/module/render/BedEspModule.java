package dev.voidclient.module.render;

import dev.voidclient.game.Bed;
import dev.voidclient.game.BedTracker;
import dev.voidclient.module.Category;
import dev.voidclient.module.Module;
import dev.voidclient.setting.BoolSetting;
import dev.voidclient.setting.ColorSetting;
import dev.voidclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import net.minecraft.world.debug.gizmo.TextGizmo;

public final class BedEspModule extends Module {
    private final NumberSetting range = add(new NumberSetting("Range", 64, 8, 192, 8));
    private final ColorSetting color = add(new ColorSetting("Color", 0xF43F5E));
    private final BoolSetting fill = add(new BoolSetting("Filled", true));
    private final NumberSetting opacity = add(new NumberSetting("Fill Opacity", 0.35, 0.05, 1, 0.05));
    private final BoolSetting outline = add(new BoolSetting("Outline", true));
    private final BoolSetting distance = add(new BoolSetting("Distance Label", true));
    private final NumberSetting labelScale = add(new NumberSetting("Label Scale", 1.0, 0.5, 3, 0.25));

    public BedEspModule() {
        super("bed_esp", "Bed ESP", Category.RENDER);
        opacity.showWhen(fill::on);
        labelScale.showWhen(distance::on);
    }

    public int range() {
        return range.i();
    }

    @Override
    public void onWorldRender(MinecraftClient client, float tickProgress) {
        Vec3d eye = client.player.getEyePos();
        for (Bed bed : BedTracker.beds()) {
            Vec3d center = bed.box().getCenter();
            double meters = eye.distanceTo(center);
            if (meters > range.get()) continue;
            Boxes.draw(bed.box(), color, fill.on() ? opacity.f() : 0.0F, outline.on() ? 2.0F : 0.0F);
            if (distance.on()) {
                GizmoDrawing.text(Math.round(meters) + "m", center.add(0.0, 1.0, 0.0),
                        TextGizmo.Style.centered(0xFFFFFFFF).scaled(labelScale.f())).ignoreOcclusion();
            }
        }
    }
}
