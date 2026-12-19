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

public final class AutoqueueModule extends Module {
    public AutoqueueModule() { super("autoqueue", "AutoQueue", "Requeues after death", ModuleCategory.PLAYER); }
    public final Setting<String> command = add(Setting.string("command", "Command", "/play bedwars_four_four"));
    public final Setting<Double> delay = add(Setting.number("delay", "Delay s", 2.0, 0.5, 10.0));
    private boolean queued;

    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        boolean dead = c.player.isDead() || c.currentScreen instanceof net.minecraft.client.gui.screen.DeathScreen;
        if (dead) { queued = false; return; }
        if (queued || c.currentScreen != null) return;
        queued = true;
        new Thread(() -> {
            try { Thread.sleep((long) (delay.value() * 1000)); } catch (InterruptedException ignored) { }
            var p = MinecraftClient.getInstance().player;
            if (p != null) p.networkHandler.sendChatCommand(command.value().startsWith("/")
                    ? command.value().substring(1) : command.value());
        }).start();
    }
}
