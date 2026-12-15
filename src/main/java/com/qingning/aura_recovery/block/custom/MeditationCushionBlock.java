package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.cultivation.MeditationManager;
import com.qingning.aura_recovery.entity.ModEntities;
import com.qingning.aura_recovery.entity.custom.MeditationSeatEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import java.util.List;

/**
 * 修仙蒲团：
 * <ul>
 *   <li>右键盘膝落座（实体座椅 + 客户端真·双盘膝结印动作），按 Shift 起身；</li>
 *   <li>凡人可坐蒲团静心参悟古仙残碑（参悟速度 +50%）；</li>
 *   <li>已入道修士落座后再次右键（或按 [Z]）即可开启打坐运功界面，并享「蒲团静心 +20%」效率加成！</li>
 * </ul>
 */
public class MeditationCushionBlock extends Block {

    public static final MapCodec<MeditationCushionBlock> CODEC = createCodec(MeditationCushionBlock::new);
    private static final VoxelShape SHAPE = Block.createCuboidShape(1.0, 0.0, 1.0, 15.0, 3.0, 15.0);

    public MeditationCushionBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient() && player instanceof ServerPlayerEntity serverPlayer) {
            if (serverPlayer.getVehicle() instanceof MeditationSeatEntity seat
                    && seat.getBlockPos().equals(pos)) {
                // 已坐于此蒲团上：再次右键进入打坐运功
                MeditationManager.openMeditation(serverPlayer);
                return ActionResult.SUCCESS;
            }

            // 检查是否已被他人占用
            Box box = new Box(pos).expand(0.1);
            List<MeditationSeatEntity> existing = world.getEntitiesByClass(MeditationSeatEntity.class, box, e -> true);
            for (MeditationSeatEntity seat : existing) {
                if (seat.hasPassengers()) {
                    return ActionResult.PASS;
                }
                seat.discard();
            }

            MeditationSeatEntity seat = new MeditationSeatEntity(ModEntities.MEDITATION_SEAT, world);
            seat.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY() + 0.14, pos.getZ() + 0.5,
                    serverPlayer.getYaw(), 0.0F);
            world.spawnEntity(seat);
            serverPlayer.startRiding(seat);

            if (CultivationData.stage(serverPlayer) == CultivationStage.MORTAL) {
                serverPlayer.sendMessage(Text.translatable("block.aura_recovery.meditation_cushion.sat_mortal")
                        .withColor(0xFFC8E8DF), true);
            } else {
                serverPlayer.sendMessage(Text.translatable("block.aura_recovery.meditation_cushion.sat")
                        .withColor(0xFF8BECE0), true);
            }
        }
        return ActionResult.SUCCESS;
    }
}
