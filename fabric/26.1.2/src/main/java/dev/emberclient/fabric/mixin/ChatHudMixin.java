package dev.emberclient.fabric.mixin;

import dev.emberclient.fabric.EmberModules;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatHud.class)
public abstract class ChatHudMixin {
    private static final Deque<String> EMBER_SEEN = new ArrayDeque<>();

    @Inject(method = "addMessage(Lnet/minecraft/text/Text;)V", at = @At("HEAD"), cancellable = true)
    private void ember$dedupe(Text message, CallbackInfo ci) {
        if (!EmberModules.BETTERCHAT.isEnabled() || !EmberModules.BETTERCHAT.dedupe.value()) return;
        String key = message.getString();
        if (EMBER_SEEN.contains(key)) { ci.cancel(); return; }
        EMBER_SEEN.addLast(key);
        if (EMBER_SEEN.size() > 40) EMBER_SEEN.removeFirst();
    }

    @ModifyVariable(method = "addMessage(Lnet/minecraft/text/Text;)V", at = @At("HEAD"), argsOnly = true)
    private Text ember$stamp(Text message) {
        if (!EmberModules.BETTERCHAT.isEnabled() || !EmberModules.BETTERCHAT.stamps.value()) return message;
        String time = String.format(java.util.Locale.ROOT, "%02d:%02d ",
                java.time.LocalTime.now().getHour(), java.time.LocalTime.now().getMinute());
        MutableText prefix = Text.literal("§8" + time);
        return prefix.append(message);
    }
}
