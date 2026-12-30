package dev.voidclient.module.hud;

import dev.voidclient.gui.Draw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** A one-line panel with an accent bar. */
public abstract class TextHud extends HudModule {
    protected TextHud(String id, String name, double x, double y) {
        super(id, name, x, y);
    }

    protected abstract String text(MinecraftClient client);

    @Override
    protected int width(MinecraftClient client, boolean preview) {
        return client.textRenderer.getWidth(text(client)) + 14;
    }

    @Override
    protected int height(MinecraftClient client, boolean preview) {
        return 17;
    }

    @Override
    protected void draw(DrawContext context, MinecraftClient client, int width, int height,
                        float alpha, float dt, boolean preview) {
        panel(context, width, height, alpha);
        context.fill(2, 4, 4, height - 4, color.argb(alpha));
        context.drawText(client.textRenderer, text(client), 8, 5, Draw.alpha(0xF5F5FF, alpha), true);
    }
}
