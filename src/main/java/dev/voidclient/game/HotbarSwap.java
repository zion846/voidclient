package dev.voidclient.game;

import net.minecraft.client.MinecraftClient;

/** Remembers the slot the player was on so it can be given back. One instance per module. */
public final class HotbarSwap {
    private int previous = -1;
    private int selected = -1;

    public void select(MinecraftClient client, int slot) {
        int current = client.player.getInventory().getSelectedSlot();
        if (slot < 0 || slot > 8 || slot == current) return;
        if (previous == -1) previous = current;
        selected = slot;
        client.player.getInventory().setSelectedSlot(slot);
    }

    public void restore(MinecraftClient client) {
        // if the player scrolled away on their own, leave their choice alone
        if (previous != -1 && client.player != null
                && client.player.getInventory().getSelectedSlot() == selected) {
            client.player.getInventory().setSelectedSlot(previous);
        }
        forget();
    }

    public void forget() {
        previous = -1;
        selected = -1;
    }
}
