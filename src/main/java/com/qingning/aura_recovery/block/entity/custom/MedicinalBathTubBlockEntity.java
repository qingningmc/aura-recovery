package com.qingning.aura_recovery.block.entity.custom;

import com.qingning.aura_recovery.alchemy.HerbYinYang;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import com.qingning.aura_recovery.body.BodyData;
import com.qingning.aura_recovery.body.BodyManager;
import com.qingning.aura_recovery.body.BodyRealm;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.item.custom.SpiritHerbBlockItem;
import com.qingning.aura_recovery.particle.ModParticles;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * 2×2×2 灵药浴桶主控方块实体（位于 NW 底层角）：
 * 管理水量（0..3）、药汤剩余时长（0..90 秒 = 1 分半）、阴阳调和度与「药气冲关」主动导气节奏。
 */
public class MedicinalBathTubBlockEntity extends BlockEntity {

    public static final int MAX_WATER = 3;
    public static final int MAX_HERB_SECONDS = 90; // 一锅满药汤约泡 1 分半
    public static final int DEFAULT_WATER_COLOR = 0x3E98D8;

    private int waterLevel = 0;
    private int herbSeconds = 0;
    private int yinYangSum = 0;
    private int soupColor = DEFAULT_WATER_COLOR;

    // 服务端运行时状态（不需存档）
    private int tickCounter = 0;
    private int surgeCountdown = 100; // 约 5~7 秒一次药气冲关
    private int surgeWindowTicks = 0; // 冲关导气响应窗口（3 秒 = 60 ticks）

    public MedicinalBathTubBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MEDICINAL_BATH_TUB, pos, state);
    }

    public int getWaterLevel() {
        return waterLevel;
    }

    public int getHerbSeconds() {
        return herbSeconds;
    }

    public int getSoupColor() {
        return soupColor;
    }

    public boolean isHeated() {
        if (this.world == null) {
            return false;
        }
        for (int dx = 0; dx <= 1; dx++) {
            for (int dz = 0; dz <= 1; dz++) {
                BlockState below = this.world.getBlockState(this.pos.add(dx, -1, dz));
                if (below.isOf(Blocks.LAVA) || below.isOf(Blocks.MAGMA_BLOCK)
                        || below.isOf(Blocks.FIRE) || below.isOf(Blocks.SOUL_FIRE)) {
                    return true;
                }
                if ((below.isOf(Blocks.CAMPFIRE) || below.isOf(Blocks.SOUL_CAMPFIRE))
                        && below.contains(CampfireBlock.LIT) && below.get(CampfireBlock.LIT)) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean tryInteractWithItem(ServerPlayerEntity player, ItemStack stack, Hand hand) {
        if (stack.isEmpty() || this.world == null) {
            return false;
        }
        ServerWorld sw = (ServerWorld) this.world;

        // 1. 水桶注水
        if (stack.isOf(Items.WATER_BUCKET)) {
            if (this.waterLevel >= MAX_WATER) {
                player.sendMessage(Text.translatable("block.aura_recovery.medicinal_bath_tub.water_full"), true);
                return true;
            }
            this.waterLevel = Math.min(MAX_WATER, this.waterLevel + 1);
            if (!player.isCreative()) {
                player.setStackInHand(hand, new ItemStack(Items.BUCKET));
            }
            sw.playSound(null, this.pos, SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.BLOCKS, 0.9F, 1.0F);
            sync();
            player.sendMessage(Text.translatable("block.aura_recovery.medicinal_bath_tub.water_added",
                    this.waterLevel, MAX_WATER), true);
            return true;
        }

        // 2. 投药（需先注满至少 2 桶水）
        int addSec = 0;
        int yyDelta = 0;
        int tint = 0;
        if (stack.isOf(ModItems.MEDICINAL_DREGS)) {
            addSec = 18;
            yyDelta = 0;
            tint = 0x7A9C68;
        } else if (stack.isOf(ModItems.BODY_TEMPERING_PILL)) {
            addSec = 45;
            yyDelta = 1;
            tint = 0xE68A3E;
        } else if (stack.isOf(ModItems.REJUVENATION_PILL) || stack.isOf(ModItems.HARMONY_PILL)) {
            addSec = 35;
            yyDelta = Integer.compare(0, this.yinYangSum); // 自动朝阴阳平衡拉回
            tint = 0x5CE0B8;
        } else if (stack.getItem() instanceof SpiritHerbBlockItem herb) {
            float ageMult = SpiritHerbBlockItem.getAge(stack).potencyMultiplier();
            addSec = Math.round(30 * ageMult);
            HerbYinYang yy = herb.yinYang();
            yyDelta = yy.polarity();
            tint = switch (yy) {
                case PURE_YANG -> 0xE85A3A;
                case MINOR_YANG -> 0xD97848;
                case BALANCED -> 0x5AD6A6;
                case MINOR_YIN -> 0x5AC8E8;
                case PURE_YIN -> 0x8CE8FF;
            };
        }

        if (addSec <= 0) {
            return false;
        }
        if (this.waterLevel < 2) {
            player.sendMessage(Text.translatable("block.aura_recovery.medicinal_bath_tub.need_water"), true);
            return true;
        }
        if (this.herbSeconds >= MAX_HERB_SECONDS) {
            player.sendMessage(Text.translatable("block.aura_recovery.medicinal_bath_tub.herb_full"), true);
            return true;
        }

        this.herbSeconds = Math.min(MAX_HERB_SECONDS, this.herbSeconds + addSec);
        this.yinYangSum = Math.clamp(this.yinYangSum + yyDelta, -6, 6);
        this.soupColor = blendRgb(this.soupColor, tint, 0.55F);
        if (!player.isCreative()) {
            stack.decrement(1);
        }
        sw.playSound(null, this.pos.add(1, 1, 1), SoundEvents.ENTITY_GENERIC_SPLASH, SoundCategory.BLOCKS, 0.7F, 1.2F);
        sw.spawnParticles(new SpiritAuraParticleEffect(this.soupColor),
                this.pos.getX() + 1.0, this.pos.getY() + 1.45, this.pos.getZ() + 1.0, 18, 0.55, 0.15, 0.55, 0.03);
        sync();

        boolean balanced = Math.abs(this.yinYangSum) <= 1;
        player.sendMessage(Text.translatable(
                balanced ? "block.aura_recovery.medicinal_bath_tub.herb_added_balanced"
                        : "block.aura_recovery.medicinal_bath_tub.herb_added",
                this.herbSeconds, MAX_HERB_SECONDS), true);
        return true;
    }

    public void handleEmptyHandInteract(ServerPlayerEntity player) {
        if (this.surgeWindowTicks > 0 && isPlayerInside(player)) {
            completeSurgeChannel(player);
            return;
        }
        boolean heated = isHeated();
        String stateKey = this.waterLevel < 2
                ? "block.aura_recovery.medicinal_bath_tub.status_need_water"
                : (!heated ? "block.aura_recovery.medicinal_bath_tub.status_need_heat"
                : (this.herbSeconds <= 0 ? "block.aura_recovery.medicinal_bath_tub.status_need_herb"
                : "block.aura_recovery.medicinal_bath_tub.status_ready"));
        player.sendMessage(Text.translatable(stateKey, this.waterLevel, MAX_WATER, this.herbSeconds), true);
    }

    private boolean isPlayerInside(ServerPlayerEntity player) {
        Box inside = new Box(
                this.pos.getX() + 0.12, this.pos.getY() + 0.15, this.pos.getZ() + 0.12,
                this.pos.getX() + 1.88, this.pos.getY() + 2.0, this.pos.getZ() + 1.88);
        return inside.intersects(player.getBoundingBox());
    }

    private void completeSurgeChannel(ServerPlayerEntity player) {
        if (!(this.world instanceof ServerWorld sw)) {
            return;
        }
        this.surgeWindowTicks = 0;
        this.surgeCountdown = 130; // 6.5 秒后下一波药气冲关

        boolean balanced = Math.abs(this.yinYangSum) <= 1;
        int xpGain = balanced ? 24 : 18;
        BodyRealm promoted = BodyData.addBodyXp(player, xpGain);
        CultivationData.setPhysique(player, CultivationData.physique(player) + (balanced ? 2.0 : 1.4));
        player.heal(3.0F);

        this.herbSeconds = Math.max(0, this.herbSeconds - 6);
        sync();

        sw.spawnParticles(ModParticles.SHOCKWAVE_RING,
                this.pos.getX() + 1.0, this.pos.getY() + 1.45, this.pos.getZ() + 1.0, 1, 0, 0, 0, 0);
        sw.spawnParticles(new SpiritAuraParticleEffect(this.soupColor),
                player.getX(), player.getY() + 1.1, player.getZ(), 22, 0.45, 0.35, 0.45, 0.05);
        sw.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_IRON_GOLEM_REPAIR, SoundCategory.BLOCKS, 0.75F, 1.25F);
        sw.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.65F, 1.4F);

        player.sendMessage(Text.translatable(
                balanced ? "body.aura_recovery.bath_channel_perfect" : "body.aura_recovery.bath_channel_ok",
                xpGain, this.herbSeconds).withColor(0xFF7BF2DE), true);
        if (promoted != null) {
            BodyManager.announceBreakthrough(player, promoted);
        }
        checkBathCompletion(player, sw);
    }

    private void checkBathCompletion(ServerPlayerEntity player, ServerWorld sw) {
        if (this.herbSeconds > 0) {
            return;
        }
        this.soupColor = DEFAULT_WATER_COLOR;
        this.yinYangSum = 0;
        this.waterLevel = Math.max(0, this.waterLevel - 1);
        sync();

        // 泡完一锅给予 5 分钟「药浴余韵」（外出战斗/开山拳/极端环境淬体双倍肉身感悟！）
        BodyData.setBathAfterglowTicks(player, 6000);
        sw.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.8F, 1.25F);
        player.sendMessage(Text.translatable("body.aura_recovery.bath_complete").withColor(0xFFFFE07A), false);
    }

    public static void tick(World world, BlockPos pos, BlockState state, MedicinalBathTubBlockEntity tub) {
        if (!(world instanceof ServerWorld sw)) {
            return;
        }
        tub.tickCounter++;
        boolean heated = tub.isHeated();

        // 热气与药气粒子
        if (tub.waterLevel >= 2 && heated && tub.tickCounter % 8 == 0) {
            double cx = pos.getX() + 0.4 + sw.random.nextDouble() * 1.2;
            double cz = pos.getZ() + 0.4 + sw.random.nextDouble() * 1.2;
            double cy = pos.getY() + 1.5;
            sw.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, cx, cy, cz, 1, 0.05, 0.04, 0.05, 0.01);
            if (tub.herbSeconds > 0) {
                sw.spawnParticles(new SpiritAuraParticleEffect(tub.soupColor), cx, cy, cz, 2, 0.12, 0.08, 0.12, 0.02);
            }
        }

        if (tub.waterLevel < 2 || tub.herbSeconds <= 0 || !heated) {
            tub.surgeWindowTicks = 0;
            return;
        }

        Box inside = new Box(
                pos.getX() + 0.12, pos.getY() + 0.15, pos.getZ() + 0.12,
                pos.getX() + 1.88, pos.getY() + 2.0, pos.getZ() + 1.88);
        List<ServerPlayerEntity> bathers = sw.getEntitiesByClass(ServerPlayerEntity.class, inside,
                p -> p.isAlive() && !p.isSpectator());
        if (bathers.isEmpty()) {
            tub.surgeWindowTicks = 0;
            return;
        }
        ServerPlayerEntity bather = bathers.get(0);

        // 1. 冲关导气窗口激活期：玩家按下潜行（凝神下沉）即可完成导气！
        if (tub.surgeWindowTicks > 0) {
            tub.surgeWindowTicks--;
            if (bather.isSneaking()) {
                tub.completeSurgeChannel(bather);
                return;
            }
            if (tub.surgeWindowTicks % 10 == 0) {
                sw.spawnParticles(new SpiritAuraParticleEffect(0xFFE07A),
                        pos.getX() + 1.0, pos.getY() + 1.55, pos.getZ() + 1.0, 10, 0.55, 0.12, 0.55, 0.04);
            }
            if (tub.surgeWindowTicks == 0) {
                // 错过主动导气窗口：浪费药力，若偏阳则轻微灼体（绝不致死），彻底杜绝纯挂机！
                tub.surgeCountdown = 130;
                tub.herbSeconds = Math.max(0, tub.herbSeconds - 6);
                BodyData.addBodyXp(bather, 3);
                if (tub.yinYangSum >= 2 && bather.getHealth() > 2.5F) {
                    bather.damage(sw, sw.getDamageSources().onFire(), 1.0F);
                }
                tub.sync();
                bather.sendMessage(Text.translatable("body.aura_recovery.bath_missed", tub.herbSeconds)
                        .withColor(0xFFE09070), true);
                tub.checkBathCompletion(bather, sw);
            }
            return;
        }

        // 2. 倒计时触发下一波「药气冲关」
        tub.surgeCountdown--;
        if (tub.surgeCountdown <= 0) {
            tub.surgeWindowTicks = 60; // 3 秒响应窗口
            sw.playSound(null, pos.add(1, 1, 1), SoundEvents.BLOCK_BUBBLE_COLUMN_UPWARDS_INSIDE, SoundCategory.BLOCKS, 1.0F, 1.35F);
            sw.playSound(null, pos.add(1, 1, 1), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.7F, 1.15F);
            bather.sendMessage(Text.translatable("body.aura_recovery.bath_surge_prompt").withColor(0xFFFFE07A), true);
            return;
        }

        // 3. 每 2 秒极温和吸收（保证总时长约 1 分半）
        if (tub.tickCounter % 40 == 0) {
            tub.herbSeconds = Math.max(0, tub.herbSeconds - 2);
            BodyRealm promoted = BodyData.addBodyXp(bather, 2);
            CultivationData.setPhysique(bather, CultivationData.physique(bather) + 0.35);
            tub.sync();
            if (promoted != null) {
                BodyManager.announceBreakthrough(bather, promoted);
            }
            tub.checkBathCompletion(bather, sw);
        }
    }

    private static int blendRgb(int c1, int c2, float ratio) {
        int r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        int r = Math.round(r1 + (r2 - r1) * ratio);
        int g = Math.round(g1 + (g2 - g1) * ratio);
        int b = Math.round(b1 + (b2 - b1) * ratio);
        return (r << 16) | (g << 8) | b;
    }

    public void sync() {
        markDirty();
        if (this.world != null && !this.world.isClient()) {
            BlockState st = getCachedState();
            this.world.updateListeners(this.pos, st, st, Block.NOTIFY_ALL);
        }
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        view.putInt("WaterLevel", this.waterLevel);
        view.putInt("HerbSeconds", this.herbSeconds);
        view.putInt("YinYangSum", this.yinYangSum);
        view.putInt("SoupColor", this.soupColor);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        this.waterLevel = Math.clamp(view.getInt("WaterLevel", 0), 0, MAX_WATER);
        this.herbSeconds = Math.clamp(view.getInt("HerbSeconds", 0), 0, MAX_HERB_SECONDS);
        this.yinYangSum = Math.clamp(view.getInt("YinYangSum", 0), -6, 6);
        this.soupColor = view.getInt("SoupColor", DEFAULT_WATER_COLOR);
    }

    @Override
    public @Nullable Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
        return createNbt(registries);
    }
}
