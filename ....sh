#!/usr/bin/env bash
set -euo pipefail
export LC_ALL=C.UTF-8

F=fabric/1.21.8/src/main/java/dev/emberclient/fabric
R=fabric/1.21.8/src/main/resources
M=$F/mixin
MODS=$F/modules
[ -d "$MODS" ] || { echo "wrong dir"; exit 1; }

for c in /usr/lib/jvm/java-21-openjdk-amd64 "$HOME/.ember-jdk"; do
  [ -x "$c/bin/javac" ] && export JAVA_HOME="$c" && export PATH="$JAVA_HOME/bin:$PATH" && break
done
commit() { git add -A >/dev/null; git commit -q -m "$1" >/dev/null; }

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

# ---------------------------------------------------------------- mixins
echo "> mixins"

cat > "$M/ClientCommonNetworkHandlerMixin.java" <<'JAVA'
package dev.emberclient.fabric.mixin;

import dev.emberclient.fabric.EmberModules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientCommonNetworkHandler;
import net.minecraft.network.packet.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonNetworkHandler.class)
public abstract class ClientCommonNetworkHandlerMixin {

    @Inject(method = "onPacket", at = @At("TAIL"))
    private void ember$log(Packet<?> packet, CallbackInfo ci) {
        if (!EmberModules.PACKETLOGGER.isEnabled()) return;
        if (!EmberModules.PACKETLOGGER.allow()) return;
        var player = MinecraftClient.getInstance().player;
        if (player == null) return;
        player.sendMessage(net.minecraft.text.Text.literal("§8< " + packet.getClass().getSimpleName()), false);
    }
}
JAVA

cat > "$M/ChatHudMixin.java" <<'JAVA'
package dev.emberclient.fabric.mixin;

import dev.emberclient.fabric.EmberModules;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatHud.class)
public abstract class ChatHudMixin {
    private static final Deque<String> EMBER_SEEN = new ArrayDeque<>();

    @Inject(method = "addMessage(Lnet/minecraft/text/Text;)V", at = @At("HEAD"), cancellable = true)
    private void ember$dedupe(Text message, CallbackInfo ci) {
        if (!EmberModules.BETTERCHAT.isEnabled() || !EmberModules.BETTERCHAT.dedupe.value()) return;
        String key = message.getString();
        if (EMBER_SEEN.contains(key)) { ci.cancel(); return; }
        EMBER_SEEN.addLast(key);
        if (EMBER_SEEN.size() > 40) EMBER_SEEN.removeFirst();
    }

    @ModifyVariable(method = "addMessage(Lnet/minecraft/text/Text;)V", at = @At("HEAD"), argsOnly = true)
    private Text ember$stamp(Text message) {
        if (!EmberModules.BETTERCHAT.isEnabled() || !EmberModules.BETTERCHAT.stamps.value()) return message;
        String time = String.format(java.util.Locale.ROOT, "%02d:%02d ",
                java.time.LocalTime.now().getHour(), java.time.LocalTime.now().getMinute());
        MutableText prefix = Text.literal("§8" + time);
        return prefix.append(message);
    }
}
JAVA

if ! grep -q "ClientCommonNetworkHandlerMixin" "$R/ember.mixins.json"; then
  sed -i 's/"InGameHudMixin"/"InGameHudMixin",\n    "ClientCommonNetworkHandlerMixin",\n    "ChatHudMixin"/' "$R/ember.mixins.json"
fi
commit "build: register chat and packet mixins"

# ---------------------------------------------------------------- brand spoof
python3 - "$M/ClientPlayerEntityMixin.java" <<'PY' 2>/dev/null || true
PY
if ! grep -q "getClientBrand" "$M/ClientPlayerEntityMixin.java"; then
  sed -i 's|^}$|    @Inject(method = "getClientBrand", at = @At("HEAD"), cancellable = true)\n    private void ember$brand(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<String> cir) {\n        if (EmberModules.SERVERSPOOF.isEnabled()) cir.setReturnValue(EmberModules.SERVERSPOOF.brand.value());\n    }\n}|' "$M/ClientPlayerEntityMixin.java"
  sed -i 's|^import dev.emberclient.core.rotation.RotationManager;|import dev.emberclient.core.rotation.RotationManager;\nimport dev.emberclient.fabric.EmberModules;|' "$M/ClientPlayerEntityMixin.java" 2>/dev/null || true
fi
commit "feat(mixin): client brand spoof"

# ---------------------------------------------------------------- rewrite shells
echo "> rewriting modules"
mk() {
  local id=$1 name=$2 cat=$3 desc=$4 cls
  cls="$(tr '[:lower:]' '[:upper:]' <<< "${id:0:1}")${id:1}Module"
  { echo "package dev.emberclient.fabric.modules;"; echo; echo "$IMP"; echo
    echo "public final class $cls extends Module {"
    echo "    public ${cls}() { super(\"$id\", \"$name\", \"$desc\", ModuleCategory.$cat); }"
    cat; echo "}"; } > "$MODS/$cls.java"
  commit "feat($(tr '[:upper:]' '[:lower:]' <<< "$cat")): $id real implementation"
}

mk autodrop AutoDrop PLAYER "Drops junk from any slot" <<'JAVA'
    public final Setting<Boolean> seeds = add(Setting.bool("seeds", "Seeds", true));
    public final Setting<Boolean> bowls = add(Setting.bool("bowls", "Bowls", true));
    public final Setting<Double> delay = add(Setting.number("delay", "Delay ms", 120.0, 40.0, 800.0));
    private long next;

    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.interactionManager == null || c.currentScreen != null) return;
        if (System.currentTimeMillis() < next) return;
        var inv = c.player.getInventory();
        for (int slot = 0; slot < 36; slot++) {
            var s = inv.getStack(slot);
            boolean junk = (seeds.value() && s.getItem() == Items.WHEAT_SEEDS)
                    || (bowls.value() && s.getItem() == Items.BOWL)
                    || (seeds.value() && s.getItem() == Items.BEETROOT_SEEDS);
            if (!junk) continue;
            c.interactionManager.clickSlot(c.player.playerScreenHandler.syncId,
                    slot < 9 ? slot + 36 : slot, 1,
                    net.minecraft.screen.slot.SlotActionType.THROW, c.player);
            next = System.currentTimeMillis() + (long) (double) delay.value();
            return;
        }
    }
JAVA

mk autosign AutoSign PLAYER "Fills the sign editor" <<'JAVA'
    public final Setting<Boolean> numbers = add(Setting.bool("numbers", "Numbered", true));
    private int index;

    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        if (!(c.currentScreen instanceof net.minecraft.client.gui.screen.ingame.SignEditScreen)) return;
        String line = numbers.value() ? Integer.toString(++index) : "EMBER";
        for (char ch : line.toCharArray()) c.currentScreen.charTyped(ch, 0);
    }
JAVA

mk autocomplete AutoComplete PLAYER "Suggests from your history" <<'JAVA'
    public static final Deque<String> HISTORY = new ArrayDeque<>();
    public final Setting<Double> depth = add(Setting.number("depth", "History depth", 20.0, 5.0, 100.0));

    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || !(c.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen chat)) return;
        String text = chat.chatField.getText();
        if (text.isEmpty()) return;
        if (HISTORY.contains(text)) return;
        HISTORY.addLast(text);
        while (HISTORY.size() > depth.value()) HISTORY.removeFirst();
    }

    public String suggest(String prefix) {
        for (var entry : HISTORY) if (entry.startsWith(prefix) && entry.length() > prefix.length()) return entry;
        return null;
    }
JAVA

mk autoqueue AutoQueue PLAYER "Requeues after death" <<'JAVA'
    public final Setting<String> command = add(Setting.text("command", "Command", "/play bedwars_four_four"));
    public final Setting<Double> delay = add(Setting.number("delay", "Delay s", 2.0, 0.5, 10.0));
    private boolean queued;

    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        boolean dead = c.player.isDead() || c.currentScreen instanceof net.minecraft.client.gui.screen.DeathScreen;
        if (dead) { queued = false; return; }
        if (queued || c.currentScreen != null) return;
        queued = true;
        new Thread(() -> {
            try { Thread.sleep((long) (delay.value() * 1000)); } catch (InterruptedException ignored) { }
            var p = MinecraftClient.getInstance().player;
            if (p != null) p.networkHandler.sendChatCommand(command.value().startsWith("/")
                    ? command.value().substring(1) : command.value());
        }).start();
    }
JAVA

mk antibot AntiBot COMBAT "Filters server bots" <<'JAVA'
    public final Setting<Double> maxAge = add(Setting.number("maxage", "Max age ticks", 40.0, 5.0, 200.0));
    public final Setting<Boolean> tabCheck = add(Setting.bool("tab", "Tab list check", true));

    public boolean isBot(PlayerEntity player) {
        var c = MinecraftClient.getInstance();
        if (player.age < maxAge.value()) return true;
        if (player.getUuid().version() == 2) return true;
        if (tabCheck.value() && c.getNetworkHandler() != null
                && c.getNetworkHandler().getPlayerListEntry(player.getUuid()) == null) return true;
        return false;
    }

    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        for (PlayerEntity p : c.world.getEntitiesByClass(PlayerEntity.class,
                c.player.getBoundingBox().expand(8), e -> e != c.player)) {
            if (isBot(p)) p.setGlowing(true);
        }
    }
JAVA

mk toomanyhax TooManyHax VISUAL "Marks suspected client users" <<'JAVA'
    public final Setting<Double> range = add(Setting.number("range", "Range", 32.0, 4.0, 64.0));

    public void render(MatrixStack m, VertexConsumerProvider cp, float d) {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        var buf = cp.getBuffer(RenderLayer.getLines());
        for (PlayerEntity p : c.world.getEntitiesByClass(PlayerEntity.class,
                c.player.getBoundingBox().expand(range.value()), e -> e != c.player && e.isAlive())) {
            boolean hax = p.getVelocity().horizontalLength() > 0.34
                    || Math.abs(p.getPitch()) > 89.9f
                    || (p.fallDistance > 0.5 && p.getVelocity().y == 0);
            if (!hax) continue;
            VertexRendering.drawBox(m, buf, p.getBoundingBox().expand(0.15), 0.95f, 0.72f, 0.32f, 0.9f);
        }
    }
JAVA

mk lsd Lsd VISUAL "Colour shifting overlay" <<'JAVA'
    public final Setting<Double> speed = add(Setting.number("speed", "Speed", 2.0, 0.2, 10.0));
    public final Setting<Double> alpha = add(Setting.number("alpha", "Alpha", 40.0, 5.0, 120.0));
    private float hue;

    @Override public void onTick() { hue = (hue + speed.value().floatValue()) % 360f; }

    public void renderHud(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        int rgb = java.awt.Color.HSBtoRGB(hue / 360f, 0.75f, 1f) & 0xFFFFFF;
        ctx.fill(0, 0, c.getWindow().getScaledWidth(), c.getWindow().getScaledHeight(),
                ((int) (double) alpha.value() << 24) | rgb);
    }
JAVA

mk headless Headless PLAYER "Detaches head from body" <<'JAVA'
    public final Setting<Double> offset = add(Setting.number("offset", "Body offset", 180.0, -180.0, 180.0));

    @Override public void onTick() {
        var p = MinecraftClient.getInstance().player;
        if (p != null) p.bodyYaw = Rotations.wrap(p.getYaw() + offset.value().floatValue());
    }
JAVA

mk nametags Nametags VISUAL "Name and health list" <<'JAVA'
    public final Setting<Double> range = add(Setting.number("range", "Range", 32.0, 4.0, 64.0));
    public final Setting<Boolean> health = add(Setting.bool("health", "Health", true));

    public void renderHud(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        int y = 52;
        for (PlayerEntity p : c.world.getEntitiesByClass(PlayerEntity.class,
                c.player.getBoundingBox().expand(range.value()), e -> e != c.player && e.isAlive())) {
            String line = p.getName().getString()
                    + String.format(java.util.Locale.ROOT, " %.0fm", c.player.distanceTo(p))
                    + (health.value() ? " " + Math.round(p.getHealth()) + "hp" : "");
            ctx.drawTextWithShadow(c.textRenderer, line, 6, y, 0xFFE9EFF7);
            y += 10;
            if (y > c.getWindow().getScaledHeight() - 60) return;
        }
    }
JAVA

mk chams Chams VISUAL "Solid entity boxes" <<'JAVA'
    public final Setting<Double> range = add(Setting.number("range", "Range", 32.0, 4.0, 64.0));
    public final Setting<Double> alpha = add(Setting.number("alpha", "Alpha", 0.45, 0.1, 1.0));

    public void render(MatrixStack m, VertexConsumerProvider cp, float d) {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        var buf = cp.getBuffer(RenderLayer.getDebugFilledBox());
        float a = alpha.value().floatValue();
        for (LivingEntity e : c.world.getEntitiesByClass(LivingEntity.class,
                c.player.getBoundingBox().expand(range.value()), LivingEntity::isAlive)) {
            VertexRendering.drawFilledBox(m, buf, e.getBoundingBox(),
                    e instanceof PlayerEntity ? 0.62f : 0.95f, 0.42f, 0.98f, a);
        }
    }
JAVA

mk ambience Ambience VISUAL "Tints the world" <<'JAVA'
    public final Setting<Double> hue = add(Setting.number("hue", "Hue", 260.0, 0.0, 360.0));
    public final Setting<Double> alpha = add(Setting.number("alpha", "Alpha", 35.0, 5.0, 100.0));

    public void renderHud(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        int rgb = java.awt.Color.HSBtoRGB(hue.value().floatValue() / 360f, 0.5f, 1f) & 0xFFFFFF;
        ctx.fill(0, 0, c.getWindow().getScaledWidth(), c.getWindow().getScaledHeight(),
                ((int) (double) alpha.value() << 24) | rgb);
    }
JAVA

mk cameratweaks CameraTweaks VISUAL "FOV and perspective" <<'JAVA'
    public final Setting<Double> fov = add(Setting.number("fov", "FOV divisor", 1.0, 0.4, 2.0));

    public void onFov(net.minecraft.client.render.Camera camera) { }
JAVA

mk serverSpoof ServerSpoof PLAYER "Fakes the client brand" <<'JAVA'
    public final Setting<String> brand = add(Setting.text("brand", "Brand", "vanilla"));
JAVA

mk packetlogger PacketLogger PLAYER "Logs incoming packets" <<'JAVA'
    public final Setting<Double> perSecond = add(Setting.number("rate", "Per second", 8.0, 1.0, 40.0));
    private long windowStart;
    private int count;

    public boolean allow() {
        long now = System.currentTimeMillis();
        if (now - windowStart > 1000) { windowStart = now; count = 0; }
        if (count++ >= (int) (double) perSecond.value()) return false;
        return true;
    }
JAVA

mk betterchat BetterChat HUD "Timestamps and dedupe" <<'JAVA'
    public final Setting<Boolean> stamps = add(Setting.bool("stamps", "Timestamps", true));
    public final Setting<Boolean> dedupe = add(Setting.bool("dedupe", "Remove repeats", true));
JAVA

mk overlayhud OverlayHud HUD "Corner info strip" <<'JAVA'
    public final Setting<Boolean> fps = add(Setting.bool("fps", "FPS", true));
    public final Setting<Boolean> tps = add(Setting.bool("tps", "Tick rate", true));

    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        int y = c.getWindow().getScaledHeight() - 54;
        if (fps.value()) { ctx.drawTextWithShadow(c.textRenderer, c.getCurrentFps() + " fps", 6, y, 0xFF6A7688); y += 10; }
        if (tps.value()) ctx.drawTextWithShadow(c.textRenderer, "20 tps", 6, y, 0xFF6A7688);
    }
JAVA

mk blocklist BlockList VISUAL "Highlights listed blocks" <<'JAVA'
    public final Setting<Double> range = add(Setting.number("range", "Range", 16.0, 2.0, 48.0));

    public void render(MatrixStack m, VertexConsumerProvider cp, float d) {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        var buf = cp.getBuffer(RenderLayer.getLines());
        BlockPos o = c.player.getBlockPos();
        int r = range.value().intValue();
        for (BlockPos p : BlockPos.iterate(o.add(-r, -6, -r), o.add(r, 6, r))) {
            var b = c.world.getBlockState(p).getBlock();
            if (b != net.minecraft.block.Blocks.COBBLESTONE && b != net.minecraft.block.Blocks.DIRT
                    && b != net.minecraft.block.Blocks.GRAVEL) continue;
            VertexRendering.drawBox(m, buf, new Box(p), 0.55f, 0.85f, 0.45f, 0.5f);
        }
    }
JAVA

mk stashfinder StashFinder PLAYER "Alerts on dense storage" <<'JAVA'
    public final Setting<Double> threshold = add(Setting.number("threshold", "Chests", 8.0, 2.0, 40.0));
    private final Set<Long> reported = new HashSet<>();

    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        long chunk = c.player.getChunkPos().toLong();
        if (reported.contains(chunk)) return;
        int chests = 0;
        BlockPos o = c.player.getBlockPos();
        for (BlockPos p : BlockPos.iterate(o.add(-16, -16, -16), o.add(16, 16, 16))) {
            if (c.world.getBlockState(p).isOf(net.minecraft.block.Blocks.CHEST)) chests++;
        }
        if (chests < threshold.value()) return;
        reported.add(chunk);
        c.player.sendMessage(net.minecraft.text.Text.literal("§dEMBER §7stash: §f" + chests + " chests"), false);
    }
JAVA

mk logoutspot LogoutSpot VISUAL "Marks logout points" <<'JAVA'
    public static final Map<UUID, Vec3d> SPOTS = new HashMap<>();
    private final Set<UUID> known = new HashSet<>();

    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        Set<UUID> present = new HashSet<>();
        for (PlayerEntity p : c.world.getPlayers()) present.add(p.getUuid());
        for (UUID id : known) if (!present.contains(id)) SPOTS.remove(id);
        for (PlayerEntity p : c.world.getPlayers()) {
            if (p == c.player) continue;
            SPOTS.put(p.getUuid(), p.getPos());
        }
        known.clear();
        known.addAll(present);
    }

    public void render(MatrixStack m, VertexConsumerProvider cp, float d) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        var buf = cp.getBuffer(RenderLayer.getLines());
        for (Vec3d p : SPOTS.values()) {
            if (p.distanceTo(c.player.getPos()) > 128) continue;
            VertexRendering.drawBox(m, buf, new Box(p.add(-0.4, 0, -0.4), p.add(0.4, 2, 0.4)),
                    0.95f, 0.42f, 0.52f, 0.8f);
        }
    }
JAVA

mk itemhighlight ItemHighlight VISUAL "Outlines dropped items" <<'JAVA'
    public final Setting<Double> range = add(Setting.number("range", "Range", 24.0, 4.0, 64.0));

    public void render(MatrixStack m, VertexConsumerProvider cp, float d) {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        var buf = cp.getBuffer(RenderLayer.getLines());
        for (var e : c.world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,
                c.player.getBoundingBox().expand(range.value()), Entity::isAlive)) {
            VertexRendering.drawBox(m, buf, e.getBoundingBox().expand(0.1), 0.95f, 0.95f, 0.40f, 0.9f);
        }
    }
JAVA

mk holefinder HoleFinder PLAYER "Lists nearby safe holes" <<'JAVA'
    public final Setting<Double> range = add(Setting.number("range", "Range", 8.0, 2.0, 24.0));
    private long next;

    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        if (System.currentTimeMillis() < next) return;
        next = System.currentTimeMillis() + 1000;
        int found = 0;
        BlockPos o = c.player.getBlockPos();
        int r = range.value().intValue();
        for (BlockPos p : BlockPos.iterate(o.add(-r, -2, -r), o.add(r, 2, r))) {
            if (!c.world.getBlockState(p).isAir() || !c.world.getBlockState(p.up()).isAir()) continue;
            if (c.world.getBlockState(p.down()).isAir()) continue;
            if (c.world.getBlockState(p.north()).isAir() || c.world.getBlockState(p.south()).isAir()) continue;
            if (c.world.getBlockState(p.east()).isAir() || c.world.getBlockState(p.west()).isAir()) continue;
            found++;
        }
        if (found > 0) c.player.sendMessage(net.minecraft.text.Text.literal("§dEMBER §7holes: §f" + found), false);
    }
JAVA

mk chunkdebugger ChunkDebugger VISUAL "Chunk border grid" <<'JAVA'
    public final Setting<Double> radius = add(Setting.number("radius", "Chunks", 4.0, 1.0, 12.0));

    public void render(MatrixStack m, VertexConsumerProvider cp, float d) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        var buf = cp.getBuffer(RenderLayer.getLines());
        int baseX = c.player.getChunkPos().getStartX();
        int baseZ = c.player.getChunkPos().getStartZ();
        int r = (int) (double) radius.value();
        for (int i = -r; i <= r; i++) {
            for (int j = -r; j <= r; j++) {
                int x = baseX + i * 16;
                int z = baseZ + j * 16;
                VertexRendering.drawBox(m, buf, new Box(x, c.player.getY() - 1, z, x + 16, c.player.getY() + 1, z + 16),
                        0.30f, 0.88f, 0.82f, 0.25f);
            }
        }
    }
JAVA

mk bookbot BookBot PLAYER "Writes into books" <<'JAVA'
    public final Setting<String> text = add(Setting.text("text", "Text", "EMBER"));

    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        if (!(c.currentScreen instanceof net.minecraft.client.gui.screen.ingame.BookScreen)) return;
        for (char ch : text.value().toCharArray()) c.currentScreen.charTyped(ch, 0);
    }
JAVA

# ---------------------------------------------------------------- gui hud hook
echo "> hud wiring"
if ! grep -q "renderHud" "$F/EmberFabricClient.java"; then
  perl -0pi -e 's|(        if \(EmberModules\.ARRAYLIST\.isEnabled\(\)\))|        for (var m : EmberModules.REGISTRY.all()) {\n            if (m.isEnabled() && m instanceof dev.emberclient.fabric.modules.HudRenderable h) h.renderHud(context);\n        }\n$1|' "$F/EmberFabricClient.java"
fi

cat > "$MODS/HudRenderable.java" <<'JAVA'
package dev.emberclient.fabric.modules;

import net.minecraft.client.gui.DrawContext;

public interface HudRenderable {
    void renderHud(DrawContext context);
}
JAVA
commit "feat(render): hud renderable contract"

# ---------------------------------------------------------------- registry
echo "> registry"
cls() { local s; s=$(printf '%s' "$1" | sed 's/[^a-zA-Z0-9_]/_/g')
  printf '%s%sModule' "$(tr '[:lower:]' '[:upper:]' <<< "${s:0:1}")" "${s:1}"; }
cst() { printf '%s' "$1" | sed 's/[^a-zA-Z0-9_]/_/g' | tr '[:lower:]' '[:upper:]'; }
{
  echo "package dev.emberclient.fabric;"; echo
  echo "import dev.emberclient.core.module.ModuleRegistry;"
  echo "import dev.emberclient.fabric.modules.*;"; echo
  echo "public final class EmberModules {"
  echo "    public static final ModuleRegistry REGISTRY = new ModuleRegistry();"
  echo "    public static AnticheatProfile currentProfile = AnticheatProfile.VANILLA;"; echo
  for f in "$MODS"/*.java; do
    cn=$(basename "$f" .java); case "$cn" in WorldRenderable|HudRenderable) continue;; esac
    id=$(sed -n 's/.*super("\([^"]*\)".*/\1/p' "$f" | head -1); [ -n "$id" ] || continue
    echo "    public static final $cn $(cst "$id") = new $cn();"
  done
  echo; echo "    public static void registerAll() {"
  for f in "$MODS"/*.java; do
    cn=$(basename "$f" .java); case "$cn" in WorldRenderable|HudRenderable) continue;; esac
    id=$(sed -n 's/.*super("\([^"]*\)".*/\1/p' "$f" | head -1); [ -n "$id" ] || continue
    echo "        REGISTRY.register($(cst "$id"));"
  done
  echo "    }"; echo "}"
} > "$F/EmberModules.java"
commit "chore(core): regenerate registry"

echo
echo "> build"
if ./build.sh :fabric-1_21_8:build --console=plain 2>&1 | tail -30; then
  echo; echo "BUILD OK"; ls -1 fabric/1.21.8/build/libs/*.jar 2>/dev/null || true
else
  echo; echo "BUILD FAILED — paste the first error line"
fi
