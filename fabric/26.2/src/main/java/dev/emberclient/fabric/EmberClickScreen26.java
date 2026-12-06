package dev.emberclient.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Native 26.x module dashboard with toggle and hold-mode controls. */
public final class EmberClickScreen26 extends Screen {
    public EmberClickScreen26() {
        super(Component.literal("EMBER Client"));
    }

    private static Component featureLabel(String id) {
        EmberFeatures26.Feature feature = EmberFeatures26.get(id);
        return Component.literal(feature.name + "  [" + (feature.active() ? "ON" : "OFF") + "]  ·  " + EmberFeatures26.keyName(feature));
    }

    private void addFeatureButton(String id, int x, int y) {
        addRenderableWidget(Button.builder(featureLabel(id), button -> {
            EmberFeatures26.toggle(id);
            button.setMessage(featureLabel(id));
        }).bounds(x, y, 174, 28).build());
    }

    @Override
    protected void init() {
        int left = (width - 420) / 2;
        int top = (height - 310) / 2;
        addFeatureButton("fps", left + 24, top + 82);
        addFeatureButton("coords", left + 222, top + 82);
        addFeatureButton("keystrokes", left + 24, top + 118);
        addRenderableWidget(Button.builder(
                Component.literal("Focus " + EmberFeatures26.keyName(EmberFeatures26.get("focus")) + " mode: " + EmberFeatures26.get("focus").mode.name()),
                button -> {
                    EmberFeatures26.Feature focus = EmberFeatures26.get("focus");
                    EmberFeatures26.setMode("focus", focus.mode == EmberFeatures26.Mode.HOLD
                            ? EmberFeatures26.Mode.TOGGLE : EmberFeatures26.Mode.HOLD);
                    button.setMessage(Component.literal("Focus " + EmberFeatures26.keyName(focus) + " mode: " + focus.mode.name()));
                }
        ).bounds(left + 222, top + 118, 174, 28).build());
        addFeatureButton("cps", left + 24, top + 154);
        addFeatureButton("effects", left + 222, top + 154);
        addFeatureButton("inventory", left + 24, top + 190);
        addFeatureButton("direction", left + 222, top + 190);
        addFeatureButton("armor", left + 24, top + 226);
        addRenderableWidget(Button.builder(Component.literal("Close"), button ->
                Minecraft.getInstance().gui.setScreen(null)
        ).bounds(left + 160, top + 270, 100, 26).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int left = (width - 420) / 2;
        int top = (height - 290) / 2;
        graphics.fill(0, 0, width, height, 0xA8050810);
        graphics.fill(left, top, left + 420, top + 310, 0xF0101725);
        graphics.fill(left, top, left + 420, top + 3, 0xFF9B7BFF);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.text(Minecraft.getInstance().font, "EMBER  /  CONTROL CENTRE",
                left + 24, top + 24, 0xFFF7F4FF, true);
        graphics.text(Minecraft.getInstance().font, "F6 master HUD  ·  F7 ClickGUI  ·  .ember features",
                left + 24, top + 48, 0xFF91A0B8, true);
        graphics.text(Minecraft.getInstance().font, "P effects  ·  O CPS  ·  F8 FPS  ·  F9 coordinates  ·  F10 keystrokes  ·  R focus hold",
                left + 24, top + 64, 0xFFB69BFF, true);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
