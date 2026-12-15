package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * C2S：客户端提交玩家在对话框中点击的选项 ID。
 */
public record DialogueChoicePayload(String speakerId, String choiceId) implements CustomPayload {

    public static final CustomPayload.Id<DialogueChoicePayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "dialogue_choice"));

    public static final PacketCodec<PacketByteBuf, DialogueChoicePayload> CODEC =
            CustomPayload.codecOf(
                    (payload, buf) -> {
                        buf.writeString(payload.speakerId(), 64);
                        buf.writeString(payload.choiceId(), 64);
                    },
                    buf -> new DialogueChoicePayload(buf.readString(64), buf.readString(64))
            );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
