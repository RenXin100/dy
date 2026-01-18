package com.renxin.command;

import com.renxin.RenxinManagement;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public final class WhitelistCommands {

    private WhitelistCommands() {}

    public static void appendTo(LiteralArgumentBuilder<ServerCommandSource> root) {
        root.then(literal("whitelist")
                .requires(source -> hasPermissionLevelSafe(source, 3))
                .executes(ctx -> {
                    ctx.getSource().sendMessage(Text.literal(
                            "用法: renguan whitelist <add|remove|list|check> ..."
                    ).formatted(Formatting.YELLOW));
                    return 1;
                })
                .then(literal("add")
                        .executes(ctx -> {
                            ctx.getSource().sendMessage(Text.literal(
                                    "用法: renguan whitelist add <username>"
                            ).formatted(Formatting.YELLOW));
                            return 0;
                        })
                        .then(argument("username", StringArgumentType.word())
                                .executes(ctx -> {
                                    String username = StringArgumentType.getString(ctx, "username");
                                    String executor = ctx.getSource().getName();

                                    boolean success = RenxinManagement.whitelistSystem.addToWhitelist(username, executor);
                                    if (success) {
                                        ctx.getSource().sendMessage(Text.literal("已添加 " + username + " 到白名单")
                                                .formatted(Formatting.GREEN));
                                    } else {
                                        ctx.getSource().sendMessage(Text.literal("添加失败：玩家可能已在白名单中")
                                                .formatted(Formatting.RED));
                                    }
                                    return success ? 1 : 0;
                                })
                        )
                )
                .then(literal("remove")
                        .executes(ctx -> {
                            ctx.getSource().sendMessage(Text.literal(
                                    "用法: renguan whitelist remove <username>"
                            ).formatted(Formatting.YELLOW));
                            return 0;
                        })
                        .then(argument("username", StringArgumentType.word())
                                .executes(ctx -> {
                                    String username = StringArgumentType.getString(ctx, "username");

                                    boolean success = RenxinManagement.whitelistSystem.removeFromWhitelist(username);
                                    if (success) {
                                        ctx.getSource().sendMessage(Text.literal("已从白名单移除 " + username)
                                                .formatted(Formatting.GREEN));
                                    } else {
                                        ctx.getSource().sendMessage(Text.literal("移除失败：玩家可能不在白名单中")
                                                .formatted(Formatting.RED));
                                    }
                                    return success ? 1 : 0;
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
                        .executes(ctx -> {
                            ctx.getSource().sendMessage(Text.literal(
                                    "用法: renguan whitelist check <username>"
                            ).formatted(Formatting.YELLOW));
                            return 0;
                        })
                        .then(argument("username", StringArgumentType.word())
                                .executes(ctx -> {
                                    String username = StringArgumentType.getString(ctx, "username");
                                    boolean ok = RenxinManagement.whitelistSystem.isWhitelisted(username);

                                    ctx.getSource().sendMessage(Text.literal(
                                                    ok ? (username + " 在白名单中") : (username + " 不在白名单中")
                                            ).formatted(ok ? Formatting.GREEN : Formatting.RED)
                                    );
                                    return ok ? 1 : 0;
                                })
                        )
                )
        );
    }

    /**
     * 兼容不同映射/方法名差异：
     * - 优先反射调用 hasPermissionLevel(int)（Yarn/多数情况下存在） :contentReference[oaicite:1]{index=1}
     * - 找不到则：允许非玩家来源（控制台/命令方块），拒绝玩家，避免误放权
     */
    private static boolean hasPermissionLevelSafe(ServerCommandSource source, int level) {
        try {
            Method m = source.getClass().getMethod("hasPermissionLevel", int.class);
            Object r = m.invoke(source, level);
            return (r instanceof Boolean b) && b;
        } catch (Throwable ignored) {
        }

        // fallback：控制台一般 getPlayer() == null :contentReference[oaicite:2]{index=2}
        try {
            Method getPlayer = source.getClass().getMethod("getPlayer");
            Object player = getPlayer.invoke(source);
            return player == null;
        } catch (Throwable ignored) {
        }

        return false;
    }
}
