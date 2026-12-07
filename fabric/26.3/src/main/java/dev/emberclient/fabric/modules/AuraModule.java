package dev.emberclient.fabric.modules;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.rotation.RotationManager;
import dev.emberclient.core.rotation.RotationMode;
import dev.emberclient.core.rotation.Rotations;
import dev.emberclient.core.settings.Setting;
import dev.emberclient.core.util.Humanizer;
import dev.emberclient.fabric.EmberModules;
import java.util.Comparator;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

public final class AuraModule extends Module {
    public final Setting<Double> range = add(Setting.number("range", "Range", 3.0, 2.0, 6.0));
    public final Setting<Double> cps = add(Setting.number("cps", "CPS", 11.0, 1.0, 20.0));
    public final Setting<Double> cpsJitter = add(Setting.number("cpsjitter", "CPS jitter %", 0.12, 0.0, 0.5));
    public final Setting<Double> rotStep = add(Setting.number("rotstep", "Rotation step", 14.0, 2.0, 45.0));
    public final Setting<RotationMode> rotMode = add(Setting.choice("rotmode", "Rotation", RotationMode.GCD_SAFE));
    public final Setting<Double> noise = add(Setting.number("noise", "Aim noise", 0.35, 0.0, 2.0));
    public final Setting<Double> miss = add(Setting.number("miss", "Miss chance", 0.04, 0.0, 0.3));
    public final Setting<Boolean> sprintReset = add(Setting.bool("sprintreset", "Sprint reset", true));
    public final Setting<Boolean> playersOnly = add(Setting.bool("playersonly", "Players only", true));
    public final Setting<Boolean> hitboxAim = add(Setting.bool("hitbox", "Aim at hitbox edge", true));

    private long nextAttack;
    private LivingEntity target;

    public AuraModule() { super("aura", "Aura", "Automatic attacks", ModuleCategory.COMBAT); }

    @Override protected void onDisable() { RotationManager.clear(); target = null; }

    @Override
    public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.interactionManager == null) return;

        target = client.world.getEntitiesByClass(LivingEntity.class,
                        client.player.getBoundingBox().expand(range.value()),
                        candidate -> candidate != client.player && candidate.isAlive()
                                && !candidate.isRemoved()
                                && (!playersOnly.value() || candidate instanceof PlayerEntity))
                .stream()
                .min(Comparator.comparingDouble(client.player::squaredDistanceTo))
                .orElse(null);

        if (target == null) { RotationManager.clear(); return; }

        RotationManager.mode = rotMode.value();
        RotationManager.stepDegrees = rotStep.value();

        Vec3d eye = client.player.getEyePos();
        Vec3d aim = hitboxAim.value()
                ? Rotations.closestPoint(eye, target)
                : target.getBoundingBox().getCenter();
        float[] angles = Rotations.to(eye, aim);
        RotationManager.setTarget(
                angles[0] + Humanizer.noise(noise.value().floatValue()),
                angles[1] + Humanizer.noise(noise.value().floatValue()));

        if (System.currentTimeMillis() < nextAttack) return;
        if (client.player.getAttackCooldownProgress(0.5f) < 1.0f) return;
        if (Humanizer.roll(miss.value())) { nextAttack = System.currentTimeMillis() + 60; return; }
        if (client.player.squaredDistanceTo(target) > range.value() * range.value()) return;

        RotationManager.applyNow(client.player);
        boolean wasSprinting = client.player.isSprinting();
        if (sprintReset.value() && wasSprinting) client.player.setSprinting(false);
        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
        if (sprintReset.value() && wasSprinting) client.player.setSprinting(true);
        EmberModules.REACH.onAttack();

        nextAttack = System.currentTimeMillis() + Humanizer.interval(cps.value(), cpsJitter.value());
    }
}
