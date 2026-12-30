package dev.voidclient.math;

/** Minecraft convention: yaw 0 = +Z, yaw 90 = -X, pitch +90 = straight down. Degrees. */
public final class Rotations {
    private Rotations() {
    }

    public record Rotation(float yaw, float pitch) {
    }

    public static float wrapDegrees(float degrees) {
        float wrapped = degrees % 360.0F;
        if (wrapped >= 180.0F) wrapped -= 360.0F;
        if (wrapped < -180.0F) wrapped += 360.0F;
        return wrapped;
    }

    public static Rotation lookAt(double fromX, double fromY, double fromZ, double toX, double toY, double toZ) {
        double dx = toX - fromX;
        double dy = toY - fromY;
        double dz = toZ - fromZ;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));
        return new Rotation(wrapDegrees(yaw), pitch);
    }

    public static float angleBetween(float yaw, float pitch, Rotation target) {
        float dy = wrapDegrees(target.yaw() - yaw);
        float dp = target.pitch() - pitch;
        return (float) Math.sqrt(dy * dy + dp * dp);
    }

    /** Moves at most maxStep degrees toward target. Yaw stays continuous (never jumps by 360). */
    public static Rotation step(float yaw, float pitch, Rotation target, float maxStep) {
        float dy = wrapDegrees(target.yaw() - yaw);
        float dp = target.pitch() - pitch;
        float length = (float) Math.sqrt(dy * dy + dp * dp);
        float factor = length <= maxStep || length == 0.0F ? 1.0F : maxStep / length;
        float newPitch = Math.max(-90.0F, Math.min(90.0F, pitch + dp * factor));
        return new Rotation(yaw + dy * factor, newPitch);
    }

    /** Unit look vector {x, y, z}. */
    public static double[] direction(float yaw, float pitch) {
        double y = Math.toRadians(yaw);
        double p = Math.toRadians(pitch);
        double cp = Math.cos(p);
        return new double[]{-Math.sin(y) * cp, -Math.sin(p), Math.cos(y) * cp};
    }
}
