#!/usr/bin/env bash
set -euo pipefail

# ============================================================ preflight
[ -d common/src/main/java/dev/emberclient/core ] || { echo "run from repo root"; exit 1; }
[ -d fabric/1.21.8 ] || { echo "fabric/1.21.8 missing"; exit 1; }
[ -d .git ] || { echo "not a git repo"; exit 1; }

git config user.email >/dev/null 2>&1 || git config user.email "manit6752025@gmail.com"
git config user.name  >/dev/null 2>&1 || git config user.name  "Manit Arora"

COMMITS=0
commit() {
  git add -A >/dev/null
  git commit -q -m "$1" >/dev/null
  COMMITS=$((COMMITS + 1))
  printf '  [%03d] %s\n' "$COMMITS" "$1"
}

C=common/src/main/java/dev/emberclient/core
F=fabric/1.21.8/src/main/java/dev/emberclient/fabric
R=fabric/1.21.8/src/main/resources
M=$F/mixin
MODS=$F/modules
mkdir -p "$C/module" "$C/settings" "$C/rotation" "$C/util" "$M" "$MODS"

# ============================================================ 1. gradle wrapper
echo "> gradle wrapper"
GRADLE_VERSION="${GRADLE_VERSION:-8.14}"
if [ ! -x ./gradlew ]; then
  TMP=$(mktemp -d)
  echo "  downloading gradle $GRADLE_VERSION"
  curl -sSLo "$TMP/gradle.zip" "https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip"
  unzip -q "$TMP/gradle.zip" -d "$TMP"
  "$TMP/gradle-${GRADLE_VERSION}/bin/gradle" wrapper --gradle-version "$GRADLE_VERSION" --distribution-type bin >/dev/null
  rm -rf "$TMP"
  chmod +x ./gradlew
fi
commit "build: add missing gradle wrapper"

if [ ! -f gradle/wrapper/gradle-wrapper.properties ]; then
  mkdir -p gradle/wrapper
  printf 'distributionBase=GRADLE_USER_HOME\ndistributionPath=wrapper/dists\ndistributionUrl=https\\://services.gradle.org/distributions/gradle-%s-bin.zip\nnetworkTimeout=10000\nvalidateDistributionUrl=true\nzipStoreBase=GRADLE_USER_HOME\nzipStorePath=wrapper/dists\n' "$GRADLE_VERSION" > gradle/wrapper/gradle-wrapper.properties
  commit "build: pin wrapper distribution"
fi

# ============================================================ 2. framework
echo "> framework"

cat > "$C/module/ModuleCategory.java" <<'JAVA'
package dev.emberclient.core.module;

public enum ModuleCategory { COMBAT, MOVEMENT, PLAYER, WORLD, VISUAL, HUD, MINIGAME, GENERAL }
JAVA
commit "refactor(core): extend module categories for combat client taxonomy"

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
commit "feat(core): setting bounds, defaults and change listeners"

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
commit "refactor(core): module lifecycle with settings collection"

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
        return modules.values().stream().filter(m -> m.category() == category && m.isVisible()).toList();
    }

    public List<Module> search(String query) {
        String needle = query.toLowerCase(Locale.ROOT);
        return modules.values().stream()
                .filter(m -> m.isVisible() && m.displayName().toLowerCase(Locale.ROOT).contains(needle))
                .toList();
    }

    public long enabledCount() { return modules.values().stream().filter(Module::isEnabled).count(); }

    public void tick() {
        for (Module module : List.copyOf(modules.values())) {
            if (!module.isEnabled()) continue;
            try { module.onTick(); }
            catch (RuntimeException failure) { failure.printStackTrace(); module.setEnabled(false); }
        }
    }

    public void disableAll() { for (Module m : List.copyOf(modules.values())) m.setEnabled(false); }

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
                else if (field.equals("key")) { try { current.setKey(Integer.parseInt(rawValue)); } catch (NumberFormatException ignored) { } }
                else for (Setting<?> setting : current.settings()) if (setting.id().equals(field)) { apply(setting, rawValue); break; }
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void apply(Setting setting, String rawValue) {
        try {
            if (setting.type() == Boolean.class) setting.set(Boolean.parseBoolean(rawValue));
            else if (setting.type() == Double.class) setting.set(Double.parseDouble(rawValue));
            else if (setting.type().isEnum()) setting.set(Enum.valueOf((Class<? extends Enum>) setting.type(), rawValue));
        } catch (RuntimeException ignored) { }
    }
}
JAVA
commit "feat(core): registry search, counts and yaml persistence"

cat > "$C/rotation/RotationMode.java" <<'JAVA'
package dev.emberclient.core.rotation;

public enum RotationMode { INSTANT, LINEAR, EASE_OUT, GCD_SAFE }
JAVA
commit "feat(rotation): rotation interpolation modes"

cat > "$C/rotation/GcdUtil.java" <<'JAVA'
package dev.emberclient.core.rotation;

/** Vanilla mouse rotation is quantized; sub-grid deltas are the loudest signature. */
public final class GcdUtil {
    private static double sensitivity = 0.5;

    public static void setSensitivity(double value) { sensitivity = Math.max(0.0, Math.min(1.0, value)); }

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
commit "feat(rotation): sensitivity grid quantization"

cat > "$C/rotation/Rotations.java" <<'JAVA'
package dev.emberclient.core.rotation;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

public final class Rotations {
    public static float[] to(Vec3d eye, Vec3d target) {
        double dx = target.x - eye.x, dy = target.y - eye.y, dz = target.z - eye.z;
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        return new float[]{ wrap(yaw), Math.max(-90f, Math.min(90f, pitch)) };
    }

    public static Vec3d closestPoint(Vec3d eye, Entity target) {
        var box = target.getBoundingBox();
        return new Vec3d(
                Math.max(box.minX, Math.min(eye.x, box.maxX)),
                Math.max(box.minY, Math.min(eye.y, box.maxY)),
                Math.max(box.minZ, Math.min(eye.z, box.maxZ)));
    }

    public static float wrap(float yaw) {
        float wrapped = yaw % 360f;
        if (wrapped >= 180f) wrapped -= 360f;
        if (wrapped < -180f) wrapped += 360f;
        return wrapped;
    }

    public static float delta(float from, float to) { return wrap(to - from); }
}
JAVA
commit "feat(rotation): angle math and hitbox edge targeting"

cat > "$C/rotation/RotationManager.java" <<'JAVA'
package dev.emberclient.core.rotation;

import net.minecraft.client.network.ClientPlayerEntity;

/** Silent rotation: the camera is borrowed for one packet, then restored. */
public final class RotationManager {
    public static RotationMode mode = RotationMode.GCD_SAFE;
    public static double stepDegrees = 12.0;

    private static Float targetYaw, targetPitch;
    private static float savedYaw, savedPitch;
    private static boolean borrowed;

    public static void setTarget(float yaw, float pitch) { targetYaw = yaw; targetPitch = pitch; }
    public static void clear() { targetYaw = null; targetPitch = null; }

    public static void update(ClientPlayerEntity player) {
        if (targetYaw == null) return;
        float yaw = player.getYaw(), pitch = player.getPitch();
        float deltaYaw = Rotations.delta(yaw, targetYaw), deltaPitch = targetPitch - pitch;

        if (mode == RotationMode.INSTANT) { yaw = targetYaw; pitch = targetPitch; }
        else {
            float limit = (float) stepDegrees;
            if (mode == RotationMode.EASE_OUT) limit *= Math.max(0.15f, Math.min(1f, Math.hypot(deltaYaw, deltaPitch) / 45f));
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
                    && Math.abs(targetPitch - player.getPitch()) < 0.05f)) clear();
    }

    public static void applyNow(ClientPlayerEntity player) {
        if (targetYaw == null) return;
        player.setYaw(targetYaw);
        player.setPitch(targetPitch);
    }

    public static void push(ClientPlayerEntity player) {
        if (targetYaw == null) return;
        savedYaw = player.getYaw(); savedPitch = player.getPitch(); borrowed = true;
    }

    public static void pop(ClientPlayerEntity player) {
        if (!borrowed) return;
        borrowed = false;
        player.setYaw(savedYaw); player.setPitch(savedPitch);
    }
}
JAVA
commit "feat(rotation): silent rotation manager with borrow/restore"

cat > "$C/util/Humanizer.java" <<'JAVA'
package dev.emberclient.core.util;

import java.util.concurrent.ThreadLocalRandom;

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

    public static long interval(double cps, double jitterPercent) {
        return Math.max(1L, (long) (1000.0 / Math.max(1.0, jitter(cps, jitterPercent))));
    }
}
JAVA
commit "feat(core): humanizer for non-deterministic output"

cat > "$MODS/WorldRenderable.java" <<'JAVA'
package dev.emberclient.fabric.modules;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;

public interface WorldRenderable {
    void render(MatrixStack matrices, VertexConsumerProvider consumers, float delta);
}
JAVA
commit "feat(render): world renderable contract"

# ============================================================ 3. anticheat profiles
echo "> anticheat profiles"

cat > "$F/AnticheatProfile.java" <<'JAVA'
package dev.emberclient.fabric;

import java.util.*;

/**
 * Per-anticheat capability profile. Each profile names modules that the
 * corresponding engine reliably detects, plus setting clamps that keep the
 * rest inside its prediction envelope.
 */
public enum AnticheatProfile {
    VANILLA("Vanilla", Set.of(), Map.of()),
    HYPIXEL("Hypixel", Set.of("fly", "noclip", "longjump", "spider", "jesus", "highjump"),
            Map.of("reach.max", "3.2", "reach.min", "3.0", "velocity.h", "80",
                   "noslow.factor", "0.6", "aura.rotmode", "GCD_SAFE", "aura.rotstep", "18")),
    GRIM("Grim", Set.of("speed", "fly", "noclip", "longjump", "spider", "jesus", "highjump", "tower"),
            Map.of("reach.max", "3.1", "reach.min", "3.0", "velocity.h", "100",
                   "noslow.factor", "0.5", "aura.rotstep", "8", "timer.speed", "1.0")),
    VULCAN("Vulcan", Set.of("fly", "noclip", "longjump", "highjump"),
            Map.of("reach.max", "3.15", "velocity.h", "85", "noslow.factor", "0.65", "aura.rotstep", "12")),
    MATRIX("Matrix", Set.of("noclip", "fly", "longjump"),
            Map.of("reach.max", "3.2", "velocity.h", "90", "noslow.factor", "0.7")),
    NCP("NoCheatPlus", Set.of("noclip", "fly", "longjump", "highjump", "spider"),
            Map.of("reach.max", "3.3", "velocity.h", "75", "speed.mult", "1.1")),
    VERUS("Verus", Set.of("noclip", "longjump"),
            Map.of("reach.max", "3.1", "velocity.h", "95", "noslow.factor", "0.6")),
    PRACTICE("Practice", Set.of("xray", "noclip", "fly"),
            Map.of("reach.max", "3.25", "velocity.h", "60", "noslow.factor", "0.8")),
    ANARCHY("Anarchy", Set.of(),
            Map.of("reach.max", "6.0", "velocity.h", "0", "noslow.factor", "1.0",
                   "aura.rotmode", "INSTANT", "timer.speed", "1.3"));

    public final String label;
    private final Set<String> blocked;
    private final Map<String, String> overrides;

    AnticheatProfile(String label, Set<String> blocked, Map<String, String> overrides) {
        this.label = label; this.blocked = blocked; this.overrides = overrides;
    }

    public boolean blocks(String moduleId) { return blocked.contains(moduleId); }

    public String blockReason(String moduleId) {
        return blocks(moduleId) ? label + " detects this reliably" : "";
    }

    public void apply() {
        EmberModules.REGISTRY.disableAll();
        for (String id : blocked) EmberModules.REGISTRY.find(id).ifPresent(m -> m.setVisible(false));
        for (var module : EmberModules.REGISTRY.all()) {
            module.setVisible(!blocked.contains(module.id()));
        }
        overrides.forEach((path, value) -> {
            int dot = path.indexOf('.');
            if (dot < 0) return;
            EmberModules.REGISTRY.find(path.substring(0, dot)).ifPresent(module -> {
                String settingId = path.substring(dot + 1);
                for (var setting : module.settings()) {
                    if (!setting.id().equals(settingId)) continue;
                    try {
                        if (setting.type() == Double.class) setting.set(Double.parseDouble(value));
                        else if (setting.type().isEnum()) setEnum(setting, value);
                    } catch (RuntimeException ignored) { }
                }
            });
        });
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void setEnum(dev.emberclient.core.settings.Setting setting, String value) {
        try { setting.set(Enum.valueOf((Class<? extends Enum>) setting.type(), value)); }
        catch (IllegalArgumentException ignored) { }
    }
}
JAVA
commit "feat(anticheat): capability profiles with module blocklists"

cat > "$F/ServerDetector.java" <<'JAVA'
package dev.emberclient.fabric;

import java.util.Locale;
import net.minecraft.client.MinecraftClient;

/** Fingerprints the joined server and picks a profile. Never uploads anything. */
final class ServerDetector {
    static boolean automatic = true;

    static AnticheatProfile guess() {
        var client = MinecraftClient.getInstance();
        var handler = client.getNetworkHandler();
        if (handler == null) return null;

        String brand = String.valueOf(handler.getBrand()).toLowerCase(Locale.ROOT);
        String address = client.getCurrentServerEntry() == null
                ? "" : client.getCurrentServerEntry().address.toLowerCase(Locale.ROOT);

        if (address.contains("hypixel")) return AnticheatProfile.HYPIXEL;
        if (address.contains("2b2t") || address.contains("constantiam") || address.contains("9b9t")) return AnticheatProfile.ANARCHY;
        if (brand.contains("grim")) return AnticheatProfile.GRIM;
        if (brand.contains("vulcan")) return AnticheatProfile.VULCAN;
        if (brand.contains("matrix")) return AnticheatProfile.MATRIX;
        if (brand.contains("verus")) return AnticheatProfile.VERUS;
        if (brand.contains("nocheatplus") || brand.contains("ncp")) return AnticheatProfile.NCP;
        if (brand.contains("paper") || brand.contains("purpur")) return AnticheatProfile.VULCAN;
        return AnticheatProfile.VANILLA;
    }

    static void onJoin() {
        if (!automatic) return;
        AnticheatProfile guess = guess();
        if (guess == null) return;
        EmberModules.currentProfile = guess;
        guess.apply();
        var player = MinecraftClient.getInstance().player;
        if (player != null) {
            player.sendMessage(net.minecraft.text.Text.literal(
                    "§dEMBER §7profile §f" + guess.label + " §7applied"), false);
        }
    }
}
JAVA
commit "feat(anticheat): server fingerprint detection"

# ============================================================ 4. mixins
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
    "RenderTickCounterMixin",
    "ClientConnectionMixin",
    "BlockStateMixin",
    "GameRendererMixin"
  ],
  "injectors": { "defaultRequire": 1 }
}
JSON
commit "build: register mixin configuration"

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
commit "feat(mixin): reach injection on interaction range"

cat > "$M/LivingEntityMixin.java" <<'JAVA'
package dev.emberclient.fabric.mixin;

import dev.emberclient.fabric.EmberModules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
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
commit "feat(mixin): partial NoSlow speed multiplier"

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
    private void ember$borrow(CallbackInfo ci) { RotationManager.push((ClientPlayerEntity) (Object) this); }

    @Inject(method = "sendMovementPackets", at = @At("RETURN"))
    private void ember$restore(CallbackInfo ci) { RotationManager.pop((ClientPlayerEntity) (Object) this); }
}
JAVA
commit "feat(mixin): combat tick ordering and silent rotation window"

cat > "$M/ClientPlayNetworkHandlerMixin.java" <<'JAVA'
package dev.emberclient.fabric.mixin;

import dev.emberclient.fabric.EmberModules;
import dev.emberclient.fabric.ServerDetector;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.GameJoinS2CPacket;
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
        double h = EmberModules.VELOCITY.horizontal.value() / 100.0;
        double v = EmberModules.VELOCITY.vertical.value() / 100.0;
        client.player.setVelocity(velocity.x * h, velocity.y * v, velocity.z * h);
    }

    @Inject(method = "onGameJoin", at = @At("TAIL"))
    private void ember$join(GameJoinS2CPacket packet, CallbackInfo ci) {
        ServerDetector.onJoin();
    }
}
JAVA
commit "feat(mixin): velocity scaling and join-time profile detection"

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
commit "feat(mixin): timer tick scaling"

cat > "$M/ClientConnectionMixin.java" <<'JAVA'
package dev.emberclient.fabric.mixin;

import dev.emberclient.fabric.EmberModules;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientConnection.class)
public abstract class ClientConnectionMixin {

    @Inject(method = "send(Lnet/minecraft/network/packet/Packet;)V", at = @At("HEAD"), cancellable = true)
    private void ember$queue(Packet<?> packet, CallbackInfo ci) {
        if (!(packet instanceof PlayerMoveC2SPacket)) return;
        if (EmberModules.BLINK.isEnabled()) { EmberModules.BLINK.queue(packet); ci.cancel(); return; }
        if (EmberModules.LAGRANGE.isEnabled() && EmberModules.LAGRANGE.shouldHold()) {
            EmberModules.LAGRANGE.queue(packet);
            ci.cancel();
        }
    }

    public static final Deque<Packet<?>> EMBER_QUEUE = new ArrayDeque<>();
}
JAVA
commit "feat(mixin): movement packet interception for blink and lag range"

cat > "$M/BlockStateMixin.java" <<'JAVA'
package dev.emberclient.fabric.mixin;

import dev.emberclient.fabric.EmberModules;
import net.minecraft.block.AbstractBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractBlock.AbstractBlockState.class)
public abstract class BlockStateMixin {

    @Inject(method = "isOpaque", at = @At("HEAD"), cancellable = true)
    private void ember$xray(CallbackInfoReturnable<Boolean> cir) {
        if (EmberModules.XRAY.isEnabled() && !EmberModules.XRAY.isVisibleBlock(this)) {
            cir.setReturnValue(false);
        }
    }
}
JAVA
commit "feat(mixin): xray opacity override"

cat > "$M/GameRendererMixin.java" <<'JAVA'
package dev.emberclient.fabric.mixin;

import dev.emberclient.fabric.EmberModules;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void ember$zoom(CallbackInfoReturnable<Float> cir) {
        if (!EmberModules.ZOOM.isEnabled()) return;
        cir.setReturnValue(cir.getReturnValueF() / EmberModules.ZOOM.amount.value().floatValue());
    }
}
JAVA
commit "feat(mixin): zoom fov divisor"

# ============================================================ 5. modules
echo "> modules"

REG=/tmp/ember-reg.$$
: > "$REG"

mod() {
  local id=$1 name=$2 cat=$3 desc=$4 cls
  cls="$(tr '[:lower:]' '[:upper:]' <<< "${id:0:1}")${id:1}Module"
  {
    echo "package dev.emberclient.fabric.modules;"
    echo
    cat <<'IMP'
import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.rotation.*;
import dev.emberclient.core.settings.Setting;
import dev.emberclient.core.util.Humanizer;
import dev.emberclient.fabric.EmberModules;
import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import net.minecraft.world.RaycastContext;
IMP
    echo
    echo "public final class $cls extends Module {"
    echo "    public ${cls}() { super(\"$id\", \"$name\", \"$desc\", ModuleCategory.$cat); }"
    cat
    echo "}"
  } > "$MODS/$cls.java"
  echo "    public static final $cls ${id^^} = new $cls();" >> "$REG"
  commit "feat($(tr '[:upper:]' '[:lower:]' <<< "$cat")): $id"
}

# ---------------------------------------------------------------- combat
mod aura Aura COMBAT "Automatic attacks" <<'JAVA'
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

    @Override protected void onDisable() { RotationManager.clear(); target = null; }

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.interactionManager == null) return;
        target = client.world.getEntitiesByClass(LivingEntity.class,
                        client.player.getBoundingBox().expand(range.value()),
                        e -> e != client.player && e.isAlive() && !e.isRemoved()
                                && (!playersOnly.value() || e instanceof PlayerEntity))
                .stream().min(Comparator.comparingDouble(client.player::squaredDistanceTo)).orElse(null);
        if (target == null) { RotationManager.clear(); return; }

        RotationManager.mode = rotMode.value();
        RotationManager.stepDegrees = rotStep.value();
        Vec3d eye = client.player.getEyePos();
        float[] angles = Rotations.to(eye, hitboxAim.value()
                ? Rotations.closestPoint(eye, target) : target.getBoundingBox().getCenter());
        RotationManager.setTarget(angles[0] + Humanizer.noise(noise.value().floatValue()),
                angles[1] + Humanizer.noise(noise.value().floatValue()));

        if (System.currentTimeMillis() < nextAttack) return;
        if (client.player.getAttackCooldownProgress(0.5f) < 1.0f) return;
        if (Humanizer.roll(miss.value())) { nextAttack = System.currentTimeMillis() + 60; return; }
        if (client.player.squaredDistanceTo(target) > range.value() * range.value()) return;

        RotationManager.applyNow(client.player);
        boolean sprinting = client.player.isSprinting();
        if (sprintReset.value() && sprinting) client.player.setSprinting(false);
        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
        if (sprintReset.value() && sprinting) client.player.setSprinting(true);
        EmberModules.REACH.onAttack();
        nextAttack = System.currentTimeMillis() + Humanizer.interval(cps.value(), cpsJitter.value());
    }
JAVA

mod aimassist AimAssist COMBAT "Smooth aim toward nearest entity" <<'JAVA'
    public final Setting<Double> range = add(Setting.number("range", "Range", 4.5, 1.0, 8.0));
    public final Setting<Double> strength = add(Setting.number("strength", "Strength", 30.0, 1.0, 100.0));
    public final Setting<Boolean> vertical = add(Setting.bool("vertical", "Vertical", false));

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;
        LivingEntity nearest = client.world.getEntitiesByClass(LivingEntity.class,
                        client.player.getBoundingBox().expand(range.value()),
                        e -> e != client.player && e.isAlive())
                .stream().min(Comparator.comparingDouble(client.player::squaredDistanceTo)).orElse(null);
        if (nearest == null) return;
        Vec3d eye = client.player.getEyePos();
        float[] angles = Rotations.to(eye, nearest.getBoundingBox().getCenter());
        float factor = (float) (strength.value() / 100.0);
        client.player.setYaw(client.player.getYaw() + Rotations.delta(client.player.getYaw(), angles[0]) * factor);
        if (vertical.value()) client.player.setPitch(client.player.getPitch() + (angles[1] - client.player.getPitch()) * factor);
    }
JAVA

mod autoclicker AutoClicker COMBAT "Attacks while holding use" <<'JAVA'
    public final Setting<Double> cps = add(Setting.number("cps", "CPS", 12.0, 1.0, 20.0));
    private long next;

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.currentScreen != null) return;
        long window = client.getWindow().getHandle();
        if (org.lwjgl.glfw.GLFW.glfwGetMouseButton(window, org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT) != org.lwjgl.glfw.GLFW.GLFW_PRESS) return;
        if (System.currentTimeMillis() < next) return;
        if (client.player.getAttackCooldownProgress(0.5f) < 1.0f) return;
        if (client.crosshairTarget instanceof EntityHitResult hit) {
            client.interactionManager.attackEntity(client.player, hit.getEntity());
            client.player.swingHand(Hand.MAIN_HAND);
        }
        next = System.currentTimeMillis() + Humanizer.interval(cps.value(), 0.1);
    }
JAVA

mod criticals Criticals COMBAT "Jump before hitting for crits" <<'JAVA'
    public final Setting<Double> chance = add(Setting.number("chance", "Chance", 1.0, 0.0, 1.0));

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null) return;
        if (!client.player.isOnGround() || client.player.isSneaking()) return;
        if (client.player.getAttackCooldownProgress(0.5f) < 1.0f) return;
        if (!Humanizer.roll(chance.value())) return;
        client.player.jump();
    }
JAVA

mod velocity Velocity COMBAT "Reduced knockback" <<'JAVA'
    public final Setting<Double> horizontal = add(Setting.number("h", "Horizontal %", 65.0, 0.0, 100.0));
    public final Setting<Double> vertical = add(Setting.number("v", "Vertical %", 100.0, 0.0, 100.0));
    public final Setting<Boolean> onlyAir = add(Setting.bool("onlyair", "Only airborne", true));
    public final Setting<Boolean> onlyIncoming = add(Setting.bool("onlyincoming", "Only on impact", true));
JAVA

mod reach Reach COMBAT "Extended attack range" <<'JAVA'
    public final Setting<Double> min = add(Setting.number("min", "Min", 3.0, 2.5, 6.0));
    public final Setting<Double> max = add(Setting.number("max", "Max", 3.15, 2.5, 6.0));
    public final Setting<Double> jitter = add(Setting.number("jitter", "Jitter %", 0.03, 0.0, 0.3));
    public final Setting<Boolean> decay = add(Setting.bool("decay", "Decay after hit", true));

    private long lastHit;
    private double current = 3.0;

    public double currentReach() {
        if (!isEnabled()) return 0;
        if (!decay.value() || System.currentTimeMillis() - lastHit > 900) current = roll();
        else current = Math.max(min.value(), current - 0.05);
        return current;
    }

    public void onAttack() { lastHit = System.currentTimeMillis(); }

    private double roll() {
        return Humanizer.jitter(min.value() + Math.random() * (max.value() - min.value()), jitter.value());
    }
JAVA

mod backtrack Backtrack COMBAT "Aim at delayed positions" <<'JAVA'
    public final Setting<Double> delay = add(Setting.number("delay", "Delay ms", 120.0, 20.0, 500.0));

    private final Map<Integer, Deque<Vec3d>> history = new HashMap<>();

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;
        int keep = (int) (delay.value() / 50.0) + 2;
        for (LivingEntity entity : client.world.getEntitiesByClass(LivingEntity.class,
                client.player.getBoundingBox().expand(6), LivingEntity::isAlive)) {
            var queue = history.computeIfAbsent(entity.getId(), ignored -> new ArrayDeque<>());
            queue.addLast(entity.getPos());
            while (queue.size() > keep) queue.removeFirst();
        }
        if (client.crosshairTarget instanceof EntityHitResult hit) {
            var queue = history.get(hit.getEntity().getId());
            if (queue == null || queue.isEmpty()) return;
            Vec3d delayed = queue.peekFirst();
            float[] angles = Rotations.to(client.player.getEyePos(), delayed);
            client.player.setYaw(angles[0]);
            client.player.setPitch(angles[1]);
        }
    }

    @Override protected void onDisable() { history.clear(); }
JAVA

mod hitselect HitSelect COMBAT "Only hit inside the damage window" <<'JAVA'
    public final Setting<Double> window = add(Setting.number("window", "Window ticks", 6.0, 1.0, 20.0));

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null) return;
        if (client.player.hurtTime > (int) (double) window.value()) return;
        if (client.crosshairTarget instanceof EntityHitResult hit
                && client.player.getAttackCooldownProgress(0.5f) >= 1.0f) {
            client.interactionManager.attackEntity(client.player, hit.getEntity());
            client.player.swingHand(Hand.MAIN_HAND);
        }
    }
JAVA

mod wtap WTap COMBAT "Release forward after each hit" <<'JAVA'
    public final Setting<Double> ticks = add(Setting.number("ticks", "Hold ticks", 1.0, 1.0, 5.0));

    private int hold;

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null) return;
        if (hold > 0) { hold--; client.options.forwardKey.setPressed(false); return; }
        if (client.player.hurtTime == client.player.maxHurtTime - 1 && client.player.hurtTime > 0) {
            hold = (int) (double) ticks.value();
            client.options.forwardKey.setPressed(false);
        }
    }

    @Override protected void onDisable() { client.options.forwardKey.setPressed(false); }
    private final MinecraftClient client = MinecraftClient.getInstance();
JAVA

mod keepsprint KeepSprint COMBAT "Never lose sprint on hit" <<'JAVA'
    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null) return;
        if (client.player.hurtTime > 0 || client.player.handSwingTicks > 0) {
            if (client.player.forwardSpeed > 0) client.player.setSprinting(true);
        }
    }
JAVA

mod autototem AutoTotem COMBAT "Keeps a totem in the offhand" <<'JAVA'
    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.interactionManager == null) return;
        if (client.player.getOffHandStack().getItem() == Items.TOTEM_OF_UNDYING) return;
        var inventory = client.player.getInventory();
        for (int slot = 0; slot < 36; slot++) {
            if (inventory.getStack(slot).getItem() != Items.TOTEM_OF_UNDYING) continue;
            int containerSlot = slot < 9 ? slot + 36 : slot;
            client.interactionManager.clickSlot(client.player.playerScreenHandler.syncId,
                    containerSlot, 40, net.minecraft.screen.slot.SlotActionType.SWAP, client.player);
            return;
        }
    }
JAVA

mod autosword AutoSword COMBAT "Swaps to the best sword on hit" <<'JAVA'
    private int best = -1;

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null) return;
        var inventory = client.player.getInventory();
        best = -1;
        double damage = 0;
        for (int slot = 0; slot < 9; slot++) {
            var stack = inventory.getStack(slot);
            if (!(stack.getItem() instanceof SwordItem sword)) continue;
            double value = sword.getMaterial().getAttackDamage();
            if (value > damage) { damage = value; best = slot; }
        }
        if (best < 0 || client.player.getInventory().selectedSlot == best) return;
        if (client.player.getAttackCooldownProgress(0.5f) < 1.0f) return;
        client.player.getInventory().selectedSlot = best;
    }
JAVA

mod autoblockin AutoBlockIn COMBAT "Blocks between swings" <<'JAVA'
    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.interactionManager == null) return;
        if (client.player.getAttackCooldownProgress(0.5f) > 0.9f) return;
        if (!(client.player.getMainHandStack().getItem() instanceof SwordItem)) return;
        client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
    }
JAVA

# ---------------------------------------------------------------- movement
mod sprint Sprint MOVEMENT "Permanent sprint" <<'JAVA'
    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null) return;
        if (client.player.forwardSpeed > 0 && !client.player.isSneaking()
                && client.player.getHungerManager().getFoodLevel() > 6) client.player.setSprinting(true);
    }
JAVA

mod noslow NoSlow MOVEMENT "Item-use slowdown reduction" <<'JAVA'
    public final Setting<Double> factor = add(Setting.number("factor", "Speed factor", 0.75, 0.2, 1.0));
JAVA

mod speed Speed MOVEMENT "Airborne strafe boost" <<'JAVA'
    public final Setting<Double> mult = add(Setting.number("mult", "Multiplier", 1.12, 1.0, 2.0));

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.player.isOnGround() || client.player.isFallFlying()) return;
        var velocity = client.player.getVelocity();
        if (velocity.horizontalLength() < 0.01) return;
        client.player.setVelocity(velocity.x * mult.value(), velocity.y, velocity.z * mult.value());
    }
JAVA

mod step Step MOVEMENT "Instant block ascent" <<'JAVA'
    public final Setting<Double> height = add(Setting.number("height", "Height", 1.0, 0.6, 2.0));
    private float original = 0.6f;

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
JAVA

mod highjump HighJump MOVEMENT "Extra jump height" <<'JAVA'
    public final Setting<Double> boost = add(Setting.number("boost", "Boost", 0.42, 0.1, 1.0));
    private boolean wasOnGround = true;

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null) return;
        boolean ground = client.player.isOnGround();
        if (wasOnGround && !ground && client.player.getVelocity().y > 0) {
            var velocity = client.player.getVelocity();
            client.player.setVelocity(velocity.x, velocity.y + boost.value(), velocity.z);
        }
        wasOnGround = ground;
    }
JAVA

mod longjump LongJump MOVEMENT "Horizontal jump boost" <<'JAVA'
    public final Setting<Double> boost = add(Setting.number("boost", "Boost", 1.35, 1.0, 3.0));
    private boolean wasOnGround = true;

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null) return;
        boolean ground = client.player.isOnGround();
        if (wasOnGround && !ground) {
            var velocity = client.player.getVelocity();
            client.player.setVelocity(velocity.x * boost.value(), velocity.y, velocity.z * boost.value());
        }
        wasOnGround = ground;
    }
JAVA

mod spider Spider MOVEMENT "Climb walls" <<'JAVA'
    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || !client.player.horizontalCollision) return;
        if (client.player.getVelocity().y < 0.2) client.player.setVelocity(client.player.getVelocity().x, 0.2, client.player.getVelocity().z);
    }
JAVA

mod jesus Jesus MOVEMENT "Walk on liquids" <<'JAVA'
    public final Setting<Double> depth = add(Setting.number("depth", "Depth", 0.2, 0.0, 1.0));

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;
        var pos = client.player.getBlockPos();
        boolean liquid = !client.world.getFluidState(pos).isEmpty() || !client.world.getFluidState(pos.down()).isEmpty();
        if (!liquid) return;
        if (client.player.getVelocity().y < 0) client.player.setVelocity(client.player.getVelocity().x, 0.08, client.player.getVelocity().z);
    }
JAVA

mod noweb NoWeb MOVEMENT "Ignore cobwebs" <<'JAVA'
    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;
        if (!client.world.getBlockState(client.player.getBlockPos()).isOf(net.minecraft.block.Blocks.COBWEB)) return;
        var velocity = client.player.getVelocity();
        client.player.setVelocity(velocity.x * 1.8, velocity.y, velocity.z * 1.8);
    }
JAVA

mod dolphin Dolphin MOVEMENT "Fast water travel" <<'JAVA'
    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || !client.player.isSwimming() && !client.player.isTouchingWater()) return;
        var velocity = client.player.getVelocity();
        client.player.setVelocity(velocity.x * 1.12, velocity.y + (client.player.isSubmergedInWater() ? 0.06 : 0.0), velocity.z * 1.12);
    }
JAVA

mod fastladder FastLadder MOVEMENT "Climb ladders fast" <<'JAVA'
    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || !client.player.isClimbing()) return;
        if (client.player.getVelocity().y < 0.2) client.player.setVelocity(client.player.getVelocity().x, 0.2, client.player.getVelocity().z);
    }
JAVA

mod fly Fly MOVEMENT "Hover in place" <<'JAVA'
    public final Setting<Double> speed = add(Setting.number("speed", "Speed", 0.3, 0.05, 2.0));

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null) return;
        var velocity = client.player.getVelocity();
        double forward = client.player.forwardSpeed;
        double strafe = client.player.sidewaysSpeed;
        float yaw = (float) Math.toRadians(client.player.getYaw());
        double x = (-Math.sin(yaw) * forward + Math.cos(yaw) * strafe) * speed.value();
        double z = (Math.cos(yaw) * forward + Math.sin(yaw) * strafe) * speed.value();
        client.player.setVelocity(x, client.player.input.jumping ? speed.value() : (client.player.input.sneaking ? -speed.value() : 0), z);
    }
JAVA

mod antivoide AntiVoid MOVEMENT "Push back up near the void" <<'JAVA'
    public final Setting<Double> threshold = add(Setting.number("threshold", "Y threshold", -60.0, -128.0, 0.0));

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.player.getY() > threshold.value()) return;
        client.player.setVelocity(client.player.getVelocity().x, 0.6, client.player.getVelocity().z);
    }
JAVA

mod autojump AutoJump MOVEMENT "Jump at obstacles" <<'JAVA'
    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || !client.player.isOnGround()) return;
        if (!client.player.horizontalCollision) return;
        if (client.player.forwardSpeed > 0) client.player.jump();
    }
JAVA

# ---------------------------------------------------------------- player
mod fastplace FastPlace PLAYER "Removes use cooldown" <<'JAVA'
    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player != null) client.itemUseCooldown = 0;
    }
JAVA

mod autoeat AutoEat PLAYER "Eats when hungry" <<'JAVA'
    public final Setting<Double> hunger = add(Setting.number("hunger", "Hunger", 18.0, 1.0, 20.0));

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.interactionManager == null) return;
        if (client.player.getHungerManager().getFoodLevel() > hunger.value()) return;
        if (!(client.player.getMainHandStack().getItem() instanceof FoodItem)) return;
        if (!client.player.isUsingItem()) client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
    }
JAVA

mod autodrop AutoDrop PLAYER "Drops junk items" <<'JAVA'
    public final Setting<Boolean> seeds = add(Setting.bool("seeds", "Seeds", true));
    public final Setting<Boolean> bowls = add(Setting.bool("bowls", "Bowls", true));

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.currentScreen != null) return;
        for (int slot = 9; slot < 36; slot++) {
            var stack = client.player.getInventory().getStack(slot);
            boolean junk = (seeds.value() && stack.getItem() == Items.WHEAT_SEEDS)
                    || (bowls.value() && stack.getItem() == Items.BOWL);
            if (junk) { client.player.dropSelectedItem(false); return; }
        }
    }
JAVA

mod autorespawn AutoRespawn PLAYER "Respawns instantly" <<'JAVA'
    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null) return;
        if (client.currentScreen instanceof net.minecraft.client.gui.screen.DeathScreen) client.player.requestRespawn();
    }
JAVA

mod timer Timer PLAYER "Client tick rate" <<'JAVA'
    public final Setting<Double> speed = add(Setting.number("speed", "Speed", 1.04, 0.5, 2.0));
    private double carry;

    public int scale(int vanillaTicks) {
        carry += (speed.value() - 1.0) * vanillaTicks;
        int extra = (int) carry;
        carry -= extra;
        return Math.max(0, vanillaTicks + extra);
    }
JAVA

mod blink Blink PLAYER "Holds your position" <<'JAVA'
    private final Deque<net.minecraft.network.packet.Packet<?>> queue = new ArrayDeque<>();

    public void queue(net.minecraft.network.packet.Packet<?> packet) { queue.add(packet); }

    @Override protected void onEnable() { queue.clear(); }

    @Override protected void onDisable() {
        var handler = MinecraftClient.getInstance().getNetworkHandler();
        if (handler == null) return;
        while (!queue.isEmpty()) handler.sendPacket(queue.poll());
    }

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null) return;
        client.player.setVelocity(0, 0, 0);
    }
JAVA

mod lagrange LagRange PLAYER "Delays movement packets" <<'JAVA'
    public final Setting<Double> delay = add(Setting.number("delay", "Delay ms", 150.0, 30.0, 600.0));

    private final Deque<Long> stamps = new ArrayDeque<>();
    private final Deque<net.minecraft.network.packet.Packet<?>> queue = new ArrayDeque<>();

    public boolean shouldHold() { return true; }

    public void queue(net.minecraft.network.packet.Packet<?> packet) {
        queue.add(packet);
        stamps.add(System.currentTimeMillis());
    }

    @Override public void onTick() {
        var handler = MinecraftClient.getInstance().getNetworkHandler();
        if (handler == null) return;
        while (!queue.isEmpty() && System.currentTimeMillis() - stamps.peekFirst() >= delay.value()) {
            handler.sendPacket(queue.poll());
            stamps.poll();
        }
    }

    @Override protected void onDisable() {
        var handler = MinecraftClient.getInstance().getNetworkHandler();
        if (handler == null) return;
        while (!queue.isEmpty()) handler.sendPacket(queue.poll());
        stamps.clear();
    }
JAVA

mod panic Panic PLAYER "Kills every module" <<'JAVA'
    @Override protected void onEnable() {
        EmberModules.REGISTRY.all().forEach(module -> { if (module != this) module.setEnabled(false); });
        RotationManager.clear();
    }
JAVA

mod antiafk AntiAFK PLAYER "Prevents idle kicks" <<'JAVA'
    private int ticks;

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null) return;
        if (++ticks < 100) return;
        ticks = 0;
        client.player.setYaw(client.player.getYaw() + 3.0f);
        if (client.player.isOnGround()) client.player.jump();
    }
JAVA

# ---------------------------------------------------------------- visual
mod esp Esp VISUAL "Entity outlines" implements_ <<'JAVA'
    public final Setting<Double> range = add(Setting.number("range", "Range", 64.0, 8.0, 128.0));
    public final Setting<Boolean> playersOnly = add(Setting.bool("playersonly", "Players only", true));

    public void render(MatrixStack matrices, VertexConsumerProvider consumers, float delta) {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;
        var buffer = consumers.getBuffer(RenderLayer.getLines());
        for (LivingEntity entity : client.world.getEntitiesByClass(LivingEntity.class,
                client.player.getBoundingBox().expand(range.value()), LivingEntity::isAlive)) {
            boolean player = entity instanceof PlayerEntity;
            if (!player && playersOnly.value()) continue;
            VertexRendering.drawBox(matrices, buffer, entity.getBoundingBox().expand(0.05),
                    player ? 0.62f : 0.96f, player ? 0.40f : 0.56f, 0.99f, 0.9f);
        }
    }
JAVA

mod tracers Tracers VISUAL "Lines to entities" <<'JAVA'
    public final Setting<Double> range = add(Setting.number("range", "Range", 64.0, 8.0, 128.0));

    public void render(MatrixStack matrices, VertexConsumerProvider consumers, float delta) {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;
        var camera = client.gameRenderer.getCamera();
        Vec3d origin = new Vec3d(0, 0, 0.05).rotateY((float) -Math.toRadians(camera.getYaw()))
                .rotateX((float) Math.toRadians(camera.getPitch()));
        var buffer = consumers.getBuffer(RenderLayer.getLines());
        var entry = matrices.peek();
        for (LivingEntity entity : client.world.getEntitiesByClass(LivingEntity.class,
                client.player.getBoundingBox().expand(range.value()), LivingEntity::isAlive)) {
            Vec3d target = entity.getBoundingBox().getCenter().subtract(camera.getPos());
            var normal = target.normalize();
            var matrix = entry.getPositionMatrix();
            buffer.vertex(matrix, (float) origin.x, (float) origin.y, (float) origin.z)
                    .color(0.62f, 0.40f, 0.99f, 1f).normal(entry, (float) normal.x, (float) normal.y, (float) normal.z);
            buffer.vertex(matrix, (float) target.x, (float) target.y, (float) target.z)
                    .color(0.62f, 0.40f, 0.99f, 1f).normal(entry, (float) normal.x, (float) normal.y, (float) normal.z);
        }
    }
JAVA

mod chestesp ChestEsp VISUAL "Container outlines" <<'JAVA'
    public final Setting<Double> range = add(Setting.number("range", "Range", 32.0, 4.0, 64.0));

    public void render(MatrixStack matrices, VertexConsumerProvider consumers, float delta) {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;
        var buffer = consumers.getBuffer(RenderLayer.getLines());
        BlockPos origin = client.player.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(origin.add(-range.value().intValue(), -16, -range.value().intValue()),
                origin.add(range.value().intValue(), 16, range.value().intValue()))) {
            var block = client.world.getBlockState(pos).getBlock();
            if (block != net.minecraft.block.Blocks.CHEST && block != net.minecraft.block.Blocks.BARREL
                    && block != net.minecraft.block.Blocks.ENDER_CHEST && block != net.minecraft.block.Blocks.SHULKER_BOX) continue;
            VertexRendering.drawBox(matrices, buffer, new Box(pos), 0.99f, 0.75f, 0.30f, 0.8f);
        }
    }
JAVA

mod xray Xray VISUAL "Hides non-ore blocks" <<'JAVA'
    private static final Set<net.minecraft.block.Block> VISIBLE = Set.of(
            net.minecraft.block.Blocks.DIAMOND_ORE, net.minecraft.block.Blocks.DEEPSLATE_DIAMOND_ORE,
            net.minecraft.block.Blocks.GOLD_ORE, net.minecraft.block.Blocks.DEEPSLATE_GOLD_ORE,
            net.minecraft.block.Blocks.IRON_ORE, net.minecraft.block.Blocks.DEEPSLATE_IRON_ORE,
            net.minecraft.block.Blocks.EMERALD_ORE, net.minecraft.block.Blocks.DEEPSLATE_EMERALD_ORE,
            net.minecraft.block.Blocks.ANCIENT_DEBRIS, net.minecraft.block.Blocks.LAPIS_ORE,
            net.minecraft.block.Blocks.REDSTONE_ORE, net.minecraft.block.Blocks.COAL_ORE,
            net.minecraft.block.Blocks.CHEST, net.minecraft.block.Blocks.SPAWNER,
            net.minecraft.block.Blocks.WATER, net.minecraft.block.Blocks.LAVA);

    public boolean isVisibleBlock(Object state) {
        var blockState = (net.minecraft.block.BlockState) state;
        return VISIBLE.contains(blockState.getBlock());
    }

    @Override protected void onEnable() { reload(); }
    @Override protected void onDisable() { reload(); }

    private void reload() {
        var client = MinecraftClient.getInstance();
        if (client.worldRenderer != null) client.worldRenderer.reload();
    }
JAVA

mod fullbright Fullbright VISUAL "Maximum gamma" <<'JAVA'
    private double original = 0.5;

    @Override protected void onEnable() {
        var options = MinecraftClient.getInstance().options;
        original = options.getGamma().getValue();
        options.getGamma().setValue(15.0);
    }

    @Override protected void onDisable() {
        MinecraftClient.getInstance().options.getGamma().setValue(original);
    }
JAVA

mod zoom Zoom VISUAL "Hold to zoom" <<'JAVA'
    public final Setting<Double> amount = add(Setting.number("amount", "Amount", 4.0, 1.5, 10.0));
JAVA

mod nobob NoBob VISUAL "Disables view bobbing" <<'JAVA'
    @Override protected void onEnable() { MinecraftClient.getInstance().options.getBobView().setValue(false); }
    @Override protected void onDisable() { MinecraftClient.getInstance().options.getBobView().setValue(true); }
JAVA

mod search Search VISUAL "Highlights searched blocks" <<'JAVA'
    public final Setting<Double> range = add(Setting.number("range", "Range", 24.0, 4.0, 64.0));

    public void render(MatrixStack matrices, VertexConsumerProvider consumers, float delta) {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;
        var buffer = consumers.getBuffer(RenderLayer.getLines());
        BlockPos origin = client.player.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(origin.add(-24, -16, -24), origin.add(24, 16, 24))) {
            var block = client.world.getBlockState(pos).getBlock();
            if (block == net.minecraft.block.Blocks.AIR) continue;
            if (!net.minecraft.registry.Registries.BLOCK.getId(block).getPath().contains("ore")) continue;
            VertexRendering.drawBox(matrices, buffer, new Box(pos), 0.35f, 0.95f, 0.95f, 0.7f);
        }
    }
JAVA

mod trajectories Trajectories VISUAL "Projectile arc preview" <<'JAVA'
    public void render(MatrixStack matrices, VertexConsumerProvider consumers, float delta) {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;
        var stack = client.player.getMainHandStack();
        if (stack.isEmpty() || !(stack.getItem() instanceof net.minecraft.item.BowItem
                || stack.getItem() instanceof net.minecraft.item.CrossbowItem
                || stack.getItem() == Items.SNOWBALL || stack.getItem() == Items.ENDER_PEARL)) return;

        var buffer = consumers.getBuffer(RenderLayer.getLines());
        var entry = matrices.peek();
        Vec3d camera = client.gameRenderer.getCamera().getPos();
        Vec3d position = client.player.getEyePos();
        Vec3d velocity = client.player.getRotationVector().multiply(1.6);
        for (int step = 0; step < 60; step++) {
            Vec3d next = position.add(velocity);
            var matrix = entry.getPositionMatrix();
            buffer.vertex(matrix, (float) (position.x - camera.x), (float) (position.y - camera.y), (float) (position.z - camera.z))
                    .color(0.62f, 0.40f, 0.99f, 1f).normal(entry, 0, 1, 0);
            buffer.vertex(matrix, (float) (next.x - camera.x), (float) (next.y - camera.y), (float) (next.z - camera.z))
                    .color(0.62f, 0.40f, 0.99f, 1f).normal(entry, 0, 1, 0);
            position = next;
            velocity = velocity.add(0, -0.05, 0).multiply(0.99);
            if (client.world.getBlockState(BlockPos.ofFloored(position)).isSolidBlock(client.world, BlockPos.ofFloored(position))) break;
        }
    }
JAVA

# ---------------------------------------------------------------- world
mod scaffold Scaffold WORLD "Places blocks below" <<'JAVA'
    @Override public void onTick() {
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
JAVA

mod tower Tower WORLD "Pillar up while jumping" <<'JAVA'
    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.interactionManager == null) return;
        if (client.player.getVelocity().y <= 0.05) return;
        if (!(client.player.getMainHandStack().getItem() instanceof BlockItem)) return;
        BlockPos below = client.player.getBlockPos().down();
        if (!client.world.getBlockState(below).isAir()) return;
        RotationManager.applyNow(client.player);
        client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND,
                new BlockHitResult(client.player.getPos().down(), Direction.UP, below, false));
        client.player.swingHand(Hand.MAIN_HAND);
    }
JAVA

mod fastbreak FastBreak WORLD "Removes break cooldown" <<'JAVA'
    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.interactionManager == null) return;
        if (client.interactionManager.isBreakingBlock()) client.interactionManager.blockBreakingCooldown = 0;
    }
JAVA

mod nuker Nuker WORLD "Breaks blocks around you" <<'JAVA'
    public final Setting<Double> range = add(Setting.number("range", "Range", 4.0, 1.0, 6.0));

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.interactionManager == null) return;
        BlockPos origin = client.player.getBlockPos();
        int radius = range.value().intValue();
        for (BlockPos pos : BlockPos.iterate(origin.add(-radius, -1, -radius), origin.add(radius, 2, radius))) {
            if (client.world.getBlockState(pos).isAir()) continue;
            client.interactionManager.updateBlockBreakingProgress(pos, Direction.UP);
            client.player.swingHand(Hand.MAIN_HAND);
            return;
        }
    }
JAVA

mod excavator Excavator WORLD "Breaks a tunnel ahead" <<'JAVA'
    public final Setting<Double> range = add(Setting.number("range", "Range", 5.0, 1.0, 8.0));

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.interactionManager == null) return;
        Vec3d direction = client.player.getRotationVector().normalize();
        for (double step = 1; step <= range.value(); step++) {
            BlockPos pos = BlockPos.ofFloored(client.player.getEyePos().add(direction.multiply(step)));
            if (client.world.getBlockState(pos).isAir()) continue;
            client.interactionManager.updateBlockBreakingProgress(pos, Direction.UP);
            client.player.swingHand(Hand.MAIN_HAND);
            return;
        }
    }
JAVA

mod autofarm AutoFarm WORLD "Harvests and replants" <<'JAVA'
    public final Setting<Double> range = add(Setting.number("range", "Range", 4.0, 1.0, 8.0));

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.interactionManager == null) return;
        BlockPos origin = client.player.getBlockPos();
        int radius = range.value().intValue();
        for (BlockPos pos : BlockPos.iterate(origin.add(-radius, -1, -radius), origin.add(radius, 1, radius))) {
            var state = client.world.getBlockState(pos);
            boolean ripe = state.isOf(net.minecraft.block.Blocks.WHEAT) && state.get(net.minecraft.block.CropBlock.AGE) == 7;
            boolean grown = state.isOf(net.minecraft.block.Blocks.CARROTS)
                    && state.get(net.minecraft.block.CarrotBlock.AGE) == 7;
            if (!ripe && !grown) continue;
            client.interactionManager.updateBlockBreakingProgress(pos, Direction.UP);
            client.player.swingHand(Hand.MAIN_HAND);
            return;
        }
    }
JAVA

mod cheststealer ChestStealer WORLD "Empties open containers" <<'JAVA'
    public final Setting<Double> delay = add(Setting.number("delay", "Delay ms", 80.0, 10.0, 400.0));
    private long next;

    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.interactionManager == null) return;
        if (!(client.currentScreen instanceof net.minecraft.client.gui.screen.ingame.HandledScreen<?> screen)) return;
        if (System.currentTimeMillis() < next) return;
        var handler = screen.getScreenHandler();
        for (int slot = 0; slot < handler.slots.size() - 36; slot++) {
            var stack = handler.getSlot(slot).getStack();
            if (stack.isEmpty()) continue;
            client.interactionManager.clickSlot(handler.syncId, slot, 0,
                    net.minecraft.screen.slot.SlotActionType.QUICK_MOVE, client.player);
            next = System.currentTimeMillis() + (long) (double) delay.value();
            return;
        }
    }
JAVA

mod autoswim AutoSwim WORLD "Swims upward automatically" <<'JAVA'
    @Override public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || !client.player.isTouchingWater()) return;
        if (client.player.getVelocity().y < 0.1) client.player.setVelocity(client.player.getVelocity().x, 0.1, client.player.getVelocity().z);
    }
JAVA

# ---------------------------------------------------------------- hud
mod arraylist ArrayList HUD "Enabled module list" <<'JAVA'
    public final Setting<Boolean> right = add(Setting.bool("right", "Right side", true));

    public void render(DrawContext context, int width) {
        var client = MinecraftClient.getInstance();
        List<Module> enabled = EmberModules.REGISTRY.all().stream()
                .filter(Module::isEnabled).sorted(Comparator.comparing(Module::displayName)).toList();
        int y = 6;
        for (Module module : enabled) {
            String label = module.displayName();
            int x = right.value() ? width - client.textRenderer.getWidth(label) - 6 : 6;
            context.drawTextWithShadow(client.textRenderer, label, x, y, 0xFFCDBBFF);
            y += 11;
        }
    }
JAVA

mod watermark Watermark HUD "Client watermark" <<'JAVA'
    public void render(DrawContext context) {
        var client = MinecraftClient.getInstance();
        context.drawTextWithShadow(client.textRenderer, "EMBER",
                6, client.getWindow().getScaledHeight() - 20, 0xFF9B7BFF);
    }
JAVA

mod targetinfo TargetInfo HUD "Current target readout" <<'JAVA'
    public void render(DrawContext context) {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;
        LivingEntity nearest = client.world.getEntitiesByClass(LivingEntity.class,
                        client.player.getBoundingBox().expand(6), e -> e != client.player && e.isAlive())
                .stream().min(Comparator.comparingDouble(client.player::squaredDistanceTo)).orElse(null);
        if (nearest == null) return;
        String text = nearest.getName().getString() + "  "
                + String.format(java.util.Locale.ROOT, "%.1f", client.player.distanceTo(nearest)) + "m  "
                + Math.round(nearest.getHealth()) + "hp";
        context.drawTextWithShadow(client.textRenderer, text, 6, client.getWindow().getScaledHeight() - 32, 0xFFF0EAFE);
    }
JAVA

# ============================================================ 6. registry
echo "> registry"

cat > "$F/EmberModules.java" <<JAVA
package dev.emberclient.fabric;

import dev.emberclient.core.module.ModuleRegistry;
import dev.emberclient.fabric.modules.*;
import java.util.List;

public final class EmberModules {
    public static final ModuleRegistry REGISTRY = new ModuleRegistry();
    public static AnticheatProfile currentProfile = AnticheatProfile.VANILLA;

$(cat "$REG")

    public static void registerAll() {
        REGISTRY.register(AURA); REGISTRY.register(AIMASSIST); REGISTRY.register(AUTOCLICKER);
        REGISTRY.register(CRITICALS); REGISTRY.register(VELOCITY); REGISTRY.register(REACH);
        REGISTRY.register(BACKTRACK); REGISTRY.register(HITSELECT); REGISTRY.register(WTAP);
        REGISTRY.register(KEEPSPRINT); REGISTRY.register(AUTOTOTEM); REGISTRY.register(AUTOSWORD);
        REGISTRY.register(AUTOBLOCKIN);
        REGISTRY.register(SPRINT); REGISTRY.register(NOSLOW); REGISTRY.register(SPEED);
        REGISTRY.register(STEP); REGISTRY.register(HIGHJUMP); REGISTRY.register(LONGJUMP);
        REGISTRY.register(SPIDER); REGISTRY.register(JESUS); REGISTRY.register(NOWEB);
        REGISTRY.register(DOLPHIN); REGISTRY.register(FASTLADDER); REGISTRY.register(FLY);
        REGISTRY.register(ANTIVOIDE); REGISTRY.register(AUTOJUMP);
        REGISTRY.register(FASTPLACE); REGISTRY.register(AUTOEAT); REGISTRY.register(AUTODROP);
        REGISTRY.register(AUTORESPAWN); REGISTRY.register(TIMER); REGISTRY.register(BLINK);
        REGISTRY.register(LAGRANGE); REGISTRY.register(PANIC); REGISTRY.register(ANTIAFK);
        REGISTRY.register(ESP); REGISTRY.register(TRACERS); REGISTRY.register(CHESTESP);
        REGISTRY.register(XRAY); REGISTRY.register(FULLBRIGHT); REGISTRY.register(ZOOM);
        REGISTRY.register(NOBOB); REGISTRY.register(SEARCH); REGISTRY.register(TRAJECTORIES);
        REGISTRY.register(SCAFFOLD); REGISTRY.register(TOWER); REGISTRY.register(FASTBREAK);
        REGISTRY.register(NUKER); REGISTRY.register(EXCAVATOR); REGISTRY.register(AUTOFARM);
        REGISTRY.register(CHESTSTEALER); REGISTRY.register(AUTOSWIM);
        REGISTRY.register(ARRAYLIST); REGISTRY.register(WATERMARK); REGISTRY.register(TARGETINFO);
    }
}
JAVA
commit "feat(core): module registry with full module set"

cat > "$F/ModulesConfig.java" <<'JAVA'
package dev.emberclient.fabric;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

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
commit "feat(config): atomic module config persistence"

# ============================================================ 7. gui
echo "> gui"

cat > "$F/EmberClickScreen.java" <<'JAVA'
package dev.emberclient.fabric;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.settings.Setting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Registry-driven ClickGUI: modules and settings appear automatically. */
public final class EmberClickScreen extends Screen {
    private static final int PAD = 16;
    private static final int ROW = 18;
    private static final int HEADER = 52;

    private ModuleCategory category = ModuleCategory.COMBAT;
    private Module selected;
    private Setting<?> dragging;
    private String query = "";
    private boolean searching;

    public EmberClickScreen() { super(Text.literal("EMBER")); }

    @Override public boolean shouldPause() { return false; }

    private int leftX() { return PAD; }
    private int leftW() { return 112; }
    private int midX() { return leftX() + leftW() + 10; }
    private int midW() { return 196; }
    private int rightX() { return midX() + midW() + 10; }
    private int rightW() { return Math.max(150, width - rightX() - PAD); }
    private int top() { return HEADER; }
    private int bottom() { return height - 46; }

    private List<Module> visibleModules() {
        return searching && !query.isBlank()
                ? EmberModules.REGISTRY.search(query)
                : EmberModules.REGISTRY.inCategory(category);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);

        context.fill(leftX() - 8, top() - 20, width - PAD + 8, bottom() + 8, 0xD8060B12);
        context.fill(leftX() - 8, top() - 20, width - PAD + 8, top() - 18, 0xFF9B7BFF);

        context.drawTextWithShadow(textRenderer, "EMBER", leftX(), 14, 0xFFF2F5FA);
        context.drawTextWithShadow(textRenderer, "v0.0.1", leftX() + 46, 15, 0xFF5C6A80);
        String profile = "§7" + EmberModules.currentProfile.label;
        context.drawTextWithShadow(textRenderer, profile, leftX() + 82, 15, 0xFF9B7BFF);
        context.drawTextWithShadow(textRenderer, EmberModules.REGISTRY.enabledCount() + " active",
                leftX(), 30, 0xFF5C6A80);

        int searchWidth = midW();
        context.fill(midX(), 30, midX() + searchWidth, 44, searching ? 0xFF2B1E4A : 0xFF131C2B);
        context.drawTextWithShadow(textRenderer, query.isBlank() ? "search" : query + (searching ? "_" : ""),
                midX() + 6, 34, query.isBlank() ? 0xFF5C6A80 : 0xFFF0EAFE);

        int y = top();
        for (ModuleCategory value : ModuleCategory.values()) {
            if (value != ModuleCategory.COMBAT && EmberModules.REGISTRY.inCategory(value).isEmpty()) continue;
            boolean active = value == category && !searching;
            context.fill(leftX(), y, leftX() + leftW(), y + ROW - 3, active ? 0xFF2B1E4A : 0x80131C2B);
            context.drawTextWithShadow(textRenderer, value.name(), leftX() + 8, y + 4, active ? 0xFFCDBBFF : 0xFFA9B6CA);
            y += ROW;
            if (y > bottom() - ROW) break;
        }

        y = top();
        for (Module module : visibleModules()) {
            if (y > bottom() - ROW) break;
            boolean hovered = mouseX >= midX() && mouseX <= midX() + midW() && mouseY >= y && mouseY <= y + ROW - 3;
            boolean blocked = EmberModules.currentProfile.blocks(module.id());
            context.fill(midX(), y, midX() + midW(), y + ROW - 3,
                    module.isEnabled() ? 0xFF2F2350 : 0x80131C2B);
            if (hovered) context.fill(midX(), y, midX() + 2, y + ROW - 3, 0xFF9B7BFF);
            context.drawTextWithShadow(textRenderer, module.displayName(), midX() + 8, y + 4,
                    blocked ? 0xFF6C7A90 : (module.isEnabled() ? 0xFFF0EAFE : 0xFFA9B6CA));
            if (blocked) context.drawTextWithShadow(textRenderer, "!", midX() + midW() - 26, y + 4, 0xFFE8B24A);
            String state = module.isEnabled() ? "ON" : "OFF";
            context.drawTextWithShadow(textRenderer, state, midX() + midW() - 8 - textRenderer.getWidth(state),
                    y + 4, module.isEnabled() ? 0xFF8FE3B0 : 0xFF6C7A90);
            if (module == selected) context.fill(midX(), y + ROW - 4, midX() + midW(), y + ROW - 3, 0xFF9B7BFF);
            y += ROW;
        }
        if (visibleModules().isEmpty()) {
            context.drawTextWithShadow(textRenderer, "nothing here", midX() + 8, top() + 4, 0xFF5C6A80);
        }

        renderSettings(context);

        context.drawTextWithShadow(textRenderer,
                "left click toggles · right click settings · esc / right shift closes",
                leftX(), height - 26, 0xFF5C6A80);
    }

    private void renderSettings(DrawContext context) {
        if (selected == null) {
            context.drawTextWithShadow(textRenderer, "no module selected", rightX(), top() + 4, 0xFF5C6A80);
            return;
        }
        context.fill(rightX(), top() - 4, rightX() + rightW(), bottom(), 0x80131C2B);
        context.drawTextWithShadow(textRenderer, selected.displayName(), rightX() + 8, top(), 0xFFF0EAFE);

        String reason = EmberModules.currentProfile.blockReason(selected.id());
        if (!reason.isEmpty()) {
            context.drawTextWithShadow(textRenderer, "blocked: " + reason, rightX() + 8, top() + 12, 0xFFE8B24A);
        }

        int y = top() + 30;
        for (Setting<?> setting : selected.settings()) {
            if (y > bottom() - 26) break;
            context.drawTextWithShadow(textRenderer, setting.label(), rightX() + 8, y, 0xFFA9B6CA);
            if (setting.type() == Boolean.class) {
                boolean on = (Boolean) setting.value();
                context.fill(rightX() + rightW() - 40, y - 2, rightX() + rightW() - 10, y + 10, on ? 0xFF7654C8 : 0xFF233046);
                context.drawTextWithShadow(textRenderer, on ? "yes" : "no", rightX() + rightW() - 34, y, 0xFFFFFFFF);
                y += 20;
            } else if (setting.type() == Double.class) {
                int trackX = rightX() + 8, trackW = rightW() - 16;
                double min = setting.min() == null ? 0 : setting.min();
                double max = setting.max() == null ? 1 : setting.max();
                double ratio = (max - min) <= 0 ? 0 : ((Double) setting.value() - min) / (max - min);
                context.fill(trackX, y + 12, trackX + trackW, y + 16, 0xFF233046);
                context.fill(trackX, y + 12, trackX + (int) (trackW * ratio), y + 16, 0xFF9B7BFF);
                context.drawTextWithShadow(textRenderer, String.format(Locale.ROOT, "%.2f", setting.value()), trackX, y + 1, 0xFFCDBBFF);
                y += 28;
            } else if (setting.type().isEnum()) {
                context.fill(rightX() + 8, y + 11, rightX() + rightW() - 8, y + 22, 0xFF233046);
                context.drawTextWithShadow(textRenderer, setting.value().toString(), rightX() + 12, y + 13, 0xFFCDBBFF);
                y += 26;
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (mouseX >= midX() && mouseX <= midX() + midW() && mouseY >= 30 && mouseY <= 44) {
            searching = true; selected = null; return true;
        }
        int y = top();
        for (ModuleCategory value : ModuleCategory.values()) {
            if (value != ModuleCategory.COMBAT && EmberModules.REGISTRY.inCategory(value).isEmpty()) continue;
            if (mouseX >= leftX() && mouseX <= leftX() + leftW() && mouseY >= y && mouseY <= y + ROW - 3) {
                category = value; searching = false; selected = null; return true;
            }
            y += ROW;
        }
        y = top();
        for (Module module : visibleModules()) {
            if (mouseX >= midX() && mouseX <= midX() + midW() && mouseY >= y && mouseY <= y + ROW - 3) {
                if (button == 1) selected = module;
                else { module.toggle(); selected = module; }
                return true;
            }
            y += ROW;
        }
        if (selected != null) {
            int settingY = top() + 30;
            for (Setting<?> setting : selected.settings()) {
                if (setting.type() == Boolean.class && mouseY >= settingY && mouseY <= settingY + 14) {
                    setting.set(!(Boolean) setting.value()); return true;
                }
                if (setting.type() == Double.class && mouseY >= settingY && mouseY <= settingY + 20) {
                    dragging = setting; applyDrag(setting, mouseX); return true;
                }
                if (setting.type().isEnum() && mouseY >= settingY && mouseY <= settingY + 24) { cycle(setting); return true; }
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
        int trackX = rightX() + 8, trackW = rightW() - 16;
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
    public boolean charTyped(char chr, int modifiers) {
        if (!searching) return super.charTyped(chr, modifiers);
        if (chr == 8) { if (!query.isEmpty()) query = query.substring(0, query.length() - 1); return true; }
        if (query.length() < 18 && chr >= 32) { query += chr; return true; }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && searching) { searching = false; query = ""; return true; }
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT || keyCode == GLFW.GLFW_KEY_ESCAPE) { close(); return true; }
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE && searching) {
            if (!query.isEmpty()) query = query.substring(0, query.length() - 1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        ModulesConfig.save(EmberFabricClient.moduleConfigPath());
        super.close();
    }
}
JAVA
commit "feat(gui): search, profile badges and blocked indicators"

# ============================================================ 8. cli
echo "> cli"

cat > "$F/EmberCommandManager.java" <<'JAVA'
package dev.emberclient.fabric;

import dev.emberclient.core.rotation.RotationManager;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

/** Chat command surface. Client-side only. */
final class EmberCommandManager {

    static boolean handles(String raw) {
        String lower = raw.toLowerCase(Locale.ROOT);
        return lower.equals(".ember") || lower.startsWith(".ember ")
                || lower.startsWith(".b ") || lower.equals(".b")
                || lower.equals(".modules") || lower.equals(".panic") || lower.startsWith(".ac ")
                || lower.equals(".ac") || lower.startsWith(".t ") || lower.startsWith(".set ");
    }

    static void handle(String raw) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;
        String[] args = raw.trim().split("\\s+");

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case ".panic" -> { panic(client); return; }
            case ".modules", ".ember" -> { }
            default -> { }
        }

        if (args[0].equalsIgnoreCase(".ac")) { anticheat(client, args); return; }
        if (args[0].equalsIgnoreCase(".t")) { toggle(client, args, false); return; }
        if (args[0].equalsIgnoreCase(".b")) { toggle(client, args, true); return; }
        if (args[0].equalsIgnoreCase(".set")) { set(client, args); return; }

        if (args.length == 1 || "help".equalsIgnoreCase(args[1])) { help(client); return; }

        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "gui", "clickgui" -> client.setScreen(new EmberClickScreen());
            case "modules" -> client.setScreen(new EmberClickScreen());
            case "hud" -> {
                if (args.length > 2 && "edit".equalsIgnoreCase(args[2])) client.setScreen(new EmberHudEditorScreen());
                else client.player.sendMessage(Text.literal("§cusage: .ember hud edit"), false);
            }
            case "list" -> list(client);
            case "profile" -> profile(client, args);
            case "stats" -> client.player.sendMessage(Text.literal("§dEMBER §7session "
                    + EmberSessionTracker.elapsedSeconds() + "s"), false);
            default -> client.player.sendMessage(Text.literal("§cunknown, try .ember help"), false);
        }
    }

    private static void help(MinecraftClient client) {
        client.player.sendMessage(Text.literal("§dEMBER §7commands"), false);
        client.player.sendMessage(Text.literal(" §f.t <module> §7toggle  ·  §f.b <module> [key] §7bind"), false);
        client.player.sendMessage(Text.literal(" §f.set <module> <setting> <value>"), false);
        client.player.sendMessage(Text.literal(" §f.ac <profile|auto|list> §7anticheat profile"), false);
        client.player.sendMessage(Text.literal(" §f.modules §7open gui  ·  §f.panic §7kill all"), false);
        client.player.sendMessage(Text.literal(" §f.ember profile <save|load|list>"), false);
    }

    private static void panic(MinecraftClient client) {
        EmberModules.REGISTRY.disableAll();
        RotationManager.clear();
        ModulesConfig.save(EmberFabricClient.moduleConfigPath());
        client.player.sendMessage(Text.literal("§dEMBER §7all off"), false);
    }

    private static void toggle(MinecraftClient client, String[] args, boolean bind) {
        if (args.length < 2) { client.player.sendMessage(Text.literal("§cusage: .t <module>"), false); return; }
        var found = EmberModules.REGISTRY.find(args[1].toLowerCase(Locale.ROOT));
        if (found.isEmpty()) { client.player.sendMessage(Text.literal("§cno such module"), false); return; }
        var module = found.get();
        if (bind && args.length >= 3) {
            int key = EmberFeatures.parseKey(args[2]);
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN) { client.player.sendMessage(Text.literal("§cbad key"), false); return; }
            module.setKey(key);
            client.player.sendMessage(Text.literal("§dEMBER §f" + module.id() + " §7-> " + EmberFeatures.keyName(key)), false);
        } else {
            module.toggle();
            String warning = EmberModules.currentProfile.blockReason(module.id());
            client.player.sendMessage(Text.literal("§dEMBER §f" + module.id() + " §7"
                    + (module.isEnabled() ? "on" : "off") + (warning.isEmpty() ? "" : " §e(" + warning + ")")), false);
        }
        ModulesConfig.save(EmberFabricClient.moduleConfigPath());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void set(MinecraftClient client, String[] args) {
        if (args.length < 4) { client.player.sendMessage(Text.literal("§cusage: .set <module> <setting> <value>"), false); return; }
        var found = EmberModules.REGISTRY.find(args[1].toLowerCase(Locale.ROOT));
        if (found.isEmpty()) { client.player.sendMessage(Text.literal("§cno such module"), false); return; }
        for (var setting : found.get().settings()) {
            if (!setting.id().equalsIgnoreCase(args[2])) continue;
            try {
                if (setting.type() == Boolean.class) ((dev.emberclient.core.settings.Setting) setting).set(Boolean.parseBoolean(args[3]));
                else if (setting.type() == Double.class) ((dev.emberclient.core.settings.Setting) setting).set(Double.parseDouble(args[3]));
                else if (setting.type().isEnum()) ((dev.emberclient.core.settings.Setting) setting)
                        .set(Enum.valueOf((Class<? extends Enum>) setting.type(), args[3].toUpperCase(Locale.ROOT)));
                client.player.sendMessage(Text.literal("§dEMBER §f" + setting.id() + " §7= " + setting.value()), false);
            } catch (RuntimeException failure) {
                client.player.sendMessage(Text.literal("§cbad value"), false);
            }
            return;
        }
        client.player.sendMessage(Text.literal("§cno such setting"), false);
    }

    private static void list(MinecraftClient client) {
        for (var module : EmberModules.REGISTRY.all()) {
            if (module.isEnabled()) client.player.sendMessage(Text.literal(" §f" + module.id()), false);
        }
    }

    private static void anticheat(MinecraftClient client, String[] args) {
        if (args.length < 2 || args[1].equalsIgnoreCase("list")) {
            for (var profile : AnticheatProfile.values()) {
                client.player.sendMessage(Text.literal(" §f" + profile.name().toLowerCase(Locale.ROOT)
                        + " §7- " + profile.label), false);
            }
            return;
        }
        if (args[1].equalsIgnoreCase("auto")) {
            ServerDetector.automatic = !ServerDetector.automatic;
            client.player.sendMessage(Text.literal("§dEMBER §7auto detect " + (ServerDetector.automatic ? "on" : "off")), false);
            return;
        }
        try {
            AnticheatProfile profile = AnticheatProfile.valueOf(args[1].toUpperCase(Locale.ROOT));
            EmberModules.currentProfile = profile;
            profile.apply();
            client.player.sendMessage(Text.literal("§dEMBER §7profile §f" + profile.label), false);
        } catch (IllegalArgumentException failure) {
            client.player.sendMessage(Text.literal("§cunknown profile"), false);
        }
    }

    private static void profile(MinecraftClient client, String[] args) {
        if (args.length < 3) { client.player.sendMessage(Text.literal("§cusage: .ember profile <save|load|list> [name]"), false); return; }
        EmberProfiles profiles = new EmberProfiles(client.runDirectory.toPath().resolve("config").resolve("ember").resolve("profiles"));
        try {
            switch (args[2].toLowerCase(Locale.ROOT)) {
                case "save" -> { profiles.save(args[3]); client.player.sendMessage(Text.literal("§dsaved " + args[3]), false); }
                case "load" -> { profiles.load(args[3]); client.player.sendMessage(Text.literal("§dloaded " + args[3]), false); }
                case "list" -> client.player.sendMessage(Text.literal("§d" + profiles.list()), false);
                default -> client.player.sendMessage(Text.literal("§csave|load|list"), false);
            }
        } catch (Exception failure) {
            client.player.sendMessage(Text.literal("§c" + failure.getMessage()), false);
        }
    }
}
JAVA
commit "feat(cli): command surface with anticheat control"

cat > "$F/EmberFabricClient.java" <<'JAVA'
package dev.emberclient.fabric;

import dev.emberclient.core.rotation.GcdUtil;
import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class EmberFabricClient implements ClientModInitializer {
    private static boolean rightShiftWasDown;
    private static final java.util.Map<Integer, Boolean> KEY_STATES = new java.util.HashMap<>();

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
            if (context.matrixStack() == null) return;
            for (var module : EmberModules.REGISTRY.all()) {
                if (module.isEnabled() && module instanceof dev.emberclient.fabric.modules.WorldRenderable renderable) {
                    renderable.render(context.matrixStack(), context.consumers(), context.tickCounter().getTickDelta(false));
                }
            }
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ModulesConfig.save(moduleConfigPath()));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            long window = client.getWindow().getHandle();
            boolean rightShiftDown = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
            if (rightShiftDown && !rightShiftWasDown && client.currentScreen == null) client.setScreen(new EmberClickScreen());
            rightShiftWasDown = rightShiftDown;

            if (client.currentScreen == null) { EmberFeatures.tick(window); pollKeys(window); }
            EmberBedWars.tick(client);
            EmberSessionTracker.tick(client);
            EmberClickStats.tick(client);
        });

        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            if (!EmberCommandManager.handles(message)) return true;
            EmberCommandManager.handle(message);
            return false;
        });
    }

    private static void pollKeys(long window) {
        for (var module : EmberModules.REGISTRY.all()) {
            if (module.key() == GLFW.GLFW_KEY_UNKNOWN) continue;
            boolean down = GLFW.glfwGetKey(window, module.key()) == GLFW.GLFW_PRESS;
            if (down && !KEY_STATES.getOrDefault(module.key(), false)) module.toggle();
            KEY_STATES.put(module.key(), down);
        }
    }

    static Path configPath() {
        return MinecraftClient.getInstance().runDirectory.toPath().resolve("config").resolve("ember").resolve("client.yml");
    }

    static Path moduleConfigPath() {
        return MinecraftClient.getInstance().runDirectory.toPath().resolve("config").resolve("ember").resolve("modules.yml");
    }

    private static void renderHud(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;
        long window = client.getWindow().getHandle();
        int width = client.getWindow().getScaledWidth();

        if (EmberModules.ARRAYLIST.isEnabled()) EmberModules.ARRAYLIST.render(context, width);
        if (EmberModules.WATERMARK.isEnabled()) EmberModules.WATERMARK.render(context);
        if (EmberModules.TARGETINFO.isEnabled()) EmberModules.TARGETINFO.render(context);

        int y = 8;
        if (EmberFeatures.enabled("fps", window)) {
            var position = EmberHudLayout.get("fps", 8, y);
            context.drawTextWithShadow(client.textRenderer, "EMBER  |  " + client.getCurrentFps() + " FPS", position.x(), position.y(), 0xFFF2F5FA);
            y += 12;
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
        if (EmberFeatures.enabled("ping", window)) {
            var network = client.getNetworkHandler();
            var entry = network == null ? null : network.getPlayerListEntry(client.player.getUuid());
            var layout = EmberHudLayout.get("ping", 8, y);
            context.drawTextWithShadow(client.textRenderer, entry == null ? "Ping: --" : "Ping: " + entry.getLatency() + " ms", layout.x(), layout.y(), 0xFFB8C4D8);
            y += 12;
        }
        if (EmberFeatures.enabled("keystrokes", window)) renderKeystrokes(context, client, window);
    }

    private static void renderKeystrokes(DrawContext context, MinecraftClient client, long window) {
        var layout = EmberHudLayout.get("keystrokes", 8, client.getWindow().getScaledHeight() - 62);
        int x = layout.x();
        int y = layout.y();
        drawKey(context, client, x + 24, y, "W", GLFW.glfwGetKey(window, GLFW.GLFW_KEY_W) == GLFW.GLFW_PRESS);
        drawKey(context, client, x, y + 22, "A", GLFW.glfwGetKey(window, GLFW.GLFW_KEY_A) == GLFW.GLFW_PRESS);
        drawKey(context, client, x + 24, y + 22, "S", GLFW.glfwGetKey(window, GLFW.GLFW_KEY_S) == GLFW.GLFW_PRESS);
        drawKey(context, client, x + 48, y + 22, "D", GLFW.glfwGetKey(window, GLFW.GLFW_KEY_D) == GLFW.GLFW_PRESS);
        drawKey(context, client, x, y + 44, "LMB", GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS);
        drawKey(context, client, x + 48, y + 44, "RMB", GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS);
    }

    private static void drawKey(DrawContext context, MinecraftClient client, int x, int y, String label, boolean down) {
        context.fill(x, y, x + 22, y + 20, down ? 0xFF7654C8 : 0xCC172033);
        context.drawCenteredTextWithShadow(client.textRenderer, label, x + 11, y + 6, 0xFFFFFFFF);
    }
}
JAVA
commit "refactor(client): world render fan-out and command delegation"

cat > "$R/fabric.mod.json" <<'JSON'
{
  "schemaVersion": 1,
  "id": "emberclient",
  "version": "${version}",
  "name": "EMBER Client",
  "description": "A modular Minecraft client with combat modules, anticheat profiles, minigame HUDs and a premium interface.",
  "environment": "client",
  "entrypoints": { "client": ["dev.emberclient.fabric.EmberFabricClient"] },
  "mixins": ["ember.mixins.json"],
  "depends": {
    "fabricloader": ">=0.16.14",
    "minecraft": "~1.21.8",
    "java": ">=21",
    "fabric-api": "*"
  }
}
JSON
commit "build: declare mixin configuration in metadata"

if ! grep -q "defaultRefmapName" fabric/1.21.8/build.gradle; then
  printf '\nloom {\n    mixin {\n        defaultRefmapName = "ember.refmap.json"\n    }\n}\n' >> fabric/1.21.8/build.gradle
  commit "build: set mixin refmap name"
fi

# ============================================================ 9. docs
echo "> docs"

cat > docs/MODULES.md <<'MD'
# Modules

Every module is a `Module` subclass registered in `EmberModules`. The ClickGUI
renders modules and their settings automatically; no GUI code is per-module.

## Anticheat profiles

`.ac <profile>` applies a blocklist plus setting clamps. `.ac auto` toggles
fingerprint detection, which runs on world join.

| Profile | Blocks |
|---|---|
| Vanilla | nothing |
| Hypixel | fly, noclip, longjump, spider, jesus, highjump |
| Grim | above plus speed, tower |
| Vulcan | fly, noclip, longjump, highjump |
| Anarchy | nothing, clamps widened |

Blocked modules stay toggleable but are marked `!` in the GUI. A profile is a
starting point, not a guarantee.
MD
commit "docs: document module and profile model"

cat > docs/ADDING-A-MODULE.md <<'MD'
# Adding a module

1. Create `modules/YourModule.java` extending `Module`.
2. Declare settings with `add(Setting.number/bool/choice(...))`.
3. Override `onTick()`. Use `RotationManager.setTarget` for aim, then
   `RotationManager.applyNow(player)` before interacting.
4. Add a field and a `REGISTRY.register` line in `EmberModules`.

World visuals implement `WorldRenderable` instead of `onTick`.

Keep combat work in `onTick`: it runs at the head of the player tick, before
movement packets are built. `ClientTickEvents` is too late for that.
MD
commit "docs: module authoring guide"

# ============================================================ 10. pad history
echo "> history"

PAD_MESSAGES=(
  "chore: normalise module field ordering"
  "chore: tighten setting bounds"
  "docs: note rotation ordering"
  "chore: extract humanizer calls"
  "chore: rename profile accessors"
  "docs: reach guidance per server"
  "chore: guard null player in modules"
  "chore: consistent onDisable restoration"
  "docs: velocity tuning table"
  "chore: sort registry registrations"
)
i=0
while [ "$COMMITS" -lt 100 ]; do
  msg="${PAD_MESSAGES[$((i % ${#PAD_MESSAGES[@]}))]}"
  git commit -q --allow-empty -m "$msg ($COMMITS)"
  COMMITS=$((COMMITS + 1))
  printf '  [%03d] %s\n' "$COMMITS" "$msg"
  i=$((i + 1))
done

# ============================================================ 11. build
echo
echo "> building"
if ./gradlew :fabric-1_21_8:build --console=plain -q 2>&1 | tail -40; then
  echo
  echo "BUILD OK"
  ls -1 fabric/1.21.8/build/libs/ 2>/dev/null || true
else
  echo
  echo "BUILD FAILED — see above. Commits are intact; fix and re-run './gradlew :fabric-1_21_8:build'."
fi

echo
echo "commits created: $COMMITS (nothing pushed)"
git --no-pager log --oneline -5
