package dev.voidclient.module.hud;

import dev.voidclient.VoidClient;
import net.minecraft.client.MinecraftClient;

public final class WatermarkHud extends TextHud {
    public WatermarkHud() {
        super("watermark", "Watermark", 0.5, 1);
        setEnabled(true);
    }

    @Override
    protected String text(MinecraftClient client) {
        return VoidClient.NAME + " " + VoidClient.VERSION;
    }
}
