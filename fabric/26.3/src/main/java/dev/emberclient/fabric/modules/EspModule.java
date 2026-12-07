package dev.emberclient.fabric.modules;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.settings.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;

public final class EspModule extends Module {
    public final Setting<Double> range = add(Setting.number("range", "Range", 64.0, 8.0, 128.0));

    public EspModule() { super("esp", "ESP", "Entity outlines", ModuleCategory.VISUAL); }

    public void render(MatrixStack matrices, VertexConsumerProvider consumers) {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || matrices == null) return;
        var buffer = consumers.getBuffer(RenderLayer.getLines());
        for (LivingEntity entity : client.world.getEntitiesByClass(LivingEntity.class,
                client.player.getBoundingBox().expand(range.value()), LivingEntity::isAlive)) {
            boolean player = entity instanceof PlayerEntity;
            VertexRendering.drawBox(matrices, buffer, entity.getBoundingBox().expand(0.05),
                    player ? 0.62f : 0.96f, player ? 0.40f : 0.56f, 0.99f, 0.9f);
        }
    }
}
