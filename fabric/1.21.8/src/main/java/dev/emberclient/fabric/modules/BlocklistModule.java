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

public final class BlocklistModule extends Module {
    public BlocklistModule() { super("blocklist", "BlockList", "Highlights listed blocks", ModuleCategory.VISUAL); }
    public final Setting<Double> range = add(Setting.number("range", "Range", 16.0, 2.0, 48.0));

    public void render(MatrixStack m, VertexConsumerProvider cp, float d) {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        var buf = cp.getBuffer(RenderLayer.getLines());
        BlockPos o = c.player.getBlockPos();
        int r = range.value().intValue();
        for (BlockPos p : BlockPos.iterate(o.add(-r, -6, -r), o.add(r, 6, r))) {
            var b = c.world.getBlockState(p).getBlock();
            if (b != net.minecraft.block.Blocks.COBBLESTONE && b != net.minecraft.block.Blocks.DIRT
                    && b != net.minecraft.block.Blocks.GRAVEL) continue;
            VertexRendering.drawBox(m, buf, new Box(p), 0.55f, 0.85f, 0.45f, 0.5f);
        }
    }
}
