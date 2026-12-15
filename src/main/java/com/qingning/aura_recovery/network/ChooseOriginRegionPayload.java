package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * C2S：玩家在《九州舆图》古卷界面选定开局大州后提交给服务端执行安全陆地传送。
 */
public record ChooseOriginRegionPayload(String regionId) implements CustomPayload {

    public static final CustomPayload.Id<ChooseOriginRegionPayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "choose_origin_region"));

    public static final PacketCodec<RegistryByteBuf, ChooseOriginRegionPayload> CODEC =
            PacketCodec.tuple(PacketCodecs.STRING, ChooseOriginRegionPayload::regionId, ChooseOriginRegionPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
