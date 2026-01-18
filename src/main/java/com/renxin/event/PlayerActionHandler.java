package com.renxin.event;

import com.renxin.system.PlayerStateManager;
import com.renxin.utils.ConfigManager;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;

public class PlayerActionHandler {

    public static void registerEvents() {
        // 拦截攻击实体
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (ConfigManager.getBoolean("prevent_interaction", true) && PlayerStateManager.isFrozen(player)) {
                player.sendMessage(Text.literal("请先登录后再攻击实体").formatted(Formatting.RED), false);
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });

        // 拦截右键实体
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (ConfigManager.getBoolean("prevent_interaction", true) && PlayerStateManager.isFrozen(player)) {
                player.sendMessage(Text.literal("请先登录后再与实体交互").formatted(Formatting.RED), false);
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });

        // 拦截左键方块（开始破坏/交互）
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (ConfigManager.getBoolean("prevent_interaction", true) && PlayerStateManager.isFrozen(player)) {
                player.sendMessage(Text.literal("请先登录后再与方块交互").formatted(Formatting.RED), false);
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });

        // 拦截使用方块
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (ConfigManager.getBoolean("prevent_interaction", true) && PlayerStateManager.isFrozen(player)) {
                player.sendMessage(Text.literal("请先登录后再与方块交互").formatted(Formatting.RED), false);
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });

        /*
         * 重要：这里故意不再注册 UseItemCallback（它在 Yarn 下需要 TypedActionResult<ItemStack> 返回值）。
         * 你当前环境无法解析 TypedActionResult，所以先移除这块，避免卡住编译。
         *
         * 冻结状态下“右键物品/右键空气”的拦截请交给你项目里的 PlayerInteractionMixin
         * （拦截 onPlayerInteractItem / onPlayerInteractBlock 等 packet handler）来实现。
         */

        // 拦截破坏方块（服务器真正 break 之前）
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (ConfigManager.getBoolean("prevent_block_breaking", true) && PlayerStateManager.isFrozen(player)) {
                player.sendMessage(Text.literal("请先登录后再破坏方块").formatted(Formatting.RED), false);
                return false;
            }
            return true;
        });

        // 拦截聊天（服务端广播之前）
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> {
            if (ConfigManager.getBoolean("prevent_chat", true) && PlayerStateManager.isFrozen(sender)) {
                sender.sendMessage(Text.literal("请先登录后再聊天").formatted(Formatting.RED), false);
                return false;
            }
            return true;
        });
    }
}
