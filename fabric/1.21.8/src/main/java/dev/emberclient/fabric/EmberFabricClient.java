package dev.emberclient.fabric;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalTime;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** Fabric entrypoint for EMBER's client-side presentation and controls. */
public final class EmberFabricClient implements ClientModInitializer {
    private static boolean rightShiftWasDown;

    @Override
    public void onInitializeClient() {
        EmberFeatures.load(configPath());
        EmberHudLayout.load();

        HudElementRegistry.addLast(
                Identifier.of("emberclient", "status_hud"),
                (context, tickCounter) -> renderHud(context)
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            long window = client.getWindow().getHandle();
            boolean rightShiftDown = keyDown(window, GLFW.GLFW_KEY_RIGHT_SHIFT);
            if (rightShiftDown && !rightShiftWasDown && client.currentScreen == null) {
                client.setScreen(new EmberClickScreen());
            }
            rightShiftWasDown = rightShiftDown;

            if (client.currentScreen == null) EmberFeatures.tick(window);
            EmberBedWars.tick(client);
            EmberSessionTracker.tick(client);
            EmberClickStats.tick(client);
        });

        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            if (!message.equalsIgnoreCase(".ember") && !message.toLowerCase(java.util.Locale.ROOT).startsWith(".ember ")) {
                return true;
            }
            handleCommand(message);
            return false;
        });
    }

    private static boolean keyDown(long window, int key) {
        return GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
    }

    private static Path configPath() {
        return MinecraftClient.getInstance().runDirectory.toPath()
                .resolve("config").resolve("ember").resolve("client.yml");
    }

    private static void handleCommand(String raw) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            return;
        }
        String[] args = raw.trim().split("\\s+");
        if (args.length == 1 || "help".equalsIgnoreCase(args[1])) {
            client.player.sendMessage(Text.literal("§dEMBER §7commands: .ember clickgui open | .ember features | .ember bind <id> <key> | .ember mode <id> <toggle|hold> | .ember profile <save|load|list> [name] | .ember bedwars | .ember stats | .ember hud edit | .ember toggle <id>"), false);
            return;
        }
        switch (args[1].toLowerCase()) {
            case "gui" -> client.setScreen(new EmberClickScreen());
            case "hud" -> {
                if (args.length > 2 && "edit".equalsIgnoreCase(args[2])) client.setScreen(new EmberHudEditorScreen());
                else client.player.sendMessage(Text.literal("§cUsage: .ember hud edit"), false);
            }
            case "clickgui" -> {
                if (args.length > 2 && "open".equalsIgnoreCase(args[2])) client.setScreen(new EmberClickScreen());
                else client.player.sendMessage(Text.literal("§cUsage: .ember clickgui open"), false);
            }
            case "profile" -> handleProfileCommand(client, args);
            case "stats" -> {
                var stats = EmberSessionTracker.snapshot();
                client.player.sendMessage(Text.literal("§dEMBER §fSession §7time=" + EmberSessionTracker.elapsedSeconds() + "s deaths=" + stats.deaths() + " kills=" + stats.kills()), false);
            }
            case "bedwars" -> {
                var state = EmberBedWars.snapshot();
                String time = state.secondsRemaining().map(seconds -> String.format(java.util.Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60)).orElse("unknown");
                client.player.sendMessage(Text.literal("§dEMBER §fBedWars §7phase=" + state.phase().name().toLowerCase(java.util.Locale.ROOT)
                        + " time=" + time + " resources=" + state.resources() + " beds=" + state.bedAlive()), false);
                for (String diagnostic : state.diagnostics()) {
                    client.player.sendMessage(Text.literal(" §8• " + diagnostic), false);
                }
            }
            case "bind" -> {
                if (args.length < 4) {
                    client.player.sendMessage(Text.literal("§cUsage: .ember bind <module> <key>"), false);
                    return;
                }
                EmberFeatures.Feature feature = EmberFeatures.get(args[2]);
                int key = EmberFeatures.parseKey(args[3]);
                if (feature == null || key == GLFW.GLFW_KEY_UNKNOWN) {
                    client.player.sendMessage(Text.literal("§cUnknown module or key. Use symbolic keyboard names such as A-Z, 0-9, F1-F12, SPACE, arrows, TAB, LALT, LSHIFT and LCTRL."), false);
                    return;
                }
                if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
                    client.player.sendMessage(Text.literal("§cRight Shift is reserved for opening the ClickGUI."), false);
                    return;
                }
                EmberFeatures.Feature conflict = EmberFeatures.keyConflict(key, feature.id);
                if (conflict != null) {
                    client.player.sendMessage(Text.literal("§cKey already assigned to " + conflict.id + ". Rebind that module first."), false);
                    return;
                }
                feature.key = key;
                EmberFeatures.save(configPath());
                client.player.sendMessage(Text.literal("§dEMBER §f" + feature.id + " §7bound to " + EmberFeatures.keyName(feature)), false);
            }
            case "mode" -> {
                if (args.length < 4) {
                    client.player.sendMessage(Text.literal("§cUsage: .ember mode <module> <toggle|hold>"), false);
                    return;
                }
                EmberFeatures.Feature feature = EmberFeatures.get(args[2]);
                if (feature == null) {
                    client.player.sendMessage(Text.literal("§cUnknown module: " + args[2]), false);
                    return;
                }
                try {
                    feature.mode = EmberFeatures.Mode.valueOf(args[3].toUpperCase());
                    EmberFeatures.save(configPath());
                    client.player.sendMessage(Text.literal("§dEMBER §f" + feature.id + " §7mode set to " + feature.mode.name().toLowerCase()), false);
                } catch (IllegalArgumentException exception) {
                    client.player.sendMessage(Text.literal("§cMode must be toggle or hold."), false);
                }
            }
            case "features", "list", "modules" -> {
                client.player.sendMessage(Text.literal("§dEMBER §7module status:"), false);
                for (EmberFeatures.Feature feature : EmberFeatures.all()) {
                    String state = feature.mode == EmberFeatures.Mode.HOLD
                            ? "HOLD" : (feature.toggled ? "ON" : "OFF");
                    client.player.sendMessage(Text.literal(" §f" + feature.id + " §7[" + state + "]  " 
                            + EmberFeatures.keyName(feature) + "  ·  " + feature.category), false);
                }
            }
            case "toggle", "on", "off" -> {
                if (args.length < 3) {
                    client.player.sendMessage(Text.literal("§cUsage: .ember " + args[1] + " <module>"), false);
                    return;
                }
                EmberFeatures.Feature feature = EmberFeatures.get(args[2]);
                if (feature == null || feature.mode == EmberFeatures.Mode.HOLD) {
                    client.player.sendMessage(Text.literal("§cUnknown or hold-only module: " + args[2]), false);
                    return;
                }
                if ("toggle".equalsIgnoreCase(args[1])) {
                    EmberFeatures.toggle(feature.id);
                } else {
                    EmberFeatures.set(feature.id, "on".equalsIgnoreCase(args[1]));
                }
                EmberFeatures.save(configPath());
                client.player.sendMessage(Text.literal("§dEMBER §f" + feature.name + " §7" + (feature.toggled ? "enabled" : "disabled")), false);
            }
            default -> client.player.sendMessage(Text.literal("§cUnknown command. Try .ember help"), false);
        }
    }

    private static void handleProfileCommand(MinecraftClient client, String[] args) {
        if (args.length < 3) {
            client.player.sendMessage(Text.literal("§cUsage: .ember profile <save|load|list> [name]"), false);
            return;
        }
        EmberProfiles profiles = new EmberProfiles(client.runDirectory.toPath().resolve("config").resolve("ember").resolve("profiles"));
        try {
            switch (args[2].toLowerCase()) {
                case "save" -> {
                    if (args.length < 4) throw new IllegalArgumentException("Usage: .ember profile save <name>");
                    profiles.save(args[3]);
                    client.player.sendMessage(Text.literal("§dEMBER §7Saved profile §f" + args[3]), false);
                }
                case "load" -> {
                    if (args.length < 4) throw new IllegalArgumentException("Usage: .ember profile load <name>");
                    profiles.load(args[3]);
                    EmberFeatures.save(configPath());
                    client.player.sendMessage(Text.literal("§dEMBER §7Loaded profile §f" + args[3]), false);
                }
                case "list" -> client.player.sendMessage(Text.literal("§dEMBER §7Profiles: §f" + profiles.list()), false);
                default -> throw new IllegalArgumentException("Usage: .ember profile <save|load|list> [name]");
            }
        } catch (IOException | IllegalArgumentException exception) {
            client.player.sendMessage(Text.literal("§cEMBER: " + exception.getMessage()), false);
        }
    }

    private static void renderHud(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) {
            return;
        }

        long window = client.getWindow().getHandle();
        int y = 8;
        if (EmberFeatures.enabled("fps", window)) {
            var position = EmberHudLayout.get("fps", 8, y);
            context.drawTextWithShadow(client.textRenderer,
                    "EMBER  |  " + client.getCurrentFps() + " FPS", position.x(), position.y(), 0xFFF2F5FA);
            y += 12;
        }
        if (EmberFeatures.enabled("effects", window)) {
            var layout = EmberHudLayout.get("effects", 8, y);
            int effectY = layout.y();
            for (var effect : client.player.getStatusEffects()) {
                String name = effect.getEffectType().value().getName().getString();
                int seconds = Math.max(0, effect.getDuration() / 20);
                int amplifier = effect.getAmplifier() + 1;
                context.drawTextWithShadow(client.textRenderer,
                        name + " " + amplifier + "  ·  " + seconds + "s",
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
            context.drawTextWithShadow(client.textRenderer,
                    "XYZ  " + position.getX() + " / " + position.getY() + " / " + position.getZ(),
                    layout.x(), layout.y(), 0xFFB8C4D8);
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
            String ping = entry == null ? "Ping: --" : "Ping: " + entry.getLatency() + " ms";
            var layout = EmberHudLayout.get("ping", 8, y);
            context.drawTextWithShadow(client.textRenderer, ping, layout.x(), layout.y(), 0xFFB8C4D8);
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
            var armorPosition = EmberHudLayout.get("armor", 8, y);
            int armorY = armorPosition.y();
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                var stack = client.player.getEquippedStack(slot);
                if (!stack.isEmpty()) {
                    int remaining = stack.getMaxDamage() - stack.getDamage();
                    context.drawTextWithShadow(client.textRenderer, stack.getName().getString() + "  " + remaining + " left", armorPosition.x(), armorY, 0xFFD5DDF0);
                    armorY += 11;
                }
            }
        }
        if (EmberFeatures.enabled("inventory", window)) {
            renderInventory(context, client);
        }
        if (EmberFeatures.enabled("direction", window)) {
            float yaw = client.player.getYaw();
            String heading = dev.emberclient.core.orientation.CompassMath.heading(yaw);
            int degrees = dev.emberclient.core.orientation.CompassMath.normalizedDegrees(yaw);
            var directionPosition = EmberHudLayout.get("direction", Math.max(8, (client.getWindow().getScaledWidth() - 196) / 2), y);
            context.drawTextWithShadow(client.textRenderer,
                    "FACING  " + heading + "  ·  " + degrees + "°",
                    directionPosition.x(), directionPosition.y(), 0xFFB69BFF);
            int compassCenter = directionPosition.x() + 98;
            for (int tick = -3; tick <= 4; tick++) {
                String label = dev.emberclient.core.orientation.CompassMath.tick(yaw, tick);
                int labelX = compassCenter + tick * 24 - client.textRenderer.getWidth(label) / 2;
                context.drawTextWithShadow(client.textRenderer, label, labelX,
                        directionPosition.y() + 13, tick == 0 ? 0xFFB69BFF : 0xFF91A0B8);
            }
            y += 25;
        }
        if (EmberFeatures.enabled("dimension", window)) {
            String dimension = client.world == null ? "unknown" : client.world.getRegistryKey().getValue().toString();
            var dimensionPosition = EmberHudLayout.get("dimension", 8, y);
            String biome = client.world == null ? "unknown" : client.world.getBiome(client.player.getBlockPos())
                    .getKey().map(key -> key.getValue().toString()).orElse("unknown");
            context.drawTextWithShadow(client.textRenderer, "DIMENSION  " + dimension + "  ·  " + biome,
                    dimensionPosition.x(), dimensionPosition.y(), 0xFFB8C4D8);
            y += 12;
        }
        if (EmberFeatures.enabled("keystrokes", window)) {
            renderKeystrokes(context, client, window);
        }
        if (EmberFeatures.enabled("bedwars", window)) {
            renderBedWars(context, client);
        }
        if (EmberFeatures.enabled("memory", window)) {
            Runtime runtime = Runtime.getRuntime();
            long usedMiB = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L);
            long maxMiB = runtime.maxMemory() / (1024L * 1024L);
            var layout = EmberHudLayout.get("memory", 8, y);
            context.drawTextWithShadow(client.textRenderer,
                    "JAVA HEAP  " + usedMiB + " / " + maxMiB + " MiB",
                    layout.x(), layout.y(), 0xFFB8C4D8);
            y += 12;
        }
        if (EmberFeatures.enabled("session", window)) {
            long elapsed = EmberSessionTracker.elapsedSeconds();
            String duration = String.format(java.util.Locale.ROOT, "%02d:%02d:%02d", elapsed / 3600, (elapsed / 60) % 60, elapsed % 60);
            var layout = EmberHudLayout.get("session", 8, y);
            context.drawTextWithShadow(client.textRenderer, "SESSION " + duration + "  ·  DEATHS " + EmberSessionTracker.snapshot().deaths(), layout.x(), layout.y(), 0xFFB8C4D8);
        }
    }

    private static void renderInventory(DrawContext context, MinecraftClient client) {
        var inventory = client.player.getInventory();
        int slotSize = 22;
        int gap = 3;
        int totalWidth = 9 * slotSize + 8 * gap;
        int defaultX = Math.max(4, (client.getWindow().getScaledWidth() - totalWidth) / 2);
        int defaultY = Math.max(4, client.getWindow().getScaledHeight() - 86);
        var layout = EmberHudLayout.get("inventory", defaultX, defaultY);
        int x = layout.x();
        int y = layout.y();
        context.fill(x - 5, y - 5, x + totalWidth + 5, y + 57, 0xAA101725);
        context.fill(x - 5, y - 5, x + totalWidth + 5, y - 3, 0xFF9B7BFF);
        context.drawTextWithShadow(client.textRenderer, "HOTBAR  /  INVENTORY", x, y - 17, 0xFFF0EAFE);
        for (int slot = 0; slot < 9; slot++) {
            int slotX = x + slot * (slotSize + gap);
            var stack = inventory.getStack(slot);
            context.fill(slotX, y, slotX + slotSize, y + slotSize, 0xCC1A2639);
            if (!stack.isEmpty()) {
                context.drawItem(stack, slotX + 3, y + 3);
                if (stack.getCount() > 1) {
                    context.drawTextWithShadow(client.textRenderer, Integer.toString(stack.getCount()),
                            slotX + 13, y + 13, 0xFFFFFFFF);
                }
            }
            context.drawCenteredTextWithShadow(client.textRenderer, Integer.toString(slot + 1),
                    slotX + slotSize / 2, y + 25, 0xFF91A0B8);
        }
        var held = client.player.getMainHandStack();
        String heldName = held.isEmpty() ? "EMPTY" : held.getName().getString() + " x" + held.getCount();
        if (!held.isEmpty() && held.getMaxDamage() > 0) {
            heldName += "  ·  " + Math.max(0, held.getMaxDamage() - held.getDamage()) + "/" + held.getMaxDamage();
        }
        int attackReady = Math.round(client.player.getAttackCooldownProgress(0.0F) * 100.0F);
        context.drawTextWithShadow(client.textRenderer,
                "HELD  " + heldName + "  ·  ATTACK  " + attackReady + "%",
                x, y + 42, 0xFFB8C4D8);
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
        String timer = snapshot.secondsRemaining().map(seconds -> String.format(java.util.Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60)).orElse("--:--");
        context.drawTextWithShadow(client.textRenderer, "TIME  " + timer, x, y, 0xFFB8C4D8);
        y += 13;
        context.drawTextWithShadow(client.textRenderer, "IRON " + snapshot.resources().getOrDefault("iron", 0)
                + "   GOLD " + snapshot.resources().getOrDefault("gold", 0), x, y, 0xFFD5DDF0);
        y += 13;
        context.drawTextWithShadow(client.textRenderer, "DIAMOND " + snapshot.resources().getOrDefault("diamond", 0)
                + "   EMERALD " + snapshot.resources().getOrDefault("emerald", 0), x, y, 0xFFD5DDF0);
        y += 13;
        if (snapshot.bedAlive().isEmpty()) {
            context.drawTextWithShadow(client.textRenderer, "BED DATA  NOT DETECTED", x, y, 0xFF91A0B8);
        } else {
            String beds = snapshot.bedAlive().entrySet().stream()
                    .map(entry -> entry.getKey().toUpperCase(java.util.Locale.ROOT) + (entry.getValue() ? " ✓" : " ×"))
                    .collect(java.util.stream.Collectors.joining("  "));
            context.drawTextWithShadow(client.textRenderer, beds, x, y, 0xFFB8C4D8);
        }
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
        int fill = down ? 0xFF7654C8 : 0xCC172033;
        context.fill(x, y, x + 22, y + 20, fill);
        context.drawCenteredTextWithShadow(client.textRenderer, label, x + 11, y + 6, 0xFFFFFFFF);
    }
}
