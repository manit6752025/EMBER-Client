package dev.emberclient.fabric.mixin;

import org.spongepowered.asm.mixin.Mixin;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Reserved for version-specific movement hooks. The old
 * getMovementSpeedMultiplier injection does not exist in Minecraft 1.21.9+.
 */
@Mixin(PlayerEntity.class)
public abstract class LivingEntityMixin {
}
