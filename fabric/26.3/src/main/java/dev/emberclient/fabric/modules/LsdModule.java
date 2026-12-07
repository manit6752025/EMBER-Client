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

public final class LsdModule extends Module {
    public LsdModule() { super("lsd", "Lsd", "Colour shifting overlay", ModuleCategory.VISUAL); }
    public final Setting<Double> speed = add(Setting.number("speed", "Speed", 2.0, 0.2, 10.0));
    public final Setting<Double> alpha = add(Setting.number("alpha", "Alpha", 40.0, 5.0, 120.0));
    private float hue;

    @Override public void onTick() { hue = (hue + speed.value().floatValue()) % 360f; }

    public void renderHud(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        int rgb = java.awt.Color.HSBtoRGB(hue / 360f, 0.75f, 1f) & 0xFFFFFF;
        ctx.fill(0, 0, c.getWindow().getScaledWidth(), c.getWindow().getScaledHeight(),
                ((int) (double) alpha.value() << 24) | rgb);
    }
}
