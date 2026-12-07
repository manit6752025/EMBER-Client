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

public final class HeadlessModule extends Module {
    public HeadlessModule() { super("headless", "Headless", "Detaches head from body", ModuleCategory.PLAYER); }
    public final Setting<Double> offset = add(Setting.number("offset", "Body offset", 180.0, -180.0, 180.0));

    @Override public void onTick() {
        var p = MinecraftClient.getInstance().player;
        if (p != null) p.bodyYaw = Rotations.wrap(p.getYaw() + offset.value().floatValue());
    }
}
