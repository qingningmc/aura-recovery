package com.qingning.aura_recovery.dialogue;

import net.minecraft.network.PacketByteBuf;

/**
 * 对话框中的单条可选分支（支持残魂、宗门修士、长老等各类 NPC 复用）。
 *
 * @param id      回传给服务端的选项 ID（例如 {@code "ask_roots"}、{@code "daily_dao"}、{@code "close"}）
 * @param label   按钮展示文本
 * @param badge   左侧短标签（例如 {@code "问询"}、{@code "论道"}、{@code "温养"}、{@code "传承"}、{@code "交易"}、{@code "拜师"}）
 * @param enabled 是否可点击（条件未满足时灰显展示，让玩家明确知道解锁条件）
 */
public record DialogueOption(String id, String label, String badge, boolean enabled) {

    public void write(PacketByteBuf buf) {
        buf.writeString(id, 64);
        buf.writeString(label, 256);
        buf.writeString(badge, 32);
        buf.writeBoolean(enabled);
    }

    public static DialogueOption read(PacketByteBuf buf) {
        String id = buf.readString(64);
        String label = buf.readString(256);
        String badge = buf.readString(32);
        boolean enabled = buf.readBoolean();
        return new DialogueOption(id, label, badge, enabled);
    }
}
