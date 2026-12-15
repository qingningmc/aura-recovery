package com.qingning.aura_recovery.item.custom;

import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.artifact.ArtifactData;
import com.qingning.aura_recovery.artifact.InstrumentClientBridge;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.talisman.TalismanData;
import com.qingning.aura_recovery.talisman.TalismanKind;
import net.minecraft.block.Block;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

import java.util.List;
import java.util.function.Consumer;

/**
 * 1×2 可放置立体【古琴】物品：
 * <ul>
 *   <li>对着 1×2【木案】或平整桌面右键：将古琴横陈于案上，随后右键琴身即可静心抚奏；</li>
 *   <li>空中普通右键：亦可直接随身展开无遮挡底栏抚琴；</li>
 *   <li>潜行右键：瞬发「天音镇魂波」范围震敌护友，并联动铭刻符箓神通！</li>
 * </ul>
 */
public class GuqinItem extends BlockItem {

    public GuqinItem(Block block, Settings settings) {
        super(block, settings);
    }

    public static ArtifactData getData(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.ARTIFACT_DATA, ArtifactData.DEFAULT);
    }

    public static ItemStack createStack(ArtifactData data) {
        return createStackWithCustomName(data, "");
    }

    public static ItemStack createStackWithCustomName(ArtifactData data, String customName) {
        ItemStack stack = new ItemStack(ModBlocks.GUQIN, 1);
        stack.set(ModDataComponents.ARTIFACT_DATA, data);
        stack.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(
                List.of((float) data.grade().ordinal()),
                List.of(),
                List.of(data.grade().id()),
                List.of(data.accentColor())
        ));
        if (customName != null && !customName.isBlank()) {
            stack.set(DataComponentTypes.CUSTOM_NAME,
                    Text.literal(customName.trim()).setStyle(Style.EMPTY.withItalic(false)));
        }
        return stack;
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return getData(stack).grade().hasGlint() || super.hasGlint(stack);
    }

    @Override
    public ActionResult place(ItemPlacementContext context) {
        PlayerEntity player = context.getPlayer();
        if (player != null && player.isSneaking()) {
            // 潜行时优先释放天音镇魂波，避免误放置
            return ActionResult.PASS;
        }
        return super.place(context);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        ArtifactData data = getData(stack);

        if (!user.isSneaking()) {
            if (world.isClient()) {
                InstrumentClientBridge.openInstrumentScreen(false, data);
            }
            return ActionResult.SUCCESS;
        }

        if (world.isClient()) {
            InstrumentClientBridge.notifySkillConsumedGauges();
            return ActionResult.SUCCESS;
        }

        if (world instanceof ServerWorld sw && user instanceof ServerPlayerEntity player) {
            double qiCost = 10.0;
            if (!player.isCreative() && CultivationData.qi(player) < qiCost) {
                player.sendMessage(Text.translatable("artifact.aura_recovery.not_enough_qi"), true);
                return ActionResult.FAIL;
            }
            if (!player.isCreative()) {
                CultivationData.setQi(player, Math.max(0.0, CultivationData.qi(player) - qiCost));
            }
            MusicalArtifactItem.castGuqinShockwavePublic(sw, player, data);

            if (data.hasInscribedTalisman() && data.inscribedTalismanKind() != null) {
                TalismanData td = new TalismanData(
                        data.inscribedTalismanKind(),
                        data.talismanElementId(),
                        data.inscribedTalismanGrade(),
                        80,
                        false
                );
                TalismanItem.castExternal(sw, player, td);
            }
            player.getItemCooldownManager().set(stack, 36);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        ArtifactData data = getData(stack);
        PillGrade grade = data.grade();
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.flying_sword.grade_purity",
                Text.translatable(grade.translationKey()), data.purity()).withColor(grade.color()));

        SpiritElement el = data.element();
        if (el != null) {
            textConsumer.accept(Text.translatable("tooltip.aura_recovery.flying_sword.element",
                    Text.translatable(el.translationKey())).withColor(0xFF000000 | el.color()));
        }

        if (data.hasInscribedTalisman()) {
            TalismanKind k = data.inscribedTalismanKind();
            if (k != null) {
                textConsumer.accept(Text.translatable("tooltip.aura_recovery.flying_sword.inscribed",
                        Text.translatable(data.inscribedTalismanGrade().translationKey()),
                        Text.translatable(k.translationKey())).withColor(0xFFD69BFF));
            }
        } else {
            textConsumer.accept(Text.translatable("tooltip.aura_recovery.flying_sword.slot_empty").withColor(0xFF8A989E));
        }

        textConsumer.accept(Text.translatable("tooltip.aura_recovery.instrument.skill_guqin").withColor(0xFF9EE8D8));
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.guqin.controls").withColor(0xFF9FB0B6));
    }
}
