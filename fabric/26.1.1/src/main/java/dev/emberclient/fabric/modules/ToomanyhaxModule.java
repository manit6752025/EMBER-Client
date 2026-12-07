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

public final class ToomanyhaxModule extends Module {
    public ToomanyhaxModule() { super("toomanyhax", "TooManyHax", "Marks suspected client users", ModuleCategory.VISUAL); }
    public final Setting<Double> range = add(Setting.number("range", "Range", 32.0, 4.0, 64.0));

    public void render(MatrixStack m, VertexConsumerProvider cp, float d) {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        var buf = cp.getBuffer(RenderLayer.getLines());
        for (PlayerEntity p : c.world.getEntitiesByClass(PlayerEntity.class,
                c.player.getBoundingBox().expand(range.value()), e -> e != c.player && e.isAlive())) {
            boolean hax = p.getVelocity().horizontalLength() > 0.34
                    || Math.abs(p.getPitch()) > 89.9f
                    || (p.fallDistance > 0.5 && p.getVelocity().y == 0);
            if (!hax) continue;
            VertexRendering.drawBox(m, buf, p.getBoundingBox().expand(0.15), 0.95f, 0.72f, 0.32f, 0.9f);
        }
    }
}
