package com.renxin.mixin;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.network.message.SignedMessage;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.renxin.system.PlayerStateManager;
import com.renxin.utils.ConfigManager;

@Mixin(ServerPlayNetworkHandler.class)
public class ChatMixin {

    @Shadow
    public ServerPlayerEntity player;

    // 1.21+：ServerPlayNetworkHandler#handleDecoratedMessage(SignedMessage)
    @Inject(method = "handleDecoratedMessage", at = @At("HEAD"), cancellable = true)
    private void onChatMessage(SignedMessage message, CallbackInfo ci) {
        if (player != null && PlayerStateManager.isFrozen(player) &&
                ConfigManager.getBoolean("prevent_chat", true)) {
            player.sendMessage(Text.literal("请先登录后再发送聊天消息").formatted(Formatting.RED), false);
            ci.cancel();
        }
    }
}
