package dev.emberclient.fabric.mixin;

import dev.emberclient.fabric.EmberModules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientCommonNetworkHandler;
import net.minecraft.network.packet.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonNetworkHandler.class)
public abstract class ClientCommonNetworkHandlerMixin {

    // 1.21.9+ dispatches packet failures through onPacketException; there is
    // no generic onPacket(Packet) method on ClientCommonNetworkHandler.
    @Inject(method = "onPacketException", at = @At("TAIL"))
    private void ember$log(Packet<?> packet, Exception exception, CallbackInfo ci) {
        if (!EmberModules.PACKETLOGGER.isEnabled()) return;
        if (!EmberModules.PACKETLOGGER.allow()) return;
        var player = MinecraftClient.getInstance().player;
        if (player == null) return;
        player.sendMessage(net.minecraft.text.Text.literal(
                "§8< packet failure: " + packet.getClass().getSimpleName()), false);
    }
}
