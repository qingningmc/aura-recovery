package com.qingning.aura_recovery.item.custom;

import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.entity.custom.ArrayCoreBlockEntity;
import com.qingning.aura_recovery.block.entity.custom.ArrayInkBlockEntity;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import net.minecraft.block.BlockState;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.consume.UseAction;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * 净尘灵布（地面灵墨阵纹专用擦拭工具）：
 * <ul>
 *   <li>对着阵纹按住右键拖动：连续平滑擦除准星所指的 16×16 子像素笔迹，整格擦净后自动清除方块；</li>
 *   <li>潜行对着阵纹右键：一键擦净整格阵纹（若有镶嵌灵石则自动归还）；</li>
 *   <li>潜行对着空气右键：切换擦拭宽度（细 / 中 / 粗）。</li>
 * </ul>
 */
public class InkEraserClothItem extends Item {

    private static final Map<UUID, int[]> LAST_ERASE_POS = new ConcurrentHashMap<>();

    public InkEraserClothItem(Settings settings) {
        super(settings);
    }

    public static int getWidth(ItemStack stack) {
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
                int next = (getWidth(stack) + 1) % 3;
                stack.set(ModDataComponents.BRUSH_WIDTH, next);
                String[] keys = {"thin", "medium", "thick"};
                user.sendMessage(Text.translatable("formation.aura_recovery.eraser_width_set",
                        Text.translatable("screen.aura_recovery.talisman.brush_" + keys[next])), true);
                world.playSound(null, user.getX(), user.getY(), user.getZ(),
                        SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 0.5F, 1.1F + next * 0.1F);
            }
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        PlayerEntity player = context.getPlayer();
        BlockPos pos = resolveInkPos(world, context.getBlockPos());
        if (pos == null || player == null) {
            return ActionResult.PASS;
        }

        if (player.isSneaking()) {
            if (!world.isClient()) {
                wipeWholeTile(world, pos, player);
                world.playSound(null, pos, SoundEvents.BLOCK_WOOL_BREAK, SoundCategory.BLOCKS, 0.55F, 1.25F);
            }
            return ActionResult.SUCCESS;
        }

        if (!world.isClient()) {
            LAST_ERASE_POS.remove(player.getUuid());
            eraseAtHit(world, player, context.getStack(), pos, context.getHitPos(), true);
        }
        player.setCurrentHand(context.getHand());
        return ActionResult.CONSUME;
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        if (world.isClient() || !(user instanceof PlayerEntity player)) {
            return;
        }
        HitResult hit = player.raycast(5.5, 0.0F, false);
        if (hit.getType() != HitResult.Type.BLOCK || !(hit instanceof BlockHitResult bhr)) {
            LAST_ERASE_POS.remove(player.getUuid());
            return;
        }
        BlockPos inkPos = resolveInkPos(world, bhr.getBlockPos());
        if (inkPos == null) {
            LAST_ERASE_POS.remove(player.getUuid());
            return;
        }
        eraseAtHit(world, player, stack, inkPos, bhr.getPos(), (remainingUseTicks % 4) == 0);
    }

    @Override
    public boolean onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (!world.isClient()) {
            LAST_ERASE_POS.remove(user.getUuid());
        }
        return false;
    }

    private static BlockPos resolveInkPos(World world, BlockPos clicked) {
        if (world.getBlockState(clicked).isOf(ModBlocks.ARRAY_INK)) {
            return clicked;
        }
        BlockPos up = clicked.up();
        if (world.getBlockState(up).isOf(ModBlocks.ARRAY_INK)) {
            return up;
        }
        return null;
    }

    private static void eraseAtHit(World world, PlayerEntity player, ItemStack stack,
                                   BlockPos inkPos, Vec3d hit, boolean playSound) {
        int subX = (int) Math.floor(hit.x * 16.0);
        int subZ = (int) Math.floor(hit.z * 16.0);
        int y = inkPos.getY();
        int width = getWidth(stack);

        int[] prev = LAST_ERASE_POS.get(player.getUuid());
        boolean erasedAny = false;

        if (prev != null && prev[1] == y && Math.abs(subX - prev[0]) <= 32 && Math.abs(subZ - prev[2]) <= 32) {
            int dx = subX - prev[0];
            int dz = subZ - prev[2];
            int steps = Math.max(Math.abs(dx), Math.abs(dz));
            if (steps == 0) {
                erasedAny = eraseSubPixel(world, player, subX, y, subZ, width);
            } else {
                for (int i = 0; i <= steps; i++) {
                    int cx = (int) Math.round(prev[0] + dx * (i / (double) steps));
                    int cz = (int) Math.round(prev[2] + dz * (i / (double) steps));
                    if (eraseSubPixel(world, player, cx, y, cz, width)) {
                        erasedAny = true;
                    }
                }
            }
        } else {
            erasedAny = eraseSubPixel(world, player, subX, y, subZ, width);
        }

        LAST_ERASE_POS.put(player.getUuid(), new int[]{subX, y, subZ});
        if (erasedAny && playSound) {
            world.playSound(null, inkPos, SoundEvents.BLOCK_WOOL_STEP, SoundCategory.BLOCKS, 0.35F, 1.35F);
        }
    }

    private static boolean eraseSubPixel(World world, PlayerEntity player, int subX, int y, int subZ, int width) {
        int bx = Math.floorDiv(subX, 16);
        int bz = Math.floorDiv(subZ, 16);
        int gx = Math.floorMod(subX, 16);
        int gz = Math.floorMod(subZ, 16);
        BlockPos pos = new BlockPos(bx, y, bz);

        BlockState state = world.getBlockState(pos);
        if (!state.isOf(ModBlocks.ARRAY_INK)) {
            return false;
        }
        if (world.getBlockEntity(pos) instanceof ArrayInkBlockEntity ink) {
            boolean changed = ink.erase(gx, gz, width);
            if (changed && ink.isEmpty()) {
                wipeWholeTile(world, pos, player);
            }
            return changed;
        }
        return false;
    }

    private static void wipeWholeTile(World world, BlockPos pos, PlayerEntity player) {
        if (world.getBlockEntity(pos) instanceof ArrayInkBlockEntity ink) {
            SpiritElement node = ink.getNodeElement();
            if (node != null && !player.isCreative()) {
                ItemStack drop = ArrayInkBlockEntity.spiritStoneStackFor(node);
                if (!drop.isEmpty()) {
                    ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, drop);
                }
            }
            BlockPos corePos = ink.getLinkedCorePos();
            if (corePos != null && world.getBlockEntity(corePos) instanceof ArrayCoreBlockEntity core) {
                core.onInkBroken(world, pos);
            }
        }
        world.removeBlock(pos, false);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        String[] keys = {"thin", "medium", "thick"};
        int w = getWidth(stack);
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.ink_eraser_cloth.line1").withColor(0xFF9BE6F0));
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.ink_eraser_cloth.line2",
                Text.translatable("screen.aura_recovery.talisman.brush_" + keys[w])).withColor(0xFFE8D8A6));
    }
}
