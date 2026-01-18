package com.renxin.utils;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.logging.Logger;

public class FileManager {
    private static final String DATA_DIR = "renxin_data";
    private static final String WHITELIST_FILE = DATA_DIR + "/whitelist.txt";
    private static final String USERS_FILE = DATA_DIR + "/users.txt";
    private static final String LOGS_DIR = DATA_DIR + "/logs";
    private static final String AUTO_LOGIN_LOG_FILE = LOGS_DIR + "/auto_login_logs.txt";

    // 使用 Java 标准日志
    private static final Logger LOGGER = Logger.getLogger(FileManager.class.getName());

    // 初始化文件系统
    public static void init() {
        try {
            // 创建数据目录
            Path dataDir = Paths.get(DATA_DIR);
            if (!Files.exists(dataDir)) {
                Files.createDirectories(dataDir);
                LOGGER.info("创建数据目录: " + dataDir.toAbsolutePath());
            }

            Path logsDir = Paths.get(LOGS_DIR);
            if (!Files.exists(logsDir)) {
                Files.createDirectories(logsDir);
                LOGGER.info("创建日志目录: " + logsDir.toAbsolutePath());
            }

            // 创建文件（如果不存在）
            createFileIfNotExists(WHITELIST_FILE);
            createFileIfNotExists(USERS_FILE);
            createFileIfNotExists(AUTO_LOGIN_LOG_FILE);

            // 检查文件权限
            checkFilePermissions();

            LOGGER.info("文件系统初始化完成");
            LOGGER.info("白名单文件: " + Paths.get(WHITELIST_FILE).toAbsolutePath());
            LOGGER.info("用户文件: " + Paths.get(USERS_FILE).toAbsolutePath());
            LOGGER.info("日志目录: " + Paths.get(LOGS_DIR).toAbsolutePath());
        } catch (IOException e) {
            LOGGER.severe("文件系统初始化失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // 添加文件权限检查方法
    private static void checkFilePermissions() {
        try {
            File whitelistFile = new File(WHITELIST_FILE);
            File usersFile = new File(USERS_FILE);
            File logsDir = new File(LOGS_DIR);

            LOGGER.info("白名单文件可写: " + whitelistFile.canWrite());
            LOGGER.info("用户文件可写: " + usersFile.canWrite());
            LOGGER.info("日志目录可写: " + logsDir.canWrite());

            if (!whitelistFile.canWrite()) {
                LOGGER.warning("白名单文件不可写，可能需要检查权限");
            }
            if (!usersFile.canWrite()) {
                LOGGER.warning("用户文件不可写，可能需要检查权限");
            }
            if (!logsDir.canWrite()) {
                LOGGER.warning("日志目录不可写，可能需要检查权限");
            }
        } catch (Exception e) {
            LOGGER.severe("检查文件权限失败: " + e.getMessage());
        }
    }

    private static void createFileIfNotExists(String filePath) throws IOException {
        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            Files.createFile(path);
            LOGGER.info("创建文件: " + path.toAbsolutePath());
        }
    }

    // 白名单操作
    public static List<String> readWhitelist() {
        List<String> lines = readAllLines(WHITELIST_FILE);
        List<String> result = new ArrayList<>();
        for (String line : lines) {
            line = line.trim();
            if (!line.isEmpty() && !line.startsWith("#")) { // 忽略空行和注释
                result.add(line.toLowerCase());
            }
        }
        return result;
    }

    public static boolean addToWhitelist(String username) {
        try {
            // 读取现有白名单
            List<String> whitelist = readWhitelist();
            String lowerUsername = username.toLowerCase();

            // 检查是否已存在
            if (whitelist.contains(lowerUsername)) {
                return false;
            }

            // 添加新用户
            whitelist.add(lowerUsername);

            // 写回文件
            return writeAllLines(WHITELIST_FILE, whitelist);
        } catch (Exception e) {
            LOGGER.severe("添加白名单失败: " + e.getMessage());
            return false;
        }
    }

    public static boolean removeFromWhitelist(String username) {
        try {
            List<String> whitelist = readWhitelist();
            boolean removed = whitelist.remove(username.toLowerCase());

            if (removed) {
                return writeAllLines(WHITELIST_FILE, whitelist);
            }
            return false;
        } catch (Exception e) {
            LOGGER.severe("移除白名单失败: " + e.getMessage());
            return false;
        }
    }

    // 检查用户是否在白名单中
    public static boolean isInWhitelist(String username) {
        List<String> whitelist = readWhitelist();
        return whitelist.contains(username.toLowerCase());
    }

    // 用户操作
    public static List<String> readUsers() {
        return readAllLines(USERS_FILE);
    }

    // 添加用户到用户数据库
    public static boolean addUser(String username, String password) {
        try {
            LOGGER.info("开始添加用户到文件: " + username);

            List<String> users = readUsers();
            // 新格式：用户名:密码:注册时间:最后登录时间:标识码
            long registerTime = System.currentTimeMillis();
            String identifier = generateIdentifier(username, registerTime);
            String userEntry = username.toLowerCase() + ":" + password + ":" + registerTime + ":" + registerTime + ":" + identifier;

            LOGGER.info("生成用户条目: " + userEntry);

            // 移除旧记录（如果存在）
            int initialSize = users.size();
            users.removeIf(line -> line.startsWith(username.toLowerCase() + ":"));
            int removedCount = initialSize - users.size();
            if (removedCount > 0) {
                LOGGER.info("移除了 " + removedCount + " 条旧记录");
            }

            users.add(userEntry);
            boolean result = writeAllLines(USERS_FILE, users);

            if (result) {
                LOGGER.info("成功将用户 " + username + " 写入文件");

                // 验证写入是否成功
                List<String> updatedUsers = readUsers();
                boolean found = updatedUsers.stream().anyMatch(line -> line.startsWith(username.toLowerCase() + ":"));
                if (!found) {
                    LOGGER.severe("写入后验证失败: 未找到用户 " + username);
                    return false;
                }

                // 记录自动登录日志
                logAutoLogin(username, "REGISTER", identifier);
            } else {
                LOGGER.severe("写入用户 " + username + " 到文件失败");
            }

            return result;
        } catch (Exception e) {
            LOGGER.severe("添加用户失败: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    // 生成标识码 - 基于用户名和注册时间
    private static String generateIdentifier(String username, long registerTime) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
            String input = username.toLowerCase() + ":" + registerTime + ":renxin_salt_2024";
            byte[] hash = md.digest(input.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                hexString.append(String.format("%02x", b));
            }
            return hexString.toString().substring(0, 16); // 取前16位作为标识码
        } catch (Exception e) {
            LOGGER.severe("生成标识码失败: " + e.getMessage());
            return "default_" + System.currentTimeMillis();
        }
    }

    public static String[] getUserData(String username) {
        List<String> users = readUsers();
        for (String line : users) {
            if (line.startsWith(username.toLowerCase() + ":")) {
                return line.split(":", 5); // 现在有5个部分
            }
        }
        return null;
    }

    // 获取所有用户（用于管理）
    public static List<String[]> getAllUsers() {
        List<String[]> users = new ArrayList<>();
        List<String> lines = readUsers();
        for (String line : lines) {
            String[] parts = line.split(":", 5);
            if (parts.length == 5) {
                users.add(parts);
            }
        }
        return users;
    }

    // 检查用户是否存在
    public static boolean userExists(String username) {
        return getUserData(username) != null;
    }

    // 验证用户密码
    public static boolean verifyPassword(String username, String password) {
        String[] userData = getUserData(username);
        if (userData != null && userData.length >= 2) {
            return userData[1].equals(password);
        }
        return false;
    }

    // 更新用户最后登录时间
    public static boolean updateLastLogin(String username) {
        try {
            List<String> users = readUsers();
            boolean updated = false;

            for (int i = 0; i < users.size(); i++) {
                String line = users.get(i);
                if (line.startsWith(username.toLowerCase() + ":")) {
                    String[] parts = line.split(":", 5);
                    if (parts.length == 5) {
                        // 更新最后登录时间
                        parts[3] = String.valueOf(System.currentTimeMillis());
                        users.set(i, String.join(":", parts));
                        updated = true;
                        break;
                    }
                }
            }

            if (updated) {
                return writeAllLines(USERS_FILE, users);
            }
            return false;
        } catch (Exception e) {
            LOGGER.severe("更新最后登录时间失败: " + e.getMessage());
            return false;
        }
    }

    // 检查是否应该自动登录 - 基于标识码验证
    public static boolean shouldAutoLogin(String username) {
        LOGGER.info("检查用户 " + username + " 的自动登录资格");

        // 使用ConfigManager读取配置
        boolean enableAutoLogin = ConfigManager.getBoolean("enable_auto_login", true);
        if (!enableAutoLogin) {
            LOGGER.info("自动登录功能已禁用");
            return false;
        }

        String[] userData = getUserData(username);
        if (userData == null || userData.length < 5) {
            LOGGER.warning("用户 " + username + " 数据不完整，无法自动登录");
            return false;
        }

        try {
            long lastLoginTime = Long.parseLong(userData[3]);
            int autoLoginDays = Integer.parseInt(ConfigManager.getProperty("auto_login_days", "3"));
            long cutoffTime = System.currentTimeMillis() - (autoLoginDays * 24 * 60 * 60 * 1000L);

            LOGGER.info("用户 " + username + " 最后登录时间: " + lastLoginTime);
            LOGGER.info("自动登录截止时间: " + cutoffTime);
            LOGGER.info("当前时间: " + System.currentTimeMillis());

            // 如果最后登录时间在免登录期内，则允许自动登录
            boolean canAutoLogin = lastLoginTime > cutoffTime;
            LOGGER.info("用户 " + username + " 自动登录资格: " + canAutoLogin);

            // 记录自动登录尝试
            if (canAutoLogin) {
                logAutoLogin(username, "AUTO_LOGIN_SUCCESS", userData[4]);
            } else {
                logAutoLogin(username, "AUTO_LOGIN_FAILED", userData[4]);
            }

            return canAutoLogin;
        } catch (NumberFormatException e) {
            LOGGER.severe("解析时间失败: " + e.getMessage());
            return false;
        }
    }

    // 获取用户标识码
    public static String getUserIdentifier(String username) {
        String[] userData = getUserData(username);
        if (userData != null && userData.length >= 5) {
            return userData[4]; // 返回标识码
        }
        return null;
    }

    // 自动登录日志记录
    public static void logAutoLogin(String username, String action, String identifier) {
        LOGGER.info("记录自动登录日志: " + username + " - " + action);

        try {
            String timestampFormat = ConfigManager.getProperty("log_timestamp_format", "yyyy-MM-dd HH:mm:ss");
            SimpleDateFormat sdf = new SimpleDateFormat(timestampFormat);
            String timestamp = sdf.format(new Date());

            String logEntry = timestamp + " | " + username + " | " + action + " | " + identifier;

            LOGGER.info("准备写入自动登录日志文件: " + AUTO_LOGIN_LOG_FILE);
            LOGGER.info("自动登录日志条目: " + logEntry);

            // 确保日志目录存在
            Files.createDirectories(Paths.get(LOGS_DIR));

            try (FileWriter fw = new FileWriter(AUTO_LOGIN_LOG_FILE, true);
                 BufferedWriter bw = new BufferedWriter(fw);
                 PrintWriter out = new PrintWriter(bw)) {
                out.println(logEntry);
                out.flush(); // 确保数据写入磁盘
            }

            LOGGER.info("成功记录自动登录日志");
        } catch (IOException e) {
            LOGGER.severe("记录自动登录日志失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // 登录日志记录
    public static void logLogin(String username, String action) {
        LOGGER.info("记录登录日志: " + username + " - " + action);

        // 使用ConfigManager读取配置
        boolean enableLoginLogs = ConfigManager.getBoolean("enable_login_logs", true);
        if (!enableLoginLogs) {
            LOGGER.info("登录日志功能已禁用");
            return;
        }

        try {
            String timestampFormat = ConfigManager.getProperty("log_timestamp_format", "yyyy-MM-dd HH:mm:ss");
            SimpleDateFormat sdf = new SimpleDateFormat(timestampFormat);
            String timestamp = sdf.format(new Date());

            String logEntry = timestamp + " | " + username + " | " + action;
            String logFile = LOGS_DIR + "/login_logs.txt";

            LOGGER.info("准备写入登录日志文件: " + logFile);
            LOGGER.info("登录日志条目: " + logEntry);

            // 确保日志目录存在
            Files.createDirectories(Paths.get(LOGS_DIR));

            try (FileWriter fw = new FileWriter(logFile, true);
                 BufferedWriter bw = new BufferedWriter(fw);
                 PrintWriter out = new PrintWriter(bw)) {
                out.println(logEntry);
                out.flush(); // 确保数据写入磁盘
            }

            LOGGER.info("成功记录登录日志");
        } catch (IOException e) {
            LOGGER.severe("记录登录日志失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // 通用文件操作方法
    private static List<String> readAllLines(String filePath) {
        List<String> lines = new ArrayList<>();
        try {
            Path path = Paths.get(filePath);
            if (Files.exists(path)) {
                lines = Files.readAllLines(path);
            }
        } catch (IOException e) {
            LOGGER.severe("读取文件失败: " + filePath + " - " + e.getMessage());
        }
        return lines;
    }

    // 将 writeAllLines 方法改为 public，以便 LoginSystem 可以调用
    public static boolean writeAllLines(String filePath, List<String> lines) {
        try {
            Files.write(Paths.get(filePath), lines);
            return true;
        } catch (IOException e) {
            LOGGER.severe("写入文件失败: " + filePath + " - " + e.getMessage());
            return false;
        }
    }

    // 添加获取文件路径的公共方法
    public static String getUsersFilePath() {
        return USERS_FILE;
    }

    public static String getWhitelistFilePath() {
        return WHITELIST_FILE;
    }

    public static String getLogsDirPath() {
        return LOGS_DIR;
    }

    // 添加删除用户的方法
    public static boolean deleteUser(String username) {
        try {
            List<String> users = readUsers();
            int initialSize = users.size();
            users.removeIf(line -> line.startsWith(username.toLowerCase() + ":"));
            int removedCount = initialSize - users.size();

            if (removedCount > 0) {
                LOGGER.info("从用户文件中移除了 " + removedCount + " 条用户记录: " + username);
                return writeAllLines(USERS_FILE, users);
            } else {
                LOGGER.info("未找到要删除的用户: " + username);
                return false;
            }
        } catch (Exception e) {
            LOGGER.severe("删除用户失败: " + e.getMessage());
            return false;
        }
    }
}