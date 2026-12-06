package dev.emberclient.fabric;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** Searchable, category-based dark module browser. */
public final class EmberClickScreen extends Screen {
    private static final int PANEL_WIDTH = 620;
    private static final int PANEL_HEIGHT = 440;
    private static final int ACCENT = 0xFF9B7BFF;
    private static final int MUTED = 0xFF91A0B8;
    private static final List<String> CATEGORIES = List.of("ALL", "HUD", "INFO", "MINIGAME", "ACCESSIBILITY");
    private String selectedCategory = "ALL";
    private String searchQuery = "";
    private TextFieldWidget searchField;

    public EmberClickScreen() { super(Text.literal("EMBER Client")); }

    @Override
    protected void init() { rebuildWidgets(searchQuery); }

    private void rebuildWidgets(String query) {
        searchQuery = query;
        clearChildren();
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int contentLeft = left + 158;

        searchField = new TextFieldWidget(textRenderer, contentLeft, top + 72, 444, 22, Text.literal("Search modules"));
        searchField.setPlaceholder(Text.literal("Search by module name, ID or description..."));
        searchField.setText(searchQuery);
        searchField.setChangedListener(value -> {
            if (!value.equals(searchQuery)) rebuildWidgets(value);
        });
        addDrawableChild(searchField);

        for (int i = 0; i < CATEGORIES.size(); i++) {
            String category = CATEGORIES.get(i);
            int y = top + 94 + i * 30;
            addDrawableChild(ButtonWidget.builder(Text.literal((selectedCategory.equals(category) ? "◆  " : "") + category),
                    button -> { selectedCategory = category; rebuildWidgets(searchQuery); })
                    .dimensions(left + 14, y, 128, 24).build());
        }

        List<EmberFeatures.Feature> visible = new ArrayList<>();
        String normalized = searchQuery.toLowerCase(Locale.ROOT);
        for (EmberFeatures.Feature feature : EmberFeatures.all()) {
            boolean categoryMatch = selectedCategory.equals("ALL") || feature.category.equals(selectedCategory);
            boolean searchMatch = normalized.isBlank()
                    || feature.id.toLowerCase(Locale.ROOT).contains(normalized)
                    || feature.name.toLowerCase(Locale.ROOT).contains(normalized)
                    || feature.description.toLowerCase(Locale.ROOT).contains(normalized);
            if (categoryMatch && searchMatch) visible.add(feature);
        }

        int cardWidth = 210;
        int cardHeight = 48;
        int gapX = 12;
        int gapY = 9;
        for (int i = 0; i < visible.size() && i < 12; i++) {
            EmberFeatures.Feature feature = visible.get(i);
            int column = i % 2;
            int row = i / 2;
            int x = contentLeft + column * (cardWidth + gapX);
            int y = top + 108 + row * (cardHeight + gapY);
            addDrawableChild(ButtonWidget.builder(Text.literal(""), button -> {
                if (feature.mode == EmberFeatures.Mode.TOGGLE) {
                    EmberFeatures.toggle(feature.id);
                    EmberFeatures.save(MinecraftConfig.path());

                }
            }).dimensions(x, y, cardWidth, cardHeight).build());
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("HUD Layout"), button -> client.setScreen(new EmberHudEditorScreen()))
                .dimensions(left + 14, top + PANEL_HEIGHT - 34, 128, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Keybinds"), button -> client.setScreen(new EmberKeybindScreen()))
                .dimensions(contentLeft + 120, top + PANEL_HEIGHT - 34, 96, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Profiles"), button -> client.setScreen(new EmberProfileScreen()))
                .dimensions(contentLeft + 222, top + PANEL_HEIGHT - 34, 80, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> close())
                .dimensions(left + PANEL_WIDTH - 96, top + PANEL_HEIGHT - 34, 80, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Reset toggles"), button -> {
            for (EmberFeatures.Feature feature : EmberFeatures.all()) {
                if (feature.mode == EmberFeatures.Mode.TOGGLE) feature.toggled = false;
            }
            EmberFeatures.save(MinecraftConfig.path());
            rebuildWidgets(searchQuery);
        }).dimensions(contentLeft, top + PANEL_HEIGHT - 34, 112, 22).build());
        searchField.setFocused(true);
    }

    private static Text featureLabel(EmberFeatures.Feature feature) {
        String state = feature.mode == EmberFeatures.Mode.HOLD ? "HOLD" : (feature.toggled ? "ON" : "OFF");
        return Text.literal(feature.name + "  [" + state + "]");
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int right = left + PANEL_WIDTH;
        int bottom = top + PANEL_HEIGHT;
        context.fill(0, 0, this.width, this.height, 0xC8050810);
        context.fill(left, top, right, bottom, 0xF0101725);
        context.fill(left, top, right, top + 3, ACCENT);
        context.fill(left + 1, top + 3, right - 1, bottom - 1, 0xFF111A2A);
        context.fill(left + 1, top + 58, right - 1, top + 59, 0xFF273248);
        context.fill(left + 1, top + 60, left + 150, bottom - 1, 0xFF0D1421);
        context.fill(left + 150, top + 60, left + 151, bottom - 1, 0xFF273248);
        context.drawTextWithShadow(textRenderer, "EMBER", left + 18, top + 16, 0xFFF7F4FF);
        context.drawTextWithShadow(textRenderer, "CLIENT  /  CONTROL CENTRE", left + 91, top + 18, ACCENT);
        context.drawTextWithShadow(textRenderer, "A clean, searchable workspace for your client modules", left + 18, top + 39, MUTED);
        context.drawTextWithShadow(textRenderer, "CATEGORIES", left + 14, top + 74, ACCENT);
        context.drawTextWithShadow(textRenderer, "MODULE LIBRARY", left + 158, top + 60, 0xFFF0F3FA);
        context.drawTextWithShadow(textRenderer, "Select a card to toggle it. Configure keybinds with .ember bind.", left + 158, top + 98, MUTED);
        context.drawTextWithShadow(textRenderer, "Right Shift  ·  Open ClickGUI", left + 14, bottom - 54, MUTED);
        super.render(context, mouseX, mouseY, delta);

        List<EmberFeatures.Feature> visible = new ArrayList<>();
        String normalized = searchQuery.toLowerCase(Locale.ROOT);
        for (EmberFeatures.Feature feature : EmberFeatures.all()) {
            boolean categoryMatch = selectedCategory.equals("ALL") || feature.category.equals(selectedCategory);
            boolean searchMatch = normalized.isBlank()
                    || feature.id.toLowerCase(Locale.ROOT).contains(normalized)
                    || feature.name.toLowerCase(Locale.ROOT).contains(normalized)
                    || feature.description.toLowerCase(Locale.ROOT).contains(normalized);
            if (categoryMatch && searchMatch) visible.add(feature);
        }
        int cardWidth = 210;
        int cardHeight = 48;
        int gapX = 12;
        int gapY = 9;
        int contentLeft = left + 158;
        for (int i = 0; i < visible.size() && i < 12; i++) {
            EmberFeatures.Feature feature = visible.get(i);
            int x = contentLeft + (i % 2) * (cardWidth + gapX);
            int y = top + 108 + (i / 2) * (cardHeight + gapY);
            String state = feature.mode == EmberFeatures.Mode.HOLD ? "HOLD" : (feature.toggled ? "ON" : "OFF");
            context.drawTextWithShadow(textRenderer, feature.name, x + 9, y + 6, 0xFFF4F2FF);
            context.drawTextWithShadow(textRenderer, state + "  ·  " + feature.category + "  ·  " + EmberFeatures.keyName(feature),
                    x + 9, y + 20, ACCENT);
            context.drawTextWithShadow(textRenderer, feature.description, x + 9, y + 33, MUTED);
        }
    }

    @Override
    public boolean shouldPause() { return false; }
}
