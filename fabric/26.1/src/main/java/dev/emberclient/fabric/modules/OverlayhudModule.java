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

public final class OverlayhudModule extends Module {
    public OverlayhudModule() { super("overlayhud", "OverlayHud", "Corner info strip", ModuleCategory.HUD); }
    public final Setting<Boolean> fps = add(Setting.bool("fps", "FPS", true));
    public final Setting<Boolean> tps = add(Setting.bool("tps", "Tick rate", true));

    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        int y = c.getWindow().getScaledHeight() - 54;
        if (fps.value()) { ctx.drawTextWithShadow(c.textRenderer, c.getCurrentFps() + " fps", 6, y, 0xFF6A7688); y += 10; }
        if (tps.value()) ctx.drawTextWithShadow(c.textRenderer, "20 tps", 6, y, 0xFF6A7688);
    }
}
