package dev.emberclient.fabric.modules;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.rotation.*;
import dev.emberclient.core.settings.Setting;
import dev.emberclient.core.util.Humanizer;
import dev.emberclient.fabric.EmberModules;
import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import net.minecraft.registry.Registries;

public final class AutocompleteModule extends Module {
    public AutocompleteModule() { super("autocomplete", "AutoComplete", "Suggests from your history", ModuleCategory.PLAYER); }
    public static final Deque<String> HISTORY = new ArrayDeque<>();
    public final Setting<Double> depth = add(Setting.number("depth", "History depth", 20.0, 5.0, 100.0));

    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || !(c.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen chat)) return;
        String text = chat.children().stream()
                .filter(TextFieldWidget.class::isInstance)
                .map(TextFieldWidget.class::cast)
                .map(TextFieldWidget::getText)
                .findFirst()
                .orElse("");
        if (text.isEmpty()) return;
        if (HISTORY.contains(text)) return;
        HISTORY.addLast(text);
        while (HISTORY.size() > depth.value()) HISTORY.removeFirst();
    }

    public String suggest(String prefix) {
        for (var entry : HISTORY) if (entry.startsWith(prefix) && entry.length() > prefix.length()) return entry;
        return null;
    }
}
