package com.qingning.aura_recovery.cultivation;

import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.custom.PeachBlossomLeavesBlock;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import com.qingning.aura_recovery.world.biome.ModBiomes;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.SaplingBlock;
import net.minecraft.block.SweetBerryBushBlock;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 世界灵气浓度与区块灵气浓度管理：
 * <ul>
 *   <li><b>世界浓度</b>：持久化在 {@link WorldAuraState} 中（初始 1.0，上限 4.0），不会随天数自然增长，
 *       需由玩家破境、斩杀世界级魔物/Boss、炼化灵石等行为推动“灵气复苏”，并叠加维度/群系灵脉系数（如桃花源 ×1.5）；</li>
 *   <li><b>区块浓度</b>：统计区块内自然/储能型有灵之物（灵石块、灵石矿、成片灵木等，不含蕴灵台等功能方块）提供的灵气加成；</li>
 *   <li><b>生态效果</b>：高灵气区块内加速作物/灵植生长、滋养自然生灵（回血、幼崽加速成长、灵气庇佑），极高浓度时野怪也会受灵气浸染变强。</li>
 * </ul>
 */
public final class WorldAuraManager {

    private WorldAuraManager() {
    }

    /** 区块灵气扫描缓存有效期（tick，600 = 30 秒）。 */
    private static final long CACHE_TTL_TICKS = 600L;

    /** 末法枯竭阈值：低于此值时天地灵气近乎枯竭。 */
    public static final double DEPLETED_THRESHOLD = 0.35;

    /** 灵气充沛（灵脉）阈值：触发作物催熟与自然生物滋养。 */
    public static final double RICH_THRESHOLD = 2.5;

    /** 灵气浓郁（洞天福地）阈值：效果强化，并开始出现灵气妖化野怪。 */
    public static final double ABUNDANT_THRESHOLD = 4.5;

    private static final double[] RECOVERY_MILESTONES = {0.5, 1.0, 2.0, 3.0};

    private record CacheKey(RegistryKey<World> dim, long chunkLong) {
    }

    private record CachedChunk(double bonus, long computedAtTick) {
    }

    public record AuraReading(double worldDensity, double chunkBonus, double totalDensity) {
        public String tierTranslationKey() {
            if (this.totalDensity >= ABUNDANT_THRESHOLD) {
                return "aura.tier.aura_recovery.abundant";
            }
            if (this.totalDensity >= RICH_THRESHOLD) {
                return "aura.tier.aura_recovery.rich";
            }
            if (this.totalDensity >= 1.2) {
                return "aura.tier.aura_recovery.normal";
            }
            if (this.totalDensity >= DEPLETED_THRESHOLD) {
                return "aura.tier.aura_recovery.scarce";
            }
            return "aura.tier.aura_recovery.depleted";
        }
    }

    private static final Map<CacheKey, CachedChunk> CHUNK_CACHE = new HashMap<>();

    public static void clearCache() {
        CHUNK_CACHE.clear();
    }

    public static void setWorldDensity(MinecraftServer server, double value) {
        WorldAuraState.get(server).setWorldDensity(value);
    }

    public static double addWorldDensity(MinecraftServer server, double delta) {
        WorldAuraState state = WorldAuraState.get(server);
        double before = state.getWorldDensity();
        double gained = state.addWorldDensity(delta);
        double after = state.getWorldDensity();
        if (gained > 1e-6 && server != null) {
            for (double milestone : RECOVERY_MILESTONES) {
                if (before < milestone && after >= milestone) {
                    net.minecraft.text.Text msg = net.minecraft.text.Text.translatable(
                            "cultivation.world_aura.recovery_milestone",
                            String.format(java.util.Locale.ROOT, "%.2f", after)
                    ).withColor(0xFF7BF2DE);
                    for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                        p.sendMessage(msg, false);
                    }
                    break;
                }
            }
        }
        return gained;
    }

    public static WorldAuraEpoch currentEpoch(MinecraftServer server) {
        if (server == null) {
            return WorldAuraEpoch.DEPLETED;
        }
        return WorldAuraState.get(server).currentEpoch();
    }

    public static boolean isVeinUnlocked(MinecraftServer server, String veinId) {
        return server != null && WorldAuraState.get(server).isVeinUnlocked(veinId);
    }

    /**
     * 解封一条上古灵脉：提升世界灵气浓度、检查是否迈入新纪元，并向全服播报天地异象。
     */
    public static boolean unlockVein(MinecraftServer server, String veinId, double minDensityAfter, double bonus) {
        if (server == null) {
            return false;
        }
        WorldAuraState state = WorldAuraState.get(server);
        WorldAuraEpoch beforeEpoch = state.currentEpoch();
        boolean firstTime = state.unlockVein(veinId, minDensityAfter, bonus);
        WorldAuraEpoch afterEpoch = state.currentEpoch();

        if (firstTime || afterEpoch != beforeEpoch) {
            net.minecraft.text.Text title = net.minecraft.text.Text.translatable(afterEpoch.titleTranslationKey())
                    .withColor(afterEpoch.color());
            net.minecraft.text.Text subtitle = net.minecraft.text.Text.translatable(afterEpoch.subtitleTranslationKey())
                    .withColor(0xFFE9F4F0);
            net.minecraft.text.Text chatMsg = net.minecraft.text.Text.translatable(
                    "cultivation.world_aura.vein_unlocked",
                    net.minecraft.text.Text.translatable(afterEpoch.titleTranslationKey()),
                    String.format(java.util.Locale.ROOT, "%.2f", state.getWorldDensity())
            ).withColor(afterEpoch.color());

            SpiritAuraParticleEffect rainGold = new SpiritAuraParticleEffect(SpiritElement.GOLD.color());
            SpiritAuraParticleEffect rainJade = new SpiritAuraParticleEffect(0x7BF2DE);

            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                com.qingning.aura_recovery.network.XianxiaBannerPayload.send(p, title, subtitle, afterEpoch.color(), 100);
                p.sendMessage(chatMsg, false);
                ServerWorld pw = p.getEntityWorld();
                pw.playSound(null, p.getX(), p.getY(), p.getZ(),
                        net.minecraft.sound.SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                        net.minecraft.sound.SoundCategory.AMBIENT, 0.9F, 0.9F);
                pw.spawnParticles(rainGold, p.getX(), p.getY() + 3.2, p.getZ(), 28, 3.5, 1.8, 3.5, 0.03);
                pw.spawnParticles(rainJade, p.getX(), p.getY() + 2.8, p.getZ(), 28, 3.5, 1.8, 3.5, 0.03);
            }
        }
        return firstTime;
    }

    public static void resetWorldDensity(MinecraftServer server) {
        WorldAuraState.get(server).setWorldDensity(WorldAuraState.INITIAL_DENSITY);
    }

    private record EnvironmentProfile(double multiplier, double residualFloor) {
    }

    /** 计算指定位置的世界浓度、区块灵物加成与总灵气浓度。 */
    public static AuraReading sample(ServerWorld world, BlockPos pos) {
        double baseWorld = WorldAuraState.get(world.getServer()).getWorldDensity();
        EnvironmentProfile env = environmentProfile(world, pos);
        double worldDensity = Math.max(0.0, baseWorld * env.multiplier() + env.residualFloor());
        double chunkBonus = getChunkBonus(world, new ChunkPos(pos));
        return new AuraReading(worldDensity, chunkBonus, worldDensity + chunkBonus);
    }

    private static EnvironmentProfile environmentProfile(ServerWorld world, BlockPos pos) {
        RegistryKey<World> dim = world.getRegistryKey();
        if (dim.equals(SeaOfConsciousness.KEY)) {
            return new EnvironmentProfile(1.5, 0.35);
        }
        if (dim.equals(World.NETHER)) {
            return new EnvironmentProfile(0.6, 0.0);
        }
        if (dim.equals(World.END)) {
            return new EnvironmentProfile(1.25, 0.0);
        }
        RegistryEntry<Biome> biome = world.getBiome(pos);
        // 1. 绝世隐世福地：末法期仍存一缕较明显残灵
        if (biome.matchesKey(ModBiomes.TAO_YUAN)) {
            return new EnvironmentProfile(1.35, 0.35);
        }
        // 2. 灵韵偏丰之境：末法期留存微弱残灵
        if (biome.matchesKey(ModBiomes.HUNDRED_FLOWERS_VALLEY)
                || biome.matchesKey(ModBiomes.YUNMENG_LOTUS_POND)
                || biome.matchesKey(ModBiomes.DANXIA_HOT_SPRING_VALLEY)) {
            return new EnvironmentProfile(1.25, 0.15);
        }
        // 3. 灵脉封印之地：青崖剑冢解封前后差异显著
        if (biome.matchesKey(ModBiomes.AZURE_CLIFF_SWORD_GRAVE)) {
            boolean unlocked = isVeinUnlocked(world.getServer(), WorldAuraEpoch.VEIN_AZURE_CLIFF_SWORD);
            return unlocked ? new EnvironmentProfile(1.60, 0.60) : new EnvironmentProfile(1.15, 0.10);
        }
        // 4. 九州常规秀丽群系：末法无残灵，灵气复苏后乘算占优
        if (biome.matchesKey(ModBiomes.MISTY_BAMBOO_WOODS)
                || biome.matchesKey(ModBiomes.YUNMENG_MIST_MARSH)
                || biome.matchesKey(ModBiomes.CANGMING_PINE_SEA)
                || biome.matchesKey(ModBiomes.YOUWU_MIST_CYPRESS)
                || biome.matchesKey(ModBiomes.XUANSHUANG_ICE_PLAINS)
                || biome.matchesKey(ModBiomes.DANXIA_CRIMSON_PEAKS)) {
            return new EnvironmentProfile(1.10, 0.0);
        }
        // 5. 末法重灾/枯脉区：对应灵脉未解封前压制严重，解封后翻涌反超
        if (biome.matchesKey(ModBiomes.WITHERED_VEIN_WASTES)) {
            boolean unlocked = isVeinUnlocked(world.getServer(), "withered_vein");
            return unlocked ? new EnvironmentProfile(1.40, 0.40) : new EnvironmentProfile(0.45, 0.0);
        }
        if (biome.matchesKey(ModBiomes.QINGLIN_DROUGHT_VALLEY)) {
            boolean unlocked = isVeinUnlocked(world.getServer(), "qinglin_drought_vein");
            return unlocked ? new EnvironmentProfile(1.40, 0.40) : new EnvironmentProfile(0.45, 0.0);
        }
        if (biome.matchesKey(ModBiomes.FROST_SHA_RUINS)) {
            boolean unlocked = isVeinUnlocked(world.getServer(), "frost_sha_vein");
            return unlocked ? new EnvironmentProfile(1.40, 0.40) : new EnvironmentProfile(0.45, 0.0);
        }
        // 6. 原版主世界其余群系：末法 0.00，复苏后基准 ×1.00
        return new EnvironmentProfile(1.0, 0.0);
    }

    private static double getChunkBonus(ServerWorld world, ChunkPos chunkPos) {
        long now = world.getTime();
        CacheKey key = new CacheKey(world.getRegistryKey(), chunkPos.toLong());
        CachedChunk cached = CHUNK_CACHE.get(key);
        if (cached != null && now - cached.computedAtTick < CACHE_TTL_TICKS) {
            return cached.bonus;
        }
        double bonus = scanChunkSpiritBonus(world, chunkPos);
        if (CHUNK_CACHE.size() > 512) {
            CHUNK_CACHE.clear();
        }
        CHUNK_CACHE.put(key, new CachedChunk(bonus, now));
        return bonus;
    }

    /**
     * 扫描区块内有灵之物（仅自然/储能型灵物，不含蕴灵台等功能方块）。
     * 换算系数为 points / 120.0（上限 +4.0）：
     * <ul>
     *   <li>单棵灵木（约 2.7 分）仅 +0.02，不会一棵树变福地；</li>
     *   <li>20 块精炼灵石块（120 分）提供 +1.0；</li>
     *   <li>成片灵林或 40+ 精炼灵石块方可凝聚“灵脉（2.5）”，70+ 精炼灵石块或高世界浓度配合灵脉方可成就“洞天福地（4.5）”。</li>
     * </ul>
     */
    private static double scanChunkSpiritBonus(ServerWorld world, ChunkPos chunkPos) {
        if (!world.isChunkLoaded(chunkPos.x, chunkPos.z)) {
            return 0.0;
        }
        WorldChunk chunk = world.getChunk(chunkPos.x, chunkPos.z);
        double points = 0.0;
        ChunkSection[] sections = chunk.getSectionArray();
        for (ChunkSection section : sections) {
            if (section == null || section.isEmpty() || !section.hasAny(WorldAuraManager::isSpiritBlockState)) {
                continue;
            }
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        double p = blockAuraPoints(section.getBlockState(x, y, z).getBlock());
                        if (p > 0.0) {
                            points += p;
                        }
                    }
                }
            }
        }
        return Math.min(4.0, points / 120.0);
    }

    private static boolean isSpiritBlockState(BlockState state) {
        return blockAuraPoints(state.getBlock()) > 0.0;
    }

    /** 有灵之物的灵气贡献（明确排除蕴灵台等功能方块，大幅克制树苗/树叶权重）。 */
    private static double blockAuraPoints(Block block) {
        if (block == ModBlocks.SEALED_VEIN_ALTAR) {
            return 24.0;
        }
        if (block == ModBlocks.SPIRIT_MOTHER_ROCK) {
            return 8.0;
        }
        if (block == ModBlocks.SPIRIT_STONE_BLOCK) {
            return 6.0;
        }
        if (block == ModBlocks.SPIRIT_CRYSTAL_CLUSTER) {
            return 4.0;
        }
        if (block == ModBlocks.SPIRIT_STONE_ORE) {
            return 2.0;
        }
        if (block == ModBlocks.SPIRIT_LOG
                || block == ModBlocks.SPIRIT_WOOD
                || block == ModBlocks.STRIPPED_SPIRIT_LOG
                || block == ModBlocks.STRIPPED_SPIRIT_WOOD) {
            return 0.25;
        }
        if (block == ModBlocks.SPIRIT_SAPLING) {
            return 0.05;
        }
        if (block == ModBlocks.SPIRIT_LEAVES
                || block == ModBlocks.PEACH_BLOSSOM_LEAVES
                || block == ModBlocks.PEACH_BLOSSOM_CLUSTER) {
            return 0.02;
        }
        return 0.0;
    }

    /**
     * 在灵气充沛/浓郁的区块内，对玩家附近的作物、灵植与自然生物施加灵气滋养效果。
     * 每 40 tick（2 秒）调用一次。
     */
    public static void applyEcologicalEffects(ServerPlayerEntity player, AuraReading reading) {
        if (player.isSpectator() || reading.totalDensity() < RICH_THRESHOLD) {
            return;
        }
        ServerWorld world = player.getEntityWorld();
        boolean abundant = reading.totalDensity() >= ABUNDANT_THRESHOLD;
        Random random = world.random;

        // 1. 作物与灵植催熟
        BlockPos center = player.getBlockPos();
        int samples = abundant ? 18 : 8;
        SpiritAuraParticleEffect plantParticle = new SpiritAuraParticleEffect(SpiritElement.WOOD.color());
        for (int i = 0; i < samples; i++) {
            int dx = random.nextInt(17) - 8;
            int dy = random.nextInt(7) - 3;
            int dz = random.nextInt(17) - 8;
            BlockPos targetPos = center.add(dx, dy, dz);
            BlockState state = world.getBlockState(targetPos);
            Block block = state.getBlock();
            boolean eligible = false;
            if (block instanceof CropBlock crop && !crop.isMature(state)) {
                eligible = true;
            } else if (block instanceof SaplingBlock) {
                eligible = true;
            } else if (block instanceof SweetBerryBushBlock && state.get(SweetBerryBushBlock.AGE) < 3) {
                eligible = true;
            } else if (block instanceof PeachBlossomLeavesBlock
                    && state.get(PeachBlossomLeavesBlock.AGE) < PeachBlossomLeavesBlock.RIPE_AGE) {
                eligible = true;
            }
            if (eligible) {
                state.randomTick(world, targetPos, random);
                world.spawnParticles(plantParticle,
                        targetPos.getX() + 0.5, targetPos.getY() + 0.7, targetPos.getZ() + 0.5,
                        1, 0.2, 0.15, 0.2, 0.01);
            }
        }

        // 2. 自然生物滋养（友善/被动动物回血、幼崽加速成长、浓郁区附加迅捷/再生）
        Box area = player.getBoundingBox().expand(16.0, 8.0, 16.0);
        SpiritAuraParticleEffect nourishParticle = new SpiritAuraParticleEffect(SpiritElement.GOLD.color());
        List<PassiveEntity> passives = world.getEntitiesByClass(PassiveEntity.class, area, PassiveEntity::isAlive);
        for (PassiveEntity entity : passives) {
            if (entity.getHealth() < entity.getMaxHealth()) {
                entity.heal(abundant ? 2.0F : 1.0F);
            }
            if (entity.isBaby()) {
                entity.growUp(abundant ? 20 : 10);
            }
            if (abundant) {
                entity.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 100, 0, true, false));
                entity.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 100, 0, true, false));
            }
            if (random.nextFloat() < (abundant ? 0.35F : 0.18F)) {
                world.spawnParticles(nourishParticle,
                        entity.getX(), entity.getY() + entity.getHeight() * 0.75, entity.getZ(),
                        1, 0.25, 0.2, 0.25, 0.01);
            }
        }

        // 3. 洞天福地（浓郁灵气）下，野怪受灵气浸染而略微妖化增强
        if (abundant) {
            SpiritAuraParticleEffect demonParticle = new SpiritAuraParticleEffect(0xC84BFF);
            List<HostileEntity> hostiles = world.getEntitiesByClass(HostileEntity.class, area, HostileEntity::isAlive);
            for (HostileEntity mob : hostiles) {
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 100, 0, true, false));
                if (random.nextFloat() < 0.30F) {
                    world.spawnParticles(demonParticle,
                            mob.getX(), mob.getY() + mob.getHeight() * 0.7, mob.getZ(),
                            1, 0.25, 0.25, 0.25, 0.015);
                }
            }
        }
    }
}
