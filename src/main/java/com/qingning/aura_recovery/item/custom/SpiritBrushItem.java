package com.qingning.aura_recovery.item.custom;

import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.entity.custom.ArrayInkBlockEntity;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.talisman.TalismanManager;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.consume.UseAction;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * 灵笔（符修与阵修共用核心法具）：
 * <ul>
 *   <li>对着空气短按右键：展开黄纸画符；</li>
 *   <li>潜行对着空气右键：切换地面画阵笔宽（细毫 1px / 中锋 2px / 粗笔 3px）；</li>
 *   <li>对着任意完整方块顶面（或已有阵纹）<b>按住右键拖动</b>：每刻连续沿着准星跨格插值落墨，丝滑无断点！</li>
 * </ul>
 */
public class SpiritBrushItem extends Item {

    /** 记录每位玩家连续按住运笔时上一刻的子像素世界坐标 {subX, blockY, subZ}，用于跨格平滑连线。 */
    private static final Map<UUID, int[]> LAST_STROKE_POS = new ConcurrentHashMap<>();

    public SpiritBrushItem(Settings settings) {
        super(settings);
    }

    public static int getBrushWidth(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(ModDataComponents.BRUSH_WIDTH, 1), 0, 2);
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.BRUSH;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user.isSneaking()) {
            if (!world.isClient()) {
                int next = (getBrushWidth(stack) + 1) % 3;
                stack.set(ModDataComponents.BRUSH_WIDTH, next);
                String[] keys = {"thin", "medium", "thick"};
                user.sendMessage(Text.translatable("formation.aura_recovery.brush_width_set",
                        Text.translatable("screen.aura_recovery.talisman.brush_" + keys[next])), true);
                world.playSound(null, user.getX(), user.getY(), user.getZ(),
                        SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 0.5F, 1.1F + next * 0.1F);
            }
            return ActionResult.SUCCESS;
        }
        if (!world.isClient() && user instanceof ServerPlayerEntity player) {
            TalismanManager.tryOpenDrawing(player, false);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        PlayerEntity player = context.getPlayer();
        BlockPos clickedPos = context.getBlockPos();
        BlockState clickedState = world.getBlockState(clickedPos);

        // 若点击的是桌面摆件、阵眼、锻灵砧或古琴方块，交由方块自身交互（如为器物重题名号）
        if (clickedState.isOf(ModBlocks.TABLETOP_ORNAMENTS)
                || clickedState.isOf(ModBlocks.ARRAY_CORE)
                || clickedState.isOf(ModBlocks.FORGING_ANVIL)
                || clickedState.isOf(ModBlocks.GUQIN)) {
            return ActionResult.PASS;
        }

        BlockPos inkPos = resolvePaintPos(world, clickedPos, context.getSide());
        if (inkPos == null) {
            return ActionResult.PASS;
        }

        if (player != null) {
            if (!world.isClient()) {
                LAST_STROKE_POS.remove(player.getUuid());
                paintAtHit(world, player, context.getStack(), inkPos, context.getHitPos(), true);
            }
            // 进入持续按住运笔状态，后续每 tick 由 usageTick 连续沿准星落墨
            player.setCurrentHand(context.getHand());
        }
        return ActionResult.CONSUME;
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        if (world.isClient() || !(user instanceof PlayerEntity player)) {
            return;
        }
        HitResult hit = player.raycast(5.5, 0.0F, false);
        if (hit.getType() != HitResult.Type.BLOCK || !(hit instanceof BlockHitResult bhr)) {
            LAST_STROKE_POS.remove(player.getUuid());
            return;
        }
        BlockPos clickedPos = bhr.getBlockPos();
        BlockState clickedState = world.getBlockState(clickedPos);
        if (clickedState.isOf(ModBlocks.TABLETOP_ORNAMENTS)
                || clickedState.isOf(ModBlocks.ARRAY_CORE)
                || clickedState.isOf(ModBlocks.FORGING_ANVIL)
                || clickedState.isOf(ModBlocks.GUQIN)) {
            LAST_STROKE_POS.remove(player.getUuid());
            return;
        }
        BlockPos inkPos = resolvePaintPos(world, clickedPos, bhr.getSide());
        if (inkPos == null) {
            LAST_STROKE_POS.remove(player.getUuid());
            return;
        }
        paintAtHit(world, player, stack, inkPos, bhr.getPos(), (remainingUseTicks % 4) == 0);
    }

    @Override
    public boolean onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (!world.isClient()) {
            LAST_STROKE_POS.remove(user.getUuid());
        }
        return false;
    }

    private static BlockPos resolvePaintPos(World world, BlockPos clickedPos, Direction side) {
        BlockState clickedState = world.getBlockState(clickedPos);
        if (clickedState.isOf(ModBlocks.ARRAY_INK)) {
            return clickedPos;
        }
        if (side == Direction.UP && clickedState.isSideSolidFullSquare(world, clickedPos, Direction.UP)) {
            BlockPos above = clickedPos.up();
            BlockState aboveState = world.getBlockState(above);
            if (aboveState.isAir() || aboveState.isOf(ModBlocks.ARRAY_INK)) {
                return above;
            }
        }
        return null;
    }

    private static void paintAtHit(World world, PlayerEntity player, ItemStack stack,
                                   BlockPos inkPos, Vec3d hit, boolean playSound) {
        int subX = (int) Math.floor(hit.x * 16.0);
        int subZ = (int) Math.floor(hit.z * 16.0);
        int y = inkPos.getY();
        int width = getBrushWidth(stack);

        int[] prev = LAST_STROKE_POS.get(player.getUuid());
        boolean paintedAny = false;

        if (prev != null && prev[1] == y && Math.abs(subX - prev[0]) <= 32 && Math.abs(subZ - prev[2]) <= 32) {
            int dx = subX - prev[0];
            int dz = subZ - prev[2];
            int steps = Math.max(Math.abs(dx), Math.abs(dz));
            if (steps == 0) {
                paintedAny = paintSubPixel(world, player, subX, y, subZ, width);
            } else {
                for (int i = 0; i <= steps; i++) {
                    int cx = (int) Math.round(prev[0] + dx * (i / (double) steps));
                    int cz = (int) Math.round(prev[2] + dz * (i / (double) steps));
                    if (paintSubPixel(world, player, cx, y, cz, width)) {
                        paintedAny = true;
                    }
                }
            }
        } else {
            paintedAny = paintSubPixel(world, player, subX, y, subZ, width);
        }

        LAST_STROKE_POS.put(player.getUuid(), new int[]{subX, y, subZ});
        if (paintedAny && playSound) {
            world.playSound(null, inkPos, SoundEvents.ITEM_INK_SAC_USE, SoundCategory.BLOCKS, 0.28F, 1.35F);
        }
    }

    private static boolean paintSubPixel(World world, PlayerEntity player, int subX, int y, int subZ, int width) {
        int bx = Math.floorDiv(subX, 16);
        int bz = Math.floorDiv(subZ, 16);
        int gx = Math.floorMod(subX, 16);
        int gz = Math.floorMod(subZ, 16);
        BlockPos pos = new BlockPos(bx, y, bz);

        BlockState state = world.getBlockState(pos);
        if (!state.isOf(ModBlocks.ARRAY_INK)) {
            if (!state.isAir()) {
                return false;
            }
            BlockPos below = pos.down();
            if (!world.getBlockState(below).isSideSolidFullSquare(world, below, Direction.UP)) {
                return false;
            }
            if (!player.isCreative() && !consumeOneInk(player.getInventory())) {
                player.sendMessage(Text.translatable("formation.aura_recovery.need_ink"), true);
                return false;
            }
            world.setBlockState(pos, ModBlocks.ARRAY_INK.getDefaultState(), Block.NOTIFY_ALL);
        }

        if (world.getBlockEntity(pos) instanceof ArrayInkBlockEntity ink) {
            return ink.paint(gx, gz, width);
        }
        return false;
    }

    private static boolean consumeOneInk(PlayerInventory inv) {
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (s.isOf(ModItems.CINNABAR_INK)) {
                s.decrement(1);
                return true;
            }
        }
        return false;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        String[] keys = {"thin", "medium", "thick"};
        int w = getBrushWidth(stack);
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.spirit_brush.line1").withColor(0xFFE8D8A6));
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.spirit_brush.line2").withColor(0xFF8BE0D2));
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.spirit_brush.line3",
                Text.translatable("screen.aura_recovery.talisman.brush_" + keys[w])).withColor(0xFFF4C553));
    }
}
