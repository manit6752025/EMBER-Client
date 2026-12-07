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

public final class AutodropModule extends Module {
    public AutodropModule() { super("autodrop", "AutoDrop", "Drops junk from any slot", ModuleCategory.PLAYER); }
    public final Setting<Boolean> seeds = add(Setting.bool("seeds", "Seeds", true));
    public final Setting<Boolean> bowls = add(Setting.bool("bowls", "Bowls", true));
    public final Setting<Double> delay = add(Setting.number("delay", "Delay ms", 120.0, 40.0, 800.0));
    private long next;

    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.interactionManager == null || c.currentScreen != null) return;
        if (System.currentTimeMillis() < next) return;
        var inv = c.player.getInventory();
        for (int slot = 0; slot < 36; slot++) {
            var s = inv.getStack(slot);
            boolean junk = (seeds.value() && s.getItem() == Items.WHEAT_SEEDS)
                    || (bowls.value() && s.getItem() == Items.BOWL)
                    || (seeds.value() && s.getItem() == Items.BEETROOT_SEEDS);
            if (!junk) continue;
            c.interactionManager.clickSlot(c.player.playerScreenHandler.syncId,
                    slot < 9 ? slot + 36 : slot, 1,
                    net.minecraft.screen.slot.SlotActionType.THROW, c.player);
            next = System.currentTimeMillis() + (long) (double) delay.value();
            return;
        }
    }
}
