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
            reply("EMBER commands: .ember clickgui open | .ember features | .ember toggle <id> | .ember mode <id> <toggle|hold>");
            return;
        }
        switch (args[1].toLowerCase(java.util.Locale.ROOT)) {
            case "gui" -> client.gui.setScreen(new EmberClickScreen26());
            case "clickgui" -> {
                if (args.length > 2 && "open".equalsIgnoreCase(args[2])) client.gui.setScreen(new EmberClickScreen26());
                else reply("Usage: .ember clickgui open");
            }
            case "features", "list", "modules" -> {
                for (EmberFeatures26.Feature feature : EmberFeatures26.all()) {
                    reply(feature.id + "  [" + (feature.active() ? "ON" : "OFF") + "]  "
                            + feature.mode.name().toLowerCase(java.util.Locale.ROOT));
                }
            }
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

    private static void reply(String message) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) client.player.displayClientMessage(Component.literal("EMBER  ·  " + message), false);
    }
}
