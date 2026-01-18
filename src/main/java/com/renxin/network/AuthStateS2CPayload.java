package com.renxin.network;

import com.renxin.RenxinManagement;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * S2C：服务端告知客户端“未登录/已登录（是否需要锁输入）”。
 */
public record AuthStateS2CPayload(boolean locked) implements CustomPayload {

    // ✅ 1.21.x：Identifier 构造器是 private，必须用 Identifier.of(...)
    public static final CustomPayload.Id<AuthStateS2CPayload> ID =
            new CustomPayload.Id<>(Identifier.of(RenxinManagement.MOD_ID, "auth_state"));

    public static final PacketCodec<PacketByteBuf, AuthStateS2CPayload> CODEC =
            PacketCodec.of(
                    (value, buf) -> buf.writeBoolean(value.locked()),
                    buf -> new AuthStateS2CPayload(buf.readBoolean())
            );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
