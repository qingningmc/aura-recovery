package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.dialogue.DialogueOption;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * S2C：服务端下发当前对话节点内容，客户端打开或刷新古风对话框。
 */
public record DialogueOpenPayload(
        String speakerId,
        String speakerName,
        String speakerTitle,
        String portraitId,
        int trust,
        int maxTrust,
        String trustLabel,
        String bodyText,
        List<DialogueOption> options
) implements CustomPayload {

    public static final CustomPayload.Id<DialogueOpenPayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "dialogue_open"));

    public static final PacketCodec<PacketByteBuf, DialogueOpenPayload> CODEC =
            CustomPayload.codecOf(
                    (payload, buf) -> {
                        buf.writeString(payload.speakerId(), 64);
                        buf.writeString(payload.speakerName(), 128);
                        buf.writeString(payload.speakerTitle(), 128);
                        buf.writeString(payload.portraitId(), 64);
                        buf.writeVarInt(payload.trust());
                        buf.writeVarInt(payload.maxTrust());
                        buf.writeString(payload.trustLabel(), 64);
                        buf.writeString(payload.bodyText(), 2048);
                        buf.writeVarInt(payload.options().size());
                        for (DialogueOption opt : payload.options()) {
                            opt.write(buf);
                        }
                    },
                    buf -> {
                        String speakerId = buf.readString(64);
                        String speakerName = buf.readString(128);
                        String speakerTitle = buf.readString(128);
                        String portraitId = buf.readString(64);
                        int trust = buf.readVarInt();
                        int maxTrust = buf.readVarInt();
                        String trustLabel = buf.readString(64);
                        String bodyText = buf.readString(2048);
                        int count = buf.readVarInt();
                        List<DialogueOption> options = new ArrayList<>(Math.min(count, 16));
                        for (int i = 0; i < count; i++) {
                            options.add(DialogueOption.read(buf));
                        }
                        return new DialogueOpenPayload(speakerId, speakerName, speakerTitle, portraitId,
                                trust, maxTrust, trustLabel, bodyText, List.copyOf(options));
                    }
            );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
