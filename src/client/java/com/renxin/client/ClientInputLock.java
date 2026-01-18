package com.renxin.client;

import com.renxin.mixin.accessor.KeyBindingAccessor;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.IdentityHashMap;
import java.util.Map;

public final class ClientInputLock {

    private static boolean locked = false;

    private static final Map<KeyBinding, InputUtil.Key> ORIGINAL_KEYS = new IdentityHashMap<>();
    private static boolean captured = false;

    private static final InputUtil.Key FALLBACK_CHAT_KEY =
            InputUtil.Type.KEYSYM.createFromCode(GLFW.GLFW_KEY_T);

    private ClientInputLock() {}

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!locked || client == null || client.player == null) return;
            enforceLock(client);
        });
    }

    public static void setLocked(boolean value) {
        if (locked == value) return;
        locked = value;

        MinecraftClient client = MinecraftClient.getInstance();
        if (locked) {
            captureOriginalKeys(client);
            applyLock(client);
        } else {
            restoreOriginalKeys();
        }
    }

    private static void captureOriginalKeys(MinecraftClient client) {
        ORIGINAL_KEYS.clear();

        // ✅ 不用 KeyBinding.KEYS_BY_ID（private）
        KeyBinding[] all = client.options.allKeys;

        for (KeyBinding binding : all) {
            if (binding == null) continue;

            InputUtil.Key bound;
            try {
                bound = ((KeyBindingAccessor) (Object) binding).renxin$getBoundKey();
            } catch (Throwable ignored) {
                bound = binding.getDefaultKey();
            }

            ORIGINAL_KEYS.put(binding, bound);
        }

        captured = true;
    }

    private static void applyLock(MinecraftClient client) {
        if (!captured) return;

        KeyBinding.unpressAll();

        KeyBinding chatKey = client.options.chatKey;
        KeyBinding[] all = client.options.allKeys;

        // 禁用除聊天键以外所有键
        for (KeyBinding binding : all) {
            if (binding == null) continue;
            if (binding == chatKey) continue;

            if (!binding.isUnbound()) {
                binding.setBoundKey(InputUtil.UNKNOWN_KEY);
            }
        }

        // 聊天键如果被解绑，给一个临时 T 防死锁
        if (chatKey.isUnbound()) {
            chatKey.setBoundKey(FALLBACK_CHAT_KEY);
        }

        KeyBinding.updateKeysByCode();
    }

    private static void enforceLock(MinecraftClient client) {
        if (!captured) return;

        boolean changed = false;
        KeyBinding chatKey = client.options.chatKey;
        KeyBinding[] all = client.options.allKeys;

        for (KeyBinding binding : all) {
            if (binding == null) continue;
            if (binding == chatKey) continue;

            if (!binding.isUnbound()) {
                binding.setBoundKey(InputUtil.UNKNOWN_KEY);
                changed = true;
            }
        }

        if (chatKey.isUnbound()) {
            chatKey.setBoundKey(FALLBACK_CHAT_KEY);
            changed = true;
        }

        if (changed) {
            KeyBinding.updateKeysByCode();
        }
    }

    private static void restoreOriginalKeys() {
        if (!captured) return;

        for (Map.Entry<KeyBinding, InputUtil.Key> e : ORIGINAL_KEYS.entrySet()) {
            KeyBinding binding = e.getKey();
            InputUtil.Key key = e.getValue();
            if (binding != null && key != null) {
                binding.setBoundKey(key);
            }
        }

        KeyBinding.updateKeysByCode();
        ORIGINAL_KEYS.clear();
        captured = false;
    }
}
