package com.renxin.mixin;

import com.renxin.system.PlayerStateManager;
import com.renxin.utils.ConfigManager;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayNetworkHandler.class)
public class PlayerInteractionMixin {

    @Shadow
    public ServerPlayerEntity player;

    @Inject(method = "onPlayerMove", at = @At("HEAD"), cancellable = true)
    private void onPlayerMove(PlayerMoveC2SPacket packet, CallbackInfo ci) {
        if (player != null && PlayerStateManager.isFrozen(player)
                && ConfigManager.getBoolean("prevent_movement", true)) {

            player.sendMessage(Text.literal("请先登录后再移动").formatted(Formatting.RED), false);

            // 直接把客户端拉回服务器位置，避免客户端一直“假移动”
            ((ServerPlayNetworkHandler) (Object) this).requestTeleport(
                    player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch()
            );

            ci.cancel();
        }
    }

    @Inject(method = "onPlayerInteractBlock", at = @At("HEAD"), cancellable = true)
    private void onPlayerInteractBlock(PlayerInteractBlockC2SPacket packet, CallbackInfo ci) {
        if (player != null && PlayerStateManager.isFrozen(player)
                && ConfigManager.getBoolean("prevent_interaction", true)) {
            player.sendMessage(Text.literal("请先登录后再与方块交互").formatted(Formatting.RED), false);
            ci.cancel();
        }
    }

    @Inject(method = "onPlayerInteractEntity", at = @At("HEAD"), cancellable = true)
    private void onPlayerInteractEntity(PlayerInteractEntityC2SPacket packet, CallbackInfo ci) {
        if (player != null && PlayerStateManager.isFrozen(player)
                && ConfigManager.getBoolean("prevent_interaction", true)) {
            player.sendMessage(Text.literal("请先登录后再与实体交互").formatted(Formatting.RED), false);
            ci.cancel();
        }
    }

    @Inject(method = "onPlayerInteractItem", at = @At("HEAD"), cancellable = true)
    private void onPlayerInteractItem(PlayerInteractItemC2SPacket packet, CallbackInfo ci) {
        if (player != null && PlayerStateManager.isFrozen(player)
                && ConfigManager.getBoolean("prevent_interaction", true)) {
            player.sendMessage(Text.literal("请先登录后再使用物品").formatted(Formatting.RED), false);
            ci.cancel();
        }
    }

    @Inject(method = "onPlayerAction", at = @At("HEAD"), cancellable = true)
    private void onPlayerAction(PlayerActionC2SPacket packet, CallbackInfo ci) {
        if (player != null && PlayerStateManager.isFrozen(player)
                && ConfigManager.getBoolean("prevent_block_breaking", true)) {
            player.sendMessage(Text.literal("请先登录后再破坏方块").formatted(Formatting.RED), false);
            ci.cancel();
        }
    }
}
