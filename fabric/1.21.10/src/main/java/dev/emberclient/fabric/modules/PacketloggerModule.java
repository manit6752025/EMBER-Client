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

public final class PacketloggerModule extends Module {
    public PacketloggerModule() { super("packetlogger", "PacketLogger", "Logs incoming packets", ModuleCategory.PLAYER); }
    public final Setting<Double> perSecond = add(Setting.number("rate", "Per second", 8.0, 1.0, 40.0));
    private long windowStart;
    private int count;

    public boolean allow() {
        long now = System.currentTimeMillis();
        if (now - windowStart > 1000) { windowStart = now; count = 0; }
        if (count++ >= (int) (double) perSecond.value()) return false;
        return true;
    }
}
