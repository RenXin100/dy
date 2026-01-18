package com.renxin.system;

import com.renxin.utils.FileManager;
import com.renxin.utils.ConfigManager;
import java.util.logging.Logger;

public class LoginSystem {
    private boolean allowSelfRegistration = true;
    private static final Logger LOGGER = Logger.getLogger(LoginSystem.class.getName());

    // 初始化登录系统
    public static void init() {
        try {
            // 初始化文件管理器
            FileManager.init();

            // 从配置文件读取是否允许自助注册
            boolean allowRegistration = ConfigManager.getBoolean("allow_self_registration", true);
            LOGGER.info("自助注册功能: " + (allowRegistration ? "启用" : "禁用"));

            LOGGER.info("登录系统初始化完成");
        } catch (Exception e) {
            LOGGER.severe("登录系统初始化失败: " + e.getMessage()); // 使用 severe 而不是 error
            e.printStackTrace();
        }
    }

    // 用户登录
    public boolean loginUser(String username, String password) {
        String[] userData = FileManager.getUserData(username);

        if (userData == null || userData.length < 5) {
            LOGGER.warning("玩家 " + username + " 尝试登录，但未注册");
            return false;
        }

        String storedPassword = userData[1];

        // 直接比较明文密码
        if (storedPassword.equals(password)) {
            // 更新最后登录时间
            FileManager.updateLastLogin(username);
            LOGGER.info("玩家 " + username + " 登录成功");

            // 记录登录日志
            FileManager.logLogin(username, "LOGIN_SUCCESS");
            return true;
        } else {
            LOGGER.warning("玩家 " + username + " 登录失败，密码错误");
            FileManager.logLogin(username, "LOGIN_FAILED");
            return false;
        }
    }

    // 检查是否可以自动登录
    public boolean canAutoLogin(String username) {
        // 检查是否启用自动登录
        if (!ConfigManager.getBoolean("enable_auto_login", true)) {
            LOGGER.info("自动登录功能已禁用");
            return false;
        }

        LOGGER.info("检查用户 " + username + " 的自动登录状态");

        // 检查是否满足自动登录条件
        boolean shouldAutoLogin = FileManager.shouldAutoLogin(username);

        if (shouldAutoLogin) {
            // 更新最后登录时间
            boolean updated = FileManager.updateLastLogin(username);
            if (updated) {
                LOGGER.info("玩家 " + username + " 自动登录成功");
                FileManager.logLogin(username, "AUTO_LOGIN_SUCCESS");
            } else {
                LOGGER.warning("玩家 " + username + " 自动登录成功，但更新最后登录时间失败");
            }
        } else {
            LOGGER.info("玩家 " + username + " 不满足自动登录条件");
        }

        return shouldAutoLogin;
    }

    // 用户注册
    public boolean registerUser(String username, String password) {
        // 检查是否允许自助注册
        if (!allowSelfRegistration) {
            LOGGER.warning("玩家 " + username + " 尝试注册，但自助注册已禁用");
            return false;
        }

        // 检查用户是否已存在
        if (FileManager.userExists(username)) {
            LOGGER.warning("玩家 " + username + " 尝试注册，但用户名已存在");
            return false;
        }

        boolean success = FileManager.addUser(username, password);

        if (success) {
            LOGGER.info("玩家 " + username + " 注册成功，标识码: " + FileManager.getUserIdentifier(username));
            FileManager.logLogin(username, "REGISTER_SUCCESS");
        } else {
            LOGGER.severe("玩家注册失败: " + username); // 使用 severe 而不是 error
            FileManager.logLogin(username, "REGISTER_FAILED");
        }
        return success;
    }

    // 管理员强制注册
    public boolean adminRegister(String username, String password) {
        boolean success = FileManager.addUser(username, password);

        if (success) {
            LOGGER.info("管理员为玩家 " + username + " 注册账号，标识码: " + FileManager.getUserIdentifier(username));
            FileManager.logLogin(username, "ADMIN_REGISTER");
        } else {
            LOGGER.severe("管理员注册用户失败: " + username); // 使用 severe 而不是 error
        }
        return success;
    }

    // 检查用户是否已注册
    public boolean isUserRegistered(String username) {
        return FileManager.userExists(username);
    }

    // 设置是否允许自助注册
    public void setAllowSelfRegistration(boolean allow) {
        this.allowSelfRegistration = allow;
        LOGGER.info("设置自助注册: " + allow);
    }

    // 获取是否允许自助注册
    public boolean isAllowSelfRegistration() {
        return allowSelfRegistration;
    }

    // 获取用户标识码（用于管理）
    public String getUserIdentifier(String username) {
        return FileManager.getUserIdentifier(username);
    }

    // 验证用户密码
    public boolean verifyPassword(String username, String password) {
        return FileManager.verifyPassword(username, password);
    }

    // 删除用户（管理员功能）
    public boolean deleteUser(String username) {
        boolean success = FileManager.deleteUser(username);
        if (success) {
            LOGGER.info("删除用户成功: " + username);
            FileManager.logLogin(username, "USER_DELETED");
        } else {
            LOGGER.warning("删除用户失败: " + username);
        }
        return success;
    }
}