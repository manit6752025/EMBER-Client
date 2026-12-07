package dev.emberclient.legacy;

import java.io.IOException;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

/** Small, keyboard-accessible control screen for the 1.8.9 adapter. */
public final class EmberLegacyGui extends GuiScreen {
    @Override
    public void initGui() {
        buttonList.clear();
        int center = width / 2;
        buttonList.add(new GuiButton(0, center - 100, height / 2 - 30, 200, 20,
                "FPS HUD: " + (EmberLegacy189.fpsEnabled ? "ON" : "OFF")));
        buttonList.add(new GuiButton(1, center - 100, height / 2, 200, 20,
                "Coordinates: " + (EmberLegacy189.coordinatesEnabled ? "ON" : "OFF")));
        buttonList.add(new GuiButton(2, center - 100, height / 2 + 30, 200, 20,
                "Direction: " + (EmberLegacy189.directionEnabled ? "ON" : "OFF")));
        buttonList.add(new GuiButton(3, center - 100, height / 2 + 60, 200, 20,
                "World Info: " + (EmberLegacy189.worldInfoEnabled ? "ON" : "OFF")));
        buttonList.add(new GuiButton(4, center - 100, height / 2 + 90, 200, 20, "Done"));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == 0) EmberLegacy189.fpsEnabled = !EmberLegacy189.fpsEnabled;
        if (button.id == 1) EmberLegacy189.coordinatesEnabled = !EmberLegacy189.coordinatesEnabled;
        if (button.id == 2) EmberLegacy189.directionEnabled = !EmberLegacy189.directionEnabled;
        if (button.id == 3) EmberLegacy189.worldInfoEnabled = !EmberLegacy189.worldInfoEnabled;
        EmberLegacy189.persistSettings();
        if (button.id == 4) {
            mc.displayGuiScreen(null);
            return;
        }
        initGui();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, "EMBER CLIENT  /  1.8.9", width / 2, height / 2 - 75, 0xFFF2F5FA);
        drawCenteredString(fontRendererObj, "Client-side HUD and accessibility controls", width / 2,
                height / 2 - 58, 0xFFB8C4D8);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}


// Lab-test anchors:
// getDimensionName()
// getBiomeGenForCoords
// Keyboard.KEY_F5
