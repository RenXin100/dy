package com.renxin.event;

import com.renxin.system.PlayerStateManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.network.ServerPlayerEntity;

public final class PlayerFreezeTickHandler {
    private PlayerFreezeTickHandler() {}

    public static void registerEvents() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (PlayerStateManager.isFrozen(player)) {
                    PlayerStateManager.enforceFrozen(player);
                }
            }
        });
    }
}
