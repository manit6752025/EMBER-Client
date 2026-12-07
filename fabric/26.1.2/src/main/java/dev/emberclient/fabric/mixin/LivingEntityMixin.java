package dev.emberclient.fabric.mixin;

import dev.emberclient.fabric.EmberModules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(net.minecraft.entity.player.PlayerEntity.class)
public abstract class LivingEntityMixin {

    @Inject(method = "getMovementSpeedMultiplier", at = @At("HEAD"), cancellable = true)
    private void ember$noslow(CallbackInfoReturnable<Float> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self != MinecraftClient.getInstance().player || self.hasVehicle()) return;
        if (!EmberModules.NOSLOW.isEnabled() || !self.isUsingItem()) return;
        cir.setReturnValue(EmberModules.NOSLOW.factor.value().floatValue());
    }
}
