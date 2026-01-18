package com.renxin.system;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import com.renxin.RenxinManagement;
import com.renxin.utils.FileManager;

public class WhitelistSystem {

    public boolean isWhitelisted(String username) {
        try {
            List<String> whitelist = FileManager.readWhitelist();
            boolean result = whitelist.contains(username.toLowerCase());
            RenxinManagement.LOGGER.info("检查白名单: " + username + " -> " + result);
            return result;
        } catch (Exception e) {
            RenxinManagement.LOGGER.error("检查白名单失败: " + e.getMessage());
            return false;
        }
    }

    public boolean addToWhitelist(String username, String addedBy) {
        try {
            boolean success = FileManager.addToWhitelist(username);
            if (success) {
                RenxinManagement.LOGGER.info("成功添加 " + username + " 到白名单，操作者: " + addedBy);
            } else {
                RenxinManagement.LOGGER.info("添加白名单失败，玩家 " + username + " 可能已在白名单中");
            }
            return success;
        } catch (Exception e) {
            RenxinManagement.LOGGER.error("添加白名单异常: " + e.getMessage());
            return false;
        }
    }

    public boolean removeFromWhitelist(String username) {
        try {
            boolean success = FileManager.removeFromWhitelist(username);
            if (success) {
                RenxinManagement.LOGGER.info("成功从白名单移除: " + username);
            } else {
                RenxinManagement.LOGGER.info("移除白名单失败，玩家 " + username + " 可能不在白名单中");
            }
            return success;
        } catch (Exception e) {
            RenxinManagement.LOGGER.error("移除白名单异常: " + e.getMessage());
            return false;
        }
    }

    public Set<String> getWhitelistedUsers() {
        try {
            return new HashSet<>(FileManager.readWhitelist());
        } catch (Exception e) {
            RenxinManagement.LOGGER.error("获取白名单列表失败: " + e.getMessage());
            return new HashSet<>();
        }
    }
}