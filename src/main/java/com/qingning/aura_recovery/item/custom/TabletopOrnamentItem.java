package com.qingning.aura_recovery.item.custom;

import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.custom.TabletopOrnamentBlock;
import com.qingning.aura_recovery.block.custom.TabletopOrnamentType;
import net.minecraft.block.BlockState;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.function.Consumer;

/**
 * 桌面功能与书斋小摆件物品（【笔砚】、【刻刀架】、【小香炉】、【茶盏】、【书卷】）：
 * 可摆放在【木案】或任意平整方块表面，同一格桌面最多四角混搭摆放 4 件，且每个角位独立朝向放置者！
 */
public class TabletopOrnamentItem extends Item {

    private final TabletopOrnamentType ornamentType;

    public TabletopOrnamentItem(Settings settings, TabletopOrnamentType ornamentType) {
        super(settings);
        this.ornamentType = ornamentType;
    }

    public TabletopOrnamentType ornamentType() {
        return this.ornamentType;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos clickedPos = context.getBlockPos();
        Direction side = context.getSide();
        Vec3d hitPos = context.getHitPos();
        PlayerEntity player = context.getPlayer();
        ItemStack stack = context.getStack();

        BlockState clickedState = world.getBlockState(clickedPos);
        // 手持【笔砚】点触锻灵砧或案上古琴时，交由对应方块开启法宝重题名号界面！
        if (this.ornamentType == TabletopOrnamentType.BRUSH_INKSTONE
                && (clickedState.isOf(ModBlocks.FORGING_ANVIL) || clickedState.isOf(ModBlocks.GUQIN))) {
            return ActionResult.PASS;
        }

        // 1. 直接点在已有的桌面摆件方块上 -> 填入空闲象限并面向玩家
        if (clickedState.isOf(ModBlocks.TABLETOP_ORNAMENTS)) {
            int q = TabletopOrnamentBlock.findNearestEmptyQuadrant(clickedState, clickedPos, hitPos);
            if (q >= 0) {
                if (!world.isClient()) {
                    TabletopOrnamentBlock.placeIntoQuadrant(world, clickedPos, clickedState, q, player, this.ornamentType);
                    if (player == null || !player.isCreative()) {
                        stack.decrement(1);
                    }
                    world.playSound(null, clickedPos, SoundEvents.BLOCK_WOOD_PLACE, SoundCategory.BLOCKS, 0.85F, 1.25F);
                }
                return ActionResult.SUCCESS;
            }
            return ActionResult.FAIL;
        }

        // 2. 点在桌子或实心方块顶面 -> 在上方放置或合入桌面摆件层
        BlockPos placePos = clickedState.isReplaceable() ? clickedPos : clickedPos.offset(side);
        BlockState targetState = world.getBlockState(placePos);

        if (targetState.isOf(ModBlocks.TABLETOP_ORNAMENTS)) {
            Vec3d projected = new Vec3d(
                    placePos.getX() + Math.clamp(hitPos.x - clickedPos.getX(), 0.0, 1.0),
                    placePos.getY(),
                    placePos.getZ() + Math.clamp(hitPos.z - clickedPos.getZ(), 0.0, 1.0)
            );
            int q = TabletopOrnamentBlock.findNearestEmptyQuadrant(targetState, placePos, projected);
            if (q >= 0) {
                if (!world.isClient()) {
                    TabletopOrnamentBlock.placeIntoQuadrant(world, placePos, targetState, q, player, this.ornamentType);
                    if (player == null || !player.isCreative()) {
                        stack.decrement(1);
                    }
                    world.playSound(null, placePos, SoundEvents.BLOCK_WOOD_PLACE, SoundCategory.BLOCKS, 0.85F, 1.25F);
                }
                return ActionResult.SUCCESS;
            }
            return ActionResult.FAIL;
        }

        if (targetState.isAir() || targetState.isReplaceable()) {
            BlockState base = ModBlocks.TABLETOP_ORNAMENTS.getDefaultState();
            if (!base.canPlaceAt(world, placePos)) {
                return ActionResult.FAIL;
            }
            Vec3d localHit = new Vec3d(
                    placePos.getX() + Math.clamp(hitPos.x - Math.floor(hitPos.x), 0.0, 1.0),
                    placePos.getY(),
                    placePos.getZ() + Math.clamp(hitPos.z - Math.floor(hitPos.z), 0.0, 1.0)
            );
            int q = TabletopOrnamentBlock.hitQuadrantIndex(placePos, localHit);
            if (!world.isClient()) {
                TabletopOrnamentBlock.placeIntoQuadrant(world, placePos, base, q, player, this.ornamentType);
                if (player == null || !player.isCreative()) {
                    stack.decrement(1);
                }
                world.playSound(null, placePos, SoundEvents.BLOCK_WOOD_PLACE, SoundCategory.BLOCKS, 0.85F, 1.2F);
            }
            return ActionResult.SUCCESS;
        }

        return ActionResult.FAIL;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.ornament." + this.ornamentType.id())
                .withColor(0xFFB8D8D0));
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.ornament.shared_table")
                .withColor(0xFF8FA2A8));
    }
}
