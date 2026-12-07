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

public final class NametagsModule extends Module {
    public NametagsModule() { super("nametags", "Nametags", "Name and health list", ModuleCategory.VISUAL); }
    public final Setting<Double> range = add(Setting.number("range", "Range", 32.0, 4.0, 64.0));
    public final Setting<Boolean> health = add(Setting.bool("health", "Health", true));

    public void renderHud(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        int y = 52;
        for (PlayerEntity p : c.world.getEntitiesByClass(PlayerEntity.class,
                c.player.getBoundingBox().expand(range.value()), e -> e != c.player && e.isAlive())) {
            String line = p.getName().getString()
                    + String.format(java.util.Locale.ROOT, " %.0fm", c.player.distanceTo(p))
                    + (health.value() ? " " + Math.round(p.getHealth()) + "hp" : "");
            ctx.drawTextWithShadow(c.textRenderer, line, 6, y, 0xFFE9EFF7);
            y += 10;
            if (y > c.getWindow().getScaledHeight() - 60) return;
        }
    }
}
