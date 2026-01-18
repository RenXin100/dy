package com.renxin.command;

import com.renxin.RenxinManagement;
import com.renxin.system.PlayerStateManager;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.lang.reflect.Method;
import java.util.Locale;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public final class LoginCommands {

    private LoginCommands() {}

    private static String usernameOf(ServerPlayerEntity player) {
        // ✅ 不用 GameProfile#getName()
        // 统一用玩家显示名字符串（通常就是用户名）
        return player.getName().getString().toLowerCase(Locale.ROOT);
    }

    public static void appendTo(LiteralArgumentBuilder<ServerCommandSource> root) {

        root.then(literal("register")
                .executes(ctx -> {
                    ctx.getSource().sendMessage(Text.literal("用法: renguan register <password>").formatted(Formatting.YELLOW));
                    return 0;
                })
                .then(argument("password", StringArgumentType.string())
                        .executes(context -> {
                            ServerPlayerEntity player = context.getSource().getPlayer();
                            if (player == null) {
                                context.getSource().sendMessage(Text.literal("该命令只能由玩家执行").formatted(Formatting.RED));
                                return 0;
                            }

                            String username = usernameOf(player);
                            String password = StringArgumentType.getString(context, "password");

                            if (RenxinManagement.loginSystem.isUserRegistered(username)) {
                                player.sendMessage(Text.literal("您已经注册过了，请使用 /renguan login 登录").formatted(Formatting.RED), false);
                                return 0;
                            }

                            if (!RenxinManagement.loginSystem.isAllowSelfRegistration()) {
                                player.sendMessage(Text.literal("当前不允许自助注册，请联系管理员").formatted(Formatting.RED), false);
                                return 0;
                            }

                            boolean success = RenxinManagement.loginSystem.registerUser(username, password);
                            if (success) {
                                PlayerStateManager.unfreezePlayer(player);
                                player.sendMessage(Text.literal("注册成功！欢迎来到服务器").formatted(Formatting.GREEN), false);
                            } else {
                                player.sendMessage(Text.literal("注册失败，请联系管理员").formatted(Formatting.RED), false);
                            }
                            return success ? 1 : 0;
                        })
                )
        );

        root.then(literal("login")
                .executes(ctx -> {
                    ctx.getSource().sendMessage(Text.literal("用法: renguan login <password>").formatted(Formatting.YELLOW));
                    return 0;
                })
                .then(argument("password", StringArgumentType.string())
                        .executes(context -> {
                            ServerPlayerEntity player = context.getSource().getPlayer();
                            if (player == null) {
                                context.getSource().sendMessage(Text.literal("该命令只能由玩家执行").formatted(Formatting.RED));
                                return 0;
                            }

                            String username = usernameOf(player);
                            String password = StringArgumentType.getString(context, "password");

                            boolean success = RenxinManagement.loginSystem.loginUser(username, password);
                            if (success) {
                                PlayerStateManager.unfreezePlayer(player);
                                player.sendMessage(Text.literal("登录成功！欢迎回来").formatted(Formatting.GREEN), false);
                            } else {
                                player.sendMessage(Text.literal("登录失败：密码错误或用户未注册").formatted(Formatting.RED), false);
                            }
                            return success ? 1 : 0;
                        })
                )
        );

        root.then(literal("admin")
                .requires(src -> hasPermissionLevelSafe(src, 3))
                .executes(ctx -> {
                    ctx.getSource().sendMessage(Text.literal(
                            "用法: renguan admin <register|autoregister|identifier|debug> ..."
                    ).formatted(Formatting.YELLOW));
                    return 1;
                })
                .then(literal("register")
                        .then(argument("username", StringArgumentType.word())
                                .then(argument("password", StringArgumentType.string())
                                        .executes(context -> {
                                            String username = StringArgumentType.getString(context, "username").toLowerCase(Locale.ROOT);
                                            String password = StringArgumentType.getString(context, "password");

                                            boolean success = RenxinManagement.loginSystem.adminRegister(username, password);
                                            context.getSource().sendMessage(
                                                    Text.literal(success ? ("已为 " + username + " 创建登录账户") : "创建账户失败")
                                                            .formatted(success ? Formatting.GREEN : Formatting.RED)
                                            );
                                            return success ? 1 : 0;
                                        })
                                )
                        )
                )
                .then(literal("autoregister")
                        .then(literal("on").executes(context -> {
                            RenxinManagement.loginSystem.setAllowSelfRegistration(true);
                            context.getSource().sendMessage(Text.literal("已开启玩家自助注册").formatted(Formatting.GREEN));
                            return 1;
                        }))
                        .then(literal("off").executes(context -> {
                            RenxinManagement.loginSystem.setAllowSelfRegistration(false);
                            context.getSource().sendMessage(Text.literal("已关闭玩家自助注册").formatted(Formatting.YELLOW));
                            return 1;
                        }))
                )
                .then(literal("identifier")
                        .then(argument("username", StringArgumentType.word())
                                .executes(context -> {
                                    String username = StringArgumentType.getString(context, "username").toLowerCase(Locale.ROOT);
                                    String identifier = RenxinManagement.loginSystem.getUserIdentifier(username);

                                    if (identifier != null) {
                                        context.getSource().sendMessage(Text.literal("玩家 " + username + " 的标识码: " + identifier)
                                                .formatted(Formatting.GREEN));
                                        return 1;
                                    } else {
                                        context.getSource().sendMessage(Text.literal("未找到该玩家或该玩家未注册")
                                                .formatted(Formatting.RED));
                                        return 0;
                                    }
                                })
                        )
                )
                .then(literal("debug")
                        .executes(context -> {
                            ServerPlayerEntity player = context.getSource().getPlayer();
                            if (player == null) {
                                context.getSource().sendMessage(Text.literal("该命令只能由玩家执行").formatted(Formatting.RED));
                                return 0;
                            }

                            String username = usernameOf(player);

                            boolean isRegistered = RenxinManagement.loginSystem.isUserRegistered(username);
                            context.getSource().sendMessage(Text.literal("注册状态: " + (isRegistered ? "已注册" : "未注册"))
                                    .formatted(isRegistered ? Formatting.GREEN : Formatting.RED));

                            boolean canAutoLogin = RenxinManagement.loginSystem.canAutoLogin(username);
                            context.getSource().sendMessage(Text.literal("自动登录状态: " + (canAutoLogin ? "可用" : "不可用"))
                                    .formatted(canAutoLogin ? Formatting.GREEN : Formatting.RED));

                            boolean isWhitelisted = RenxinManagement.whitelistSystem.isWhitelisted(username);
                            context.getSource().sendMessage(Text.literal("白名单状态: " + (isWhitelisted ? "已添加" : "未添加"))
                                    .formatted(isWhitelisted ? Formatting.GREEN : Formatting.RED));

                            boolean allowSelfReg = RenxinManagement.loginSystem.isAllowSelfRegistration();
                            context.getSource().sendMessage(Text.literal("允许自助注册: " + allowSelfReg)
                                    .formatted(allowSelfReg ? Formatting.GREEN : Formatting.YELLOW));

                            boolean enableAutoLogin = com.renxin.utils.ConfigManager.getBoolean("enable_auto_login", true);
                            context.getSource().sendMessage(Text.literal("启用自动登录: " + enableAutoLogin)
                                    .formatted(enableAutoLogin ? Formatting.GREEN : Formatting.YELLOW));

                            return 1;
                        })
                )
        );
    }

    private static boolean hasPermissionLevelSafe(ServerCommandSource source, int level) {
        try {
            Method m = source.getClass().getMethod("hasPermissionLevel", int.class);
            Object r = m.invoke(source, level);
            return (r instanceof Boolean b) && b;
        } catch (Throwable ignored) {
        }

        // fallback：控制台一般 getPlayer() == null
        try {
            Method getPlayer = source.getClass().getMethod("getPlayer");
            Object player = getPlayer.invoke(source);
            return player == null;
        } catch (Throwable ignored) {
        }

        return false;
    }
}
