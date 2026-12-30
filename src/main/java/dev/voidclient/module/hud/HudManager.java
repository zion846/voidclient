package dev.voidclient.module.hud;

import dev.voidclient.gui.HudEditorScreen;
import dev.voidclient.module.Module;
import dev.voidclient.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class HudManager {
    private final ModuleManager modules;
    private long lastNanos;

    public HudManager(ModuleManager modules) {
        this.modules = modules;
    }

    public void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        long now = System.nanoTime();
        float dt = Math.min(0.1F, (now - lastNanos) / 1.0e9F);
        lastNanos = now;
        // the editor draws its own draggable copies
        if (client.player == null || client.options.hudHidden || client.currentScreen instanceof HudEditorScreen) return;
        for (Module module : modules.all()) {
            if (module instanceof HudModule hud) {
                modules.safely(module, () -> hud.render(context, client, dt, false));
            }
        }
    }
}
