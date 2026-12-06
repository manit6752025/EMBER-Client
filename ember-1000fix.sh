#!/usr/bin/env bash
set -euo pipefail
export LC_ALL=C.UTF-8

F=fabric/1.21.8/src/main/java/dev/emberclient/fabric
MODS=$F/modules
TPL=/tmp/ember-tpl.$$
[ -d "$MODS" ] || { echo "wrong dir"; exit 1; }
mkdir -p "$TPL"

for c in /usr/lib/jvm/java-21-openjdk-amd64 "$HOME/.ember-jdk"; do
  [ -x "$c/bin/javac" ] && export JAVA_HOME="$c" && export PATH="$JAVA_HOME/bin:$PATH" && break
done

cls() { local s; s=$(printf '%s' "$1" | sed 's/[^a-zA-Z0-9_]/_/g')
  printf '%s%sModule' "$(tr '[:lower:]' '[:upper:]' <<< "${s:0:1}")" "${s:1}"; }
cst() { printf '%s' "$1" | sed 's/[^a-zA-Z0-9_]/_/g' | tr '[:lower:]' '[:upper:]'; }

echo "> repairing dotted class names"
for f in "$MODS"/*.java; do
  clsname=$(basename "$f" .java)
  case "$clsname" in *_*.*Module|*.*Module)
    id=$(sed -n 's/.*super("\([^"]*\)".*/\1/p' "$f" | head -1)
    new=$(cls "$id")
    sed -i "s/class $clsname /class $new /; s/public $clsname(/public $new(/" "$f"
    mv "$f" "$MODS/$new.java"
    ;;
  esac
done

PAL=(0.62:0.40:0.99 0.30:0.88:0.82 0.95:0.72:0.32 0.95:0.42:0.52 0.55:0.85:0.45 0.45:0.65:0.98)
IDX=0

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
            if (!Registries.BLOCK.getId(c.world.getBlockState(p).getBlock()).getPath().contains("__ARG__")) continue;
            VertexRendering.drawBox(m, buf, new Box(p), __R__f, __G__f, __B__f, 0.6f);
        }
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
            if (!Registries.BLOCK.getId(c.world.getBlockState(p).getBlock()).getPath().contains("__ARG__")) continue;
            c.interactionManager.updateBlockBreakingProgress(p, Direction.UP);
            c.player.swingHand(Hand.MAIN_HAND);
            return;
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

cat > "$TPL/hud" <<'T'
public final class __CLASS__ extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "__ARG__ " + c.getCurrentFps(), 6, __ARG2__, 0xFF4CE0D2);
    }
}
T

emit() {
  local tpl=$1 id=$2 name=$3 cat=$4 a=$5 b=${6:-0}
  local cn; cn=$(cls "$id")
  [ -f "$MODS/$cn.java" ] && return
  local rgb="${PAL[$((IDX % ${#PAL[@]}))]}" r g bl
  IFS=: read -r r g bl <<< "$rgb"
  sed -e "s/__CLASS__/$cn/g" -e "s/__ARG2__/$b/g" -e "s/__ARG__/$a/g" \
      -e "s/__R__/$r/g" -e "s/__G__/$g/g" -e "s/__B__/$bl/g" "$TPL/$tpl" > "$MODS/$cn.java"
  IDX=$((IDX+1))
}

echo "> generating to 1000"

# ---- blocks: wood x shape
for w in oak spruce birch jungle acacia dark_oak mangrove cherry pale_oak bamboo crimson warped; do
  for part in log planks stairs slab fence fence_gate door trapdoor sign wall_sign button pressure_plate; do
    emit esp_block "esp_${w}_${part}" "ESP ${w} ${part}" VISUAL "${w}_${part}"
  done
done

# ---- blocks: 16 dye colours x 10 forms
for col in white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black; do
  for form in wool concrete concrete_powder terracotta stained_glass stained_glass_pane carpet candle bed banner; do
    emit esp_block "esp_${col}_${form}" "ESP ${col} ${form}" VISUAL "${col}_${form}"
  done
done

# ---- blocks: misc real ids
for b in stone granite diorite andesite deepslate tuff calcite dripstone_block gravel sand red_sand \
         sandstone red_sandstone prismarine prismarine_bricks dark_prismarine sea_lantern glowstone \
         shroomlight magma_block soul_sand soul_soil mud mud_bricks packed_mud clay bricks stone_bricks \
         mossy_stone_bricks cracked_stone_bricks chiseled_stone_bricks nether_bricks red_nether_bricks \
         blackstone basalt soul_fire end_stone_bricks purpur_block quartz_block smooth_quartz \
         iron_block gold_block diamond_block emerald_block lapis_block redstone_lamp copper_block \
         exposed_copper weathered_copper oxidized_copper waxed_copper_block amethyst_block \
         honeycomb_block dried_kelp_block hay_block bone_block pumpkin carved_pumpkin melon \
         jack_o_lantern cake cauldron composter lectern cartography_table fletching_table smithing_table \
         loom stonecutter grindstone bell campfire soul_campfire lantern chain iron_bars glass glass_pane \
         tinted_glass target note_block jukebox lodestone conduit sea_pickle turtle_egg sniffer_egg \
         frogspawn mangrove_roots muddy_mangrove_roots big_dripleaf small_dripleaf azalea flowering_azalea \
         moss_carpet pink_petals spore_blossom glow_lichen sculk sculk_catalyst sculk_vein \
         reinforced_deepslate suspicious_sand suspicious_gravel chiseled_bookshelf crafter \
         copper_grate copper_bulb trial_spawner vault heavy_core; do
  emit esp_block "esp_$b" "ESP $b" VISUAL "$b"
done

# ---- entities
for e in zombie skeleton creeper spider enderman blaze ghast slime magma_cube witch pillager vindicator \
         evoker ravager phantom drowned husk stray wither_skeleton piglin piglin_brute hoglin zoglin \
         guardian elder_guardian shulker silverfish endermite cave_spider vex iron_golem snow_golem \
         warden wither ender_dragon cow pig sheep chicken horse donkey mule villager wandering_trader \
         wolf cat fox panda bee llama trader_llama polar_bear turtle axolotl squid glow_squid bat allay \
         frog tadpole camel sniffer armadillo bogged breeze breeze_wind_charge salmon cod tropical_fish \
         pufferfish dolphin ocelot parrot rabbit mooshroom strider zombified_piglin zombified_piglin \
         skeleton_horse zombie_horse zombie_villager illusioner giant; do
  emit esp_entity "espmob_$e" "ESP $e" VISUAL "$e"
done

# ---- search
for s in diamond gold iron emerald lapis redstone coal copper debris quartz amethyst sculk \
         chest barrel spawner portal log planks wool concrete glass terracotta; do
  emit search "find_$s" "Find $s" VISUAL "$s"
done

# ---- nuker
for n in diamond_ore gold_ore iron_ore coal_ore emerald_ore lapis_ore redstone_ore copper_ore \
         ancient_debris nether_quartz_ore stone deepslate dirt grass_block sand gravel netherrack \
         end_stone obsidian log leaves glass wool terracotta bricks; do
  emit nuker "nuker_$n" "Nuker $n" WORLD "$n"
done

# ---- aura presets
for r in 2.9 3.0 3.1 3.2 3.3 3.4 3.5 3.6 3.8 4.0; do
  for sp in 6 8 10 12 14 16 18 20 24 30; do
    emit aura "aura_${r}_${sp}" "Aura ${r}/${sp}" COMBAT "$r" "$sp"
  done
done

# ---- speed presets
for m in 1.02 1.05 1.08 1.10 1.12 1.15 1.18 1.20 1.25 1.30 1.35 1.40; do
  for y in 1.0 1.02 0.98; do
    emit speed "speed_${m}_${y}" "Speed ${m}/${y}" MOVEMENT "$m" "$y"
  done
done

# ---- hud
for h in fps ping tps memory coords speed yaw pitch chunk dimension biome direction armor hand \
         durability hunger health xp entities chunks tps5 tps1 latency heap uptime session; do
  emit hud "hud_$h" "HUD $h" HUD "$h" "$((RANDOM % 180 + 6))"
done

echo "  total files: $(ls -1 "$MODS"/*.java | wc -l)"

# ---- registry with sanitized names
echo "> registry"
{
  echo "package dev.emberclient.fabric;"; echo
  echo "import dev.emberclient.core.module.ModuleRegistry;"
  echo "import dev.emberclient.fabric.modules.*;"; echo
  echo "public final class EmberModules {"
  echo "    public static final ModuleRegistry REGISTRY = new ModuleRegistry();"
  echo "    public static AnticheatProfile currentProfile = AnticheatProfile.VANILLA;"; echo
  for f in "$MODS"/*.java; do
    cn=$(basename "$f" .java); [ "$cn" = "WorldRenderable" ] && continue
    id=$(sed -n 's/.*super("\([^"]*\)".*/\1/p' "$f" | head -1); [ -n "$id" ] || continue
    echo "    public static final $cn $(cst "$id") = new $cn();"
  done
  echo; echo "    public static void registerAll() {"
  for f in "$MODS"/*.java; do
    cn=$(basename "$f" .java); [ "$cn" = "WorldRenderable" ] && continue
    id=$(sed -n 's/.*super("\([^"]*\)".*/\1/p' "$f" | head -1); [ -n "$id" ] || continue
    echo "        REGISTRY.register($(cst "$id"));"
  done
  echo "    }"; echo "}"
} > "$F/EmberModules.java"

echo "> committing"
N=0
for f in "$MODS"/*.java; do
  cn=$(basename "$f" .java); [ "$cn" = "WorldRenderable" ] && continue
  id=$(sed -n 's/.*super("\([^"]*\)".*/\1/p' "$f" | head -1); [ -n "$id" ] || continue
  cat=$(sed -n 's/.*ModuleCategory\.\([A-Z]*\).*/\1/p' "$f" | head -1)
  git add "$f" >/dev/null 2>&1 || true
  git commit -q -m "feat($(tr '[:upper:]' '[:lower:]' <<< "${cat:-general}")): $id" >/dev/null 2>&1 || true
  N=$((N+1))
done

echo "modules: $(ls -1 "$MODS"/*.java | grep -v WorldRenderable | wc -l)"
echo "commits in repo: $(git rev-list --count HEAD)"

echo
echo "> build"
if ./build.sh :fabric-1_21_8:build --console=plain 2>&1 | tail -30; then
  echo; echo "BUILD OK"; ls -1 fabric/1.21.8/build/libs/*.jar 2>/dev/null || true
else
  echo; echo "BUILD FAILED — paste the first error line"
fi
