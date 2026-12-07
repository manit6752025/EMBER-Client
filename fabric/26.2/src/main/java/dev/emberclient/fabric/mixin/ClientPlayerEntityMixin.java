package dev.emberclient.fabric.mixin;

import dev.emberclient.core.rotation.RotationManager;
import dev.emberclient.fabric.EmberModules;
import dev.emberclient.fabric.EmberModules;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void ember$preTick(CallbackInfo ci) {
        EmberModules.REGISTRY.tick();
        RotationManager.update((ClientPlayerEntity) (Object) this);
    }

    @Inject(method = "sendMovementPackets", at = @At("HEAD"))
    private void ember$borrowRotation(CallbackInfo ci) {
        RotationManager.push((ClientPlayerEntity) (Object) this);
    }

    @Inject(method = "sendMovementPackets", at = @At("RETURN"))
    private void ember$restoreRotation(CallbackInfo ci) {
        RotationManager.pop((ClientPlayerEntity) (Object) this);
    }
    @Inject(method = "getClientBrand", at = @At("HEAD"), cancellable = true)
    private void ember$brand(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<String> cir) {
        if (EmberModules.SERVERSPOOF.isEnabled()) cir.setReturnValue(EmberModules.SERVERSPOOF.brand.value());
    }
}
