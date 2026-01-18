package com.renxin.network;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;

public final class AuthStateNetworking {
    private AuthStateNetworking() {}

    public static void sendAuthState(ServerPlayerEntity player, boolean locked) {
        if (!ServerPlayNetworking.canSend(player, AuthStateS2CPayload.ID)) {
            // 客户端没声明能接收该 payload（比如没装客户端模组），就不发
            return;
        }
        ServerPlayNetworking.send(player, new AuthStateS2CPayload(locked));
    }
}
