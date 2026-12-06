package dev.emberclient.fabric;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Premium dark in-game module browser for EMBER. */
public final class EmberClickScreen extends Screen {
    private static final int PANEL_WIDTH = 540;
    private static final int PANEL_HEIGHT = 326;
    private static final int ACCENT = 0xFF9B7BFF;
    private static final int MUTED = 0xFF91A0B8;

    public EmberClickScreen() {
        super(Text.literal("EMBER Client"));
    }

    @Override
    protected void init() {
        clearChildren();
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int contentLeft = left + 174;
        int cardWidth = 164;
        int cardHeight = 72;
        int gap = 12;

        addFeatureButton("fps", contentLeft, top + 94, cardWidth, cardHeight);
        addFeatureButton("coords", contentLeft + cardWidth + gap, top + 94, cardWidth, cardHeight);
        addFeatureButton("keystrokes", contentLeft, top + 178, cardWidth, cardHeight);
        addFeatureButton("focus", contentLeft + cardWidth + gap, top + 178, cardWidth, cardHeight);

        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> close())
                .dimensions(left + PANEL_WIDTH - 106, top + PANEL_HEIGHT - 42, 86, 26)
                .build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Reset HUD"), button -> {
            EmberFeatures.set("fps", false);
            EmberFeatures.set("coords", false);
            EmberFeatures.set("keystrokes", false);
            init();
        }).dimensions(left + 174, top + PANEL_HEIGHT - 42, 100, 26).build());
    }

    private void addFeatureButton(String id, int x, int y, int width, int height) {
        EmberFeatures.Feature feature = EmberFeatures.get(id);
        if (feature == null) return;
        addDrawableChild(ButtonWidget.builder(featureLabel(feature), button -> {
            if (feature.mode == EmberFeatures.Mode.TOGGLE) {
                EmberFeatures.toggle(feature.id);
                button.setMessage(featureLabel(feature));
            }
        }).dimensions(x, y, width, height).build());
    }

    private static Text featureLabel(EmberFeatures.Feature feature) {
        String state = feature.mode == EmberFeatures.Mode.HOLD
                ? "HOLD" : (feature.toggled ? "ON" : "OFF");
        return Text.literal(feature.name + "\n" + state + "  ·  " + EmberFeatures.keyName(feature));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int right = left + PANEL_WIDTH;
        int bottom = top + PANEL_HEIGHT;

        context.fill(0, 0, this.width, this.height, 0xB8050810);
        context.fill(left, top, right, bottom, 0xF0101725);
        context.fill(left, top, right, top + 3, ACCENT);
        context.fill(left + 1, top + 3, right - 1, bottom - 1, 0xFF111A2A);
        context.fill(left + 1, top + 62, right - 1, top + 63, 0xFF273248);
        context.fill(left + 1, top + 64, left + 156, bottom - 1, 0xFF0D1421);
        context.fill(left + 156, top + 64, left + 157, bottom - 1, 0xFF273248);

        context.drawTextWithShadow(textRenderer, "EMBER", left + 20, top + 18, 0xFFF7F4FF);
        context.drawTextWithShadow(textRenderer, "CLIENT  /  CONTROL CENTRE", left + 94, top + 20, ACCENT);
        context.drawTextWithShadow(textRenderer, "A cleaner way to configure your game", left + 20, top + 43, MUTED);

        context.drawTextWithShadow(textRenderer, "MODULES", left + 18, top + 84, ACCENT);
        context.drawTextWithShadow(textRenderer, "HUD & INPUT", left + 174, top + 72, 0xFFF0F3FA);
        context.drawTextWithShadow(textRenderer, "Click a module to toggle it. Hold modules activate only while held.", left + 174, top + 84, MUTED);

        context.drawTextWithShadow(textRenderer, "OVERVIEW", left + 18, top + 82, MUTED);
        context.drawTextWithShadow(textRenderer, "Right Shift", left + 18, top + 110, 0xFFF0F3FA);
        context.drawTextWithShadow(textRenderer, "Open / close GUI", left + 18, top + 124, MUTED);
        context.drawTextWithShadow(textRenderer, "F6  ·  FPS", left + 18, top + 158, MUTED);
        context.drawTextWithShadow(textRenderer, "F7  ·  Coordinates", left + 18, top + 176, MUTED);
        context.drawTextWithShadow(textRenderer, "F8  ·  Keystrokes", left + 18, top + 194, MUTED);
        context.drawTextWithShadow(textRenderer, "L-ALT  ·  Focus", left + 18, top + 212, MUTED);
        context.drawTextWithShadow(textRenderer, "COMMAND LINE", left + 18, top + 258, ACCENT);
        context.drawTextWithShadow(textRenderer, ".ember help", left + 18, top + 278, 0xFFF0F3FA);

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
