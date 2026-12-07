package dev.emberclient.fabric;

import java.io.IOException;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** Local profile manager for saving and restoring module/keybind presets. */
public final class EmberProfileScreen extends Screen {
    private static final int WIDTH = 420;
    private static final int HEIGHT = 220;
    private TextFieldWidget nameField;
    private String status = "Profiles stay on this device.";
    private String profiles = "";

    public EmberProfileScreen() { super(Text.literal("EMBER Profiles")); }

    @Override
    protected void init() {
        clearChildren();
        int left = (width - WIDTH) / 2;
        int top = (height - HEIGHT) / 2;
        nameField = new TextFieldWidget(textRenderer, left + 20, top + 66, 260, 24, Text.literal("Profile name"));
        nameField.setPlaceholder(Text.literal("e.g. bedwars, duels, practice"));
        nameField.setMaxLength(32);
        addDrawableChild(nameField);
        addDrawableChild(ButtonWidget.builder(Text.literal("Save profile"), button -> saveProfile())
                .dimensions(left + 20, top + 104, 124, 26).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Load profile"), button -> loadProfile())
                .dimensions(left + 152, top + 104, 124, 26).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Refresh list"), button -> refreshProfiles())
                .dimensions(left + 284, top + 104, 116, 26).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> close())
                .dimensions(left + WIDTH - 92, top + HEIGHT - 34, 72, 22).build());
        refreshProfiles();
    }

    private void saveProfile() {
        try {
            new EmberProfiles(MinecraftConfig.path().getParent().resolve("profiles")).save(nameField.getText());
            status = "Saved profile: " + nameField.getText();
            refreshProfiles();
        } catch (IOException | IllegalArgumentException exception) {
            status = exception.getMessage();
        }
    }

    private void loadProfile() {
        try {
            new EmberProfiles(MinecraftConfig.path().getParent().resolve("profiles")).load(nameField.getText());
            EmberFeatures.save(MinecraftConfig.path());
            status = "Loaded profile: " + nameField.getText();
            refreshProfiles();
        } catch (IOException | IllegalArgumentException exception) {
            status = exception.getMessage();
        }
    }

    private void refreshProfiles() {
        try {
            profiles = new EmberProfiles(MinecraftConfig.path().getParent().resolve("profiles")).list();
        } catch (IOException exception) {
            profiles = "Unable to read profiles";
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int left = (width - WIDTH) / 2;
        int top = (height - HEIGHT) / 2;
        context.fill(0, 0, width, height, 0xC8050810);
        context.fill(left, top, left + WIDTH, top + HEIGHT, 0xF0101725);
        context.fill(left, top, left + WIDTH, top + 3, 0xFF9B7BFF);
        context.drawTextWithShadow(textRenderer, "EMBER  /  PROFILE MANAGER", left + 20, top + 18, 0xFFF7F4FF);
        context.drawTextWithShadow(textRenderer, "Save a setup for different modes, servers or HUD layouts.", left + 20, top + 40, 0xFF91A0B8);
        context.drawTextWithShadow(textRenderer, "AVAILABLE  " + (profiles.isBlank() ? "No saved profiles" : profiles), left + 20, top + 148, 0xFFD5DDF0);
        context.drawTextWithShadow(textRenderer, status, left + 20, top + 174, 0xFFB69BFF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() { return false; }
}
