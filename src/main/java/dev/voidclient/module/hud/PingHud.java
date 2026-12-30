package dev.voidclient.module.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;

public final class PingHud extends TextHud {
    public PingHud() {
        super("ping", "Ping", 0.5, 13);
        setEnabled(true);
    }

    @Override
    protected String text(MinecraftClient client) {
        if (client.getNetworkHandler() == null || client.player == null) return "-- ms";
        PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
        return entry == null ? "-- ms" : entry.getLatency() + " ms";
    }
}
