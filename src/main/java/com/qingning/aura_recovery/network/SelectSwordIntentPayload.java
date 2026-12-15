package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * 客户端请求在已解锁的剑意流派间循环切换（或指定剑意 id）。
 */
public record SelectSwordIntentPayload(String intentId) implements CustomPayload {

    public static final CustomPayload.Id<SelectSwordIntentPayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "select_sword_intent"));

    public static final PacketCodec<PacketByteBuf, SelectSwordIntentPayload> CODEC =
            CustomPayload.codecOf(
                    (p, buf) -> buf.writeString(p.intentId()),
                    buf -> new SelectSwordIntentPayload(buf.readString()));

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
