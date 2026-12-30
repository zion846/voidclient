package dev.voidclient.gui;

import dev.voidclient.VoidClient;
import dev.voidclient.module.Module;
import dev.voidclient.module.ModuleManager;
import dev.voidclient.module.hud.HudModule;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Drag enabled HUD elements around. */
public final class HudEditorScreen extends Screen {
    private final ClickGuiScreen parent;
    private final ModuleManager modules;
    private HudModule dragged;
    private double grabX;
    private double grabY;
    private long lastNanos = System.nanoTime();

    HudEditorScreen(ClickGuiScreen parent, ModuleManager modules) {
        super(Text.literal("HUD Editor"));
        this.parent = parent;
        this.modules = modules;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.1F, (now - lastNanos) / 1.0e9F);
        lastNanos = now;
        context.fill(0, 0, width, height, 0x88000000);
        for (Module module : modules.all()) {
            if (module instanceof HudModule hud && hud.isEnabled()) {
                hud.render(context, client, dt, true);
                HudModule.Bounds b = hud.bounds(client, width, height, true);
                Draw.outline(context, b.x() - 1, b.y() - 1, b.width() + 2, b.height() + 2,
                        dragged == hud ? 0xFFFFFFFF : 0x80FFFFFF);
            }
        }
        Draw.roundRect(context, width / 2 - 30, height - 28, 60, 18, 4, 0xFF222232);
        context.drawText(textRenderer, "Done", width / 2 - textRenderer.getWidth("Done") / 2, height - 23, 0xFFF5F5FF, false);
        String hint = "Drag elements to move them";
        context.drawText(textRenderer, hint, width / 2 - textRenderer.getWidth(hint) / 2, height - 42, 0xFFC0C0D0, true);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x();
        double my = click.y();
        if (mx >= width / 2.0 - 30 && mx < width / 2.0 + 30 && my >= height - 28 && my < height - 10) {
            close();
            return true;
        }
        dragged = null;
        for (Module module : modules.all()) {
            if (module instanceof HudModule hud && hud.isEnabled()) {
                HudModule.Bounds b = hud.bounds(client, width, height, true);
                if (b.contains(mx, my)) {
                    dragged = hud;
                    grabX = mx - b.x();
                    grabY = my - b.y();
                }
            }
        }
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragged != null) {
            dragged.moveTo(client, width, height, click.x() - grabX, click.y() - grabY);
            VoidClient.get().config().markDirty();
        }
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragged = null;
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_ESCAPE) close();
        return true;
    }

    @Override
    public void close() {
        parent.reopen();
        client.setScreen(parent);
    }

    @Override
    public void removed() {
        VoidClient.get().config().save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
