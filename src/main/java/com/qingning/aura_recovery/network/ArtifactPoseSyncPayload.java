package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * S2C：同步附近玩家当前的抚琴、吹笛或挥扇动作姿态（供第三人称模型及未来自定义动作系统读取）。
 */
public record ArtifactPoseSyncPayload(int entityId, int poseOrdinal, int durationTicks) implements CustomPayload {

    public static final CustomPayload.Id<ArtifactPoseSyncPayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "artifact_pose_sync"));

    public static final PacketCodec<PacketByteBuf, ArtifactPoseSyncPayload> CODEC =
            CustomPayload.codecOf(
                    (p, buf) -> {
                        buf.writeVarInt(p.entityId());
                        buf.writeVarInt(p.poseOrdinal());
                        buf.writeVarInt(p.durationTicks());
                    },
                    buf -> new ArtifactPoseSyncPayload(
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt()));

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
