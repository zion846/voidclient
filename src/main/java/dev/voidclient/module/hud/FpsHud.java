package dev.voidclient.module.hud;

import net.minecraft.client.MinecraftClient;

public final class FpsHud extends TextHud {
    public FpsHud() {
        super("fps", "FPS Counter", 0.5, 7);
        setEnabled(true);
    }

    @Override
    protected String text(MinecraftClient client) {
        return client.getCurrentFps() + " FPS";
    }
}
