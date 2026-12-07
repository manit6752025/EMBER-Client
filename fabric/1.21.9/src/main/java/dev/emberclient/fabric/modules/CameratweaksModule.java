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

public final class CameratweaksModule extends Module {
    public CameratweaksModule() { super("cameratweaks", "CameraTweaks", "FOV and perspective", ModuleCategory.VISUAL); }
    public final Setting<Double> fov = add(Setting.number("fov", "FOV divisor", 1.0, 0.4, 2.0));

    public void onFov(net.minecraft.client.render.Camera camera) { }
}
