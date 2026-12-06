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

public final class AutosignModule extends Module {
    public AutosignModule() { super("autosign", "AutoSign", "Fills the sign editor", ModuleCategory.PLAYER); }
    public final Setting<Boolean> numbers = add(Setting.bool("numbers", "Numbered", true));
    private int index;

    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        if (!(c.currentScreen instanceof net.minecraft.client.gui.screen.ingame.SignEditScreen)) return;
        String line = numbers.value() ? Integer.toString(++index) : "EMBER";
        for (char ch : line.toCharArray()) c.currentScreen.charTyped(ch, 0);
    }
}
