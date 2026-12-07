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

public final class StashfinderModule extends Module {
    public StashfinderModule() { super("stashfinder", "StashFinder", "Alerts on dense storage", ModuleCategory.PLAYER); }
    public final Setting<Double> threshold = add(Setting.number("threshold", "Chests", 8.0, 2.0, 40.0));
    private final Set<Long> reported = new HashSet<>();

    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        long chunk = c.player.getChunkPos().toLong();
        if (reported.contains(chunk)) return;
        int chests = 0;
        BlockPos o = c.player.getBlockPos();
        for (BlockPos p : BlockPos.iterate(o.add(-16, -16, -16), o.add(16, 16, 16))) {
            if (c.world.getBlockState(p).isOf(net.minecraft.block.Blocks.CHEST)) chests++;
        }
        if (chests < threshold.value()) return;
        reported.add(chunk);
        c.player.sendMessage(net.minecraft.text.Text.literal("§dEMBER §7stash: §f" + chests + " chests"), false);
    }
}
