package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * 灵兵动作战斗上行数据包（客户端 -> 服务端）：
 * <ul>
 *   <li>{@link #ACTION_COMBO_SWING} (0)：左键挥兵推进三段连招与弧光判定；</li>
 *   <li>{@link #ACTION_PARRY_START} (1)：按下独立招架键架起兵刃（前 0.30s 为精准弹反帧）；</li>
 *   <li>{@link #ACTION_PARRY_RELEASE} (2)：松开招架键收势。</li>
 * </ul>
 */
public record WeaponCombatPayload(int action) implements CustomPayload {

    public static final int ACTION_COMBO_SWING = 0;
    public static final int ACTION_PARRY_START = 1;
    public static final int ACTION_PARRY_RELEASE = 2;

    public static final Id<WeaponCombatPayload> ID =
            new Id<>(Identifier.of(Aura_Recovery.MOD_ID, "weapon_combat"));

    public static final PacketCodec<ByteBuf, WeaponCombatPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, WeaponCombatPayload::action,
            WeaponCombatPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
