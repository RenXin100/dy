package com.renxin.utils;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;
import com.renxin.RenxinManagement;

public class ConfigManager {
    private static final String CONFIG_FILE = "renxin_data/config.properties";
    private static Properties properties;

    // 默认配置值
    private static final String DEFAULT_CONFIG =
            "# 荏心管控模组配置文件\n" +
                    "# 玩家注册设置\n" +
                    "allow_self_registration=true\n" +
                    "\n" +
                    "# 玩家限制设置\n" +
                    "prevent_movement=true\n" +
                    "prevent_looking=true\n" +
                    "prevent_chat=true\n" +
                    "prevent_interaction=true\n" +
                    "prevent_damage=true\n" +
                    "prevent_being_seen=true\n" +
                    "prevent_seeing_others=true\n" +
                    "prevent_inventory=true\n" +
                    "prevent_block_breaking=true\n" +
                    "\n" +
                    "# 自动登录设置\n" +
                    "enable_auto_login=true\n" +
                    "auto_login_days=3\n" +
                    "\n" +
                    "# 日志设置\n" +
                    "enable_login_logs=true\n" +
                    "log_timestamp_format=yyyy-MM-dd HH:mm:ss\n" +
                    "\n" +
                    "# 特殊处理\n" +
                    "allow_carpet_bots=true\n";

    public static void init() {
        properties = new Properties();

        try {
            // 创建配置目录
            Files.createDirectories(Paths.get("renxin_data"));

            // 如果配置文件不存在，创建默认配置
            File configFile = new File(CONFIG_FILE);
            if (!configFile.exists()) {
                try (FileWriter writer = new FileWriter(configFile)) {
                    writer.write(DEFAULT_CONFIG);
                }
                RenxinManagement.LOGGER.info("已创建默认配置文件: " + CONFIG_FILE);
            }

            // 加载配置
            try (FileInputStream input = new FileInputStream(CONFIG_FILE)) {
                properties.load(input);
            }

            RenxinManagement.LOGGER.info("配置文件加载完成");
        } catch (IOException e) {
            RenxinManagement.LOGGER.error("加载配置文件失败: " + e.getMessage());
        }
    }

    public static String getProperty(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }

    public static boolean getBoolean(String key, boolean defaultValue) {
        String value = properties.getProperty(key);
        if (value != null) {
            return Boolean.parseBoolean(value);
        }
        return defaultValue;
    }

    public static void setProperty(String key, String value) {
        properties.setProperty(key, value);
        saveConfig();
    }

    private static void saveConfig() {
        try (FileOutputStream output = new FileOutputStream(CONFIG_FILE)) {
            properties.store(output, "荏心管控模组配置文件");
        } catch (IOException e) {
            RenxinManagement.LOGGER.error("保存配置文件失败: " + e.getMessage());
        }
    }
}