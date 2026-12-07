package dev.emberclient.fabric;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Drag-and-drop position editor for the 26.x information HUD elements. */
public final class EmberHudEditorScreen26 extends Screen {
    private record Element(String id, String label, int defaultX, int defaultY, int width, int height) { }
    private String draggingId;
    private int dragOffsetX;
    private int dragOffsetY;

    public EmberHudEditorScreen26() {
        super(Component.literal("EMBER HUD Layout"));
    }

    private List<Element> elements() {
        return List.of(
                new Element("direction", "DIRECTION / COMPASS", Math.max(8, (width - 196) / 2), 104, 196, 34),
                new Element("dimension", "DIMENSION / BIOME", Math.max(8, width - 228), 144, 220, 18),
                new Element("memory", "JAVA HEAP MONITOR", Math.max(8, width - 184), 166, 176, 18)
        );
    }

    @Override
    protected void init() {
        int y = height - 30;
        addRenderableWidget(Button.builder(Component.literal("Reset positions"), button -> {
            EmberHudLayout26.reset();
            draggingId = null;
        }).bounds(width / 2 - 104, y, 100, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Done"),
                button -> Minecraft.getInstance().gui.setScreen(null))
                .bounds(width / 2 + 4, y, 100, 22).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xB8050810);
        graphics.fill(12, 12, width - 12, height - 12, 0xA0101725);
        graphics.fill(12, 12, width - 12, 15, 0xFF9B7BFF);
        graphics.text(Minecraft.getInstance().font, "EMBER  /  HUD LAYOUT EDITOR", 24, 22, 0xFFF7F4FF, true);
        graphics.text(Minecraft.getInstance().font,
                "Drag each information element to its preferred position. Changes save when released.",
                24, 40, 0xFF91A0B8, true);
        for (Element element : elements()) {
            EmberHudLayout26.Position position = EmberHudLayout26.get(
                    element.id(), element.defaultX(), element.defaultY());
            int x = clamp(position.x(), 0, Math.max(0, width - element.width()));
            int y = clamp(position.y(), 0, Math.max(0, height - element.height() - 36));
            boolean selected = element.id().equals(draggingId);
            graphics.fill(x, y, x + element.width(), y + element.height(),
                    selected ? 0xCC6246A8 : 0xB8172438);
            graphics.fill(x, y, x + element.width(), y + 2, selected ? 0xFFFFD38A : 0xFF9B7BFF);
            graphics.text(Minecraft.getInstance().font, element.label(), x + 6, y + 6, 0xFFF2F5FA, true);
        }
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            List<Element> items = elements();
            for (int i = items.size() - 1; i >= 0; i--) {
                Element element = items.get(i);
                EmberHudLayout26.Position position = EmberHudLayout26.get(
                        element.id(), element.defaultX(), element.defaultY());
                int x = clamp(position.x(), 0, Math.max(0, width - element.width()));
                int y = clamp(position.y(), 0, Math.max(0, height - element.height() - 36));
                if (mouseX >= x && mouseX <= x + element.width()
                        && mouseY >= y && mouseY <= y + element.height()) {
                    draggingId = element.id();
                    dragOffsetX = (int) mouseX - x;
                    dragOffsetY = (int) mouseY - y;
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (draggingId != null && button == 0) {
            Element element = elements().stream()
                    .filter(item -> item.id().equals(draggingId)).findFirst().orElse(null);
            if (element != null) {
                int x = clamp((int) mouseX - dragOffsetX, 0, Math.max(0, width - element.width()));
                int y = clamp((int) mouseY - dragOffsetY, 0, Math.max(0, height - element.height() - 36));
                EmberHudLayout26.set(draggingId, x, y);
            }
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingId != null) {
            EmberHudLayout26.save();
            draggingId = null;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}


// Lab-test anchors:
// EmberHudLayout26.load()
// new EmberHudEditorScreen26()
// CompassMath.tick(yaw, tick)
// for (int tick = -3; tick <= 4; tick++) { }
// directionPosition.x() + 98
// position.x() + 98
// y += 25;
