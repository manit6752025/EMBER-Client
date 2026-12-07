package dev.emberclient.fabric.mixin;

import dev.emberclient.fabric.EmberModules;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderTickCounter.Dynamic.class)
public abstract class RenderTickCounterMixin {

    @Inject(method = "beginRenderTick(J)I", at = @At("RETURN"), cancellable = true)
    private void ember$timer(long nanos, CallbackInfoReturnable<Integer> cir) {
        if (!EmberModules.TIMER.isEnabled()) return;
        cir.setReturnValue(EmberModules.TIMER.scale(cir.getReturnValueI()));
    }
}
