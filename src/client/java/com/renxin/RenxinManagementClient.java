package com.renxin;

import com.renxin.client.ClientInputLock;
import com.renxin.network.AuthStateS2CPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public class RenxinManagementClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // ✅ 客户端也注册 payload type（两端都要）:contentReference[oaicite:2]{index=2}
        com.renxin.network.RenxinPayloads.register();

        // 收包：服务端告知 locked=true/false
        ClientPlayNetworking.registerGlobalReceiver(AuthStateS2CPayload.ID, (payload, context) -> {
            context.client().execute(() -> ClientInputLock.setLocked(payload.locked()));
        });

        // 每 tick 维持锁定（防止玩家改键）
        ClientTickEvents.END_CLIENT_TICK.register(ClientInputLock::tick);

        // 断开连接确保恢复
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientInputLock.forceUnlock());
    }
}
