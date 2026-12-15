package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * 客户端请求切换某篇章的丝带书签收藏状态并持久化到服务端。
 */
public record ToggleCompendiumBookmarkPayload(String nodeId) implements CustomPayload {

    public static final Id<ToggleCompendiumBookmarkPayload> ID =
            new Id<>(Identifier.of(Aura_Recovery.MOD_ID, "toggle_compendium_bookmark"));

    public static final PacketCodec<ByteBuf, ToggleCompendiumBookmarkPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, ToggleCompendiumBookmarkPayload::nodeId,
            ToggleCompendiumBookmarkPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
