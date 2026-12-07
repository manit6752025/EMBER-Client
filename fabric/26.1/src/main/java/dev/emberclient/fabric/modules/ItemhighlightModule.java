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

public final class ItemhighlightModule extends Module {
    public ItemhighlightModule() { super("itemhighlight", "ItemHighlight", "Outlines dropped items", ModuleCategory.VISUAL); }
    public final Setting<Double> range = add(Setting.number("range", "Range", 24.0, 4.0, 64.0));

    public void render(MatrixStack m, VertexConsumerProvider cp, float d) {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        var buf = cp.getBuffer(RenderLayer.getLines());
        for (var e : c.world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,
                c.player.getBoundingBox().expand(range.value()), Entity::isAlive)) {
            VertexRendering.drawBox(m, buf, e.getBoundingBox().expand(0.1), 0.95f, 0.95f, 0.40f, 0.9f);
        }
    }
}
