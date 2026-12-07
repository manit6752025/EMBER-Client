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

    @Inject(method = "onPacket", at = @At("TAIL"))
    private void ember$log(Packet<?> packet, CallbackInfo ci) {
        if (!EmberModules.PACKETLOGGER.isEnabled()) return;
        if (!EmberModules.PACKETLOGGER.allow()) return;
        var player = MinecraftClient.getInstance().player;
        if (player == null) return;
        player.sendMessage(net.minecraft.text.Text.literal("§8< " + packet.getClass().getSimpleName()), false);
    }
}
