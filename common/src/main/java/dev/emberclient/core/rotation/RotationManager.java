package dev.emberclient.core.rotation;

import net.minecraft.client.network.ClientPlayerEntity;

/**
 * Silent rotation: the camera is only borrowed for the duration of one
 * movement packet, then restored. Every step is grid-quantized.
 */
public final class RotationManager {
    public static RotationMode mode = RotationMode.GCD_SAFE;
    public static double stepDegrees = 12.0;

    private static Float targetYaw, targetPitch;
    private static float savedYaw, savedPitch;
    private static boolean borrowed;

    public static void setTarget(float yaw, float pitch) {
        targetYaw = yaw;
        targetPitch = pitch;
    }

    public static void clear() { targetYaw = null; targetPitch = null; }

    public static void update(ClientPlayerEntity player) {
        if (targetYaw == null) return;
        float yaw = player.getYaw();
        float pitch = player.getPitch();
        float deltaYaw = Rotations.delta(yaw, targetYaw);
        float deltaPitch = targetPitch - pitch;

        if (mode == RotationMode.INSTANT) {
            yaw = targetYaw;
            pitch = targetPitch;
        } else {
            float limit = (float) stepDegrees;
            if (mode == RotationMode.EASE_OUT) {
                limit *= Math.max(0.15f, Math.min(1f, Math.hypot(deltaYaw, deltaPitch) / 45f));
            }
            yaw += Math.abs(deltaYaw) <= limit ? deltaYaw : Math.signum(deltaYaw) * limit;
            pitch += Math.abs(deltaPitch) <= limit ? deltaPitch : Math.signum(deltaPitch) * limit;
            if (mode == RotationMode.GCD_SAFE) {
                yaw = GcdUtil.quantize(player.getYaw(), yaw);
                pitch = GcdUtil.quantize(player.getPitch(), pitch);
            }
        }

        player.setYaw(Rotations.wrap(yaw));
        player.setPitch(Math.max(-90f, Math.min(90f, pitch)));

        if (mode == RotationMode.INSTANT
                || (Math.abs(Rotations.delta(player.getYaw(), targetYaw)) < 0.05f
                    && Math.abs(targetPitch - player.getPitch()) < 0.05f)) {
            clear();
        }
    }

    public static void applyNow(ClientPlayerEntity player) {
        if (targetYaw == null) return;
        player.setYaw(targetYaw);
        player.setPitch(targetPitch);
    }

    public static void push(ClientPlayerEntity player) {
        if (targetYaw == null) return;
        savedYaw = player.getYaw();
        savedPitch = player.getPitch();
        borrowed = true;
    }

    public static void pop(ClientPlayerEntity player) {
        if (!borrowed) return;
        borrowed = false;
        player.setYaw(savedYaw);
        player.setPitch(savedPitch);
    }
}
