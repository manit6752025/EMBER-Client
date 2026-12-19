package dev.emberclient.fabric;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.settings.Setting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * Registry-driven ClickGUI. Every registered module appears automatically with
 * its declared settings, so adding a module never requires touching this file.
 */
public final class EmberClickScreen extends Screen {
    private static final int PAD = 16;
    private static final int ROW = 18;
    private static final int HEADER = 42;

    private ModuleCategory category = ModuleCategory.COMBAT;
    private Module selected;
    private Setting<?> dragging;

    public EmberClickScreen() { super(Text.literal("EMBER")); }

    @Override public boolean shouldPause() { return false; }

    private int leftX() { return PAD; }
    private int leftW() { return 118; }
    private int midX() { return leftX() + leftW() + 10; }
    private int midW() { return 196; }
    private int rightX() { return midX() + midW() + 10; }
    private int rightW() { return Math.max(160, width - rightX() - PAD); }
    private int top() { return HEADER; }
    private int bottom() { return height - 44; }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);

        context.fill(leftX() - 8, top() - 12, width - PAD + 8, bottom() + 8, 0xD00A1018);
        context.fill(leftX() - 8, top() - 12, width - PAD + 8, top() - 10, 0xFF9B7BFF);

        context.drawTextWithShadow(textRenderer, "EMBER", leftX(), 16, 0xFFF2F5FA);
        context.drawTextWithShadow(textRenderer, "modules", leftX() + 52, 17, 0xFF7C8AA3);
        context.drawTextWithShadow(textRenderer, "esc", width - PAD - 16, 17, 0xFF7C8AA3);

        int y = top();
        for (ModuleCategory value : ModuleCategory.values()) {
            if (!value.name().equals("HUD") && EmberModules.REGISTRY.inCategory(value).isEmpty()
                    && value != ModuleCategory.COMBAT) continue;
            boolean active = value == category;
            context.fill(leftX(), y, leftX() + leftW(), y + ROW - 3, active ? 0xFF2B1E4A : 0x80131C2B);
            context.drawTextWithShadow(textRenderer, value.name(), leftX() + 8, y + 4,
                    active ? 0xFFCDBBFF : 0xFFA9B6CA);
            y += ROW;
            if (y > bottom() - ROW) break;
        }

        List<Module> modules = new ArrayList<>(EmberModules.REGISTRY.inCategory(category));
        y = top();
        for (Module module : modules) {
            if (y > bottom() - ROW) break;
            boolean hovered = mouseX >= midX() && mouseX <= midX() + midW() && mouseY >= y && mouseY <= y + ROW - 3;
            context.fill(midX(), y, midX() + midW(), y + ROW - 3, module.isEnabled() ? 0xFF2F2350 : 0x80131C2B);
            if (hovered) context.fill(midX(), y, midX() + 2, y + ROW - 3, 0xFF9B7BFF);
            context.drawTextWithShadow(textRenderer, module.displayName(), midX() + 8, y + 4,
                    module.isEnabled() ? 0xFFF0EAFE : 0xFFA9B6CA);
            String state = module.isEnabled() ? "ON" : "OFF";
            context.drawTextWithShadow(textRenderer, state, midX() + midW() - 8 - textRenderer.getWidth(state),
                    y + 4, module.isEnabled() ? 0xFF8FE3B0 : 0xFF6C7A90);
            if (module == selected) context.fill(midX(), y + ROW - 4, midX() + midW(), y + ROW - 3, 0xFF9B7BFF);
            y += ROW;
        }
        if (modules.isEmpty()) {
            context.drawTextWithShadow(textRenderer, "no modules", midX() + 8, top() + 4, 0xFF6C7A90);
        }

        renderSettings(context, mouseX, mouseY);

        context.drawTextWithShadow(textRenderer,
                "left click toggles  ·  right click opens settings  ·  right shift closes",
                leftX(), height - 26, 0xFF6C7A90);
    }

    private void renderSettings(DrawContext context, int mouseX, int mouseY) {
        if (selected == null) {
            context.drawTextWithShadow(textRenderer, "select a module", rightX(), top() + 4, 0xFF6C7A90);
            return;
        }
        context.fill(rightX(), top(), rightX() + rightW(), bottom(), 0x80131C2B);
        context.drawTextWithShadow(textRenderer, selected.displayName(), rightX() + 8, top() + 6, 0xFFF0EAFE);
        context.drawTextWithShadow(textRenderer, selected.description(), rightX() + 8, top() + 18, 0xFF6C7A90);

        int y = top() + 36;
        for (Setting<?> setting : selected.settings()) {
            if (y > bottom() - 26) break;
            context.drawTextWithShadow(textRenderer, setting.label(), rightX() + 8, y, 0xFFA9B6CA);

            if (setting.type() == Boolean.class) {
                boolean on = (Boolean) setting.value();
                context.fill(rightX() + rightW() - 40, y - 2, rightX() + rightW() - 10, y + 10,
                        on ? 0xFF7654C8 : 0xFF233046);
                context.drawTextWithShadow(textRenderer, on ? "yes" : "no", rightX() + rightW() - 34, y, 0xFFFFFFFF);
                y += 20;
            } else if (setting.type() == Double.class) {
                int trackX = rightX() + 8;
                int trackW = rightW() - 16;
                double min = setting.min() == null ? 0 : setting.min();
                double max = setting.max() == null ? 1 : setting.max();
                double ratio = (max - min) <= 0 ? 0 : ((Double) setting.value() - min) / (max - min);
                context.fill(trackX, y + 12, trackX + trackW, y + 16, 0xFF233046);
                context.fill(trackX, y + 12, trackX + (int) (trackW * ratio), y + 16, 0xFF9B7BFF);
                String value = String.format(java.util.Locale.ROOT, "%.2f", setting.value());
                context.drawTextWithShadow(textRenderer, value, trackX, y + 1, 0xFFCDBBFF);
                y += 28;
            } else if (setting.type() == String.class) {
                context.drawTextWithShadow(textRenderer, String.valueOf(setting.value()),
                        rightX() + 8, y + 12, 0xFFCDBBFF);
                y += 26;
            } else if (setting.type().isEnum()) {
                context.fill(rightX() + 8, y + 11, rightX() + rightW() - 8, y + 22, 0xFF233046);
                context.drawTextWithShadow(textRenderer, setting.value().toString(),
                        rightX() + 12, y + 13, 0xFFCDBBFF);
                y += 26;
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int y = top();
        for (ModuleCategory value : ModuleCategory.values()) {
            if (mouseX >= leftX() && mouseX <= leftX() + leftW() && mouseY >= y && mouseY <= y + ROW - 3) {
                category = value;
                selected = null;
                return true;
            }
            y += ROW;
        }

        y = top();
        for (Module module : new ArrayList<>(EmberModules.REGISTRY.inCategory(category))) {
            if (mouseX >= midX() && mouseX <= midX() + midW() && mouseY >= y && mouseY <= y + ROW - 3) {
                if (button == 1) selected = module;
                else { module.toggle(); selected = module; }
                return true;
            }
            y += ROW;
        }

        if (selected != null) {
            int settingY = top() + 36;
            for (Setting<?> setting : selected.settings()) {
                if (setting.type() == Boolean.class && mouseY >= settingY && mouseY <= settingY + 14) {
                    toggleBoolean(setting);
                    return true;
                }
                if (setting.type() == Double.class && mouseY >= settingY && mouseY <= settingY + 20) {
                    dragging = setting;
                    applyDrag(setting, mouseX);
                    return true;
                }
                if (setting.type().isEnum() && mouseY >= settingY && mouseY <= settingY + 24) {
                    cycle(setting);
                    return true;
                }
                settingY += setting.type() == Double.class ? 28 : (setting.type() == Boolean.class ? 20 : 26);
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (dragging != null) { applyDrag(dragging, mouseX); return true; }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging != null) { dragging = null; ModulesConfig.save(EmberFabricClient.moduleConfigPath()); return true; }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @SuppressWarnings("unchecked")
    private static void toggleBoolean(Setting<?> setting) {
        Setting<Boolean> booleanSetting = (Setting<Boolean>) setting;
        booleanSetting.set(!booleanSetting.value());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void applyDrag(Setting setting, double mouseX) {
        int trackX = rightX() + 8;
        int trackW = rightW() - 16;
        double ratio = Math.max(0, Math.min(1, (mouseX - trackX) / (double) trackW));
        double min = setting.min() == null ? 0 : setting.min();
        double max = setting.max() == null ? 1 : setting.max();
        setting.set(min + ratio * (max - min));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void cycle(Setting setting) {
        Object[] constants = setting.type().getEnumConstants();
        if (constants == null) return;
        int index = 0;
        for (int i = 0; i < constants.length; i++) if (constants[i] == setting.value()) index = i;
        setting.set(constants[(index + 1) % constants.length]);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT || keyCode == GLFW.GLFW_KEY_ESCAPE) { close(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        ModulesConfig.save(EmberFabricClient.moduleConfigPath());
        super.close();
    }
}
