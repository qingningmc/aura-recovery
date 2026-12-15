package com.qingning.aura_recovery.data;

import com.qingning.aura_recovery.block.custom.AccumulateSpiritTable;
import net.minecraft.block.Block;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.util.math.BlockPos;

public record AccumulateSpiritTableData(BlockPos pos) implements BlockPosPayload {


        public static final PacketCodec<RegistryByteBuf, AccumulateSpiritTableData> CODEC=
                PacketCodec.tuple(BlockPos.PACKET_CODEC, AccumulateSpiritTableData::pos, AccumulateSpiritTableData::new);


    }

