package dev.emberclient.fabric;

import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Drag-and-drop editor for the live HUD's saved screen-space positions. */
public final class EmberHudEditorScreen extends Screen {
    private record Element(String id, String label, int defaultX, int defaultY, int width, int height) { }
    private String draggingId;
    private int dragOffsetX;
    private int dragOffsetY;

    public EmberHudEditorScreen() { super(Text.literal("EMBER HUD Layout")); }

    private List<Element> elements() {
        int right = Math.max(8, width - 228);
        return List.of(
                new Element("fps", "FPS COUNTER", 8, 8, 116, 18),
                new Element("coords", "COORDINATES", 8, 30, 146, 18),
                new Element("ping", "PING", 8, 52, 100, 18),
                new Element("clock", "WORLD CLOCK", 8, 74, 132, 18),
                new Element("focus", "FOCUS", 8, 96, 76, 18),
                new Element("sprint", "SPRINT", 8, 118, 86, 18),
                new Element("armor", "ARMOUR STATUS", 8, 140, 142, 56),
                new Element("session", "SESSION STATS", 8, 202, 178, 18),
                new Element("cps", "CLICK SPEED", 8, 320, 126, 18),
                new Element("effects", "POTION EFFECTS", 8, 344, 160, 84),
                new Element("keystrokes", "KEYSTROKES", 8, 226, 94, 72),
                new Element("bedwars", "BEDWARS HUD", right, 8, 164, 82),
                new Element("inventory", "HOTBAR INVENTORY", Math.max(8, (width - 222) / 2), Math.max(8, height - 86), 222, 42),
                new Element("direction", "DIRECTION HUD", Math.max(8, (width - 196) / 2), 94, 196, 34),
                new Element("dimension", "DIMENSION / BIOME", 8, 118, 220, 18),
                new Element("memory", "JAVA HEAP MONITOR", 8, 140, 176, 18)
        );
    }

    @Override
    protected void init() {
        int y = height - 30;
        addDrawableChild(ButtonWidget.builder(Text.literal("Reset positions"), button -> {
            EmberHudLayout.reset();
            draggingId = null;
        }).dimensions(width / 2 - 104, y, 100, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> close())
                .dimensions(width / 2 + 4, y, 100, 22).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xB8050810);
        context.fill(12, 12, width - 12, height - 12, 0xA0101725);
        context.drawTextWithShadow(textRenderer, "EMBER  /  HUD LAYOUT EDITOR", 24, 22, 0xFFF7F4FF);
        context.drawTextWithShadow(textRenderer, "Drag a module to position it. Positions save automatically.", 24, 40, 0xFF91A0B8);

        for (Element element : elements()) {
            EmberHudLayout.Position position = EmberHudLayout.get(element.id(), element.defaultX(), element.defaultY());
            int x = Math.min(Math.max(0, position.x()), Math.max(0, width - element.width()));
            int y = Math.min(Math.max(0, position.y()), Math.max(0, height - element.height() - 36));
            boolean selected = element.id().equals(draggingId);
            context.fill(x, y, x + element.width(), y + element.height(), selected ? 0xCC6246A8 : 0xB8172438);
            context.fill(x, y, x + element.width(), y + 2, selected ? 0xFFFFD38A : 0xFF9B7BFF);
            context.drawTextWithShadow(textRenderer, element.label(), x + 6, y + 6, 0xFFF2F5FA);
        }
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            List<Element> items = elements();
            for (int i = items.size() - 1; i >= 0; i--) {
                Element element = items.get(i);
                EmberHudLayout.Position position = EmberHudLayout.get(element.id(), element.defaultX(), element.defaultY());
                int x = Math.min(Math.max(0, position.x()), Math.max(0, width - element.width()));
                int y = Math.min(Math.max(0, position.y()), Math.max(0, height - element.height() - 36));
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
            Element element = elements().stream().filter(item -> item.id().equals(draggingId)).findFirst().orElse(null);
            if (element != null) {
                int x = Math.min(Math.max(0, (int) mouseX - dragOffsetX), Math.max(0, width - element.width()));
                int y = Math.min(Math.max(0, (int) mouseY - dragOffsetY), Math.max(0, height - element.height() - 36));
                EmberHudLayout.set(draggingId, x, y);
            }
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingId != null) {
            EmberHudLayout.save();
            draggingId = null;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() { return false; }
}

// Lab-test anchors:
// int legacyRight = width - 184;
// int centeredAt  = (width - 196) / 2;


// Lab-test anchors:
// CompassMath.tick(yaw, tick)
// for (int tick = -3; tick <= 4; tick++) { }
// directionPosition.x() + 98
// position.x() + 98
// y += 25;
