package com.renxin.system;

import com.renxin.RenxinManagement;
import com.renxin.utils.ConfigManager;
import net.minecraft.server.network.ServerPlayerEntity;

public class PlayerRestrictionManager {

    public static void applyRestrictions(ServerPlayerEntity player) {
        if (!PlayerStateManager.isFrozen(player)) {
            return;
        }

        // ✅ 不用 GameProfile#getName()
        String username = player.getName().getString();

        // 防止移动
        if (ConfigManager.getBoolean("prevent_movement", true)) {
            // 由你的冻结逻辑（tick 拉回 / packet mixin）处理
        }

        // 防止转动视角
        if (ConfigManager.getBoolean("prevent_looking", true)) {
            // 需要额外的处理（如果你后面要做再补）
        }

        // 防止聊天
        if (ConfigManager.getBoolean("prevent_chat", true)) {
            // 由你的聊天拦截逻辑处理
        }

        // 防止交互
        if (ConfigManager.getBoolean("prevent_interaction", true)) {
            // 由事件/packet 拦截处理
        }

        // 防止受到伤害
        if (ConfigManager.getBoolean("prevent_damage", true)) {
            player.setInvulnerable(true);
        }

        // 防止被其他玩家看到
        if (ConfigManager.getBoolean("prevent_being_seen", true)) {
            // 需要额外处理（暂不在本文件改动范围内）
        }

        // 防止看到其他玩家
        if (ConfigManager.getBoolean("prevent_seeing_others", true)) {
            // 需要额外处理（暂不在本文件改动范围内）
        }

        // 防止使用物品栏
        if (ConfigManager.getBoolean("prevent_inventory", true)) {
            // 需要额外处理（暂不在本文件改动范围内）
        }

        RenxinManagement.LOGGER.info("已对玩家 " + username + " 应用限制");
    }

    public static void removeRestrictions(ServerPlayerEntity player) {
        // ✅ 不用 GameProfile#getName()
        String username = player.getName().getString();

        // 恢复受伤能力
        player.setInvulnerable(false);

        RenxinManagement.LOGGER.info("已移除玩家 " + username + " 的限制");
    }
}
