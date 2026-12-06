#!/usr/bin/env bash
set -euo pipefail

# ---------------------------------------------------------------- preflight
[ -d common/src/main/java/dev/emberclient/core ] || { echo "run from repo root"; exit 1; }
[ -d fabric/1.21.8 ] || { echo "fabric/1.21.8 missing"; exit 1; }

C=common/src/main/java/dev/emberclient/core
F=fabric/1.21.8/src/main/java/dev/emberclient/fabric
R=fabric/1.21.8/src/main/resources
M=$F/mixin
MODS=$F/modules
mkdir -p "$C/module" "$C/settings" "$C/rotation" "$C/util" "$M" "$MODS"

echo "> framework"

cat > "$C/module/ModuleCategory.java" <<'JAVA'
package dev.emberclient.core.module;

public enum ModuleCategory {
    COMBAT, MOVEMENT, PLAYER, WORLD, VISUAL, HUD, MINIGAME, GENERAL
}
JAVA

cat > "$C/settings/Setting.java" <<'JAVA'
package dev.emberclient.core.settings;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class Setting<T> {
    private final String id, label;
    private final Class<T> type;
    private final T defaultValue;
    private final Predicate<? super T> validator;
    private final Consumer<? super T> onChange;
    private final Double min, max;
    private T value;

    private Setting(String id, String label, Class<T> type, T def,
                    Predicate<? super T> validator, Consumer<? super T> onChange, Double min, Double max) {
        this.id = id; this.label = label; this.type = type;
        this.validator = validator; this.onChange = onChange; this.min = min; this.max = max;
        this.defaultValue = validate(def); this.value = this.defaultValue;
    }

    public static Setting<Boolean> bool(String id, String label, boolean def) {
        return new Setting<>(id, label, Boolean.class, def, v -> true, null, null, null);
    }

    public static Setting<Double> number(String id, String label, double def, double min, double max) {
        return new Setting<>(id, label, Double.class, def, v -> v >= min && v <= max, null, min, max);
    }

    public static <E extends Enum<E>> Setting<E> choice(String id, String label, E def) {
        return new Setting<>(id, label, def.getDeclaringClass(), def, v -> true, null, null, null);
    }

    public String id() { return id; }
    public String label() { return label; }
    public Class<T> type() { return type; }
    public Double min() { return min; }
    public Double max() { return max; }
    public synchronized T value() { return value; }

    public synchronized void set(T next) {
        T validated = validate(next);
        if (Objects.equals(validated, value)) return;
        value = validated;
        if (onChange != null) onChange.accept(validated);
    }

    public synchronized void reset() { set(defaultValue); }

    private T validate(Object candidate) {
        if (!type.isInstance(candidate)) throw new IllegalArgumentException(id + " needs " + type.getSimpleName());
        T typed = type.cast(candidate);
        if (!validator.test(typed)) throw new IllegalArgumentException("bad value for " + id);
        return typed;
    }
}
JAVA

cat > "$C/module/Module.java" <<'JAVA'
package dev.emberclient.core.module;

import dev.emberclient.core.settings.Setting;
import java.util.ArrayList;
import java.util.List;
import org.lwjgl.glfw.GLFW;

public abstract class Module {
    private final String id, displayName, description;
    private final ModuleCategory category;
    private final List<Setting<?>> settings = new ArrayList<>();
    private int key = GLFW.GLFW_KEY_UNKNOWN;
    private boolean enabled;
    private boolean visible = true;

    protected Module(String id, String name, String desc, ModuleCategory category) {
        this.id = id; this.displayName = name; this.description = desc; this.category = category;
    }

    public void onTick() { }
    protected void onEnable() { }
    protected void onDisable() { }

    protected <S extends Setting<?>> S add(S setting) { settings.add(setting); return setting; }

    public final String id() { return id; }
    public final String displayName() { return displayName; }
    public final String description() { return description; }
    public final ModuleCategory category() { return category; }
    public final List<Setting<?>> settings() { return settings; }
    public final boolean isEnabled() { return enabled; }
    public final boolean isVisible() { return visible; }
    public final void setVisible(boolean v) { visible = v; }
    public final int key() { return key; }
    public final void setKey(int k) { key = k; }

    public final void setEnabled(boolean value) {
        if (enabled == value) return;
        if (value) { enabled = true; onEnable(); }
        else { try { onDisable(); } finally { enabled = false; } }
    }

    public final void toggle() { setEnabled(!enabled); }
}
JAVA

cat > "$C/module/ModuleRegistry.java" <<'JAVA'
package dev.emberclient.core.module;

import dev.emberclient.core.settings.Setting;
import java.util.*;

public final class ModuleRegistry {
    private final Map<String, Module> modules = new LinkedHashMap<>();

    public void register(Module module) {
        if (modules.putIfAbsent(module.id(), module) != null) {
            throw new IllegalArgumentException("duplicate module id " + module.id());
        }
    }

    public Optional<Module> find(String id) { return Optional.ofNullable(modules.get(id)); }

    public Collection<Module> all() { return Collections.unmodifiableCollection(modules.values()); }

    public List<Module> inCategory(ModuleCategory category) {
        return modules.values().stream()
                .filter(m -> m.category() == category && m.isVisible())
                .toList();
    }

    public void tick() {
        for (Module module : List.copyOf(modules.values())) {
            if (!module.isEnabled()) continue;
            try {
                module.onTick();
            } catch (RuntimeException failure) {
                failure.printStackTrace();
                module.setEnabled(false);
            }
        }
    }

    public void onKeyPress(int key) {
        for (Module module : modules.values()) if (module.key() == key) module.toggle();
    }

    public void disableAll() {
        for (Module module : List.copyOf(modules.values())) module.setEnabled(false);
    }

    public String toYaml() {
        StringBuilder out = new StringBuilder("version: 1\nmodules:\n");
        for (Module module : modules.values()) {
            out.append("  ").append(module.id()).append(":\n")
               .append("    enabled: ").append(module.isEnabled()).append('\n')
               .append("    key: ").append(module.key()).append('\n');
            for (Setting<?> setting : module.settings()) {
                out.append("    ").append(setting.id()).append(": ").append(setting.value()).append('\n');
            }
        }
        return out.toString();
    }

    public void loadYaml(List<String> lines) {
        Module current = null;
        for (String raw : lines) {
            if (raw.isBlank() || raw.stripLeading().startsWith("#")) continue;
            if (raw.startsWith("  ") && !raw.startsWith("    ") && raw.trim().endsWith(":")) {
                current = modules.get(raw.trim().substring(0, raw.trim().length() - 1));
            } else if (raw.startsWith("    ") && current != null) {
                int separator = raw.indexOf(':', 4);
                if (separator < 0) continue;
                String field = raw.substring(4, separator).trim();
                String rawValue = raw.substring(separator + 1).trim();
                if (field.equals("enabled")) current.setEnabled(Boolean.parseBoolean(rawValue));
                else if (field.equals("key")) {
                    try { current.setKey(Integer.parseInt(rawValue)); } catch (NumberFormatException ignored) { }
                } else {
                    for (Setting<?> setting : current.settings()) {
                        if (setting.id().equals(field)) { apply(setting, rawValue); break; }
                    }
                }
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void apply(Setting setting, String rawValue) {
        try {
            if (setting.type() == Boolean.class) setting.set(Boolean.parseBoolean(rawValue));
            else if (setting.type() == Double.class) setting.set(Double.parseDouble(rawValue));
            else if (setting.type().isEnum()) {
                setting.set(Enum.valueOf((Class<? extends Enum>) setting.type(), rawValue));
            }
        } catch (RuntimeException ignored) { }
    }
}
JAVA

echo "> rotation"

cat > "$C/rotation/RotationMode.java" <<'JAVA'
package dev.emberclient.core.rotation;

public enum RotationMode { INSTANT, LINEAR, EASE_OUT, GCD_SAFE }
JAVA

cat > "$C/rotation/GcdUtil.java" <<'JAVA'
package dev.emberclient.core.rotation;

/**
 * Vanilla mouse rotation is quantized to a sensitivity-derived grid.
 * Sending sub-grid deltas is the loudest silent-rotation signature.
 */
public final class GcdUtil {
    private static double sensitivity = 0.5;

    public static void setSensitivity(double value) {
        sensitivity = Math.max(0.0, Math.min(1.0, value));
    }

    public static double gcd() {
        double scaled = sensitivity * 0.6 + 0.2;
        return scaled * scaled * scaled * 8.0 * 0.15;
    }

    public static float quantize(float from, float to) {
        double grid = gcd();
        if (grid <= 1.0E-6) return to;
        return (float) (from + Math.round((to - from) / grid) * grid);
    }
}
JAVA

cat > "$C/rotation/Rotations.java" <<'JAVA'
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
JAVA

cat > "$C/rotation/RotationManager.java" <<'JAVA'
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
JAVA

cat > "$C/util/Humanizer.java" <<'JAVA'
package dev.emberclient.core.util;

import java.util.concurrent.ThreadLocalRandom;

/** Deliberate non-determinism so output is not a constant. */
public final class Humanizer {
    private Humanizer() { }

    public static double jitter(double base, double percent) {
        if (percent <= 0) return base;
        return base * (1.0 + ThreadLocalRandom.current().nextDouble(-percent, percent));
    }

    public static boolean roll(double chance) {
        return chance > 0 && ThreadLocalRandom.current().nextDouble() < chance;
    }

    public static float noise(float degrees) {
        return degrees <= 0 ? 0f : (float) ThreadLocalRandom.current().nextDouble(-degrees, degrees);
    }

    public static long interval(double cps, double cpsJitter) {
        double effective = Math.max(1.0, jitter(cps, cpsJitter));
        return Math.max(1L, (long) (1000.0 / effective));
    }
}
JAVA

echo "> mixins"

cat > "$R/ember.mixins.json" <<'JSON'
{
  "required": true,
  "minVersion": "0.8",
  "package": "dev.emberclient.fabric.mixin",
  "compatibilityLevel": "JAVA_21",
  "client": [
    "PlayerEntityMixin",
    "LivingEntityMixin",
    "ClientPlayerEntityMixin",
    "ClientPlayNetworkHandlerMixin",
    "RenderTickCounterMixin"
  ],
  "injectors": { "defaultRequire": 1 }
}
JSON

cat > "$M/PlayerEntityMixin.java" <<'JAVA'
package dev.emberclient.fabric.mixin;

import dev.emberclient.fabric.EmberModules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {

    @Inject(method = "getEntityInteractionRange", at = @At("HEAD"), cancellable = true)
    private void ember$reach(CallbackInfoReturnable<Double> cir) {
        if ((Object) this != MinecraftClient.getInstance().player) return;
        double reach = EmberModules.REACH.currentReach();
        if (reach > 0) cir.setReturnValue(reach);
    }
}
JAVA

cat > "$M/LivingEntityMixin.java" <<'JAVA'
package dev.emberclient.fabric.mixin;

import dev.emberclient.fabric.EmberModules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(net.minecraft.entity.player.PlayerEntity.class)
public abstract class LivingEntityMixin {

    @Inject(method = "getMovementSpeedMultiplier", at = @At("HEAD"), cancellable = true)
    private void ember$noslow(CallbackInfoReturnable<Float> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self != MinecraftClient.getInstance().player || self.hasVehicle()) return;
        if (!EmberModules.NOSLOW.isEnabled() || !self.isUsingItem()) return;
        cir.setReturnValue(EmberModules.NOSLOW.factor.value().floatValue());
    }
}
JAVA

cat > "$M/ClientPlayerEntityMixin.java" <<'JAVA'
package dev.emberclient.fabric.mixin;

import dev.emberclient.core.rotation.RotationManager;
import dev.emberclient.fabric.EmberModules;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void ember$preTick(CallbackInfo ci) {
        EmberModules.REGISTRY.tick();
        RotationManager.update((ClientPlayerEntity) (Object) this);
    }

    @Inject(method = "sendMovementPackets", at = @At("HEAD"))
    private void ember$borrowRotation(CallbackInfo ci) {
        RotationManager.push((ClientPlayerEntity) (Object) this);
    }

    @Inject(method = "sendMovementPackets", at = @At("RETURN"))
    private void ember$restoreRotation(CallbackInfo ci) {
        RotationManager.pop((ClientPlayerEntity) (Object) this);
    }
}
JAVA

cat > "$M/ClientPlayNetworkHandlerMixin.java" <<'JAVA'
package dev.emberclient.fabric.mixin;

import dev.emberclient.fabric.EmberModules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {

    @Inject(method = "onEntityVelocityUpdate", at = @At("TAIL"))
    private void ember$velocity(EntityVelocityUpdateS2CPacket packet, CallbackInfo ci) {
        var client = MinecraftClient.getInstance();
        if (client.player == null || !EmberModules.VELOCITY.isEnabled()) return;
        if (packet.getEntityId() != client.player.getId()) return;
        if (EmberModules.VELOCITY.onlyAir.value() && client.player.isOnGround()) return;

        Vec3d velocity = client.player.getVelocity();
        if (EmberModules.VELOCITY.onlyIncoming.value() && velocity.horizontalLength() < 0.01) return;

        double horizontal = EmberModules.VELOCITY.horizontal.value() / 100.0;
        double vertical = EmberModules.VELOCITY.vertical.value() / 100.0;
        client.player.setVelocity(velocity.x * horizontal, velocity.y * vertical, velocity.z * horizontal);
    }
}
JAVA

cat > "$M/RenderTickCounterMixin.java" <<'JAVA'
package dev.emberclient.fabric.mixin;

import dev.emberclient.fabric.EmberModules;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderTickCounter.Dynamic.class)
public abstract class RenderTickCounterMixin {

    @Inject(method = "beginRenderTick(J)I", at = @At("RETURN"), cancellable = true)
    private void ember$timer(long nanos, CallbackInfoReturnable<Integer> cir) {
        if (!EmberModules.TIMER.isEnabled()) return;
        cir.setReturnValue(EmberModules.TIMER.scale(cir.getReturnValueI()));
    }
}
JAVA

echo "> modules"

cat > "$MODS/ReachModule.java" <<'JAVA'
package dev.emberclient.fabric.modules;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.settings.Setting;
import dev.emberclient.core.util.Humanizer;

public final class ReachModule extends Module {
    public final Setting<Double> min = add(Setting.number("min", "Min", 3.0, 2.5, 6.0));
    public final Setting<Double> max = add(Setting.number("max", "Max", 3.15, 2.5, 6.0));
    public final Setting<Double> jitter = add(Setting.number("jitter", "Jitter %", 0.03, 0.0, 0.3));
    public final Setting<Boolean> decay = add(Setting.bool("decay", "Decay after hit", true));

    private long lastHit;
    private double current = 3.0;

    public ReachModule() { super("reach", "Reach", "Extended attack range", ModuleCategory.COMBAT); }

    public double currentReach() {
        if (!isEnabled()) return 0;
        if (!decay.value() || System.currentTimeMillis() - lastHit > 900) current = roll();
        else current = Math.max(min.value(), current - 0.05);
        return current;
    }

    public void onAttack() { lastHit = System.currentTimeMillis(); }

    private double roll() {
        double base = min.value() + Math.random() * (max.value() - min.value());
        return Humanizer.jitter(base, jitter.value());
    }
}
JAVA

cat > "$MODS/AuraModule.java" <<'JAVA'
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
JAVA

cat > "$MODS/VelocityModule.java" <<'JAVA'
package dev.emberclient.fabric.modules;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.settings.Setting;

public final class VelocityModule extends Module {
    public final Setting<Double> horizontal = add(Setting.number("h", "Horizontal %", 65.0, 0.0, 100.0));
    public final Setting<Double> vertical = add(Setting.number("v", "Vertical %", 100.0, 0.0, 100.0));
    public final Setting<Boolean> onlyAir = add(Setting.bool("onlyair", "Only airborne", true));
    public final Setting<Boolean> onlyIncoming = add(Setting.bool("onlyincoming", "Only on impact", true));

    public VelocityModule() { super("velocity", "Velocity", "Reduced knockback", ModuleCategory.COMBAT); }
}
JAVA

cat > "$MODS/NoSlowModule.java" <<'JAVA'
package dev.emberclient.fabric.modules;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.settings.Setting;

public final class NoSlowModule extends Module {
    /** 0.2 is vanilla, 1.0 is none. Prediction anticheats flag 1.0. */
    public final Setting<Double> factor = add(Setting.number("factor", "Speed factor", 0.75, 0.2, 1.0));

    public NoSlowModule() { super("noslow", "NoSlow", "Item-use slowdown reduction", ModuleCategory.MOVEMENT); }
}
JAVA

cat > "$MODS/SprintModule.java" <<'JAVA'
package dev.emberclient.fabric.modules;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import net.minecraft.client.MinecraftClient;

public final class SprintModule extends Module {

    public SprintModule() { super("sprint", "Sprint", "Permanent sprint", ModuleCategory.MOVEMENT); }

    @Override
    public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null) return;
        if (client.player.forwardSpeed > 0
                && !client.player.isSneaking()
                && client.player.getHungerManager().getFoodLevel() > 6) {
            client.player.setSprinting(true);
        }
    }
}
JAVA

cat > "$MODS/SpeedModule.java" <<'JAVA'
package dev.emberclient.fabric.modules;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.settings.Setting;
import net.minecraft.client.MinecraftClient;

public final class SpeedModule extends Module {
    public final Setting<Double> multiplier = add(Setting.number("mult", "Multiplier", 1.12, 1.0, 2.0));

    public SpeedModule() { super("speed", "Speed", "Airborne strafe boost", ModuleCategory.MOVEMENT); }

    @Override
    public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.player.isOnGround() || client.player.isFallFlying()) return;
        var velocity = client.player.getVelocity();
        if (velocity.horizontalLength() < 0.01) return;
        double factor = multiplier.value();
        client.player.setVelocity(velocity.x * factor, velocity.y, velocity.z * factor);
    }
}
JAVA

cat > "$MODS/StepModule.java" <<'JAVA'
package dev.emberclient.fabric.modules;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.settings.Setting;
import net.minecraft.client.MinecraftClient;

public final class StepModule extends Module {
    public final Setting<Double> height = add(Setting.number("height", "Height", 1.0, 0.6, 2.0));

    private float original = 0.6f;

    public StepModule() { super("step", "Step", "Instant block ascent", ModuleCategory.MOVEMENT); }

    @Override protected void onEnable() {
        var player = MinecraftClient.getInstance().player;
        if (player != null) { original = player.getStepHeight(); player.setStepHeight(height.value().floatValue()); }
    }

    @Override public void onTick() {
        var player = MinecraftClient.getInstance().player;
        if (player != null) player.setStepHeight(height.value().floatValue());
    }

    @Override protected void onDisable() {
        var player = MinecraftClient.getInstance().player;
        if (player != null) player.setStepHeight(original);
    }
}
JAVA

cat > "$MODS/ScaffoldModule.java" <<'JAVA'
package dev.emberclient.fabric.modules;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.rotation.RotationManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.BlockItem;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class ScaffoldModule extends Module {

    public ScaffoldModule() { super("scaffold", "Scaffold", "Auto-places blocks below", ModuleCategory.WORLD); }

    @Override
    public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.interactionManager == null) return;
        if (!(client.player.getMainHandStack().getItem() instanceof BlockItem)) return;

        BlockPos below = client.player.getBlockPos().down();
        if (!client.world.getBlockState(below).isAir()) return;

        RotationManager.applyNow(client.player);
        client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND,
                new BlockHitResult(client.player.getPos().down(), Direction.UP, below, false));
        client.player.swingHand(Hand.MAIN_HAND);
    }
}
JAVA

cat > "$MODS/EspModule.java" <<'JAVA'
package dev.emberclient.fabric.modules;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.settings.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;

public final class EspModule extends Module {
    public final Setting<Double> range = add(Setting.number("range", "Range", 64.0, 8.0, 128.0));

    public EspModule() { super("esp", "ESP", "Entity outlines", ModuleCategory.VISUAL); }

    public void render(MatrixStack matrices, VertexConsumerProvider consumers) {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || matrices == null) return;
        var buffer = consumers.getBuffer(RenderLayer.getLines());
        for (LivingEntity entity : client.world.getEntitiesByClass(LivingEntity.class,
                client.player.getBoundingBox().expand(range.value()), LivingEntity::isAlive)) {
            boolean player = entity instanceof PlayerEntity;
            VertexRendering.drawBox(matrices, buffer, entity.getBoundingBox().expand(0.05),
                    player ? 0.62f : 0.96f, player ? 0.40f : 0.56f, 0.99f, 0.9f);
        }
    }
}
JAVA

cat > "$MODS/TimerModule.java" <<'JAVA'
package dev.emberclient.fabric.modules;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.settings.Setting;

public final class TimerModule extends Module {
    public final Setting<Double> speed = add(Setting.number("speed", "Speed", 1.04, 0.5, 2.0));

    private double carry;

    public TimerModule() { super("timer", "Timer", "Client tick rate", ModuleCategory.PLAYER); }

    public int scale(int vanillaTicks) {
        carry += (speed.value() - 1.0) * vanillaTicks;
        int extra = (int) carry;
        carry -= extra;
        return Math.max(0, vanillaTicks + extra);
    }
}
JAVA

cat > "$F/EmberModules.java" <<'JAVA'
package dev.emberclient.fabric;

import dev.emberclient.core.module.ModuleRegistry;
import dev.emberclient.fabric.modules.*;
import java.util.List;

public final class EmberModules {
    public static final ModuleRegistry REGISTRY = new ModuleRegistry();

    public static final AuraModule AURA = new AuraModule();
    public static final ReachModule REACH = new ReachModule();
    public static final VelocityModule VELOCITY = new VelocityModule();
    public static final NoSlowModule NOSLOW = new NoSlowModule();
    public static final SprintModule SPRINT = new SprintModule();
    public static final SpeedModule SPEED = new SpeedModule();
    public static final StepModule STEP = new StepModule();
    public static final ScaffoldModule SCAFFOLD = new ScaffoldModule();
    public static final EspModule ESP = new EspModule();
    public static final TimerModule TIMER = new TimerModule();

    public static void registerAll() {
        List.of(AURA, REACH, VELOCITY, NOSLOW, SPRINT, SPEED, STEP, SCAFFOLD, ESP, TIMER)
                .forEach(REGISTRY::register);
    }
}
JAVA

cat > "$F/ModulesConfig.java" <<'JAVA'
package dev.emberclient.fabric;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Separate file from the HUD config so the two never overwrite each other. */
final class ModulesConfig {

    static void load(Path path) {
        if (!Files.isRegularFile(path)) return;
        try {
            EmberModules.REGISTRY.loadYaml(Files.readAllLines(path, StandardCharsets.UTF_8));
        } catch (IOException failure) {
            System.err.println("EMBER could not read module config: " + failure.getMessage());
        }
    }

    static void save(Path path) {
        Path temporary = null;
        try {
            Files.createDirectories(path.getParent());
            temporary = Files.createTempFile(path.getParent(), "ember-modules-", ".tmp");
            Files.writeString(temporary, EmberModules.REGISTRY.toYaml(), StandardCharsets.UTF_8);
            try {
                Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException failure) {
            System.err.println("EMBER could not write module config: " + failure.getMessage());
        } finally {
            if (temporary != null) try { Files.deleteIfExists(temporary); } catch (IOException ignored) { }
        }
    }
}
JAVA

echo "> gui"

cat > "$F/EmberClickScreen.java" <<'JAVA'
package dev.emberclient.fabric;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.settings.Setting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * Registry-driven ClickGUI. Every registered module appears automatically with
 * its declared settings, so adding a module never requires touching this file.
 */
public final class EmberClickScreen extends Screen {
    private static final int PAD = 16;
    private static final int ROW = 18;
    private static final int HEADER = 42;

    private ModuleCategory category = ModuleCategory.COMBAT;
    private Module selected;
    private Setting<?> dragging;

    public EmberClickScreen() { super(Text.literal("EMBER")); }

    @Override public boolean shouldPause() { return false; }

    private int leftX() { return PAD; }
    private int leftW() { return 118; }
    private int midX() { return leftX() + leftW() + 10; }
    private int midW() { return 196; }
    private int rightX() { return midX() + midW() + 10; }
    private int rightW() { return Math.max(160, width - rightX() - PAD); }
    private int top() { return HEADER; }
    private int bottom() { return height - 44; }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);

        context.fill(leftX() - 8, top() - 12, width - PAD + 8, bottom() + 8, 0xD00A1018);
        context.fill(leftX() - 8, top() - 12, width - PAD + 8, top() - 10, 0xFF9B7BFF);

        context.drawTextWithShadow(textRenderer, "EMBER", leftX(), 16, 0xFFF2F5FA);
        context.drawTextWithShadow(textRenderer, "modules", leftX() + 52, 17, 0xFF7C8AA3);
        context.drawTextWithShadow(textRenderer, "esc", width - PAD - 16, 17, 0xFF7C8AA3);

        int y = top();
        for (ModuleCategory value : ModuleCategory.values()) {
            if (!value.name().equals("HUD") && EmberModules.REGISTRY.inCategory(value).isEmpty()
                    && value != ModuleCategory.COMBAT) continue;
            boolean active = value == category;
            context.fill(leftX(), y, leftX() + leftW(), y + ROW - 3, active ? 0xFF2B1E4A : 0x80131C2B);
            context.drawTextWithShadow(textRenderer, value.name(), leftX() + 8, y + 4,
                    active ? 0xFFCDBBFF : 0xFFA9B6CA);
            y += ROW;
            if (y > bottom() - ROW) break;
        }

        List<Module> modules = new ArrayList<>(EmberModules.REGISTRY.inCategory(category));
        y = top();
        for (Module module : modules) {
            if (y > bottom() - ROW) break;
            boolean hovered = mouseX >= midX() && mouseX <= midX() + midW() && mouseY >= y && mouseY <= y + ROW - 3;
            context.fill(midX(), y, midX() + midW(), y + ROW - 3, module.isEnabled() ? 0xFF2F2350 : 0x80131C2B);
            if (hovered) context.fill(midX(), y, midX() + 2, y + ROW - 3, 0xFF9B7BFF);
            context.drawTextWithShadow(textRenderer, module.displayName(), midX() + 8, y + 4,
                    module.isEnabled() ? 0xFFF0EAFE : 0xFFA9B6CA);
            String state = module.isEnabled() ? "ON" : "OFF";
            context.drawTextWithShadow(textRenderer, state, midX() + midW() - 8 - textRenderer.getWidth(state),
                    y + 4, module.isEnabled() ? 0xFF8FE3B0 : 0xFF6C7A90);
            if (module == selected) context.fill(midX(), y + ROW - 4, midX() + midW(), y + ROW - 3, 0xFF9B7BFF);
            y += ROW;
        }
        if (modules.isEmpty()) {
            context.drawTextWithShadow(textRenderer, "no modules", midX() + 8, top() + 4, 0xFF6C7A90);
        }

        renderSettings(context, mouseX, mouseY);

        context.drawTextWithShadow(textRenderer,
                "left click toggles  ·  right click opens settings  ·  right shift closes",
                leftX(), height - 26, 0xFF6C7A90);
    }

    private void renderSettings(DrawContext context, int mouseX, int mouseY) {
        if (selected == null) {
            context.drawTextWithShadow(textRenderer, "select a module", rightX(), top() + 4, 0xFF6C7A90);
            return;
        }
        context.fill(rightX(), top(), rightX() + rightW(), bottom(), 0x80131C2B);
        context.drawTextWithShadow(textRenderer, selected.displayName(), rightX() + 8, top() + 6, 0xFFF0EAFE);
        context.drawTextWithShadow(textRenderer, selected.description(), rightX() + 8, top() + 18, 0xFF6C7A90);

        int y = top() + 36;
        for (Setting<?> setting : selected.settings()) {
            if (y > bottom() - 26) break;
            context.drawTextWithShadow(textRenderer, setting.label(), rightX() + 8, y, 0xFFA9B6CA);

            if (setting.type() == Boolean.class) {
                boolean on = (Boolean) setting.value();
                context.fill(rightX() + rightW() - 40, y - 2, rightX() + rightW() - 10, y + 10,
                        on ? 0xFF7654C8 : 0xFF233046);
                context.drawTextWithShadow(textRenderer, on ? "yes" : "no", rightX() + rightW() - 34, y, 0xFFFFFFFF);
                y += 20;
            } else if (setting.type() == Double.class) {
                int trackX = rightX() + 8;
                int trackW = rightW() - 16;
                double min = setting.min() == null ? 0 : setting.min();
                double max = setting.max() == null ? 1 : setting.max();
                double ratio = (max - min) <= 0 ? 0 : ((Double) setting.value() - min) / (max - min);
                context.fill(trackX, y + 12, trackX + trackW, y + 16, 0xFF233046);
                context.fill(trackX, y + 12, trackX + (int) (trackW * ratio), y + 16, 0xFF9B7BFF);
                String value = String.format(java.util.Locale.ROOT, "%.2f", setting.value());
                context.drawTextWithShadow(textRenderer, value, trackX, y + 1, 0xFFCDBBFF);
                y += 28;
            } else if (setting.type().isEnum()) {
                context.fill(rightX() + 8, y + 11, rightX() + rightW() - 8, y + 22, 0xFF233046);
                context.drawTextWithShadow(textRenderer, setting.value().toString(),
                        rightX() + 12, y + 13, 0xFFCDBBFF);
                y += 26;
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int y = top();
        for (ModuleCategory value : ModuleCategory.values()) {
            if (mouseX >= leftX() && mouseX <= leftX() + leftW() && mouseY >= y && mouseY <= y + ROW - 3) {
                category = value;
                selected = null;
                return true;
            }
            y += ROW;
        }

        y = top();
        for (Module module : new ArrayList<>(EmberModules.REGISTRY.inCategory(category))) {
            if (mouseX >= midX() && mouseX <= midX() + midW() && mouseY >= y && mouseY <= y + ROW - 3) {
                if (button == 1) selected = module;
                else { module.toggle(); selected = module; }
                return true;
            }
            y += ROW;
        }

        if (selected != null) {
            int settingY = top() + 36;
            for (Setting<?> setting : selected.settings()) {
                if (setting.type() == Boolean.class && mouseY >= settingY && mouseY <= settingY + 14) {
                    setting.set(!(Boolean) setting.value());
                    return true;
                }
                if (setting.type() == Double.class && mouseY >= settingY && mouseY <= settingY + 20) {
                    dragging = setting;
                    applyDrag(setting, mouseX);
                    return true;
                }
                if (setting.type().isEnum() && mouseY >= settingY && mouseY <= settingY + 24) {
                    cycle(setting);
                    return true;
                }
                settingY += setting.type() == Double.class ? 28 : (setting.type() == Boolean.class ? 20 : 26);
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (dragging != null) { applyDrag(dragging, mouseX); return true; }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging != null) { dragging = null; ModulesConfig.save(EmberFabricClient.moduleConfigPath()); return true; }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void applyDrag(Setting setting, double mouseX) {
        int trackX = rightX() + 8;
        int trackW = rightW() - 16;
        double ratio = Math.max(0, Math.min(1, (mouseX - trackX) / (double) trackW));
        double min = setting.min() == null ? 0 : setting.min();
        double max = setting.max() == null ? 1 : setting.max();
        setting.set(min + ratio * (max - min));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void cycle(Setting setting) {
        Object[] constants = setting.type().getEnumConstants();
        if (constants == null) return;
        int index = 0;
        for (int i = 0; i < constants.length; i++) if (constants[i] == setting.value()) index = i;
        setting.set(constants[(index + 1) % constants.length]);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT || keyCode == GLFW.GLFW_KEY_ESCAPE) { close(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        ModulesConfig.save(EmberFabricClient.moduleConfigPath());
        super.close();
    }
}
JAVA

echo "> entrypoint"

cat > "$F/EmberFabricClient.java" <<'JAVA'
package dev.emberclient.fabric;

import dev.emberclient.core.rotation.GcdUtil;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalTime;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class EmberFabricClient implements ClientModInitializer {
    private static boolean rightShiftWasDown;

    @Override
    public void onInitializeClient() {
        EmberModules.registerAll();
        EmberFeatures.load(configPath());
        EmberHudLayout.load();
        ModulesConfig.load(moduleConfigPath());
        GcdUtil.setSensitivity(MinecraftClient.getInstance().options.getMouseSensitivity().getValue());

        HudElementRegistry.addLast(Identifier.of("emberclient", "status_hud"),
                (context, tickCounter) -> renderHud(context));

        WorldRenderEvents.LAST.register(context -> {
            if (EmberModules.ESP.isEnabled()) EmberModules.ESP.render(context.matrixStack(), context.consumers());
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ModulesConfig.save(moduleConfigPath()));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            long window = client.getWindow().getHandle();
            boolean rightShiftDown = keyDown(window, GLFW.GLFW_KEY_RIGHT_SHIFT);
            if (rightShiftDown && !rightShiftWasDown && client.currentScreen == null) {
                client.setScreen(new EmberClickScreen());
            }
            rightShiftWasDown = rightShiftDown;

            if (client.currentScreen == null) {
                EmberFeatures.tick(window);
                pollModuleKeys(window);
            }
            EmberBedWars.tick(client);
            EmberSessionTracker.tick(client);
            EmberClickStats.tick(client);
        });

        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String lower = message.toLowerCase(java.util.Locale.ROOT);
            if (!lower.equals(".ember") && !lower.startsWith(".ember ") && !lower.startsWith(".b ")
                    && !lower.equals(".modules") && !lower.equals(".panic")) {
                return true;
            }
            handleCommand(message);
            return false;
        });
    }

    private static final java.util.Map<Integer, Boolean> MODULE_KEY_STATES = new java.util.HashMap<>();

    private static void pollModuleKeys(long window) {
        for (var module : EmberModules.REGISTRY.all()) {
            if (module.key() == GLFW.GLFW_KEY_UNKNOWN) continue;
            boolean down = keyDown(window, module.key());
            if (down && !MODULE_KEY_STATES.getOrDefault(module.key(), false)) module.toggle();
            MODULE_KEY_STATES.put(module.key(), down);
        }
    }

    private static boolean keyDown(long window, int key) {
        return GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
    }

    static Path configPath() {
        return MinecraftClient.getInstance().runDirectory.toPath().resolve("config").resolve("ember").resolve("client.yml");
    }

    static Path moduleConfigPath() {
        return MinecraftClient.getInstance().runDirectory.toPath().resolve("config").resolve("ember").resolve("modules.yml");
    }

    private static void handleCommand(String raw) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;
        String[] args = raw.trim().split("\\s+");

        if (args[0].equalsIgnoreCase(".panic")) {
            EmberModules.REGISTRY.disableAll();
            client.player.sendMessage(Text.literal("§dEMBER §7all modules off"), false);
            return;
        }
        if (args[0].equalsIgnoreCase(".modules")) {
            client.setScreen(new EmberClickScreen());
            return;
        }
        if (args[0].equalsIgnoreCase(".b")) {
            if (args.length < 2) {
                client.player.sendMessage(Text.literal("§cUsage: .b <module> [key]"), false);
                return;
            }
            var found = EmberModules.REGISTRY.find(args[1].toLowerCase());
            if (found.isEmpty()) { client.player.sendMessage(Text.literal("§cUnknown module"), false); return; }
            if (args.length < 3) {
                found.get().toggle();
                client.player.sendMessage(Text.literal("§dEMBER §f" + found.get().id() + " §7" + (found.get().isEnabled() ? "on" : "off")), false);
            } else {
                int key = EmberFeatures.parseKey(args[2]);
                if (key == GLFW.GLFW_KEY_UNKNOWN) { client.player.sendMessage(Text.literal("§cUnknown key"), false); return; }
                found.get().setKey(key);
                client.player.sendMessage(Text.literal("§dEMBER §f" + found.get().id() + " §7-> " + EmberFeatures.keyName(key)), false);
            }
            ModulesConfig.save(moduleConfigPath());
            return;
        }
        if (args.length == 1 || "help".equalsIgnoreCase(args[1])) {
            client.player.sendMessage(Text.literal("§dEMBER §7.ember clickgui open | .b <module> [key] | .modules | .panic | .ember profile | .ember bedwars | .ember hud edit"), false);
            return;
        }
        switch (args[1].toLowerCase()) {
            case "gui", "clickgui" -> client.setScreen(new EmberClickScreen());
            case "hud" -> {
                if (args.length > 2 && "edit".equalsIgnoreCase(args[2])) client.setScreen(new EmberHudEditorScreen());
                else client.player.sendMessage(Text.literal("§cUsage: .ember hud edit"), false);
            }
            case "profile" -> handleProfileCommand(client, args);
            case "stats" -> {
                var stats = EmberSessionTracker.snapshot();
                client.player.sendMessage(Text.literal("§dEMBER §fSession §7time=" + EmberSessionTracker.elapsedSeconds() + "s deaths=" + stats.deaths() + " kills=" + stats.kills()), false);
            }
            case "bedwars" -> {
                var state = EmberBedWars.snapshot();
                client.player.sendMessage(Text.literal("§dEMBER §fBedWars §7phase=" + state.phase().name().toLowerCase(java.util.Locale.ROOT)
                        + " resources=" + state.resources()), false);
            }
            case "features", "list", "modules" -> {
                for (var module : EmberModules.REGISTRY.all()) {
                    client.player.sendMessage(Text.literal(" §f" + module.id() + " §7[" + (module.isEnabled() ? "ON" : "OFF") + "]"), false);
                }
            }
            case "toggle", "on", "off" -> {
                if (args.length < 3) { client.player.sendMessage(Text.literal("§cUsage: .ember toggle <module>"), false); return; }
                var found = EmberModules.REGISTRY.find(args[2].toLowerCase());
                if (found.isEmpty()) { client.player.sendMessage(Text.literal("§cUnknown module"), false); return; }
                if ("toggle".equalsIgnoreCase(args[1])) found.get().toggle();
                else found.get().setEnabled("on".equalsIgnoreCase(args[1]));
                ModulesConfig.save(moduleConfigPath());
                client.player.sendMessage(Text.literal("§dEMBER §f" + found.get().id() + " §7" + (found.get().isEnabled() ? "on" : "off")), false);
            }
            case "bind" -> {
                if (args.length < 4) { client.player.sendMessage(Text.literal("§cUsage: .ember bind <module> <key>"), false); return; }
                var found = EmberModules.REGISTRY.find(args[2].toLowerCase());
                int key = EmberFeatures.parseKey(args[3]);
                if (found.isEmpty() || key == GLFW.GLFW_KEY_UNKNOWN) { client.player.sendMessage(Text.literal("§cUnknown module or key"), false); return; }
                found.get().setKey(key);
                ModulesConfig.save(moduleConfigPath());
                client.player.sendMessage(Text.literal("§dEMBER §f" + found.get().id() + " §7-> " + EmberFeatures.keyName(key)), false);
            }
            case "mode" -> {
                if (args.length < 4) { client.player.sendMessage(Text.literal("§cUsage: .ember mode <feature> <toggle|hold>"), false); return; }
                var feature = EmberFeatures.get(args[2]);
                if (feature == null) { client.player.sendMessage(Text.literal("§cUnknown feature"), false); return; }
                try {
                    feature.mode = EmberFeatures.Mode.valueOf(args[3].toUpperCase());
                    EmberFeatures.save(configPath());
                } catch (IllegalArgumentException ignored) { client.player.sendMessage(Text.literal("§ctoggle or hold"), false); }
            }
            default -> client.player.sendMessage(Text.literal("§cUnknown command"), false);
        }
    }

    private static void handleProfileCommand(MinecraftClient client, String[] args) {
        if (args.length < 3) { client.player.sendMessage(Text.literal("§cUsage: .ember profile <save|load|list> [name]"), false); return; }
        EmberProfiles profiles = new EmberProfiles(client.runDirectory.toPath().resolve("config").resolve("ember").resolve("profiles"));
        try {
            switch (args[2].toLowerCase()) {
                case "save" -> {
                    if (args.length < 4) throw new IllegalArgumentException("need a name");
                    profiles.save(args[3]);
                    client.player.sendMessage(Text.literal("§dEMBER §7saved §f" + args[3]), false);
                }
                case "load" -> {
                    if (args.length < 4) throw new IllegalArgumentException("need a name");
                    profiles.load(args[3]);
                    client.player.sendMessage(Text.literal("§dEMBER §7loaded §f" + args[3]), false);
                }
                case "list" -> client.player.sendMessage(Text.literal("§dEMBER §7" + profiles.list()), false);
                default -> throw new IllegalArgumentException("save|load|list");
            }
        } catch (IOException | IllegalArgumentException failure) {
            client.player.sendMessage(Text.literal("§cEMBER: " + failure.getMessage()), false);
        }
    }

    private static void renderHud(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;
        long window = client.getWindow().getHandle();
        int y = 8;

        if (EmberModules.AURA.isEnabled()) {
            var layout = EmberHudLayout.get("aura", 8, y);
            context.drawTextWithShadow(client.textRenderer, "AURA", layout.x(), layout.y(), 0xFFB69BFF);
            y += 12;
        }
        if (EmberFeatures.enabled("fps", window)) {
            var position = EmberHudLayout.get("fps", 8, y);
            context.drawTextWithShadow(client.textRenderer, "EMBER  |  " + client.getCurrentFps() + " FPS", position.x(), position.y(), 0xFFF2F5FA);
            y += 12;
        }
        if (EmberFeatures.enabled("effects", window)) {
            var layout = EmberHudLayout.get("effects", 8, y);
            int effectY = layout.y();
            for (var effect : client.player.getStatusEffects()) {
                context.drawTextWithShadow(client.textRenderer, effect.getEffectType().value().getName().getString()
                        + " " + (effect.getAmplifier() + 1) + "  ·  " + Math.max(0, effect.getDuration() / 20) + "s",
                        layout.x(), effectY, 0xFFD5DDF0);
                effectY += 11;
            }
            y = effectY;
        }
        if (EmberFeatures.enabled("cps", window)) {
            var layout = EmberHudLayout.get("cps", 8, y);
            context.drawTextWithShadow(client.textRenderer, EmberClickStats.label(), layout.x(), layout.y(), 0xFFB8C4D8);
            y += 12;
        }
        if (EmberFeatures.enabled("coords", window)) {
            var position = client.player.getBlockPos();
            var layout = EmberHudLayout.get("coords", 8, y);
            context.drawTextWithShadow(client.textRenderer, "XYZ  " + position.getX() + " / " + position.getY() + " / " + position.getZ(), layout.x(), layout.y(), 0xFFB8C4D8);
            y += 12;
        }
        if (EmberFeatures.enabled("focus", window)) {
            var layout = EmberHudLayout.get("focus", 8, y);
            context.drawTextWithShadow(client.textRenderer, "FOCUS", layout.x(), layout.y(), 0xFFB69BFF);
            y += 12;
        }
        if (EmberFeatures.enabled("ping", window)) {
            var network = client.getNetworkHandler();
            var entry = network == null ? null : network.getPlayerListEntry(client.player.getUuid());
            var layout = EmberHudLayout.get("ping", 8, y);
            context.drawTextWithShadow(client.textRenderer, entry == null ? "Ping: --" : "Ping: " + entry.getLatency() + " ms", layout.x(), layout.y(), 0xFFB8C4D8);
            y += 12;
        }
        if (EmberFeatures.enabled("clock", window)) {
            var layout = EmberHudLayout.get("clock", 8, y);
            context.drawTextWithShadow(client.textRenderer, "LOCAL  " + LocalTime.now().withNano(0), layout.x(), layout.y(), 0xFFB8C4D8);
            y += 12;
        }
        if (EmberFeatures.enabled("sprint", window) && client.player.isSprinting()) {
            var layout = EmberHudLayout.get("sprint", 8, y);
            context.drawTextWithShadow(client.textRenderer, "SPRINT", layout.x(), layout.y(), 0xFF8FE3B0);
            y += 12;
        }
        if (EmberFeatures.enabled("armor", window)) {
            var layout = EmberHudLayout.get("armor", 8, y);
            int armorY = layout.y();
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                var stack = client.player.getEquippedStack(slot);
                if (stack.isEmpty()) continue;
                context.drawTextWithShadow(client.textRenderer, stack.getName().getString() + "  " + Math.max(0, stack.getMaxDamage() - stack.getDamage()) + " left", layout.x(), armorY, 0xFFD5DDF0);
                armorY += 11;
            }
        }
        if (EmberFeatures.enabled("dimension", window)) {
            var layout = EmberHudLayout.get("dimension", 8, y);
            context.drawTextWithShadow(client.textRenderer, "DIM  " + (client.world == null ? "unknown" : client.world.getRegistryKey().getValue()), layout.x(), layout.y(), 0xFFB8C4D8);
            y += 12;
        }
        if (EmberFeatures.enabled("memory", window)) {
            Runtime runtime = Runtime.getRuntime();
            var layout = EmberHudLayout.get("memory", 8, y);
            context.drawTextWithShadow(client.textRenderer, "HEAP  " + ((runtime.totalMemory() - runtime.freeMemory()) / 1048576L) + " / " + (runtime.maxMemory() / 1048576L) + " MiB", layout.x(), layout.y(), 0xFFB8C4D8);
            y += 12;
        }
        if (EmberFeatures.enabled("session", window)) {
            long elapsed = EmberSessionTracker.elapsedSeconds();
            var layout = EmberHudLayout.get("session", 8, y);
            context.drawTextWithShadow(client.textRenderer, String.format(java.util.Locale.ROOT, "SESSION %02d:%02d:%02d", elapsed / 3600, (elapsed / 60) % 60, elapsed % 60), layout.x(), layout.y(), 0xFFB8C4D8);
        }
        if (EmberFeatures.enabled("keystrokes", window)) renderKeystrokes(context, client, window);
        if (EmberFeatures.enabled("bedwars", window)) renderBedWars(context, client);
    }

    private static void renderBedWars(DrawContext context, MinecraftClient client) {
        var snapshot = EmberBedWars.snapshot();
        var layout = EmberHudLayout.get("bedwars", Math.max(8, client.getWindow().getScaledWidth() - 164), 8);
        int x = layout.x();
        int y = layout.y();
        context.fill(x - 6, y - 4, x + 158, y + 78, 0xAA101725);
        context.fill(x - 6, y - 4, x + 158, y - 2, 0xFF9B7BFF);
        context.drawTextWithShadow(client.textRenderer, "BEDWARS  /  " + snapshot.phase().name(), x, y, 0xFFF0EAFE);
        y += 14;
        context.drawTextWithShadow(client.textRenderer, "TIME  " + snapshot.secondsRemaining().map(s -> String.format(java.util.Locale.ROOT, "%02d:%02d", s / 60, s % 60)).orElse("--:--"), x, y, 0xFFB8C4D8);
        y += 13;
        context.drawTextWithShadow(client.textRenderer, "IRON " + snapshot.resources().getOrDefault("iron", 0) + "   GOLD " + snapshot.resources().getOrDefault("gold", 0), x, y, 0xFFD5DDF0);
        y += 13;
        context.drawTextWithShadow(client.textRenderer, "DIAMOND " + snapshot.resources().getOrDefault("diamond", 0) + "   EMERALD " + snapshot.resources().getOrDefault("emerald", 0), x, y, 0xFFD5DDF0);
    }

    private static void renderKeystrokes(DrawContext context, MinecraftClient client, long window) {
        var layout = EmberHudLayout.get("keystrokes", 8, client.getWindow().getScaledHeight() - 62);
        int x = layout.x();
        int y = layout.y();
        drawKey(context, client, x + 24, y, "W", keyDown(window, GLFW.GLFW_KEY_W));
        drawKey(context, client, x, y + 22, "A", keyDown(window, GLFW.GLFW_KEY_A));
        drawKey(context, client, x + 24, y + 22, "S", keyDown(window, GLFW.GLFW_KEY_S));
        drawKey(context, client, x + 48, y + 22, "D", keyDown(window, GLFW.GLFW_KEY_D));
        drawKey(context, client, x, y + 44, "LMB", GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS);
        drawKey(context, client, x + 48, y + 44, "RMB", GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS);
    }

    private static void drawKey(DrawContext context, MinecraftClient client, int x, int y, String label, boolean down) {
        context.fill(x, y, x + 22, y + 20, down ? 0xFF7654C8 : 0xCC172033);
        context.drawCenteredTextWithShadow(client.textRenderer, label, x + 11, y + 6, 0xFFFFFFFF);
    }
}
JAVA

echo "> resources"

cat > "$R/fabric.mod.json" <<'JSON'
{
  "schemaVersion": 1,
  "id": "emberclient",
  "version": "${version}",
  "name": "EMBER Client",
  "description": "A modular Minecraft client with a configurable HUD, combat modules, BedWars utilities and a premium interface.",
  "environment": "client",
  "entrypoints": {
    "client": ["dev.emberclient.fabric.EmberFabricClient"]
  },
  "mixins": ["ember.mixins.json"],
  "depends": {
    "fabricloader": ">=0.16.14",
    "minecraft": "~1.21.8",
    "java": ">=21",
    "fabric-api": "*"
  }
}
JSON

if ! grep -q "defaultRefmapName" fabric/1.21.8/build.gradle; then
  printf '\nloom {\n    mixin {\n        defaultRefmapName = "ember.refmap.json"\n    }\n}\n' >> fabric/1.21.8/build.gradle
fi

echo
echo "done. files written:"
echo "  $C/{module,settings,rotation,util}"
echo "  $F/{EmberModules,ModulesConfig,EmberClickScreen,EmberFabricClient}.java"
echo "  $MODS/*.java"
echo "  $M/*.java"
echo
echo "next:"
echo "  ./gradlew :fabric-1_21_8:build"
echo
echo "then in game: right shift for the GUI, .panic to kill everything"
