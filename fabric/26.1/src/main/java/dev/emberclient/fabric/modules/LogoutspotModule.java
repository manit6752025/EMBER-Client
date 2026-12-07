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

public final class LogoutspotModule extends Module {
    public LogoutspotModule() { super("logoutspot", "LogoutSpot", "Marks logout points", ModuleCategory.VISUAL); }
    public static final Map<UUID, Vec3d> SPOTS = new HashMap<>();
    private final Set<UUID> known = new HashSet<>();

    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        Set<UUID> present = new HashSet<>();
        for (PlayerEntity p : c.world.getPlayers()) present.add(p.getUuid());
        for (UUID id : known) if (!present.contains(id)) SPOTS.remove(id);
        for (PlayerEntity p : c.world.getPlayers()) {
            if (p == c.player) continue;
            SPOTS.put(p.getUuid(), p.getPos());
        }
        known.clear();
        known.addAll(present);
    }

    public void render(MatrixStack m, VertexConsumerProvider cp, float d) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        var buf = cp.getBuffer(RenderLayer.getLines());
        for (Vec3d p : SPOTS.values()) {
            if (p.distanceTo(c.player.getPos()) > 128) continue;
            VertexRendering.drawBox(m, buf, new Box(p.add(-0.4, 0, -0.4), p.add(0.4, 2, 0.4)),
                    0.95f, 0.42f, 0.52f, 0.8f);
        }
    }
}
