package dev.emberclient.fabric.mixin;

import dev.emberclient.fabric.EmberModules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {

    @Inject(method = "getEntityInteractionRange", at = @At("HEAD"), cancellable = true)
    private void ember$reach(CallbackInfoReturnable<Double> cir) {
        if ((Object) this != MinecraftClient.getInstance().player) return;
        double reach = EmberModules.REACH.currentReach();
        if (reach > 0) cir.setReturnValue(reach);
    }
}
