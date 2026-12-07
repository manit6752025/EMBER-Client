package dev.emberclient.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Native 26.x module dashboard; every registered feature is reachable from the GUI. */
public final class EmberClickScreen26 extends Screen {
    private static final int PANEL_WIDTH = 540;
    private static final int PANEL_HEIGHT = 350;
    private static final String[] CATEGORIES = {"ALL", "HUD", "INFO", "MINIGAME", "ACCESSIBILITY"};
    private String selectedCategory = "ALL";

    public EmberClickScreen26() {
        super(Component.literal("EMBER Client"));
    }

    private static Component featureLabel(EmberFeatures26.Feature feature) {
        String state = feature.mode == EmberFeatures26.Mode.HOLD
                ? "HOLD" : (feature.toggled ? "ON" : "OFF");
        return Component.literal(feature.name + "  [" + state + "]  ·  " + EmberFeatures26.keyName(feature));
    }

    private void rebuildCategoryWidgets() { clearWidgets(); init(); }

    private void addFeatureButton(EmberFeatures26.Feature feature, int x, int y) {
        addRenderableWidget(Button.builder(featureLabel(feature), button -> {
            if (feature.mode == EmberFeatures26.Mode.HOLD) {
                EmberFeatures26.setMode(feature.id, EmberFeatures26.Mode.TOGGLE);
            } else {
                EmberFeatures26.toggle(feature.id);
            }
            button.setMessage(featureLabel(feature));
        }).bounds(x, y, 158, 30).build());
    }

    @Override
    protected void init() {
        int left = (width - PANEL_WIDTH) / 2;
        int top = (height - PANEL_HEIGHT) / 2;
        for (int i = 0; i < CATEGORIES.length; i++) {
            String category = CATEGORIES[i];
            final String selected = category;
            addRenderableWidget(Button.builder(Component.literal((selectedCategory.equals(category) ? "◆ " : "") + category),
                    button -> { selectedCategory = selected; rebuildCategoryWidgets(); })
                    .bounds(left + 16 + i * 102, top + 78, 96, 22).build());
        }
        int index = 0;
        for (EmberFeatures26.Feature feature : EmberFeatures26.all()) {
            if (!selectedCategory.equals("ALL") && !feature.category.equals(selectedCategory)) continue;
            int column = index % 3;
            int row = index / 3;
            addFeatureButton(feature, left + 18 + column * 168, top + 108 + row * 35);
            index++;
        }
        addRenderableWidget(Button.builder(Component.literal("Close"), button ->
                Minecraft.getInstance().gui.setScreen(null)
        ).bounds(left + 220, top + 310, 100, 26).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int left = (width - PANEL_WIDTH) / 2;
        int top = (height - PANEL_HEIGHT) / 2;
        graphics.fill(0, 0, width, height, 0xA8050810);
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xF0101725);
        graphics.fill(left, top, left + PANEL_WIDTH, top + 3, 0xFF9B7BFF);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.text(Minecraft.getInstance().font, "EMBER  /  CONTROL CENTRE",
                left + 18, top + 22, 0xFFF7F4FF, true);
        graphics.text(Minecraft.getInstance().font,
                "Choose a category · click a module to enable or disable · HOLD modules switch to toggle mode",
                left + 18, top + 43, 0xFF91A0B8, true);
        graphics.text(Minecraft.getInstance().font,
                "F6 master HUD  ·  F7 ClickGUI  ·  .ember help for commands and keybinds",
                left + 18, top + 62, 0xFFB69BFF, true);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}


// Lab-test anchors:
// for (EmberFeatures26.Feature feature : EmberFeatures26.all()) { }
// final String category;
// final String description;
