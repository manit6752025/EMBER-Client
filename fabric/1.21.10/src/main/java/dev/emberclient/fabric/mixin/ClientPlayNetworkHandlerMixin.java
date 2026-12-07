package dev.emberclient.fabric.mixin;

import dev.emberclient.fabric.EmberModules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {

    @Inject(method = "onEntityVelocityUpdate", at = @At("TAIL"))
    private void ember$velocity(EntityVelocityUpdateS2CPacket packet, CallbackInfo ci) {
        var client = MinecraftClient.getInstance();
        if (client.player == null || !EmberModules.VELOCITY.isEnabled()) return;
        if (packet.getEntityId() != client.player.getId()) return;
        if (EmberModules.VELOCITY.onlyAir.value() && client.player.isOnGround()) return;

        Vec3d velocity = client.player.getVelocity();
        if (EmberModules.VELOCITY.onlyIncoming.value() && velocity.horizontalLength() < 0.01) return;

        double horizontal = EmberModules.VELOCITY.horizontal.value() / 100.0;
        double vertical = EmberModules.VELOCITY.vertical.value() / 100.0;
        client.player.setVelocity(velocity.x * horizontal, velocity.y * vertical, velocity.z * horizontal);
    }
}
