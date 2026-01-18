package com.renxin.system;

import com.renxin.RenxinManagement;
import com.renxin.network.AuthStateNetworking;
import com.renxin.utils.ConfigManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class PlayerStateManager {
    private static final Set<String> loggedInPlayers = new HashSet<>();
    private static final Set<String> frozenPlayers = new HashSet<>();

    // 冻结点 & 提示节流
    private static final Map<String, FrozenPos> frozenPos = new HashMap<>();
    private static final Map<String, Long> lastPromptMs = new HashMap<>();

    private static final long PROMPT_INTERVAL_MS = 3000; // 3 秒提示一次（不刷屏）

    private record FrozenPos(double x, double y, double z, float yaw, float pitch) {}

    public static void freezePlayer(ServerPlayerEntity player) {
        String username = normalizeUsername(player);

        frozenPlayers.add(username);
        // 记录冻结点（只在第一次冻结时记录）
        frozenPos.putIfAbsent(username, new FrozenPos(player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch()));

        // 先打上限制标记（真正“锁移动”由 tick 兜底 enforceFrozen 来保证）
        PlayerRestrictionManager.applyRestrictions(player);

        // 立刻发一次提示（如果 JOIN 阶段被吞，后面 tick 会补发）
        player.sendMessage(Text.literal("请先登录/注册后再进行游戏").formatted(Formatting.RED), false);
        sendLoginPrompt(player);

        // 通知客户端锁键（仅当客户端声明能接收该 payload）
        AuthStateNetworking.sendAuthState(player, true);

        RenxinManagement.LOGGER.info("玩家 " + username + " 已被冻结等待登录");
    }

    public static void unfreezePlayer(ServerPlayerEntity player) {
        String username = normalizeUsername(player);

        frozenPlayers.remove(username);
        frozenPos.remove(username);
        lastPromptMs.remove(username);

        loggedInPlayers.add(username);

        PlayerRestrictionManager.removeRestrictions(player);

        player.sendMessage(Text.literal("登录成功！欢迎来到服务器").formatted(Formatting.GREEN), false);

        // 通知客户端恢复键位
        AuthStateNetworking.sendAuthState(player, false);

        RenxinManagement.LOGGER.info("玩家 " + username + " 已解除冻结");
    }

    public static boolean isFrozen(PlayerEntity player) {
        return frozenPlayers.contains(normalizeUsername(player));
    }

    public static boolean isLoggedIn(PlayerEntity player) {
        return loggedInPlayers.contains(normalizeUsername(player));
    }

    public static boolean isFrozen(ServerPlayerEntity player) {
        return frozenPlayers.contains(normalizeUsername(player));
    }

    public static boolean isLoggedIn(ServerPlayerEntity player) {
        return loggedInPlayers.contains(normalizeUsername(player));
    }

    /**
     * ✅ 关键兜底：每 tick 强制执行冻结效果
     * 不依赖 mixin，不依赖客户端是否装了模组。
     */
    public static void enforceFrozen(ServerPlayerEntity player) {
        if (!isFrozen(player)) return;

        String username = normalizeUsername(player);

        FrozenPos pos = frozenPos.get(username);
        if (pos == null) {
            pos = new FrozenPos(player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch());
            frozenPos.put(username, pos);
        }

        // 1) 强制拉回冻结点（真正锁移动）
        if (ConfigManager.getBoolean("prevent_movement", true)) {
            double dx = player.getX() - pos.x;
            double dy = player.getY() - pos.y;
            double dz = player.getZ() - pos.z;
            double dist2 = dx * dx + dy * dy + dz * dz;

            // 稍微给点误差，避免抖动
            if (dist2 > 0.02 * 0.02) {
                player.networkHandler.requestTeleport(pos.x, pos.y, pos.z, pos.yaw, pos.pitch);
            }
            player.setVelocity(0, 0, 0);
            player.fallDistance = 0;
            player.setSprinting(false);
            player.stopRiding();
        }

        // 2) 关闭容器（防止开背包/箱子）
        if (ConfigManager.getBoolean("prevent_inventory", true)) {
            player.closeHandledScreen();
        }

        // 3) 防伤害（兜底）
        if (ConfigManager.getBoolean("prevent_damage", true)) {
            player.setInvulnerable(true);
        }

        // 4) 定时补发提示（避免 JOIN 阶段消息被吞/被别的消息刷走）
        long now = System.currentTimeMillis();
        long last = lastPromptMs.getOrDefault(username, 0L);
        if (now - last >= PROMPT_INTERVAL_MS) {
            lastPromptMs.put(username, now);
            sendLoginPrompt(player);
        }
    }

    private static void sendLoginPrompt(ServerPlayerEntity player) {
        // 不用 ClickEvent（你之前那块在不同映射/版本下很容易出问题）
        player.sendMessage(Text.literal("未登录：请使用：")
                .formatted(Formatting.YELLOW), false);

        player.sendMessage(Text.literal("/renguan register <密码>  或  /renguan login <密码>")
                .formatted(Formatting.AQUA), false);
    }

    public static void onPlayerQuit(ServerPlayerEntity player) {
        String username = normalizeUsername(player);
        frozenPlayers.remove(username);
        loggedInPlayers.remove(username);
        frozenPos.remove(username);
        lastPromptMs.remove(username);
        RenxinManagement.LOGGER.info("玩家 " + username + " 状态已清理");
    }

    private static String normalizeUsername(PlayerEntity player) {
        // 避免 GameProfile#getName 解析问题：直接用 Text name
        return player.getName().getString().toLowerCase(Locale.ROOT);
    }

    public static void clearAllStates() {
        frozenPlayers.clear();
        loggedInPlayers.clear();
        frozenPos.clear();
        lastPromptMs.clear();
        RenxinManagement.LOGGER.info("已清理所有玩家状态");
    }
}
