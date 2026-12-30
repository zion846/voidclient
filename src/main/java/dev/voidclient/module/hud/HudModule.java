package dev.voidclient.module.hud;

import dev.voidclient.gui.Draw;
import dev.voidclient.math.Anim;
import dev.voidclient.module.Category;
import dev.voidclient.module.Module;
import dev.voidclient.setting.ColorSetting;
import dev.voidclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Position is stored as a fraction of the free screen space, so it survives resizes and GUI scales. */
public abstract class HudModule extends Module {
    private final NumberSetting x;
    private final NumberSetting y;
    private final NumberSetting scale;
    protected final NumberSetting background;
    protected final ColorSetting color;
    private float appear;

    protected HudModule(String id, String name, double defaultX, double defaultY) {
        super(id, name, Category.HUD);
        x = add(new NumberSetting("X %", defaultX, 0, 100, 0.5));
        y = add(new NumberSetting("Y %", defaultY, 0, 100, 0.5));
        scale = add(new NumberSetting("Scale", 1.0, 0.5, 2.5, 0.05));
        background = add(new NumberSetting("Background", 0.55, 0, 1, 0.05));
        color = add(new ColorSetting("Color", 0x8B5CF6));
    }

    public record Bounds(int x, int y, int width, int height) {
        public boolean contains(double px, double py) {
            return px >= x && px < x + width && py >= y && py < y + height;
        }
    }

    /** Unscaled content size. preview = the HUD editor wants something to drag even with no data. */
    protected abstract int width(MinecraftClient client, boolean preview);

    protected abstract int height(MinecraftClient client, boolean preview);

    protected abstract void draw(DrawContext context, MinecraftClient client, int width, int height,
                                 float alpha, float dt, boolean preview);

    /** Whether there is anything to show right now (the target HUD hides without a target). */
    protected boolean hasContent(MinecraftClient client) {
        return true;
    }

    public final boolean rightAligned() {
        return x.get() > 50;
    }

    public final Bounds bounds(MinecraftClient client, int screenWidth, int screenHeight, boolean preview) {
        int width = Math.round(width(client, preview) * scale.f());
        int height = Math.round(height(client, preview) * scale.f());
        int left = Math.round(Math.max(0, screenWidth - width) * x.f() / 100.0F);
        int top = Math.round(Math.max(0, screenHeight - height) * y.f() / 100.0F);
        return new Bounds(left, top, width, height);
    }

    public final void moveTo(MinecraftClient client, int screenWidth, int screenHeight, double left, double top) {
        Bounds bounds = bounds(client, screenWidth, screenHeight, true);
        x.set((left / Math.max(1, screenWidth - bounds.width())) * 100.0);
        y.set((top / Math.max(1, screenHeight - bounds.height())) * 100.0);
    }

    public final void render(DrawContext context, MinecraftClient client, float dt, boolean preview) {
        boolean shown = preview || (isEnabled() && hasContent(client));
        appear = Anim.approach(appear, shown ? 1.0F : 0.0F, 12.0F, dt);
        if (appear <= 0.02F) return;
        Bounds bounds = bounds(client, context.getScaledWindowWidth(), context.getScaledWindowHeight(), preview);
        float slide = (1.0F - Anim.easeOutCubic(appear)) * 8.0F * (rightAligned() ? 1 : -1);
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(bounds.x() + slide, bounds.y());
        context.getMatrices().scale(scale.f(), scale.f());
        draw(context, client, width(client, preview), height(client, preview), appear, dt, preview);
        context.getMatrices().popMatrix();
    }

    protected final void panel(DrawContext context, int width, int height, float alpha) {
        if (background.get() <= 0) return;
        Draw.roundRect(context, 0, 0, width, height, 4, Draw.alpha(0x0E0E16, background.f() * alpha));
    }
}
