package dev.emberclient.fabric;

import java.util.function.BooleanSupplier;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/**
 * Lightweight EMBER ClickGUI for the Minecraft 1.21.9 compatibility port.
 * Right Shift opens this screen; each button immediately updates the HUD.
 */
public final class EmberClickScreen extends Screen {
    private static final int PANEL_WIDTH = 292;
    private static final int PANEL_HEIGHT = 190;

    public EmberClickScreen() {
        super(Text.literal("EMBER Client"));
    }

    @Override
    protected void init() {
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int firstColumn = left + 18;
        int secondColumn = left + 151;

        addToggle(firstColumn, top + 54, "FPS", EmberFabricClient::isFpsEnabled,
                EmberFabricClient::toggleFps);
        addToggle(secondColumn, top + 54, "Coordinates", EmberFabricClient::isCoordinatesEnabled,
                EmberFabricClient::toggleCoordinates);
        addToggle(firstColumn, top + 84, "Keystrokes", EmberFabricClient::isKeystrokesEnabled,
                EmberFabricClient::toggleKeystrokes);
        addToggle(secondColumn, top + 84, "Focus", EmberFabricClient::isFocusEnabled,
                EmberFabricClient::toggleFocus);

        addDrawableChild(ButtonWidget.builder(Text.literal("Close"), button ->
                        this.client.setScreen(null))
                .dimensions(left + 18, top + 136, PANEL_WIDTH - 36, 22)
                .build());
    }

    private void addToggle(int x, int y, String label, BooleanSupplier state, Runnable toggle) {
        ButtonWidget button = ButtonWidget.builder(toggleLabel(label, state), widget -> {
                    toggle.run();
                    widget.setMessage(toggleLabel(label, state));
                })
                .dimensions(x, y, 122, 22)
                .build();
        addDrawableChild(button);
    }

    private static Text toggleLabel(String label, BooleanSupplier state) {
        return Text.literal(label + ": " + (state.getAsBoolean() ? "ON" : "OFF"));
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0xB0080B14);

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        context.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xEE111A2B);
        context.fill(left, top, left + PANEL_WIDTH, top + 3, 0xFF9B7BFF);
        context.fill(left + 14, top + 42, left + PANEL_WIDTH - 14, top + 43, 0x553E4A62);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("EMBER CLIENT"),
                this.width / 2, (this.height - PANEL_HEIGHT) / 2 + 15,
                0xFFF0EAFE
        );
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("HUD utilities  •  Minecraft 1.21.9"),
                this.width / 2, (this.height - PANEL_HEIGHT) / 2 + 29,
                0xFFB8C4D8
        );
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
