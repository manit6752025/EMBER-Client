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

public final class ChamsModule extends Module {
    public ChamsModule() { super("chams", "Chams", "Solid entity boxes", ModuleCategory.VISUAL); }
    public final Setting<Double> range = add(Setting.number("range", "Range", 32.0, 4.0, 64.0));
    public final Setting<Double> alpha = add(Setting.number("alpha", "Alpha", 0.45, 0.1, 1.0));

    public void render(MatrixStack m, VertexConsumerProvider cp, float d) {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        var buf = cp.getBuffer(RenderLayer.getDebugFilledBox());
        float a = alpha.value().floatValue();
        for (LivingEntity e : c.world.getEntitiesByClass(LivingEntity.class,
                c.player.getBoundingBox().expand(range.value()), LivingEntity::isAlive)) {
            var box = e.getBoundingBox();
            VertexRendering.drawFilledBox(m, buf,
                    box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ,
                    e instanceof PlayerEntity ? 0.62f : 0.95f, 0.42f, 0.98f, a);
        }
    }
}
