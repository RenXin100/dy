package com.renxin.event;

import com.renxin.RenxinManagement;
import com.renxin.system.PlayerStateManager;
import com.renxin.utils.ConfigManager;
import com.renxin.utils.FileManager;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class PlayerJoinHandler {

    public static void registerEvents() {
        // 玩家加入服务器事件
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            // 有的映射/版本中 handler.player / handler.getPlayer() 命名会不同，
            // 这里保持你原来可用的写法：优先用 handler.player；如果你那边不是这个字段，就改回你原来的取 player 方式即可。
            ServerPlayerEntity player = handler.player;

            String username = getUsername(player);

            // 检查是否为地毯模组假人
            if (ConfigManager.getBoolean("allow_carpet_bots", true) && isCarpetBot(username)) {
                RenxinManagement.LOGGER.info("检测到假人 " + username + "，跳过验证");
                return;
            }

            RenxinManagement.LOGGER.info("玩家 " + username + " 尝试加入服务器");

            // 白名单验证
            if (!RenxinManagement.whitelistSystem.isWhitelisted(username)) {
                player.networkHandler.disconnect(Text.literal("您不为天工访服务器成员").formatted(Formatting.RED));
                RenxinManagement.LOGGER.warn("玩家 " + username + " 尝试加入但不在白名单中");
                return;
            }

            RenxinManagement.LOGGER.info("玩家 " + username + " 通过白名单验证");

            // 登录验证
            if (!RenxinManagement.loginSystem.isUserRegistered(username)) {
                // 未注册玩家，冻结并提示注册
                PlayerStateManager.freezePlayer(player);
                RenxinManagement.LOGGER.info("玩家 " + username + " 需要注册");
            } else {
                // 检查是否可以自动登录
                if (RenxinManagement.loginSystem.canAutoLogin(username)) {
                    PlayerStateManager.unfreezePlayer(player);
                    player.sendMessage(Text.literal("自动登录成功！欢迎回来").formatted(Formatting.GREEN), false);
                    RenxinManagement.LOGGER.info("玩家 " + username + " 自动登录成功");
                } else {
                    PlayerStateManager.freezePlayer(player);
                    RenxinManagement.LOGGER.info("玩家 " + username + " 需要手动登录");
                }
            }

            // 记录登录日志
            FileManager.logLogin(username, "JOIN_SERVER");
            RenxinManagement.LOGGER.info("玩家 " + username + " 登录日志记录完成");
        });

        // 玩家离开服务器事件
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayerEntity player = handler.player;
            String username = getUsername(player);

            // 如果是假人，跳过处理
            if (ConfigManager.getBoolean("allow_carpet_bots", true) && isCarpetBot(username)) {
                return;
            }

            // 清理玩家状态
            PlayerStateManager.onPlayerQuit(player);

            // 记录离开日志
            FileManager.logLogin(username, "LEAVE_SERVER");

            RenxinManagement.LOGGER.info("玩家 " + username + " 离开服务器");
        });
    }

    private static boolean isCarpetBot(String username) {
        if (username == null) return false;

        // 常见的假人命名模式
        return username.startsWith("bot_")
                || username.endsWith("_bot")
                || username.contains("[bot]");
    }

    private static String getUsername(ServerPlayerEntity player) {
        // ✅ 1.21.11：不要用 GameProfile#getName（你这里解析不到）
        // 用 Nameable#getName() -> Text，再 getString()
        return player.getName().getString();
    }
}
