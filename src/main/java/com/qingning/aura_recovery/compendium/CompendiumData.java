package com.qingning.aura_recovery.compendium;

import com.mojang.serialization.Codec;
import com.qingning.aura_recovery.Aura_Recovery;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * 双书指导典籍持久化数据：
 * <ul>
 *   <li>已点亮篇章节点（{@link #UNLOCKED_NODES}）；</li>
 *   <li>玩家夹入的丝带收藏书签（{@link #BOOKMARKED_NODES}）；</li>
 *   <li>初入世界自动赠书标记（{@link #STARTER_BOOKS_GRANTED}）。</li>
 * </ul>
 */
public final class CompendiumData {

    public static final int MAX_BOOKMARKS = 12;

    public static final AttachmentType<Boolean> STARTER_BOOKS_GRANTED = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "starter_books_granted"),
            builder -> builder
                    .initializer(() -> false)
                    .persistent(Codec.BOOL)
                    .copyOnDeath());

    public static final AttachmentType<List<String>> UNLOCKED_NODES = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "compendium_unlocked_nodes"),
            builder -> builder
                    .initializer(() -> List.<String>of())
                    .persistent(Codec.STRING.listOf())
                    .syncWith(PacketCodecs.STRING.collect(PacketCodecs.toList()), AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    public static final AttachmentType<List<String>> BOOKMARKED_NODES = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "compendium_bookmarked_nodes"),
            builder -> builder
                    .initializer(() -> List.<String>of())
                    .persistent(Codec.STRING.listOf())
                    .syncWith(PacketCodecs.STRING.collect(PacketCodecs.toList()), AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    /** 已完成的书内探索任务节点（类似神秘时代分阶段手记推进：完成后解锁该节点后续手记并推送右上角提示）。 */
    public static final AttachmentType<List<String>> COMPLETED_QUESTS = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "compendium_completed_quests"),
            builder -> builder
                    .initializer(() -> List.<String>of())
                    .persistent(Codec.STRING.listOf())
                    .syncWith(PacketCodecs.STRING.collect(PacketCodecs.toList()), AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    private CompendiumData() {
    }

    public static void register() {
        // 触发静态初始化
    }

    public static boolean starterBooksGranted(PlayerEntity player) {
        Boolean v = player.getAttached(STARTER_BOOKS_GRANTED);
        return v != null && v;
    }

    public static void setStarterBooksGranted(PlayerEntity player, boolean granted) {
        player.setAttached(STARTER_BOOKS_GRANTED, granted);
    }

    public static List<String> unlockedNodeIds(PlayerEntity player) {
        List<String> list = player.getAttached(UNLOCKED_NODES);
        return list == null ? List.of() : list;
    }

    public static boolean isUnlocked(PlayerEntity player, String nodeId) {
        if (CompendiumRegistry.isDefaultUnlocked(nodeId)) {
            return true;
        }
        return unlockedNodeIds(player).contains(nodeId);
    }

    public static List<String> bookmarkedNodeIds(PlayerEntity player) {
        List<String> list = player.getAttached(BOOKMARKED_NODES);
        return list == null ? List.of() : list;
    }

    public static boolean isBookmarked(PlayerEntity player, String nodeId) {
        return bookmarkedNodeIds(player).contains(nodeId);
    }

    public static List<String> completedQuestIds(PlayerEntity player) {
        List<String> list = player.getAttached(COMPLETED_QUESTS);
        return list == null ? List.of() : list;
    }

    public static boolean isQuestCompleted(PlayerEntity player, String nodeId) {
        return completedQuestIds(player).contains(nodeId);
    }

    /**
     * 完成某篇章对应的书内探索任务：勾选任务状态、若篇章尚未点亮则一并静默解锁，
     * 解锁该节点的后续手记页，并在右上角弹出宣纸进度提示。
     */
    public static boolean completeQuest(ServerPlayerEntity player, String nodeId) {
        List<String> current = completedQuestIds(player);
        if (current.contains(nodeId)) {
            return false;
        }
        // 提前达成某项实操任务时，顺带点亮对应篇章节点，避免出现“已完成却未解锁”
        unlockNode(player, nodeId, true);

        List<String> next = new ArrayList<>(current);
        next.add(nodeId);
        player.setAttached(COMPLETED_QUESTS, List.copyOf(next));

        CompendiumRegistry.CompendiumNode node = CompendiumRegistry.getNode(nodeId);
        if (node != null) {
            Text toastTitle = Text.translatable("compendium.aura_recovery.quest_toast_title",
                    Text.translatable(node.titleKey()));
            Text toastSub = Text.translatable("compendium.node." + nodeId + ".quest_done");
            int accent = node.book() == CompendiumType.SEEKING_IMMORTALITY ? 0x2B7A62 : 0x8A5A28;
            com.qingning.aura_recovery.network.XianxiaBannerPayload.sendCornerToast(
                    player, toastTitle, toastSub, accent, 90);
            player.getEntityWorld().playSound(null, player.getBlockPos(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.55F, 1.42F);
        }
        return true;
    }

    /** 切换某篇章的丝带书签收藏状态，返回切换后是否处于已收藏状态。 */
    public static boolean toggleBookmark(PlayerEntity player, String nodeId) {
        if (nodeId == null || nodeId.isEmpty() || CompendiumRegistry.getNode(nodeId) == null) {
            return false;
        }
        List<String> current = bookmarkedNodeIds(player);
        List<String> next = new ArrayList<>(current);
        boolean added;
        if (next.contains(nodeId)) {
            next.remove(nodeId);
            added = false;
        } else {
            if (next.size() >= MAX_BOOKMARKS) {
                next.remove(0);
            }
            next.add(nodeId);
            added = true;
        }
        player.setAttached(BOOKMARKED_NODES, List.copyOf(next));
        return added;
    }

    /**
     * 解锁指定星图节点；若是首次点亮则同步至客户端并播放清雅铃音提示。
     */
    public static boolean unlockNode(ServerPlayerEntity player, String nodeId, boolean silent) {
        if (CompendiumRegistry.isDefaultUnlocked(nodeId)) {
            return false;
        }
        List<String> current = unlockedNodeIds(player);
        if (current.contains(nodeId)) {
            return false;
        }
        List<String> next = new ArrayList<>(current);
        next.add(nodeId);
        player.setAttached(UNLOCKED_NODES, List.copyOf(next));

        if (!silent) {
            CompendiumRegistry.CompendiumNode node = CompendiumRegistry.getNode(nodeId);
            if (node != null) {
                String notifyKey = node.book() == CompendiumType.SEEKING_IMMORTALITY
                        ? "compendium.aura_recovery.unlocked_seeking"
                        : "compendium.aura_recovery.unlocked_crafts";
                player.sendMessage(Text.translatable(notifyKey,
                        Text.translatable(node.titleKey())).withColor(node.book().accentColor()), true);
                player.getEntityWorld().playSound(null, player.getBlockPos(),
                        SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.55F, 1.35F);
            }
        }
        return true;
    }
}
