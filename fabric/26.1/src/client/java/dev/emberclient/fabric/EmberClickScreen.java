package dev.emberclient.fabric;

import java.util.function.BooleanSupplier;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Toggle screen for the first 26.1 HUD feature port. */
public final class EmberClickScreen extends Screen {
    private static final int PANEL_WIDTH = 292;
    private static final int PANEL_HEIGHT = 190;

    public EmberClickScreen() {
        super(Component.literal("EMBER Client"));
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

        addRenderableWidget(Button.builder(Component.literal("Close"),
                        button -> this.minecraft.setScreen(null))
                .bounds(left + 18, top + 136, PANEL_WIDTH - 36, 20)
                .build());
    }

    private void addToggle(int x, int y, String label, BooleanSupplier state, Runnable toggle) {
        addRenderableWidget(Button.builder(toggleLabel(label, state), widget -> {
                    toggle.run();
                    widget.setMessage(toggleLabel(label, state));
                })
                .bounds(x, y, 122, 20)
                .build());
    }

    private static Component toggleLabel(String label, BooleanSupplier state) {
        return Component.literal(label + ": " + (state.getAsBoolean() ? "ON" : "OFF"));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        graphics.fill(0, 0, this.width, this.height, 0xB0080B14);
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xEE111A2B);
        graphics.fill(left, top, left + PANEL_WIDTH, top + 3, 0xFF9B7BFF);
        graphics.fill(left + 14, top + 42, left + PANEL_WIDTH - 14, top + 43, 0x553E4A62);

        String title = "EMBER CLIENT";
        graphics.text(this.font, title, this.width / 2 - this.font.width(title) / 2,
                top + 15, 0xFFF0EAFE, true);
        String subtitle = "HUD utilities  •  Minecraft 26.1";
        graphics.text(this.font, subtitle, this.width / 2 - this.font.width(subtitle) / 2,
                top + 29, 0xFFB8C4D8, true);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
