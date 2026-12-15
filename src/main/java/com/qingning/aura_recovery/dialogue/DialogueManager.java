package com.qingning.aura_recovery.dialogue;

import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationEvents;
import com.qingning.aura_recovery.entity.custom.WanderingCultivatorEntity;
import com.qingning.aura_recovery.network.DialogueOpenPayload;
import com.qingning.aura_recovery.npc.ArtisanNpcEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;

import java.util.HashMap;
import java.util.Map;

/**
 * 服务端对话分发中心：
 * <ul>
 *   <li>目前内置随身残魂 {@code "remnant_soul"}；</li>
 *   <li>后续新增宗门长老、宗门弟子、云游散修等角色时，只需在此注册对应的 {@link SpeakerHandler}，即可直接复用整套对话框、信任度与分支选项体系。</li>
 * </ul>
 */
public final class DialogueManager {

    @FunctionalInterface
    public interface SpeakerHandler {
        /**
         * 处理对话开启（{@code choiceId == null}）或玩家选项点击，返回下一个对话节点；
         * 返回 {@code null} 表示结束对话。
         */
        DialogueOpenPayload handle(ServerPlayerEntity player, String choiceId);
    }

    private static final double MAX_NPC_TALK_RANGE = 9.0;
    private static final double MAX_NPC_TALK_RANGE_SQ = MAX_NPC_TALK_RANGE * MAX_NPC_TALK_RANGE;

    private static final Map<String, SpeakerHandler> HANDLERS = new HashMap<>();

    private DialogueManager() {
    }

    public static void register() {
        DialogueData.register();
        registerSpeaker(RemnantSoulDialogue.SPEAKER_ID, RemnantSoulDialogue::handle);
        registerSpeaker(WanderingCultivatorDialogue.SPEAKER_ID, WanderingCultivatorDialogue::handle);
    }

    public static void registerSpeaker(String speakerId, SpeakerHandler handler) {
        HANDLERS.put(speakerId, handler);
    }

    public static void open(ServerPlayerEntity player, String speakerId) {
        dispatch(player, speakerId, null);
    }

    /**
     * 残魂苏醒前按下 [H] 键的递进式彩蛋反馈：
     * <ul>
     *   <li>尚未遇见过古玉：清风拂面，逐次递进至隐约觉察山野尚有旧物未寻；</li>
     *   <li>正随身携带未醒古玉：只给欲言又止、微风与眉心清凉之感，绝不提前剧透玉佩；</li>
     *   <li>曾遇过古玉却丢了/放箱底吃灰：按到第 3 次起青玄子隔空破防吐槽，并自动让下一个未开野生宝箱重逢！</li>
     * </ul>
     */
    private static void handleUnawakenedHKey(ServerPlayerEntity player) {
        int press = CultivationData.incrementHKeyPressCount(player);
        boolean hasPendant = CultivationEvents.hasCrackedJadePendant(player);
        int encounterState = CultivationData.pendantEncounterState(player);

        if (hasPendant) {
            int idx = Math.min(press - 1, 2);
            player.sendMessage(Text.translatable("cultivation.h_key.carrying." + idx).withColor(0xFFC2DDD8), true);
            return;
        }

        if (encounterState == 0) {
            int idx = Math.min(press - 1, 2);
            player.sendMessage(Text.translatable("cultivation.h_key.unmet." + idx).withColor(0xFFD0DAD8), true);
            return;
        }

        // 已现世但未带在身上：前 2 次微妙提示，第 3 次起青玄子本人隔空吐槽！
        int idx = Math.min(press - 1, 4);
        boolean speakerRoast = idx >= 2;
        if (speakerRoast) {
            if (!CultivationEvents.hasPendantInEnderChest(player)) {
                CultivationData.setPendantEncounterState(player, 2);
                CultivationData.setPendantMissingSeconds(player, 0);
            }
            player.getEntityWorld().playSound(null, player.getBlockPos(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.45F, 0.85F + idx * 0.06F);
            player.sendMessage(Text.translatable("cultivation.h_key.lost." + idx).withColor(0xFF8CEAD8), false);
        } else {
            player.sendMessage(Text.translatable("cultivation.h_key.lost." + idx).withColor(0xFFC8DCD8), true);
        }
    }

    public static void choose(ServerPlayerEntity player, String speakerId, String choiceId) {
        if ("close".equals(choiceId)) {
            return;
        }
        dispatch(player, speakerId, choiceId);
    }

    private static void dispatch(ServerPlayerEntity player, String speakerId, String choiceId) {
        if (player == null || !player.isAlive() || player.isSpectator() || speakerId == null) {
            return;
        }
        if (RemnantSoulDialogue.SPEAKER_ID.equals(speakerId)
                && CultivationData.remnantSoulStage(player) < 2) {
            if (choiceId == null) {
                handleUnawakenedHKey(player);
            }
            return;
        }
        if (isEntityBackedSpeaker(speakerId) && !hasNearbySpeakerEntity(player, speakerId)) {
            return;
        }
        SpeakerHandler handler = HANDLERS.get(speakerId);
        if (handler == null) {
            return;
        }
        DialogueOpenPayload next = handler.handle(player, choiceId);
        if (next != null) {
            ServerPlayNetworking.send(player, next);
        }
    }

    private static boolean isEntityBackedSpeaker(String speakerId) {
        return WanderingCultivatorDialogue.SPEAKER_ID.equals(speakerId)
                || speakerId.startsWith("artisan:");
    }

    private static boolean hasNearbySpeakerEntity(ServerPlayerEntity player, String speakerId) {
        ServerWorld world = player.getEntityWorld();
        Box searchBox = player.getBoundingBox().expand(MAX_NPC_TALK_RANGE);
        if (WanderingCultivatorDialogue.SPEAKER_ID.equals(speakerId)) {
            return !world.getEntitiesByClass(
                    WanderingCultivatorEntity.class,
                    searchBox,
                    npc -> npc.isAlive() && npc.squaredDistanceTo(player) <= MAX_NPC_TALK_RANGE_SQ
            ).isEmpty();
        }
        if (speakerId.startsWith("artisan:")) {
            return !world.getEntitiesByClass(
                    ArtisanNpcEntity.class,
                    searchBox,
                    npc -> npc.isAlive()
                            && speakerId.equals(npc.getProfile().speakerId())
                            && npc.squaredDistanceTo(player) <= MAX_NPC_TALK_RANGE_SQ
            ).isEmpty();
        }
        return true;
    }
}
