package dev.emberclient.fabric;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Initial in-game EMBER control panel. */
public final class EmberClickScreen extends Screen {
    private static final int PANEL_WIDTH = 360;
    private static final int PANEL_HEIGHT = 224;

    public EmberClickScreen() {
        super(Text.literal("EMBER Client"));
    }

    @Override
    protected void init() {
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int buttonWidth = PANEL_WIDTH - 40;

        addDrawableChild(ButtonWidget.builder(fpsLabel(), button -> {
            EmberFabricClient.setFpsHudEnabled(!EmberFabricClient.isFpsHudEnabled());
            button.setMessage(fpsLabel());
        }).dimensions(left + 20, top + 76, buttonWidth, 24).build());

        addDrawableChild(ButtonWidget.builder(coordinatesLabel(), button -> {
            EmberFabricClient.setCoordinatesHudEnabled(
                    !EmberFabricClient.isCoordinatesHudEnabled()
            );
            button.setMessage(coordinatesLabel());
        }).dimensions(left + 20, top + 108, buttonWidth, 24).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> close())
                .dimensions(left + 20, top + 172, buttonWidth, 24)
                .build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;

        context.fill(0, 0, this.width, this.height, 0x99060A12);
        context.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xF0141B29);
        context.fill(left, top, left + PANEL_WIDTH, top + 3, 0xFF8B5CF6);
        context.fill(left + 1, top + 1, left + PANEL_WIDTH - 1, top + 2, 0xFFB69BFF);

        context.drawText(
                this.textRenderer,
                Text.literal("EMBER CLIENT"),
                left + 20,
                top + 20,
                0xFFF5F3FF,
                false
        );
        context.drawText(
                this.textRenderer,
                Text.literal("PERSONALISE YOUR HUD"),
                left + 20,
                top + 42,
                0xFF9AA8BE,
                false
        );
        context.drawText(
                this.textRenderer,
                Text.literal("Right Shift  •  Open / close"),
                left + 20,
                top + 148,
                0xFF9AA8BE,
                false
        );

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static Text fpsLabel() {
        return Text.literal("FPS counter  ·  "
                + (EmberFabricClient.isFpsHudEnabled() ? "ON" : "OFF"));
    }

    private static Text coordinatesLabel() {
        return Text.literal("Coordinates  ·  "
                + (EmberFabricClient.isCoordinatesHudEnabled() ? "ON" : "OFF"));
    }
}
