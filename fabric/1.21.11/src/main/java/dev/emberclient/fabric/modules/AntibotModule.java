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

public final class AntibotModule extends Module {
    public AntibotModule() { super("antibot", "AntiBot", "Filters server bots", ModuleCategory.COMBAT); }
    public final Setting<Double> maxAge = add(Setting.number("maxage", "Max age ticks", 40.0, 5.0, 200.0));
    public final Setting<Boolean> tabCheck = add(Setting.bool("tab", "Tab list check", true));

    public boolean isBot(PlayerEntity player) {
        var c = MinecraftClient.getInstance();
        if (player.age < maxAge.value()) return true;
        if (player.getUuid().version() == 2) return true;
        if (tabCheck.value() && c.getNetworkHandler() != null
                && c.getNetworkHandler().getPlayerListEntry(player.getUuid()) == null) return true;
        return false;
    }

    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        for (PlayerEntity p : c.world.getEntitiesByClass(PlayerEntity.class,
                c.player.getBoundingBox().expand(8), e -> e != c.player)) {
            if (isBot(p)) p.setGlowing(true);
        }
    }
}
