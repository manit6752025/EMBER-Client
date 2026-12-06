package dev.emberclient.fabric;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** In-game keybind editor with press-to-capture and toggle/hold modes. */
public final class EmberKeybindScreen extends Screen {
    private static final int WIDTH = 520;
    private static final int HEIGHT = 360;
    private String capturingId;
    private String captureError;

    public EmberKeybindScreen() {
        super(Text.literal("EMBER Keybinds"));
    }

    @Override
    protected void init() {
        clearChildren();
        int left = (width - WIDTH) / 2;
        int top = (height - HEIGHT) / 2;
        int index = 0;
        for (EmberFeatures.Feature feature : EmberFeatures.all()) {
            int column = index % 2;
            int row = index / 2;
            int x = left + 16 + column * 248;
            int y = top + 72 + row * 48;
            addDrawableChild(ButtonWidget.builder(bindLabel(feature), button -> {
                capturingId = feature.id;
                button.setMessage(Text.literal("Press a key... (Esc cancels)"));
            }).dimensions(x, y, 150, 28).build());
            addDrawableChild(ButtonWidget.builder(modeLabel(feature), button -> {
                feature.mode = feature.mode == EmberFeatures.Mode.TOGGLE
                        ? EmberFeatures.Mode.HOLD : EmberFeatures.Mode.TOGGLE;
                EmberFeatures.save(MinecraftConfig.path());
                button.setMessage(modeLabel(feature));
            }).dimensions(x + 156, y, 76, 28).build());
            index++;
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> close())
                .dimensions(left + WIDTH - 96, top + HEIGHT - 38, 80, 24).build());
    }

    private static Text bindLabel(EmberFeatures.Feature feature) {
        return Text.literal(feature.name + "  ·  " + EmberFeatures.keyName(feature));
    }

    private static Text modeLabel(EmberFeatures.Feature feature) {
        return Text.literal(feature.mode.name());
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int keyCode = input.key();
        if (capturingId != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                capturingId = null;
                captureError = null;
                init();
                return true;
            }
            EmberFeatures.Feature feature = EmberFeatures.get(capturingId);
            EmberFeatures.Feature conflict = EmberFeatures.keyConflict(keyCode, capturingId);
            if (feature != null && EmberFeatures.supportedKey(keyCode)
                    && keyCode != GLFW.GLFW_KEY_RIGHT_SHIFT && conflict == null) {
                feature.key = keyCode;
                EmberFeatures.save(MinecraftConfig.path());
                capturingId = null;
                captureError = null;
                init();
            } else {
                captureError = keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT
                        ? "Right Shift is reserved for the ClickGUI."
                        : conflict != null ? "Already used by " + conflict.id : "Unsupported key. Choose a keyboard key.";
            }
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int left = (width - WIDTH) / 2;
        int top = (height - HEIGHT) / 2;
        context.fill(0, 0, width, height, 0xC8050810);
        context.fill(left, top, left + WIDTH, top + HEIGHT, 0xF0101725);
        context.fill(left, top, left + WIDTH, top + 3, 0xFF9B7BFF);
        context.drawTextWithShadow(textRenderer, "EMBER  /  KEYBIND EDITOR", left + 18, top + 18, 0xFFF7F4FF);
        context.drawTextWithShadow(textRenderer, "Choose a binding, press a key, then choose TOGGLE or HOLD.", left + 18, top + 42, 0xFF91A0B8);
        if (capturingId != null) {
            context.drawTextWithShadow(textRenderer, "WAITING FOR KEY  ·  " + capturingId.toUpperCase(java.util.Locale.ROOT), left + 18, top + 56, 0xFFB69BFF);
            if (captureError != null) context.drawTextWithShadow(textRenderer, captureError, left + 280, top + 56, 0xFFFF9A9A);
        }
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() { return false; }
}
