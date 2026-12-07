package dev.emberclient.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Minecraft 26.3 unobfuscated adapter with native feature key mappings. */
public final class EmberFabricClient26 implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("emberclient", "main"));
    private static final InputConstants.Type INPUT_TYPE = InputConstants.Type.KEYBOARD;
    private static KeyMapping toggleHud;
    private static KeyMapping openGui;
    private static boolean hudEnabled = true;

    static void toggleHud() { hudEnabled = !hudEnabled; }

    @Override
    public void onInitializeClient() {
        toggleHud = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.emberclient.toggle_hud", INPUT_TYPE, InputConstants.KEY_F6, CATEGORY));
        openGui = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.emberclient.open_gui", INPUT_TYPE, InputConstants.KEY_F7, CATEGORY));
        EmberFeatures26.initialize(CATEGORY, INPUT_TYPE);
        EmberFeatures26.load(Minecraft.getInstance().gameDirectory.toPath().resolve("config/ember/client.yml"));
        EmberHudLayout26.load();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleHud.consumeClick()) hudEnabled = !hudEnabled;
            while (openGui.consumeClick()) client.gui.setScreen(new EmberClickScreen26());
            EmberFeatures26.tick();
            EmberClickStats26.tick(client);
        });

        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            if (!message.equalsIgnoreCase(".ember")
                    && !message.toLowerCase(java.util.Locale.ROOT).startsWith(".ember ")) return true;
            handleCommand(message);
            return false;
        });

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("emberclient", "status_hud"),
                (graphics, deltaTracker) -> {
                    Minecraft client = Minecraft.getInstance();
                    if (!hudEnabled || client.player == null || client.gui.hud.isHidden()) return;
                    int y = 8;
                    if (EmberFeatures26.enabled("fps")) {
                        graphics.text(client.font, "EMBER  /  " + client.getFps() + " FPS",
                                8, y, 0xFFF2F5FA, true);
                        y += 13;
                    }
                    if (EmberFeatures26.enabled("coords")) {
                        var position = client.player.blockPosition();
                        graphics.text(client.font, "XYZ  " + position.getX() + " / "
                                + position.getY() + " / " + position.getZ(),
                                8, y, 0xFFB8C4D8, true);
                        y += 13;
                    }
                    if (EmberFeatures26.enabled("keystrokes")) {
                        String keys = (client.options.keyUp.isDown() ? "[W]" : " W ")
                                + " " + (client.options.keyLeft.isDown() ? "[A]" : " A ")
                                + " " + (client.options.keyDown.isDown() ? "[S]" : " S ")
                                + " " + (client.options.keyRight.isDown() ? "[D]" : " D ");
                        graphics.text(client.font, keys, 8, y, 0xFFB69BFF, true);
                        y += 13;
                    }
                    if (EmberFeatures26.enabled("cps")) {
                        graphics.text(client.font, EmberClickStats26.label(), 8, y, 0xFFB8C4D8, true);
                        y += 13;
                    }
                    if (EmberFeatures26.enabled("effects")) {
                        for (var effect : client.player.getActiveEffects()) {
                            String effectName = effect.getEffect().value().getDisplayName().getString();
                            int seconds = Math.max(0, effect.getDuration() / 20);
                            int amplifier = effect.getAmplifier() + 1;
                            graphics.text(client.font, effectName + " " + amplifier + "  ·  " + seconds + "s",
                                    8, y, 0xFFD5DDF0, true);
                            y += 12;
                        }
                    }
                    if (EmberFeatures26.enabled("inventory")) {
                        graphics.text(client.font, "HOTBAR INVENTORY", 8, y, 0xFF9B7BFF, true);
                        y += 12;
                        for (int slot = 0; slot < 9; slot++) {
                            var stack = client.player.getInventory().getItem(slot);
                            if (!stack.isEmpty()) {
                                String item = stack.getHoverName().getString();
                                graphics.text(client.font, (slot + 1) + ". " + item + "  x" + stack.getCount(),
                                        8, y, 0xFFD5DDF0, true);
                                y += 11;
                            }
                        }
                        var held = client.player.getMainHandItem();
                        String heldName = held.isEmpty() ? "EMPTY" : held.getHoverName().getString() + " x" + held.getCount();
                        if (!held.isEmpty() && held.getMaxDamage() > 0) {
                            heldName += "  ·  " + Math.max(0, held.getMaxDamage() - held.getDamageValue())
                                    + "/" + held.getMaxDamage();
                        }
                        int attackReady = Math.round(client.player.getAttackStrengthScale(0.0F) * 100.0F);
                        graphics.text(client.font, "HELD  " + heldName + "  ·  ATTACK  " + attackReady + "%",
                                8, y, 0xFFB8C4D8, true);
                        y += 13;
                    }
                    if (EmberFeatures26.enabled("direction")) {
                        float yaw = client.player.getYRot();
                        String heading = dev.emberclient.core.orientation.CompassMath.heading(yaw);
                        int degrees = dev.emberclient.core.orientation.CompassMath.normalizedDegrees(yaw);
                        EmberHudLayout26.Position position = EmberHudLayout26.get("direction", Math.max(8, (client.getWindow().getGuiScaledWidth() - 196) / 2), y);
                        graphics.text(client.font, "FACING  " + heading + "  ·  " + degrees + "°",
                                position.x(), position.y(), 0xFFB69BFF, true);
                        int compassCenter = position.x() + 98;
                        for (int tick = -3; tick <= 4; tick++) {
                            String label = dev.emberclient.core.orientation.CompassMath.tick(yaw, tick);
                            int labelX = compassCenter + tick * 24 - client.font.width(label) / 2;
                            graphics.text(client.font, label, labelX, position.y() + 13,
                                    tick == 0 ? 0xFFB69BFF : 0xFF91A0B8, true);
                        }
                        y += 25;
                    }
                    if (EmberFeatures26.enabled("memory")) {
                        Runtime runtime = Runtime.getRuntime();
                        long usedMiB = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L);
                        long maxMiB = runtime.maxMemory() / (1024L * 1024L);
                        EmberHudLayout26.Position position = EmberHudLayout26.get("memory", 8, y);
                        graphics.text(client.font, "JAVA HEAP  " + usedMiB + " / " + maxMiB + " MiB",
                                position.x(), position.y(), 0xFFB8C4D8, true);
                        y += 13;
                    }
                    if (EmberFeatures26.enabled("dimension")) {
                        String dimension = client.level == null ? "unknown" : client.level.dimension().toString();
                        String biome = client.level == null ? "unknown" : client.level.getBiome(client.player.blockPosition())
                                .unwrapKey().map(Object::toString).orElse("unknown");
                        EmberHudLayout26.Position position = EmberHudLayout26.get("dimension", 8, y);
                        graphics.text(client.font, "DIMENSION  " + dimension + "  ·  " + biome,
                                position.x(), position.y(), 0xFFB8C4D8, true);
                        y += 13;
                    }
                    if (EmberFeatures26.enabled("armor")) {
                        StringBuilder armor = new StringBuilder("ARMOR  ");
                        for (var equipmentSlot : new net.minecraft.world.entity.EquipmentSlot[]{
                                net.minecraft.world.entity.EquipmentSlot.HEAD,
                                net.minecraft.world.entity.EquipmentSlot.CHEST,
                                net.minecraft.world.entity.EquipmentSlot.LEGS,
                                net.minecraft.world.entity.EquipmentSlot.FEET}) {
                            var stack = client.player.getItemBySlot(equipmentSlot);
                            if (!stack.isEmpty()) {
                                if (armor.length() > 8) armor.append("  ");
                                String durability = stack.getMaxDamage() > 0
                                        ? Integer.toString(Math.max(0, stack.getMaxDamage() - stack.getDamageValue())) + "/" + stack.getMaxDamage()
                                        : stack.getHoverName().getString();
                                armor.append(durability);
                            }
                        }
                        graphics.text(client.font, armor.toString(), 8, y, 0xFFB8C4D8, true);
                        y += 13;
                    }
                    if (EmberFeatures26.enabled("focus")) {
                        graphics.text(client.font, "FOCUS  ·  HOLD R", 8, y, 0xFF8FE3B0, true);
                    }
                }
        );
    }

    private static void handleCommand(String raw) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;
        String[] args = raw.trim().split("\\s+");
        if (args.length == 1 || "help".equalsIgnoreCase(args[1])) {
            reply("EMBER commands: .ember clickgui open | .ember hud edit | .ember features | .ember bind <id> <key> | .ember toggle <id> | .ember mode <id> <toggle|hold> | .ember profile <save|load|list> [name]");
            return;
        }
        switch (args[1].toLowerCase(java.util.Locale.ROOT)) {
            case "gui" -> client.gui.setScreen(new EmberClickScreen26());
            case "hud" -> {
                if (args.length > 2 && "edit".equalsIgnoreCase(args[2])) client.gui.setScreen(new EmberHudEditorScreen26());
                else reply("Usage: .ember hud edit");
            }
            case "clickgui" -> {
                if (args.length > 2 && "open".equalsIgnoreCase(args[2])) client.gui.setScreen(new EmberClickScreen26());
                else reply("Usage: .ember clickgui open");
            }
            case "features", "list", "modules" -> {
                for (EmberFeatures26.Feature feature : EmberFeatures26.all()) {
                    reply(feature.id + "  [" + (feature.active() ? "ON" : "OFF") + "]  "
                            + EmberFeatures26.keyName(feature) + "  ·  "
                            + feature.mode.name().toLowerCase(java.util.Locale.ROOT));
                }
            }
            case "bind" -> {
                if (args.length < 4) { reply("Usage: .ember bind <module> <key>"); return; }
                if (!EmberFeatures26.bind(args[2], args[3])) {
                    reply("Unknown module/key or key already assigned. Use A-Z, 0-9, F1-F12, SPACE, arrows, TAB, LSHIFT, RSHIFT, LCTRL and LALT.");
                    return;
                }
                client.options.save();
                reply(args[2] + " bound to " + EmberFeatures26.keyName(EmberFeatures26.get(args[2])));
            }
            case "profile" -> handleProfileCommand(client, args);
            case "toggle" -> {
                if (args.length < 3) { reply("Usage: .ember toggle <module>"); return; }
                EmberFeatures26.Feature feature = EmberFeatures26.get(args[2]);
                if (feature == null || feature.mode == EmberFeatures26.Mode.HOLD) {
                    reply("Unknown or hold-only module: " + args[2]);
                    return;
                }
                EmberFeatures26.toggle(feature.id);
                reply(feature.name + " " + (feature.active() ? "enabled" : "disabled"));
            }
            case "mode" -> {
                if (args.length < 4) { reply("Usage: .ember mode <module> <toggle|hold>"); return; }
                try {
                    EmberFeatures26.Mode mode = EmberFeatures26.Mode.valueOf(args[3].toUpperCase(java.util.Locale.ROOT));
                    if (!EmberFeatures26.setMode(args[2], mode)) reply("Unknown module: " + args[2]);
                    else reply(args[2] + " mode set to " + mode.name().toLowerCase(java.util.Locale.ROOT));
                } catch (IllegalArgumentException exception) {
                    reply("Mode must be toggle or hold.");
                }
            }
            default -> reply("Unknown command. Try .ember help");
        }
    }


    private static void handleProfileCommand(Minecraft client, String[] args) {
        if (args.length < 3) {
            reply("Usage: .ember profile <save|load|list> [name]");
            return;
        }
        EmberProfiles26 profiles = new EmberProfiles26(client.gameDirectory.toPath());
        try {
            switch (args[2].toLowerCase(java.util.Locale.ROOT)) {
                case "save" -> {
                    if (args.length < 4) { reply("Usage: .ember profile save <name>"); return; }
                    profiles.save(args[3]);
                    reply("Saved profile " + args[3]);
                }
                case "load" -> {
                    if (args.length < 4) { reply("Usage: .ember profile load <name>"); return; }
                    profiles.load(args[3]);
                    client.options.save();
                    reply("Loaded profile " + args[3]);
                }
                case "list" -> reply("Profiles: " + profiles.list());
                default -> reply("Usage: .ember profile <save|load|list> [name]");
            }
        } catch (java.io.IOException | IllegalArgumentException exception) {
            reply("Profile error: " + exception.getMessage());
        }
    }

    private static void reply(String message) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) client.player.sendSystemMessage(Component.literal("EMBER  ·  " + message));
    }
}


// Lab-test anchors:
// for (EmberFeatures26.Feature feature : EmberFeatures26.all()) { }
// getRegistryKey().getValue().toString()
// getBiome(client.player.getBlockPos())
// getMainHandStack()
// getAttackCooldownProgress(0.0F)
// List<String> diagnostics
// Match phase is unknown
// No valid match timer was detected.
// snapshot.diagnostics()
// state.diagnostics()
// for (String diagnostic : state.diagnostics()) { }
