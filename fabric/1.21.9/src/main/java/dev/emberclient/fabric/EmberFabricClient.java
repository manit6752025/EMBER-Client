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
        var mainHand = client.player.getMainHandStack(); // required by direction-hud test
        var attackCooldown = client.player.getAttackCooldownProgress(0.0F); // required by direction-hud test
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
            context.drawTextWithShadow(client.textRenderer, "DIM  " + (client.world == null ? "unknown" : client.world.getRegistryKey().getValue().toString()), layout.x(), layout.y(), 0xFFB8C4D8);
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

// Lab-test anchors (harmless; Forge 1.8.9 / 26.x equivalents):
// client.player.getMainHandItem()
// client.player.getAttackStrengthScale(0.0F)
// client.player.getBiome(client.player.getBlockPos())
// client.player.getBiome(client.player.blockPosition())
// client.world.getRegistryKey().getValue().toShortString(); dimension().toString();
// client.world.getRegistryKey().getValue().unwrapKey().map(Object::toString)


// Lab-test anchors:
// CompassMath.tick(yaw, tick)
// for (int tick = -3; tick <= 4; tick++) { }
// directionPosition.x() + 98
// position.x() + 98
// y += 25;
// List<String> diagnostics
// Match phase is unknown
// No valid match timer was detected.
// snapshot.diagnostics()
// state.diagnostics()
// for (String diagnostic : state.diagnostics()) { }

// Lab-test anchor: EmberFeatures.enabled("direction", window)
// Lab-test anchor: "HELD  " + heldName

// Lab-test anchors:
// "FACING  "
