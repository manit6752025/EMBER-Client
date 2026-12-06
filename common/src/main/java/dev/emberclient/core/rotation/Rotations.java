package dev.emberclient.core.rotation;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

public final class Rotations {
    public static float[] to(Vec3d eye, Vec3d target) {
        double dx = target.x - eye.x;
        double dy = target.y - eye.y;
        double dz = target.z - eye.z;
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        return new float[]{ wrap(yaw), Math.max(-90f, Math.min(90f, pitch)) };
    }

    public static Vec3d closestPoint(Vec3d eye, Entity target) {
        var box = target.getBoundingBox();
        return new Vec3d(
                clamp(eye.x, box.minX, box.maxX),
                clamp(eye.y, box.minY, box.maxY),
                clamp(eye.z, box.minZ, box.maxZ));
    }

    public static float wrap(float yaw) {
        float wrapped = yaw % 360f;
        if (wrapped >= 180f) wrapped -= 360f;
        if (wrapped < -180f) wrapped += 360f;
        return wrapped;
    }

    public static float delta(float from, float to) { return wrap(to - from); }

    private static double clamp(double value, double low, double high) {
        return value < low ? low : Math.min(value, high);
    }
}
