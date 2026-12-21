package dev.emberclient.fabric;

import java.util.function.BooleanSupplier;

import net.minecraft.client.Minecraft;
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

        addToggle(firstColumn, top + 24, "FPS", EmberFabricClient::isFpsEnabled,
                EmberFabricClient::toggleFps);
        addToggle(secondColumn, top + 24, "Coordinates", EmberFabricClient::isCoordinatesEnabled,
                EmberFabricClient::toggleCoordinates);
        addToggle(firstColumn, top + 54, "Keystrokes", EmberFabricClient::isKeystrokesEnabled,
                EmberFabricClient::toggleKeystrokes);
        addToggle(secondColumn, top + 54, "Focus", EmberFabricClient::isFocusEnabled,
                EmberFabricClient::toggleFocus);

        addRenderableWidget(Button.builder(Component.literal("Close"),
                        button -> Minecraft.getInstance().setScreen(null))
                .bounds(left + 18, top + 112, PANEL_WIDTH - 36, 20)
                .build());
    }

    private void addToggle(int x, int y, String label, BooleanSupplier state, Runnable toggle) {
        Button button = Button.builder(toggleLabel(label, state), widget -> {
                    toggle.run();
                    widget.setMessage(toggleLabel(label, state));
                })
                .bounds(x, y, 122, 20)
                .build();
        addRenderableWidget(button);
    }

    private static Component toggleLabel(String label, BooleanSupplier state) {
        return Component.literal(label + ": " + (state.getAsBoolean() ? "ON" : "OFF"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
