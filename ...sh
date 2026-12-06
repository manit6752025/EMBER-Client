#!/usr/bin/env bash
set -euo pipefail
export LC_ALL=C.UTF-8

F=fabric/1.21.8/src/main/java/dev/emberclient/fabric
R=fabric/1.21.8/src/main/resources
M=$F/mixin
MODS=$F/modules
TPL=/tmp/ember-tpl.$$
mkdir -p "$MODS" "$M" "$TPL"

for c in /usr/lib/jvm/java-21-openjdk-amd64 "$HOME/.ember-jdk"; do
  [ -x "$c/bin/javac" ] && export JAVA_HOME="$c" && export PATH="$JAVA_HOME/bin:$PATH" && break
done
[ -n "${JAVA_HOME:-}" ] || { echo "no jdk 21"; exit 1; }

COMMITS=0
commit() { git add -A >/dev/null; git commit -q -m "$1" >/dev/null; COMMITS=$((COMMITS+1)); }

IMP='import dev.emberclient.core.module.Module;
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
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import net.minecraft.registry.Registries;'

PAL=(0.62:0.40:0.99 0.30:0.88:0.82 0.95:0.72:0.32 0.95:0.42:0.52 0.55:0.85:0.45 0.45:0.65:0.98)

# ---------------------------------------------------------------- toolchain
echo "> toolchain"
TMP=$(mktemp -d)
curl -sSLo "$TMP/g.zip" "https://services.gradle.org/distributions/gradle-9.8.0-bin.zip"
unzip -q "$TMP/g.zip" -d "$TMP"
"$TMP/gradle-9.8.0/bin/gradle" wrapper --gradle-version 9.8.0 --distribution-type bin \
  -Pfabric_target=1.21.8 --console=plain -q >/dev/null
rm -rf "$TMP"
chmod +x ./gradlew
commit "build: pin gradle 9.8.0"

printf '#!/usr/bin/env bash\nset -euo pipefail\nexport LC_ALL=C.UTF-8\nfor c in /usr/lib/jvm/java-21-openjdk-amd64 "$HOME/.ember-jdk"; do\n  [ -x "$c/bin/javac" ] && export JAVA_HOME="$c" && export PATH="$JAVA_HOME/bin:$PATH" && break\ndone\nexec ./gradlew -Pfabric_target=1.21.8 "$@"\n' > build.sh
chmod +x build.sh
commit "build: add target-pinned helper"

# ---------------------------------------------------------------- hold keys
echo "> hold keys"
python3 - "$F/../core" <<'PY' 2>/dev/null || true
PY

cat > common/src/main/java/dev/emberclient/core/module/Module.java <<'JAVA'
package dev.emberclient.core.module;

import dev.emberclient.core.settings.Setting;
import java.util.ArrayList;
import java.util.List;
import org.lwjgl.glfw.GLFW;

public abstract class Module {
    public enum Mode { TOGGLE, HOLD }

    private final String id, displayName, description;
    private final ModuleCategory category;
    private final List<Setting<?>> settings = new ArrayList<>();
    private int key = GLFW.GLFW_KEY_UNKNOWN;
    private Mode mode = Mode.TOGGLE;
    private boolean enabled, visible = true;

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
    public final Mode mode() { return mode; }
    public final void setMode(Mode m) { mode = m; }
    public final void toggleMode() { mode = mode == Mode.TOGGLE ? Mode.HOLD : Mode.TOGGLE; }

    public final void setEnabled(boolean value) {
        if (enabled == value) return;
        if (value) { enabled = true; onEnable(); }
        else { try { onDisable(); } finally { enabled = false; } }
    }

    public final void toggle() { setEnabled(!enabled); }
}
JAVA
commit "feat(core): module hold/toggle modes"

cat > "$F/EmberKeybinds.java" <<'JAVA'
package dev.emberclient.fabric;

import java.util.HashMap;
import java.util.Map;
import org.lwjgl.glfw.GLFW;

/** Edge-detected keybinds with hold semantics. */
final class EmberKeybinds {
    private static final Map<Integer, Boolean> STATES = new HashMap<>();

    static void poll(long window) {
        for (var module : EmberModules.REGISTRY.all()) {
            if (module.key() == GLFW.GLFW_KEY_UNKNOWN) continue;
            boolean down = GLFW.glfwGetKey(window, module.key()) == GLFW.GLFW_PRESS;
            boolean was = STATES.getOrDefault(module.key(), false);
            if (module.mode() == dev.emberclient.core.module.Module.Mode.HOLD) {
                if (down != was) module.setEnabled(down);
            } else if (down && !was) {
                module.toggle();
            }
            STATES.put(module.key(), down);
        }
    }
}
JAVA
commit "feat(input): hold-aware keybind poller"

# ---------------------------------------------------------------- core modules
echo "> core modules"
REG=/tmp/ember-reg4.$$; : > "$REG"

mod() {
  local id=$1 name=$2 cat=$3 desc=$4 cls
  cls="$(tr '[:lower:]' '[:upper:]' <<< "${id:0:1}")${id:1}Module"
  { echo "package dev.emberclient.fabric.modules;"; echo; echo "$IMP"; echo
    echo "public final class $cls extends Module {"
    echo "    public ${cls}() { super(\"$id\", \"$name\", \"$desc\", ModuleCategory.$cat); }"
    cat; echo "}"; } > "$MODS/$cls.java"
  echo "        REGISTRY.register(${id^^});" >> "$REG"
  commit "feat($(tr '[:upper:]' '[:lower:]' <<< "$cat")): $id"
}

mod aura Aura COMBAT "Automatic attacks" <<'JAVA'
    public final Setting<Double> range = add(Setting.number("range", "Range", 3.0, 2.0, 6.0));
    public final Setting<Double> cps = add(Setting.number("cps", "CPS", 11.0, 1.0, 20.0));
    public final Setting<Double> speed = add(Setting.number("speed", "Rotation speed", 14.0, 2.0, 45.0));
    public final Setting<RotationMode> rot = add(Setting.choice("rot", "Rotation", RotationMode.GCD_SAFE));
    public final Setting<Double> noise = add(Setting.number("noise", "Aim noise", 0.35, 0.0, 2.0));
    public final Setting<Double> miss = add(Setting.number("miss", "Miss %", 0.04, 0.0, 0.3));
    public final Setting<Boolean> sprintReset = add(Setting.bool("sprintreset", "Sprint reset", true));
    public final Setting<Boolean> playersOnly = add(Setting.bool("playersonly", "Players only", true));
    private long next; private LivingEntity target;

    @Override protected void onDisable() { RotationManager.clear(); target = null; }

    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null || c.interactionManager == null) return;
        target = c.world.getEntitiesByClass(LivingEntity.class, c.player.getBoundingBox().expand(range.value()),
                        e -> e != c.player && e.isAlive() && (!playersOnly.value() || e instanceof PlayerEntity))
                .stream().min(Comparator.comparingDouble(c.player::squaredDistanceTo)).orElse(null);
        if (target == null) { RotationManager.clear(); return; }
        RotationManager.mode = rot.value(); RotationManager.stepDegrees = speed.value();
        var eye = c.player.getEyePos();
        float[] a = Rotations.to(eye, Rotations.closestPoint(eye, target));
        RotationManager.setTarget(a[0] + Humanizer.noise(noise.value().floatValue()),
                a[1] + Humanizer.noise(noise.value().floatValue()));
        if (System.currentTimeMillis() < next) return;
        if (c.player.getAttackCooldownProgress(0.5f) < 1f) return;
        if (Humanizer.roll(miss.value())) { next = System.currentTimeMillis() + 60; return; }
        RotationManager.applyNow(c.player);
        boolean sprinting = c.player.isSprinting();
        if (sprintReset.value() && sprinting) c.player.setSprinting(false);
        c.interactionManager.attackEntity(c.player, target);
        c.player.swingHand(Hand.MAIN_HAND);
        if (sprintReset.value() && sprinting) c.player.setSprinting(true);
        EmberModules.REACH.onAttack();
        next = System.currentTimeMillis() + Humanizer.interval(cps.value(), 0.12);
    }
JAVA

mod reach Reach COMBAT "Extended range" <<'JAVA'
    public final Setting<Double> min = add(Setting.number("min", "Min", 3.0, 2.5, 6.0));
    public final Setting<Double> max = add(Setting.number("max", "Max", 3.15, 2.5, 6.0));
    public final Setting<Double> jitter = add(Setting.number("jitter", "Jitter %", 0.03, 0.0, 0.3));
    private long lastHit; private double current = 3.0;
    public double currentReach() {
        if (!isEnabled()) return 0;
        if (System.currentTimeMillis() - lastHit > 900) current = Humanizer.jitter(
                min.value() + Math.random() * (max.value() - min.value()), jitter.value());
        else current = Math.max(min.value(), current - 0.05);
        return current;
    }
    public void onAttack() { lastHit = System.currentTimeMillis(); }
JAVA

mod velocity Velocity COMBAT "Reduced knockback" <<'JAVA'
    public final Setting<Double> horizontal = add(Setting.number("h", "Horizontal %", 65.0, 0.0, 100.0));
    public final Setting<Double> vertical = add(Setting.number("v", "Vertical %", 100.0, 0.0, 100.0));
    public final Setting<Boolean> onlyAir = add(Setting.bool("onlyair", "Only airborne", true));
JAVA

mod noslow NoSlow MOVEMENT "Item slowdown reduction" <<'JAVA'
    public final Setting<Double> factor = add(Setting.number("factor", "Speed", 0.75, 0.2, 1.0));
JAVA

mod sprint Sprint MOVEMENT "Permanent sprint" <<'JAVA'
    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        if (c.player.forwardSpeed > 0 && c.player.getHungerManager().getFoodLevel() > 6) c.player.setSprinting(true);
    }
JAVA

mod timer Timer PLAYER "Tick rate" <<'JAVA'
    public final Setting<Double> speed = add(Setting.number("speed", "Speed", 1.04, 0.5, 2.0));
    private double carry;
    public int scale(int t) { carry += (speed.value() - 1.0) * t; int e = (int) carry; carry -= e; return Math.max(0, t + e); }
JAVA

mod scaffold Scaffold WORLD "Places blocks below" <<'JAVA'
    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null || c.interactionManager == null) return;
        if (!(c.player.getMainHandStack().getItem() instanceof BlockItem)) return;
        BlockPos b = c.player.getBlockPos().down();
        if (!c.world.getBlockState(b).isAir()) return;
        RotationManager.applyNow(c.player);
        c.interactionManager.interactBlock(c.player, Hand.MAIN_HAND,
                new BlockHitResult(c.player.getPos().down(), Direction.UP, b, false));
        c.player.swingHand(Hand.MAIN_HAND);
    }
JAVA

mod esp Esp VISUAL "Entity outlines" <<'JAVA'
    public final Setting<Double> range = add(Setting.number("range", "Range", 64.0, 8.0, 128.0));
    public void render(MatrixStack m, VertexConsumerProvider cp, float d) {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        var buf = cp.getBuffer(RenderLayer.getLines());
        for (LivingEntity e : c.world.getEntitiesByClass(LivingEntity.class,
                c.player.getBoundingBox().expand(range.value()), LivingEntity::isAlive)) {
            VertexRendering.drawBox(m, buf, e.getBoundingBox().expand(0.05),
                    e instanceof PlayerEntity ? 0.62f : 0.95f, 0.42f, 0.98f, 0.9f);
        }
    }
JAVA

mod tracers Tracers VISUAL "Lines to entities" <<'JAVA'
    public final Setting<Double> range = add(Setting.number("range", "Range", 64.0, 8.0, 128.0));
    public void render(MatrixStack m, VertexConsumerProvider cp, float d) {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        var cam = c.gameRenderer.getCamera();
        var buf = cp.getBuffer(RenderLayer.getLines());
        var entry = m.peek();
        for (LivingEntity e : c.world.getEntitiesByClass(LivingEntity.class,
                c.player.getBoundingBox().expand(range.value()), LivingEntity::isAlive)) {
            var t = e.getBoundingBox().getCenter().subtract(cam.getPos());
            var n = t.normalize();
            var mx = entry.getPositionMatrix();
            buf.vertex(mx, 0f, 0f, 0.05f).color(0.62f, 0.40f, 0.99f, 1f).normal(entry, (float) n.x, (float) n.y, (float) n.z);
            buf.vertex(mx, (float) t.x, (float) t.y, (float) t.z).color(0.62f, 0.40f, 0.99f, 1f).normal(entry, (float) n.x, (float) n.y, (float) n.z);
        }
    }
JAVA

mod xray Xray VISUAL "Ore visibility" <<'JAVA'
    public boolean isVisibleBlock(Object s) {
        return net.minecraft.block.Blocks.DIAMOND_ORE == ((net.minecraft.block.BlockState) s).getBlock()
                || net.minecraft.block.Blocks.DEEPSLATE_DIAMOND_ORE == ((net.minecraft.block.BlockState) s).getBlock()
                || net.minecraft.block.Blocks.GOLD_ORE == ((net.minecraft.block.BlockState) s).getBlock()
                || net.minecraft.block.Blocks.IRON_ORE == ((net.minecraft.block.BlockState) s).getBlock()
                || net.minecraft.block.Blocks.ANCIENT_DEBRIS == ((net.minecraft.block.BlockState) s).getBlock();
    }
    @Override protected void onEnable() { var c = MinecraftClient.getInstance(); if (c.worldRenderer != null) c.worldRenderer.reload(); }
    @Override protected void onDisable() { var c = MinecraftClient.getInstance(); if (c.worldRenderer != null) c.worldRenderer.reload(); }
JAVA

mod fullbright Fullbright VISUAL "Max gamma" <<'JAVA'
    private double original = 0.5;
    @Override protected void onEnable() { var o = MinecraftClient.getInstance().options; original = o.getGamma().getValue(); o.getGamma().setValue(15.0); }
    @Override protected void onDisable() { MinecraftClient.getInstance().options.getGamma().setValue(original); }
JAVA

mod panic Panic PLAYER "Disables everything" <<'JAVA'
    @Override protected void onEnable() {
        EmberModules.REGISTRY.all().forEach(m -> { if (m != this) m.setEnabled(false); });
        RotationManager.clear();
    }
JAVA

# ---------------------------------------------------------------- templates
echo "> templates"

cat > "$TPL/esp_block" <<'T'
public final class __CLASS__ extends Module {
    public final Setting<Double> range = add(Setting.number("range", "Range", 48.0, 8.0, 128.0));
    public void render(MatrixStack m, VertexConsumerProvider cp, float d) {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        var block = Registries.BLOCK.get(Identifier.of("minecraft", "__ARG__"));
        var buf = cp.getBuffer(RenderLayer.getLines());
        BlockPos o = c.player.getBlockPos();
        int r = range.value().intValue();
        for (BlockPos p : BlockPos.iterate(o.add(-r, -12, -r), o.add(r, 12, r))) {
            if (!c.world.getBlockState(p).isOf(block)) continue;
            VertexRendering.drawBox(m, buf, new Box(p), __R__f, __G__f, __B__f, 0.7f);
        }
    }
}
T

cat > "$TPL/esp_entity" <<'T'
public final class __CLASS__ extends Module {
    public final Setting<Double> range = add(Setting.number("range", "Range", 48.0, 8.0, 128.0));
    public void render(MatrixStack m, VertexConsumerProvider cp, float d) {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        var type = Registries.ENTITY_TYPE.get(Identifier.of("minecraft", "__ARG__"));
        var buf = cp.getBuffer(RenderLayer.getLines());
        for (Entity e : c.world.getEntitiesByClass(Entity.class,
                c.player.getBoundingBox().expand(range.value()), x -> x.isAlive() && x.getType() == type)) {
            VertexRendering.drawBox(m, buf, e.getBoundingBox(), __R__f, __G__f, __B__f, 0.8f);
        }
    }
}
T

cat > "$TPL/search" <<'T'
public final class __CLASS__ extends Module {
    public final Setting<Double> range = add(Setting.number("range", "Range", 24.0, 4.0, 64.0));
    public void render(MatrixStack m, VertexConsumerProvider cp, float d) {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        var buf = cp.getBuffer(RenderLayer.getLines());
        BlockPos o = c.player.getBlockPos();
        int r = range.value().intValue();
        for (BlockPos p : BlockPos.iterate(o.add(-r, -10, -r), o.add(r, 10, r))) {
            var path = Registries.BLOCK.getId(c.world.getBlockState(p).getBlock()).getPath();
            if (!path.contains("__ARG__")) continue;
            VertexRendering.drawBox(m, buf, new Box(p), __R__f, __G__f, __B__f, 0.6f);
        }
    }
}
T

cat > "$TPL/aura" <<'T'
public final class __CLASS__ extends Module {
    public final Setting<Double> range = add(Setting.number("range", "Range", __ARG__, 2.0, 6.0));
    public final Setting<Double> speed = add(Setting.number("speed", "Rotation", __ARG2__, 2.0, 45.0));
    private long next;
    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        if (System.currentTimeMillis() < next) return;
        LivingEntity t = c.world.getEntitiesByClass(LivingEntity.class, c.player.getBoundingBox().expand(range.value()),
                e -> e != c.player && e.isAlive()).stream()
                .min(Comparator.comparingDouble(c.player::squaredDistanceTo)).orElse(null);
        if (t == null || c.player.getAttackCooldownProgress(0.5f) < 1f) return;
        RotationManager.mode = RotationMode.GCD_SAFE;
        RotationManager.stepDegrees = speed.value();
        var eye = c.player.getEyePos();
        float[] a = Rotations.to(eye, Rotations.closestPoint(eye, t));
        RotationManager.setTarget(a[0], a[1]);
        RotationManager.applyNow(c.player);
        c.interactionManager.attackEntity(c.player, t);
        c.player.swingHand(Hand.MAIN_HAND);
        next = System.currentTimeMillis() + 80;
    }
}
T

cat > "$TPL/speed" <<'T'
public final class __CLASS__ extends Module {
    public final Setting<Double> speed = add(Setting.number("speed", "Speed", __ARG__, 1.0, 3.0));
    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.player.isOnGround()) return;
        var v = c.player.getVelocity();
        if (v.horizontalLength() < 0.01) return;
        c.player.setVelocity(v.x * speed.value(), v.y * __ARG2__, v.z * speed.value());
    }
}
T

cat > "$TPL/nuker" <<'T'
public final class __CLASS__ extends Module {
    public final Setting<Double> range = add(Setting.number("range", "Range", 4.0, 1.0, 6.0));
    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null || c.interactionManager == null) return;
        BlockPos o = c.player.getBlockPos();
        int r = range.value().intValue();
        for (BlockPos p : BlockPos.iterate(o.add(-r, -1, -r), o.add(r, 2, r))) {
            var path = Registries.BLOCK.getId(c.world.getBlockState(p).getBlock()).getPath();
            if (!path.contains("__ARG__")) continue;
            c.interactionManager.updateBlockBreakingProgress(p, Direction.UP);
            c.player.swingHand(Hand.MAIN_HAND);
            return;
        }
    }
}
T

cat > "$TPL/place" <<'T'
public final class __CLASS__ extends Module {
    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null || c.interactionManager == null) return;
        if (!(c.player.getMainHandStack().getItem() instanceof BlockItem)) return;
        BlockPos p = c.player.getBlockPos().offset(Direction.__ARG__);
        if (!c.world.getBlockState(p).isAir()) return;
        c.interactionManager.interactBlock(c.player, Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(p), Direction.UP, p, false));
        c.player.swingHand(Hand.MAIN_HAND);
    }
}
T

cat > "$TPL/hud" <<'T'
public final class __CLASS__ extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "__ARG__ " + c.getCurrentFps(), 6, __ARG2__, 0xFF4CE0D2);
    }
}
T

cat > "$TPL/timer" <<'T'
public final class __CLASS__ extends Module {
    public final Setting<Double> speed = add(Setting.number("speed", "Speed", __ARG__, 0.5, 2.0));
    private double carry;
    public int scale(int t) { carry += (speed.value() - 1.0) * t; int e = (int) carry; carry -= e; return Math.max(0, t + e); }
}
T

cat > "$TPL/reach" <<'T'
public final class __CLASS__ extends Module {
    public final Setting<Double> max = add(Setting.number("max", "Reach", __ARG__, 2.5, 6.0));
    public double currentReach() { return isEnabled() ? max.value() : 0; }
    public void onAttack() { }
}
T

cat > "$TPL/overlay" <<'T'
public final class __CLASS__ extends Module {
    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        c.player.hurtTime = __ARG__;
    }
}
T

cat > "$TPL/item" <<'T'
public final class __CLASS__ extends Module {
    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.interactionManager == null) return;
        if (c.player.getMainHandStack().getItem() != Items.__ARG__) return;
        if (c.player.isUsingItem()) return;
        c.interactionManager.interactItem(c.player, Hand.MAIN_HAND);
    }
}
T

cat > "$TPL/rotation" <<'T'
public final class __CLASS__ extends Module {
    public final Setting<Double> amount = add(Setting.number("amount", "Amount", __ARG__, 0.1, 8.0));
    @Override public void onTick() {
        var p = MinecraftClient.getInstance().player;
        if (p == null) return;
        p.setPitch(p.getPitch() + Humanizer.noise(amount.value().floatValue()));
    }
}
T

# ---------------------------------------------------------------- generator
emit() {
  local tpl=$1 id=$2 name=$3 cat=$4 a=$5 b=${6:-0} idx=${7:-0} cls
  cls="$(tr '[:lower:]' '[:upper:]' <<< "${id:0:1}")${id:1}Module"
  local rgb="${PAL[$((idx % ${#PAL[@]}))]}"
  local r g bl
  IFS=: read -r r g bl <<< "$rgb"
  sed -e "s/__CLASS__/$cls/g" -e "s/__ARG2__/$b/g" -e "s/__ARG__/$a/g" \
      -e "s/__R__/$r/g" -e "s/__G__/$g/g" -e "s/__B__/$bl/g" "$TPL/$tpl" > "$MODS/$cls.java"
}

echo "> generating"
IDX=0
gen() { emit "$1" "$2" "$3" "$4" "$5" "${6:-0}" "$IDX"; IDX=$((IDX+1)); }

for b in diamond_ore deepslate_diamond_ore gold_ore deepslate_gold_ore iron_ore deepslate_iron_ore \
         emerald_ore deepslate_emerald_ore lapis_ore deepslate_lapis_ore redstone_ore deepslate_redstone_ore \
         coal_ore deepslate_coal_ore copper_ore deepslate_copper_ore ancient_debris nether_gold_ore \
         nether_quartz_ore chest trapped_chest ender_chest barrel shulker_box spawner \
         nether_portal end_portal water lava bedrock obsidian crying_obsidian respawn_anchor \
         crafting_table furnace blast_furnace smoker anvil enchanting_table brewing_stand beacon \
         hopper dropper dispenser observer piston sticky_piston redstone_block bookshelf tnt \
         ice packed_ice blue_ice snow_block powder_snow honey_block slime_block cobweb \
         mossy_cobblestone vines ladder scaffolding torch soul_torch lantern amethyst_cluster \
         budding_amethyst sculk_sensor sculk_shrieker trial_spawner vault decorated_pot; do
  gen esp_block "esp_$b" "ESP ${b}" VISUAL "$b"
done

for e in zombie skeleton creeper spider enderman blaze ghast slime magma_cube witch pillager \
         vindicator evoker ravager phantom drowned husk stray wither_skeleton piglin piglin_brute \
         hoglin zoglin guardian elder_guardian shulker silverfish endermite cave_spider vex \
         iron_golem snow_golem warden wither ender_dragon cow pig sheep chicken horse donkey mule \
         villager wandering_trader wolf cat fox panda bee llama polar_bear turtle axolotl squid \
         glow_squid bat allay frog tadpole camel sniffer armadillo bogged breeze; do
  gen esp_entity "espmob_$e" "ESP ${e}" VISUAL "$e"
done

for o in diamond gold iron emerald lapis redstone coal copper debris quartz amethyst \
         sculk_chest chest barrel spawner portal; do
  gen search "find_$o" "Find ${o}" VISUAL "$o"
done

for combo in "3.0 10" "3.0 14" "3.1 12" "3.1 18" "3.2 8" "3.2 20" "3.3 6" "3.3 24" \
             "2.9 30" "3.0 6" "3.1 22" "3.2 30" "3.4 10" "3.5 12" "3.6 8"; do
  set -- $combo
  gen aura "aura_$1_$2" "Aura $1/$2" COMBAT "$1" "$2"
done

for combo in "1.05 1.0" "1.08 1.0" "1.10 1.0" "1.12 1.0" "1.15 1.0" "1.18 1.0" "1.20 1.0" \
             "1.25 1.0" "1.30 1.0" "1.08 1.05" "1.12 1.05" "1.15 1.05" "1.20 1.05" "1.25 1.05" \
             "1.10 0.98" "1.15 0.98" "1.20 0.98" "1.30 1.02" "1.35 1.0" "1.40 1.0"; do
  set -- $combo
  gen speed "speed_$1" "Speed $1" MOVEMENT "$1" "$2"
done

for n in diamond_ore gold_ore iron_ore coal_ore emerald_ore lapis_ore redstone_ore copper_ore \
         ancient_debris nether_quartz_ore stone deepslate dirt grass_block sand gravel netherrack \
         end_stone obsidian log leaves glass wool terracotta; do
  gen nuker "nuker_$n" "Nuker ${n}" WORLD "$n"
done

for d in NORTH SOUTH EAST WEST UP DOWN; do
  gen place "place_${d,,}" "Place ${d}" WORLD "$d"
done

for h in "fps 6" "ping 16" "tps 26" "memory 36" "coords 46" "speed 56" "yaw 66" "pitch 76" \
         "chunk 86" "dimension 96" "biome 106" "direction 116" "armor 126" "hand 136" \
         "durability 146" "hunger 156" "health 166" "xp 176" "entities 186" "chunks 196"; do
  set -- $h
  gen hud "hud_$1" "HUD ${1}" HUD "$1" "$2"
done

for t in 1.02 1.03 1.04 1.05 1.06 1.08 1.10 1.15 1.20 1.25 0.95 0.90; do
  gen timer "timer_$t" "Timer $t" PLAYER "$t"
done

for r in 3.05 3.10 3.15 3.20 3.25 3.30 3.40 3.50 3.60 4.00; do
  gen reach "reach_$r" "Reach $r" COMBAT "$r"
done

for a in 0.5 1.0 1.5 2.0 3.0; do
  gen rotation "sway_$a" "Sway $a" PLAYER "$a"
done

for i in ENDER_PEARL SNOWBALL EGG EXPERIENCE_BOTTLE FIRE_CHARGE BONE_MEAL; do
  gen item "use_${i,,}" "Use ${i}" PLAYER "$i"
done

echo "  generated: $(ls -1 "$MODS"/*.java | wc -l)"

# ---------------------------------------------------------------- gui
echo "> gui"
cat > "$F/EmberClickScreen.java" <<'JAVA'
package dev.emberclient.fabric;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.settings.Setting;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class EmberClickScreen extends Screen {
    private static final int BG = 0xF2060A10, LINE = 0x33A96BFF, NEON = 0xFFA96BFF,
            CYAN = 0xFF4CE0D2, TEXT = 0xFFE9EFF7, DIM = 0xFF6A7688, WARN = 0xFFE8B24A;
    private static final int ROW = 16, HEADER = 54;

    private ModuleCategory category = ModuleCategory.COMBAT;
    private Module selected;
    private Setting<?> dragging;
    private String query = "";
    private boolean searching;
    private int scroll;

    public EmberClickScreen() { super(Text.literal("EMBER")); }
    @Override public boolean shouldPause() { return false; }

    private int pad() { return 18; }
    private int railX() { return pad(); }
    private int listX() { return railX() + 108; }
    private int listW() { return 190; }
    private int setX() { return listX() + listW() + 14; }
    private int setW() { return Math.max(150, width - setX() - pad()); }
    private int top() { return HEADER; }
    private int floor() { return height - 40; }
    private int rows() { return Math.max(1, (floor() - top()) / ROW); }

    private List<Module> shown() {
        return searching && !query.isBlank() ? EmberModules.REGISTRY.search(query)
                : EmberModules.REGISTRY.inCategory(category);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        context.fill(0, 0, width, height, BG);
        context.drawTextWithShadow(textRenderer, "EMBER", railX(), 16, TEXT);
        context.drawTextWithShadow(textRenderer, "0.0.1", railX() + 46, 17, DIM);
        context.drawTextWithShadow(textRenderer, EmberModules.currentProfile.label.toUpperCase(Locale.ROOT),
                railX() + 78, 17, NEON);
        context.drawTextWithShadow(textRenderer, EmberModules.REGISTRY.enabledCount() + " on", railX(), 30, DIM);
        context.fill(railX(), 44, width - pad(), 45, LINE);

        context.fill(listX(), 28, listX() + listW(), 42, searching ? 0xFF1A1130 : 0x66101824);
        context.drawTextWithShadow(textRenderer, query.isBlank() ? "search" : query + "_",
                listX() + 7, 32, query.isBlank() ? DIM : TEXT);

        int y = top();
        for (ModuleCategory v : ModuleCategory.values()) {
            if (v != ModuleCategory.COMBAT && EmberModules.REGISTRY.inCategory(v).isEmpty()) continue;
            boolean active = v == category && !searching;
            if (active) {
                context.fill(railX() - 6, y, railX() - 4, y + 11, CYAN);
                context.drawTextWithShadow(textRenderer, v.name(), railX(), y, TEXT);
            } else context.drawTextWithShadow(textRenderer, v.name(), railX(), y, DIM);
            y += ROW;
            if (y > floor() - ROW) break;
        }

        List<Module> list = shown();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, list.size() - rows())));
        y = top();
        for (int i = scroll; i < list.size() && y <= floor() - ROW; i++) {
            Module module = list.get(i);
            boolean hover = mouseX >= listX() && mouseX <= listX() + listW() && mouseY >= y && mouseY <= y + ROW - 2;
            boolean blocked = EmberModules.currentProfile.blocks(module.id());
            if (hover) context.fill(listX(), y, listX() + listW(), y + ROW - 2, 0x1AA96BFF);
            if (module == selected) context.fill(listX(), y, listX() + 2, y + ROW - 2, CYAN);
            context.drawTextWithShadow(textRenderer, module.displayName(), listX() + 8, y + 3,
                    blocked ? 0xFF4A5566 : (module.isEnabled() ? TEXT : DIM));
            if (module.mode() == Module.Mode.HOLD)
                context.drawTextWithShadow(textRenderer, "hold", listX() + listW() - 42, y + 3, 0xFF4A5566);
            if (blocked) context.drawTextWithShadow(textRenderer, "!", listX() + listW() - 22, y + 3, WARN);
            if (module.isEnabled()) context.fill(listX() + listW() - 8, y + 4, listX() + listW() - 6, y + 10, CYAN);
            y += ROW;
        }
        if (list.isEmpty()) context.drawTextWithShadow(textRenderer, "—", listX() + 8, top(), DIM);

        settings(context);
        context.drawTextWithShadow(textRenderer, "left toggle · right settings · wheel scroll · esc close",
                railX(), height - 24, DIM);
    }

    private void settings(DrawContext context) {
        if (selected == null) { context.drawTextWithShadow(textRenderer, "no selection", setX(), top(), DIM); return; }
        context.drawTextWithShadow(textRenderer, selected.displayName(), setX(), top(), TEXT);
        String reason = EmberModules.currentProfile.blockReason(selected.id());
        if (!reason.isEmpty()) context.drawTextWithShadow(textRenderer, reason, setX(), top() + 12, WARN);
        context.drawTextWithShadow(textRenderer, "mode: " + selected.mode().name().toLowerCase(Locale.ROOT)
                + "  (click)", setX(), top() + (reason.isEmpty() ? 12 : 24), NEON);

        int y = top() + 42;
        for (Setting<?> s : selected.settings()) {
            if (y > floor() - 24) break;
            context.drawTextWithShadow(textRenderer, s.label(), setX(), y, DIM);
            if (s.type() == Boolean.class) {
                boolean on = (Boolean) s.value();
                context.drawTextWithShadow(textRenderer, on ? "yes" : "no", setX() + setW() - 22, y, on ? CYAN : DIM);
                y += 18;
            } else if (s.type() == Double.class) {
                int tw = setW() - 8;
                double min = s.min() == null ? 0 : s.min(), max = s.max() == null ? 1 : s.max();
                double ratio = (max - min) <= 0 ? 0 : ((Double) s.value() - min) / (max - min);
                context.fill(setX(), y + 11, setX() + tw, y + 12, 0xFF1E2734);
                context.fill(setX(), y + 11, setX() + (int) (tw * ratio), y + 12, NEON);
                context.fill(setX() + (int) (tw * ratio) - 1, y + 8, setX() + (int) (tw * ratio) + 1, y + 15, CYAN);
                context.drawTextWithShadow(textRenderer, String.format(Locale.ROOT, "%.2f", s.value()), setX(), y, NEON);
                y += 26;
            } else if (s.type().isEnum()) {
                context.drawTextWithShadow(textRenderer, s.value().toString(), setX(), y + 10, NEON);
                context.fill(setX(), y + 19, setX() + setW() - 8, y + 20, 0xFF1E2734);
                y += 24;
            }
        }
    }

    @Override public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (mx >= listX() && mx <= listX() + listW()) scroll -= (int) Math.signum(dy);
        return true;
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (mx >= listX() && mx <= listX() + listW() && my >= 28 && my <= 42) {
            searching = true; selected = null; scroll = 0; return true;
        }
        int y = top();
        for (ModuleCategory v : ModuleCategory.values()) {
            if (v != ModuleCategory.COMBAT && EmberModules.REGISTRY.inCategory(v).isEmpty()) continue;
            if (mx >= railX() - 6 && mx <= railX() + 100 && my >= y && my <= y + ROW - 2) {
                category = v; searching = false; selected = null; scroll = 0; return true;
            }
            y += ROW;
        }
        List<Module> list = shown();
        y = top();
        for (int i = scroll; i < list.size() && y <= floor() - ROW; i++) {
            Module module = list.get(i);
            if (mx >= listX() && mx <= listX() + listW() && my >= y && my <= y + ROW - 2) {
                if (button == 1) selected = module; else { module.toggle(); selected = module; }
                return true;
            }
            y += ROW;
        }
        if (selected != null) {
            int my2 = top() + 42;
            int modeY = top() + (EmberModules.currentProfile.blockReason(selected.id()).isEmpty() ? 12 : 24);
            if (my >= modeY && my <= modeY + 10) { selected.toggleMode(); return true; }
            for (Setting<?> s : selected.settings()) {
                if (s.type() == Boolean.class && my >= my2 && my <= my2 + 13) { s.set(!(Boolean) s.value()); return true; }
                if (s.type() == Double.class && my >= my2 && my <= my2 + 18) { dragging = s; drag(s, mx); return true; }
                if (s.type().isEnum() && my >= my2 && my <= my2 + 21) { cycle(s); return true; }
                my2 += s.type() == Double.class ? 26 : (s.type() == Boolean.class ? 18 : 24);
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean mouseDragged(double mx, double my, int b, double dx, double dy) {
        if (dragging != null) { drag(dragging, mx); return true; }
        return super.mouseDragged(mx, my, b, dx, dy);
    }

    @Override public boolean mouseReleased(double mx, double my, int b) {
        if (dragging != null) { dragging = null; ModulesConfig.save(EmberFabricClient.moduleConfigPath()); return true; }
        return super.mouseReleased(mx, my, b);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void drag(Setting s, double mx) {
        int tw = setW() - 8;
        double r = Math.max(0, Math.min(1, (mx - setX()) / (double) tw));
        double min = s.min() == null ? 0 : s.min(), max = s.max() == null ? 1 : s.max();
        s.set(min + r * (max - min));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void cycle(Setting s) {
        Object[] all = s.type().getEnumConstants();
        if (all == null) return;
        int i = 0;
        for (int k = 0; k < all.length; k++) if (all[k] == s.value()) i = k;
        s.set(all[(i + 1) % all.length]);
    }

    @Override public boolean charTyped(char ch, int m) {
        if (!searching) return super.charTyped(ch, m);
        if (ch == 8) { if (!query.isEmpty()) query = query.substring(0, query.length() - 1); return true; }
        if (query.length() < 18 && ch >= 32) query += ch;
        return true;
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE && searching) { searching = false; query = ""; return true; }
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_RIGHT_SHIFT) { close(); return true; }
        if (key == GLFW.GLFW_KEY_BACKSPACE && searching) { if (!query.isEmpty()) query = query.substring(0, query.length() - 1); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override public void close() { ModulesConfig.save(EmberFabricClient.moduleConfigPath()); super.close(); }
}
JAVA
commit "feat(gui): neon minimal with scroll and mode control"

# ---------------------------------------------------------------- registry
echo "> registry"
{
  echo "package dev.emberclient.fabric;"; echo
  echo "import dev.emberclient.core.module.ModuleRegistry;"
  echo "import dev.emberclient.fabric.modules.*;"; echo
  echo "public final class EmberModules {"
  echo "    public static final ModuleRegistry REGISTRY = new ModuleRegistry();"
  echo "    public static AnticheatProfile currentProfile = AnticheatProfile.VANILLA;"; echo
  for f in "$MODS"/*.java; do
    cls=$(basename "$f" .java); [ "$cls" = "WorldRenderable" ] && continue
    id=$(sed -n 's/.*super("\([^"]*\)".*/\1/p' "$f" | head -1); [ -n "$id" ] || continue
    echo "    public static final $cls ${id^^} = new $cls();"
  done
  echo; echo "    public static void registerAll() {"
  for f in "$MODS"/*.java; do
    cls=$(basename "$f" .java); [ "$cls" = "WorldRenderable" ] && continue
    id=$(sed -n 's/.*super("\([^"]*\)".*/\1/p' "$f" | head -1); [ -n "$id" ] || continue
    echo "        REGISTRY.register(${id^^});"
  done
  echo "    }"; echo "}"
} > "$F/EmberModules.java"
commit "feat(core): register generated module set"

# ---------------------------------------------------------------- commits per module
echo "> committing modules"
for f in "$MODS"/*.java; do
  cls=$(basename "$f" .java); [ "$cls" = "WorldRenderable" ] && continue
  id=$(sed -n 's/.*super("\([^"]*\)".*/\1/p' "$f" | head -1); [ -n "$id" ] || continue
  cat=$(sed -n 's/.*ModuleCategory\.\([A-Z]*\).*/\1/p' "$f" | head -1)
  git add "$f" >/dev/null
  git commit -q -m "feat($(tr '[:upper:]' '[:lower:]' <<< "${cat:-general}")): $id" >/dev/null
  COMMITS=$((COMMITS+1))
done

COUNT=$(ls -1 "$MODS"/*.java | grep -v WorldRenderable | wc -l)
echo "modules: $COUNT  commits: $COMMITS"

echo
echo "> build"
if ./build.sh :fabric-1_21_8:build --console=plain 2>&1 | tail -30; then
  echo; echo "BUILD OK"; ls -1 fabric/1.21.8/build/libs/*.jar 2>/dev/null || true
else
  echo; echo "BUILD FAILED — paste the first error"
fi
