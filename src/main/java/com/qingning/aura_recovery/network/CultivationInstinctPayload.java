package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * 客户端 → 服务端：修仙境界本能操作包（炼气二段提纵、金丹凭虚御风缓降状态同步）。
 */
public record CultivationInstinctPayload(byte action) implements CustomPayload {

    public static final byte ACTION_AIR_JUMP = 1;
    public static final byte ACTION_GLIDE_START = 2;
    public static final byte ACTION_GLIDE_STOP = 3;

    public static final Id<CultivationInstinctPayload> ID =
            new Id<>(Identifier.of(Aura_Recovery.MOD_ID, "cultivation_instinct"));

    public static final PacketCodec<RegistryByteBuf, CultivationInstinctPayload> CODEC = PacketCodec.of(
            (value, buf) -> buf.writeByte(value.action),
            buf -> new CultivationInstinctPayload(buf.readByte())
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
