package com.renxin.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.renxin.RenxinManagement;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public final class CommandRegistry {
    private CommandRegistry() {}

    public static void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            RenxinManagement.LOGGER.info("开始注册命令树：/renguan （env={}）", environment);

            var root = literal("renguan")
                    .executes(ctx -> {
                        ctx.getSource().sendMessage(Text.literal(
                                "用法: renguan <whitelist|login|register|admin> ...（游戏内请加 /）"
                        ).formatted(Formatting.YELLOW));
                        return 1;
                    });

            // ===== 白名单命令：直接在这里注册，保证子命令一定存在 =====
            root.then(literal("whitelist")
                    .executes(ctx -> {
                        ctx.getSource().sendMessage(Text.literal("用法: renguan whitelist <add|remove|list|check> ...")
                                .formatted(Formatting.YELLOW));
                        return 1;
                    })
                    .then(literal("add")
                            .then(argument("username", StringArgumentType.word())
                                    .executes(ctx -> {
                                        String username = StringArgumentType.getString(ctx, "username");
                                        String executor = ctx.getSource().getName();

                                        boolean ok = RenxinManagement.whitelistSystem.addToWhitelist(username, executor);
                                        ctx.getSource().sendMessage(Text.literal(
                                                ok ? ("已添加 " + username + " 到白名单") : ("添加失败：可能已在白名单中")
                                        ).formatted(ok ? Formatting.GREEN : Formatting.RED));
                                        return ok ? 1 : 0;
                                    })
                            )
                    )
                    .then(literal("remove")
                            .then(argument("username", StringArgumentType.word())
                                    .executes(ctx -> {
                                        String username = StringArgumentType.getString(ctx, "username");

                                        boolean ok = RenxinManagement.whitelistSystem.removeFromWhitelist(username);
                                        ctx.getSource().sendMessage(Text.literal(
                                                ok ? ("已从白名单移除 " + username) : ("移除失败：可能不在白名单中")
                                        ).formatted(ok ? Formatting.GREEN : Formatting.RED));
                                        return ok ? 1 : 0;
                                    })
                            )
                    )
                    .then(literal("list")
                            .executes(ctx -> {
                                Collection<String> users = RenxinManagement.whitelistSystem.getWhitelistedUsers();
                                List<String> list = new ArrayList<>(users);

                                if (list.isEmpty()) {
                                    ctx.getSource().sendMessage(Text.literal("白名单为空").formatted(Formatting.YELLOW));
                                    return 0;
                                }

                                ctx.getSource().sendMessage(Text.literal("白名单用户 (" + list.size() + "):")
                                        .formatted(Formatting.GOLD));
                                for (String u : list) {
                                    ctx.getSource().sendMessage(Text.literal(" - " + u).formatted(Formatting.WHITE));
                                }
                                return list.size();
                            })
                    )
                    .then(literal("check")
                            .then(argument("username", StringArgumentType.word())
                                    .executes(ctx -> {
                                        String username = StringArgumentType.getString(ctx, "username");
                                        boolean ok = RenxinManagement.whitelistSystem.isWhitelisted(username);

                                        ctx.getSource().sendMessage(Text.literal(
                                                ok ? (username + " 在白名单中") : (username + " 不在白名单中")
                                        ).formatted(ok ? Formatting.GREEN : Formatting.RED));
                                        return ok ? 1 : 0;
                                    })
                            )
                    )
            );

            // ===== 登录/注册/admin 命令：只用 appendTo（你这边没有 register 方法）=====
            LoginCommands.appendTo(root);

            // 真正注册到 dispatcher
            var node = dispatcher.register(root);

            // 打印 whitelist 子命令，确认 add/remove/list/check 是否真的在树里
            var wl = node.getChild("whitelist");
            if (wl != null) {
                RenxinManagement.LOGGER.info("whitelist 子命令：{}",
                        wl.getChildren().stream().map(c -> c.getName()).toList());
            } else {
                RenxinManagement.LOGGER.warn("whitelist 节点未找到（异常）");
            }

            RenxinManagement.LOGGER.info("已注册 /renguan 子命令：{}",
                    node.getChildren().stream().map(c -> c.getName()).toList());
        });

        RenxinManagement.LOGGER.info("已挂载 CommandRegistrationCallback（等待服务器注册命令阶段触发）");
    }
}
