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

public final class ChunkdebuggerModule extends Module {
    public ChunkdebuggerModule() { super("chunkdebugger", "ChunkDebugger", "Chunk border grid", ModuleCategory.VISUAL); }
    public final Setting<Double> radius = add(Setting.number("radius", "Chunks", 4.0, 1.0, 12.0));

    public void render(MatrixStack m, VertexConsumerProvider cp, float d) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        var buf = cp.getBuffer(RenderLayer.getLines());
        int baseX = c.player.getChunkPos().getStartX();
        int baseZ = c.player.getChunkPos().getStartZ();
        int r = (int) (double) radius.value();
        for (int i = -r; i <= r; i++) {
            for (int j = -r; j <= r; j++) {
                int x = baseX + i * 16;
                int z = baseZ + j * 16;
                VertexRendering.drawBox(m, buf, new Box(x, c.player.getY() - 1, z, x + 16, c.player.getY() + 1, z + 16),
                        0.30f, 0.88f, 0.82f, 0.25f);
            }
        }
    }
}
