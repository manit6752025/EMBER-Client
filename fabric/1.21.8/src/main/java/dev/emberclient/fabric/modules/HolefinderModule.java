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

public final class HolefinderModule extends Module {
    public HolefinderModule() { super("holefinder", "HoleFinder", "Lists nearby safe holes", ModuleCategory.PLAYER); }
    public final Setting<Double> range = add(Setting.number("range", "Range", 8.0, 2.0, 24.0));
    private long next;

    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        if (System.currentTimeMillis() < next) return;
        next = System.currentTimeMillis() + 1000;
        int found = 0;
        BlockPos o = c.player.getBlockPos();
        int r = range.value().intValue();
        for (BlockPos p : BlockPos.iterate(o.add(-r, -2, -r), o.add(r, 2, r))) {
            if (!c.world.getBlockState(p).isAir() || !c.world.getBlockState(p.up()).isAir()) continue;
            if (c.world.getBlockState(p.down()).isAir()) continue;
            if (c.world.getBlockState(p.north()).isAir() || c.world.getBlockState(p.south()).isAir()) continue;
            if (c.world.getBlockState(p.east()).isAir() || c.world.getBlockState(p.west()).isAir()) continue;
            found++;
        }
        if (found > 0) c.player.sendMessage(net.minecraft.text.Text.literal("§dEMBER §7holes: §f" + found), false);
    }
}
