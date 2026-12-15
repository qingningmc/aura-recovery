package com.qingning.aura_recovery.item.custom;

import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.dialogue.RemnantSoulDialogue;
import com.qingning.aura_recovery.network.DialogueOpenPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

import java.util.function.Consumer;

/**
 * 裂纹古玉佩（青玄子残魂载体）：
 * <ul>
 *   <li>防火抗岩浆，不会因意外坠落岩浆损毁；</li>
 *   <li>初得时不主动弹出对话，需随身携带一段时间后由游戏触发「玉热低语 → 残魂苏醒」两段自然引导；</li>
 *   <li>残魂正式苏醒后（{@code REMNANT_SOUL_STAGE >= 2}），右键玉佩或按 [H] 即可神念传音对话！</li>
 * </ul>
 */
public class CrackedJadePendantItem extends Item {

    public CrackedJadePendantItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (!world.isClient() && user instanceof ServerPlayerEntity sp) {
            int soulStage = CultivationData.remnantSoulStage(sp);
            if (soulStage < 2) {
                sp.sendMessage(Text.translatable(soulStage == 0
                        ? "item.aura_recovery.cracked_jade_pendant.silent"
                        : "item.aura_recovery.cracked_jade_pendant.warm"), true);
                world.playSound(null, sp.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                        SoundCategory.PLAYERS, 0.45F, 0.9F + soulStage * 0.2F);
                return ActionResult.SUCCESS;
            }
            DialogueOpenPayload payload = RemnantSoulDialogue.handle(sp, "root");
            if (ServerPlayNetworking.canSend(sp, DialogueOpenPayload.ID)) {
                ServerPlayNetworking.send(sp, payload);
            }
        }
        return ActionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.cracked_jade_pendant.line1").withColor(0xFF9BE6D4));
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.cracked_jade_pendant.line2").withColor(0xFFBCC8CA));
    }
}
