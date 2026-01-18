package com.renxin;

import com.renxin.command.CommandRegistry;
import com.renxin.event.PlayerActionHandler;
import com.renxin.event.PlayerFreezeTickHandler;
import com.renxin.event.PlayerJoinHandler;
import com.renxin.network.AuthStateS2CPayload;
import com.renxin.system.LoginSystem;
import com.renxin.system.PlayerStateManager;
import com.renxin.system.WhitelistSystem;
import com.renxin.utils.ConfigManager;
import com.renxin.utils.FileManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RenxinManagement implements ModInitializer {
    public static final String MOD_ID = "renxin-management";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static WhitelistSystem whitelistSystem;
    public static LoginSystem loginSystem;

    @Override
    public void onInitialize() {
        LOGGER.info("=======================================");
        LOGGER.info("初始化荏心管控模组...");
        LOGGER.info("=======================================");

        // ✅ 只注册一次（客户端/服务端都会跑 main initializer，这是正常的）
        PayloadTypeRegistry.playS2C().register(AuthStateS2CPayload.ID, AuthStateS2CPayload.CODEC);

        LOGGER.info("正在初始化配置...");
        ConfigManager.init();

        LOGGER.info("正在初始化文件系统...");
        FileManager.init();

        LOGGER.info("正在初始化系统...");
        whitelistSystem = new WhitelistSystem();
        loginSystem = new LoginSystem();

        LOGGER.info("正在清理玩家状态...");
        PlayerStateManager.clearAllStates();

        LOGGER.info("正在注册命令...");
        CommandRegistry.registerCommands();

        LOGGER.info("正在注册事件...");
        PlayerJoinHandler.registerEvents();
        PlayerActionHandler.registerEvents();
        PlayerFreezeTickHandler.registerEvents(); // ✅ 关键：冻结兜底执行器

        LOGGER.info("=======================================");
        LOGGER.info("荏心管控模组初始化完成");
        LOGGER.info("=======================================");
    }
}
