package dev.emberclient.fabric.modules;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.rotation.RotationManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.BlockItem;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class ScaffoldModule extends Module {

    public ScaffoldModule() { super("scaffold", "Scaffold", "Auto-places blocks below", ModuleCategory.WORLD); }

    @Override
    public void onTick() {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.interactionManager == null) return;
        if (!(client.player.getMainHandStack().getItem() instanceof BlockItem)) return;

        BlockPos below = client.player.getBlockPos().down();
        if (!client.world.getBlockState(below).isAir()) return;

        RotationManager.applyNow(client.player);
        client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND,
                new BlockHitResult(client.player.getPos().add(0.0, -1.0, 0.0), Direction.UP, below, false));
        client.player.swingHand(Hand.MAIN_HAND);
    }
}
