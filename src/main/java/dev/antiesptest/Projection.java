// Java 21, Fabric client mod, Minecraft 1.21.11
package dev.antiesptest;

import net.minecraft.util.math.Vec3d;

/** Pure math, no game types besides Vec3d. */
public final class Projection {
    private final Vec3d cam;
    private final double fx, fy, fz, rx, rz, ux, uy, uz;
    private final double tan_half_fov, aspect;
    private final int sw, sh;

    /**
     * Convention: Minecraft yaw 0 = +Z, positive yaw rotates toward -X; pitch positive = looking down.
     * fov_deg is the vertical FOV. Output is scaled-GUI pixels, Y down.
     */
    public Projection(Vec3d cam, float yaw_deg, float pitch_deg, double fov_deg, int sw, int sh) {
        this.cam = cam;
        this.sw = sw;
        this.sh = sh;
        double yaw = Math.toRadians(yaw_deg), pitch = Math.toRadians(pitch_deg);
        fx = -Math.sin(yaw) * Math.cos(pitch);
        fy = -Math.sin(pitch);
        fz = Math.cos(yaw) * Math.cos(pitch);
        rx = -fz; rz = fx;
        ux = -rz * fy;
        uy = rz * fx - rx * fz;
        uz = rx * fy;
        tan_half_fov = Math.tan(Math.toRadians(fov_deg) / 2.0);
        aspect = (double) sw / (double) sh;
    }

    /** Returns {x, y} or null if behind the camera. */
    public double[] to_screen(double x, double y, double z) {
        double dx = x - cam.x, dy = y - cam.y, dz = z - cam.z;
        double depth = dx * fx + dy * fy + dz * fz;
        if (depth < 0.05) return null;
        double sx = dx * rx + dz * rz;
        double sy = dx * ux + dy * uy + dz * uz;
        double ndc_x = sx / (depth * tan_half_fov * aspect);
        double ndc_y = sy / (depth * tan_half_fov);
        if (!Double.isFinite(ndc_x) || !Double.isFinite(ndc_y)) return null;
        return new double[] { (ndc_x + 1.0) * 0.5 * sw, (1.0 - ndc_y) * 0.5 * sh };
    }

    /** Projects the 8 corners; returns {minX, minY, maxX, maxY} or null if any corner is behind camera. */
    public double[] box_rect(double x1, double y1, double z1, double x2, double y2, double z2) {
        double min_x = Double.MAX_VALUE, min_y = Double.MAX_VALUE;
        double max_x = -Double.MAX_VALUE, max_y = -Double.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            double[] p = to_screen((i & 1) == 0 ? x1 : x2, (i & 2) == 0 ? y1 : y2, (i & 4) == 0 ? z1 : z2);
            if (p == null) return null;
            min_x = Math.min(min_x, p[0]); max_x = Math.max(max_x, p[0]);
            min_y = Math.min(min_y, p[1]); max_y = Math.max(max_y, p[1]);
        }
        return new double[] { min_x, min_y, max_x, max_y };
    }
}
