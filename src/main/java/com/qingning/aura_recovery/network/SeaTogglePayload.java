package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * 客户端按"进出识海"键时发给服务端的包：请求进出识海。
 *
 * <p>这个包不携带任何数据（无字段记录），所以编码时什么都不写、解码时直接新建一个。
 * 传送属于改变世界状态的操作，必须由服务端执行并重新校验，客户端只负责"表达意图"。
 */
public record SeaTogglePayload() implements CustomPayload {

    public static final CustomPayload.Id<SeaTogglePayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "sea_toggle"));

    public static final PacketCodec<PacketByteBuf, SeaTogglePayload> CODEC =
            CustomPayload.codecOf((payload, buf) -> {
            }, buf -> new SeaTogglePayload());

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
