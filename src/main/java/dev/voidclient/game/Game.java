package dev.voidclient.game;

import dev.voidclient.math.Rotations;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

public final class Game {
    private Game() {
    }

    /** No menu open, alive, and not spectating. */
    public static boolean canAct(MinecraftClient client) {
        return client.currentScreen == null && client.player != null && client.player.isAlive()
                && !client.player.isSpectator();
    }

    public static Rotations.Rotation rotationTo(ClientPlayerEntity player, Vec3d point) {
        Vec3d eye = player.getEyePos();
        return Rotations.lookAt(eye.x, eye.y, eye.z, point.x, point.y, point.z);
    }

    /** Turns the player toward target; "Snap" jumps, anything else steps by degreesPerTick. */
    public static void rotate(ClientPlayerEntity player, Rotations.Rotation target, String mode, float degreesPerTick) {
        float limit = mode.equals("Snap") ? 360.0F : degreesPerTick;
        Rotations.Rotation next = Rotations.step(player.getYaw(), player.getPitch(), target, limit);
        player.setYaw(next.yaw());
        player.setPitch(next.pitch());
    }
}
