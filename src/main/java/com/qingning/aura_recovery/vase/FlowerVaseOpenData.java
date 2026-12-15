package com.qingning.aura_recovery.vase;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.util.math.BlockPos;

/**
 * 打开插花界面时由服务端发往客户端的扩展负载，携带花瓶世界坐标供独立特写镜头精准对焦。
 */
public record FlowerVaseOpenData(BlockPos pos) {

    public static final PacketCodec<RegistryByteBuf, FlowerVaseOpenData> CODEC =
            PacketCodec.tuple(BlockPos.PACKET_CODEC, FlowerVaseOpenData::pos, FlowerVaseOpenData::new);
}
