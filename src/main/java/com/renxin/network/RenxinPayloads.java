package com.renxin.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RenxinPayloads {
    private static final Logger LOGGER = LoggerFactory.getLogger("renxin-management");

    private RenxinPayloads() {}

    private static volatile boolean registered = false;

    public static void register() {
        if (registered) return;

        synchronized (RenxinPayloads.class) {
            if (registered) return;

            try {
                PayloadTypeRegistry.playS2C().register(AuthStateS2CPayload.ID, AuthStateS2CPayload.CODEC);
                registered = true;
                LOGGER.info("已注册 payload: {}", AuthStateS2CPayload.ID);
            } catch (IllegalArgumentException e) {
                // ✅ 已经注册过就忽略，避免客户端启动崩溃
                String msg = e.getMessage();
                if (msg != null && msg.toLowerCase().contains("already registered")) {
                    registered = true;
                    LOGGER.warn("payload {} 已注册过，跳过重复注册", AuthStateS2CPayload.ID);
                    return;
                }
                throw e;
            }
        }
    }
}
