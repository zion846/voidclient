package dev.voidclient.math;

public final class Anim {
    private Anim() {
    }

    /** Frame-rate independent exponential approach. */
    public static float approach(float current, float target, float speed, float dtSeconds) {
        float next = current + (target - current) * (float) (1.0 - Math.exp(-speed * dtSeconds));
        return Math.abs(target - next) < 0.002F ? target : next;
    }

    public static float easeOutCubic(float t) {
        float inv = 1.0F - Math.max(0.0F, Math.min(1.0F, t));
        return 1.0F - inv * inv * inv;
    }
}
