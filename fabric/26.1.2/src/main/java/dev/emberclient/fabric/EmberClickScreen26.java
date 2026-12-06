package dev.emberclient.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Compact extracted-render-state control panel for the 26.x adapter. */
public final class EmberClickScreen26 extends Screen {
    public EmberClickScreen26() {
        super(Component.literal("EMBER Client"));
    }

    @Override
    protected void init() {
        int left = (width - 360) / 2;
        int top = (height - 190) / 2;
        addRenderableWidget(Button.builder(
                Component.literal("Toggle HUD"),
                button -> EmberFabricClient26.toggleHud()
        ).bounds(left + 24, top + 78, 150, 28).build());
        addRenderableWidget(Button.builder(
                Component.literal("Close"),
                button -> Minecraft.getInstance().gui.setScreen(null)
        ).bounds(left + 186, top + 78, 150, 28).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int left = (width - 360) / 2;
        int top = (height - 190) / 2;
        graphics.fill(0, 0, width, height, 0xA8050810);
        graphics.fill(left, top, left + 360, top + 190, 0xF0101725);
        graphics.fill(left, top, left + 360, top + 3, 0xFF9B7BFF);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.text(Minecraft.getInstance().font, "EMBER  /  CONTROL CENTRE",
                left + 24, top + 24, 0xFFF7F4FF, true);
        graphics.text(Minecraft.getInstance().font, "26.x SDL input adapter · F6 toggles HUD · F7 opens this panel",
                left + 24, top + 48, 0xFF91A0B8, true);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
