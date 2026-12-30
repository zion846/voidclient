package dev.voidclient.game;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * Drives vanilla block breaking. While active, MinecraftClientMixin stops vanilla's
 * "attack key is up, cancel breaking" path from resetting the progress every tick.
 */
public final class BlockMiner {
    private static boolean active;

    private BlockMiner() {
    }

    public static boolean isActive() {
        return active;
    }

    public static void mine(MinecraftClient client, BlockPos pos, Direction side) {
        active = true;
        if (client.interactionManager.updateBlockBreakingProgress(pos, side)) {
            client.player.swingHand(Hand.MAIN_HAND);
        }
    }

    public static void stop(MinecraftClient client) {
        if (!active) return;
        active = false;
        if (client.interactionManager != null) client.interactionManager.cancelBlockBreaking();
    }

    /** World is gone; there is nothing to send. */
    public static void forget() {
        active = false;
    }
}
