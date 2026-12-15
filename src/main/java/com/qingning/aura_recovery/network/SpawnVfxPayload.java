package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * 服务端 → 客户端广播 3D 仙侠程序化 VFX 的通用轻量载荷。
 */
public record SpawnVfxPayload(
        byte kind,
        double x1, double y1, double z1,
        double x2, double y2, double z2,
        int color,
        float scale,
        int durationTicks,
        int entityId,
        int extra
) implements CustomPayload {

    public static final byte KIND_RIBBON_HELIX = 1;
    public static final byte KIND_RIBBON_ENTITY_TRAIL = 2;
    public static final byte KIND_LIGHTNING_ARC = 3;
    public static final byte KIND_RIPPLE_SHIELD = 4;
    public static final byte KIND_GROUND_BAGUA_RING = 5;
    public static final byte KIND_GROUND_WATER_RIPPLE = 6;
    public static final byte KIND_SPELL_CONSTRUCT = 7;
    public static final byte KIND_BLADE_SWEEP = 8;

    public static final int CONSTRUCT_ICE_SHARD = 0;
    public static final int CONSTRUCT_EARTH_SPIKE = 1;
    public static final int CONSTRUCT_PHANTOM_SWORD = 2;

    public static final Id<SpawnVfxPayload> ID = new Id<>(Identifier.of(Aura_Recovery.MOD_ID, "spawn_vfx"));

    public static final PacketCodec<RegistryByteBuf, SpawnVfxPayload> CODEC = PacketCodec.of(
            (value, buf) -> {
                buf.writeByte(value.kind);
                buf.writeDouble(value.x1);
                buf.writeDouble(value.y1);
                buf.writeDouble(value.z1);
                buf.writeDouble(value.x2);
                buf.writeDouble(value.y2);
                buf.writeDouble(value.z2);
                buf.writeInt(value.color);
                buf.writeFloat(value.scale);
                buf.writeVarInt(value.durationTicks);
                buf.writeVarInt(value.entityId);
                buf.writeVarInt(value.extra);
            },
            buf -> new SpawnVfxPayload(
                    buf.readByte(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readInt(),
                    buf.readFloat(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt()
            )
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
