package dev.voidclient.math;

public final class Geometry {
    private Geometry() {
    }

    /** Distance from a point to the closest point of an axis-aligned box. 0 when inside. */
    public static double distanceToBox(double px, double py, double pz,
                                       double minX, double minY, double minZ,
                                       double maxX, double maxY, double maxZ) {
        double dx = Math.max(Math.max(minX - px, 0.0), px - maxX);
        double dy = Math.max(Math.max(minY - py, 0.0), py - maxY);
        double dz = Math.max(Math.max(minZ - pz, 0.0), pz - maxZ);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** Slab test: does the segment origin + dir * [0, length] touch the box? dir must be a unit vector. */
    public static boolean rayHitsBox(double[] origin, double[] dir, double length,
                                     double[] min, double[] max) {
        double near = 0.0;
        double far = length;
        for (int axis = 0; axis < 3; axis++) {
            if (Math.abs(dir[axis]) < 1.0e-9) {
                if (origin[axis] < min[axis] || origin[axis] > max[axis]) return false;
                continue;
            }
            double t1 = (min[axis] - origin[axis]) / dir[axis];
            double t2 = (max[axis] - origin[axis]) / dir[axis];
            near = Math.max(near, Math.min(t1, t2));
            far = Math.min(far, Math.max(t1, t2));
            if (near > far) return false;
        }
        return true;
    }
}
