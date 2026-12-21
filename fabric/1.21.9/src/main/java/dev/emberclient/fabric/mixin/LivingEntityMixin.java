package dev.emberclient.fabric.mixin;

import org.spongepowered.asm.mixin.Mixin;
import net.minecraft.entity.player.PlayerEntity;

/** Reserved for a version-specific movement hook. */
@Mixin(PlayerEntity.class)
public abstract class LivingEntityMixin {
}
