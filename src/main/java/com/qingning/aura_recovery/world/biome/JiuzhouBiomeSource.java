package com.qingning.aura_recovery.world.biome;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryOps;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.biome.source.BiomeCoords;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;

import java.util.List;
import java.util.stream.Stream;

/**
 * 「末法九州」专属 {@link BiomeSource}：
 * <ul>
 *   <li>世界中心约 2.6w~3w 格内按「中州青崖 + 八方八州」自然分布（带低频扭曲州界，无人工直线）；</li>
 *   <li>3w 格外过渡为高海洋频率的无尽四海，海中自然生成仙岛，且不阻止远方大陆再度浮现；</li>
 *   <li>每一州内部按原生侵蚀度（平原/高山）、山脊河道（大河/环山谷地）与湿度细分为多个小群系，并保留完整地下三洞穴。</li>
 * </ul>
 */
public class JiuzhouBiomeSource extends BiomeSource {

    public static final MapCodec<JiuzhouBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    RegistryOps.getEntryLookupCodec(RegistryKeys.BIOME)
            ).apply(instance, JiuzhouBiomeSource::new));

    private static final List<RegistryKey<Biome>> ALL_BIOME_KEYS = List.of(
            // 原创九州群系（九大州核心 + 特色子群系）
            ModBiomes.TAO_YUAN,
            ModBiomes.AZURE_CLIFF_SWORD_GRAVE,
            ModBiomes.WITHERED_VEIN_WASTES,
            ModBiomes.QINGLIN_DROUGHT_VALLEY,
            ModBiomes.MISTY_BAMBOO_WOODS,
            ModBiomes.FROST_SHA_RUINS,
            ModBiomes.DANXIA_CRIMSON_PEAKS,
            ModBiomes.YUNMENG_MIST_MARSH,
            ModBiomes.CANGMING_PINE_SEA,
            ModBiomes.YOUWU_MIST_CYPRESS,
            ModBiomes.YUNMENG_LOTUS_POND,
            ModBiomes.DANXIA_HOT_SPRING_VALLEY,
            ModBiomes.XUANSHUANG_ICE_PLAINS,
            ModBiomes.HUNDRED_FLOWERS_VALLEY,
            // 精选东方山水与生存基础原版群系（保全 100% 原版特产归宿）
            BiomeKeys.DEEP_OCEAN,
            BiomeKeys.OCEAN,
            BiomeKeys.WARM_OCEAN,
            BiomeKeys.FROZEN_OCEAN,
            BiomeKeys.MUSHROOM_FIELDS,
            BiomeKeys.BEACH,
            BiomeKeys.SNOWY_BEACH,
            BiomeKeys.RIVER,
            BiomeKeys.PLAINS,
            BiomeKeys.FOREST,
            BiomeKeys.FLOWER_FOREST,
            BiomeKeys.BIRCH_FOREST,
            BiomeKeys.DARK_FOREST,
            BiomeKeys.PALE_GARDEN,
            BiomeKeys.MEADOW,
            BiomeKeys.CHERRY_GROVE,
            BiomeKeys.TAIGA,
            BiomeKeys.SNOWY_TAIGA,
            BiomeKeys.OLD_GROWTH_PINE_TAIGA,
            BiomeKeys.SNOWY_PLAINS,
            BiomeKeys.SNOWY_SLOPES,
            BiomeKeys.ICE_SPIKES,
            BiomeKeys.JAGGED_PEAKS,
            BiomeKeys.STONY_PEAKS,
            BiomeKeys.WINDSWEPT_HILLS,
            BiomeKeys.WINDSWEPT_GRAVELLY_HILLS,
            BiomeKeys.SWAMP,
            BiomeKeys.MANGROVE_SWAMP,
            BiomeKeys.SAVANNA,
            BiomeKeys.SPARSE_JUNGLE,
            BiomeKeys.DESERT,
            BiomeKeys.BADLANDS,
            BiomeKeys.WOODED_BADLANDS,
            BiomeKeys.LUSH_CAVES,
            BiomeKeys.DRIPSTONE_CAVES,
            BiomeKeys.DEEP_DARK
    );

    private final RegistryEntryLookup<Biome> biomeLookup;

    public JiuzhouBiomeSource(RegistryEntryLookup<Biome> biomeLookup) {
        this.biomeLookup = biomeLookup;
    }

    public static void register() {
        Registry.register(Registries.BIOME_SOURCE, Identifier.of(Aura_Recovery.MOD_ID, "jiuzhou"), CODEC);
    }

    @Override
    protected MapCodec<? extends BiomeSource> getCodec() {
        return CODEC;
    }

    @Override
    protected Stream<RegistryEntry<Biome>> biomeStream() {
        return ALL_BIOME_KEYS.stream()
                .map(this.biomeLookup::getOptional)
                .flatMap(java.util.Optional::stream);
    }

    private RegistryEntry<Biome> entry(RegistryKey<Biome> key) {
        return this.biomeLookup.getOrThrow(key);
    }

    @Override
    public RegistryEntry<Biome> getBiome(int bx, int by, int bz, MultiNoiseUtil.MultiNoiseSampler noise) {
        MultiNoiseUtil.NoiseValuePoint pt = noise.sample(bx, by, bz);
        float hum = MultiNoiseUtil.toFloat(pt.humidityNoise());
        float cont = MultiNoiseUtil.toFloat(pt.continentalnessNoise());
        float ero = MultiNoiseUtil.toFloat(pt.erosionNoise());
        float weird = MultiNoiseUtil.toFloat(pt.weirdnessNoise());
        float depth = MultiNoiseUtil.toFloat(pt.depth());

        // 1. 地下洞穴生态
        if (depth >= 1.02F && ero < -0.35F) {
            return entry(BiomeKeys.DEEP_DARK);
        }
        if (depth >= 0.24F) {
            return hum >= 0.30F ? entry(BiomeKeys.LUSH_CAVES) : entry(BiomeKeys.DRIPSTONE_CAVES);
        }

        int blockX = BiomeCoords.toBlock(bx);
        int blockZ = BiomeCoords.toBlock(bz);
        JiuzhouRegion region = JiuzhouRegion.regionAt(blockX, blockZ);

        // 2. 3 万格外四海高海洋频率偏置（海中仍允许岛屿与远方大陆浮现，按南北分配暖海/冻洋与远海蘑菇岛）
        double effectiveCont = cont - JiuzhouRegion.outerSeaBias(blockX, blockZ);
        boolean coldRegion = region == JiuzhouRegion.XUANSHUANG || region == JiuzhouRegion.CANGMING || region == JiuzhouRegion.YOUWU;
        boolean warmSeaRegion = region == JiuzhouRegion.YUNMENG || region == JiuzhouRegion.QINGLIN || region == JiuzhouRegion.DANXIA;

        // 远海极稀有秘境蘑菇岛（保底菌丝/哞菇）
        if (effectiveCont < -0.58 && weird > 0.88F && hum > 0.45F) {
            return entry(BiomeKeys.MUSHROOM_FIELDS);
        }
        if (effectiveCont < -0.45) {
            return entry(coldRegion ? BiomeKeys.FROZEN_OCEAN : BiomeKeys.DEEP_OCEAN);
        }
        if (effectiveCont < -0.19) {
            if (coldRegion) return entry(BiomeKeys.FROZEN_OCEAN);
            if (warmSeaRegion && hum > 0.10F) return entry(BiomeKeys.WARM_OCEAN);
            return entry(BiomeKeys.OCEAN);
        }
        if (effectiveCont < -0.11) {
            return entry(coldRegion ? BiomeKeys.SNOWY_BEACH : BiomeKeys.BEACH);
        }

        // 3. 广阔九州大河（平原区沿河道展开，不破坏群山腹地桃源谷）
        boolean isMountainBand = effectiveCont > 0.14 && ero < -0.22;
        if (!isMountainBand && ero > -0.12 && Math.abs(weird) < 0.068F) {
            return entry(BiomeKeys.RIVER);
        }

        // 4. 按九大州各自细分为多个小群系（群峰 / 谷地 / 主平原 / 林泽）
        return switch (region) {
            case QINGYA -> selectQingya(effectiveCont, ero, weird, hum);
            case XUANSHUANG -> selectXuanshuang(isMountainBand, ero, weird, hum);
            case CANGMING -> selectCangming(isMountainBand, ero, weird, hum);
            case YOUHUANG -> selectYouhuang(isMountainBand, ero, weird, hum);
            case YUNMENG -> selectYunmeng(isMountainBand, ero, weird, hum);
            case QINGLIN -> selectQinglin(isMountainBand, ero, weird, hum);
            case DANXIA -> selectDanxia(isMountainBand, ero, weird, hum);
            case KUMAI -> selectKumai(isMountainBand, ero, weird, hum);
            case YOUWU -> selectYouwu(isMountainBand, ero, weird, hum);
        };
    }

    /** 中州 · 青崖州：青崖剑冢主峰群 + 群山环抱桃源仙谷 + 广阔平野古林与繁花林。 */
    private RegistryEntry<Biome> selectQingya(double cont, float ero, float weird, float hum) {
        // 群山腹地谷地 -> 世外桃源大谷
        if (cont > 0.05 && ero < -0.08 && ero > -0.56 && Math.abs(weird) < 0.30F) {
            return entry(ModBiomes.TAO_YUAN);
        }
        // 高山峰脊 -> 青崖剑冢主峰群，山肩高台 -> 高原草甸（保持草甸位于抬高地形的原生观感）
        if (cont > 0.14 && ero < -0.22) {
            if (weird > 0.72F) {
                return entry(BiomeKeys.JAGGED_PEAKS);
            }
            if (ero > -0.34F && weird < -0.15F) {
                return entry(BiomeKeys.MEADOW);
            }
            return entry(ModBiomes.AZURE_CLIFF_SWORD_GRAVE);
        }
        if (hum > 0.48F && weird > 0.25F) {
            return entry(BiomeKeys.FLOWER_FOREST);
        }
        if (hum > 0.28F) {
            return entry(BiomeKeys.FOREST);
        }
        if (hum > 0.10F && weird < -0.35F) {
            return entry(BiomeKeys.CHERRY_GROVE);
        }
        return entry(BiomeKeys.PLAINS);
    }

    /** 正北 · 玄霜州：寒煞灵墟、玄冰晶原、积雪针叶林与冰刺之地。 */
    private RegistryEntry<Biome> selectXuanshuang(boolean mountain, float ero, float weird, float hum) {
        if (mountain) {
            return weird > 0.58F ? entry(BiomeKeys.SNOWY_SLOPES) : entry(ModBiomes.FROST_SHA_RUINS);
        }
        if (hum > 0.38F && weird > 0.42F) {
            return entry(BiomeKeys.ICE_SPIKES);
        }
        if (hum > 0.18F) {
            return entry(ModBiomes.XUANSHUANG_ICE_PLAINS);
        }
        if (hum < -0.38F) {
            return entry(BiomeKeys.SNOWY_TAIGA);
        }
        return entry(ModBiomes.FROST_SHA_RUINS);
    }

    /** 东北 · 沧溟州：沧溟松涛林海、原始巨松林与雪覆群峰。 */
    private RegistryEntry<Biome> selectCangming(boolean mountain, float ero, float weird, float hum) {
        if (mountain) {
            return weird > 0.45F ? entry(BiomeKeys.SNOWY_SLOPES) : entry(ModBiomes.CANGMING_PINE_SEA);
        }
        if (hum > 0.35F && weird < -0.15F) {
            return entry(BiomeKeys.OLD_GROWTH_PINE_TAIGA);
        }
        return hum < -0.35F ? entry(BiomeKeys.SNOWY_TAIGA) : entry(ModBiomes.CANGMING_PINE_SEA);
    }

    /** 正东 · 幽篁州：水墨修竹古林、白桦清林、樱谷与剑峰。 */
    private RegistryEntry<Biome> selectYouhuang(boolean mountain, float ero, float weird, float hum) {
        if (mountain) {
            return weird < -0.20F ? entry(ModBiomes.TAO_YUAN) : entry(ModBiomes.AZURE_CLIFF_SWORD_GRAVE);
        }
        if (hum < -0.25F && weird > 0.25F) {
            return entry(BiomeKeys.CHERRY_GROVE);
        }
        if (hum < -0.30F && weird < -0.25F) {
            return entry(BiomeKeys.BIRCH_FOREST);
        }
        return entry(ModBiomes.MISTY_BAMBOO_WOODS);
    }

    /** 东南 · 云梦州：云梦烟泽、云梦荷塘、红树林沼泽与烟波竹林。 */
    private RegistryEntry<Biome> selectYunmeng(boolean mountain, float ero, float weird, float hum) {
        if (mountain) {
            return entry(ModBiomes.MISTY_BAMBOO_WOODS);
        }
        if (hum > 0.52F && weird > 0.32F) {
            return entry(BiomeKeys.MANGROVE_SWAMP);
        }
        if (hum > 0.15F && Math.abs(weird) < 0.42F) {
            return entry(ModBiomes.YUNMENG_LOTUS_POND);
        }
        if (hum < -0.35F && weird < -0.20F) {
            return entry(BiomeKeys.SWAMP);
        }
        return entry(ModBiomes.YUNMENG_MIST_MARSH);
    }

    /** 正南 · 青霖州：龟裂旱谷、繁花百花谷、热带草原与稀疏丛林绿洲。 */
    private RegistryEntry<Biome> selectQinglin(boolean mountain, float ero, float weird, float hum) {
        if (mountain) {
            return weird > 0.35F ? entry(BiomeKeys.STONY_PEAKS) : entry(BiomeKeys.WINDSWEPT_HILLS);
        }
        if (hum > 0.28F && Math.abs(weird) < 0.45F) {
            return entry(ModBiomes.HUNDRED_FLOWERS_VALLEY);
        }
        if (hum > 0.42F && weird > 0.15F) {
            return entry(BiomeKeys.SPARSE_JUNGLE);
        }
        if (hum > 0.22F) {
            return entry(BiomeKeys.SAVANNA);
        }
        return entry(ModBiomes.QINGLIN_DROUGHT_VALLEY);
    }

    /** 西南 · 丹霞州：丹霞赤峰、丹霞温泉谷与恶地红沙丘。 */
    private RegistryEntry<Biome> selectDanxia(boolean mountain, float ero, float weird, float hum) {
        if (mountain) {
            return weird > 0.62F ? entry(BiomeKeys.WOODED_BADLANDS) : entry(ModBiomes.DANXIA_CRIMSON_PEAKS);
        }
        if (hum > 0.12F && Math.abs(weird) < 0.48F) {
            return entry(ModBiomes.DANXIA_HOT_SPRING_VALLEY);
        }
        if (hum < -0.40F && weird < -0.25F) {
            return entry(BiomeKeys.BADLANDS);
        }
        return entry(ModBiomes.DANXIA_CRIMSON_PEAKS);
    }

    /** 正西 · 枯脉州：灵脉崩断裂谷荒原、沙化大漠与风化灰岩峰。 */
    private RegistryEntry<Biome> selectKumai(boolean mountain, float ero, float weird, float hum) {
        if (mountain) {
            return weird > 0.45F ? entry(BiomeKeys.STONY_PEAKS) : entry(BiomeKeys.WINDSWEPT_GRAVELLY_HILLS);
        }
        if (hum < -0.32F && weird > 0.18F) {
            return entry(BiomeKeys.DESERT);
        }
        return entry(ModBiomes.WITHERED_VEIN_WASTES);
    }

    /** 西北 · 幽雾州：参天幽雾古柏林、黑森林与诡谲苍白花园。 */
    private RegistryEntry<Biome> selectYouwu(boolean mountain, float ero, float weird, float hum) {
        if (mountain) {
            return weird > 0.45F ? entry(ModBiomes.FROST_SHA_RUINS) : entry(ModBiomes.YOUWU_MIST_CYPRESS);
        }
        if (hum > 0.42F && weird > 0.35F) {
            return entry(BiomeKeys.PALE_GARDEN);
        }
        if (hum > 0.22F && weird < -0.25F) {
            return entry(BiomeKeys.DARK_FOREST);
        }
        if (hum < -0.45F && weird < -0.25F) {
            return entry(ModBiomes.WITHERED_VEIN_WASTES);
        }
        return entry(ModBiomes.YOUWU_MIST_CYPRESS);
    }

    @Override
    public void addDebugInfo(List<String> info, BlockPos pos, MultiNoiseUtil.MultiNoiseSampler noise) {
        JiuzhouRegion r = JiuzhouRegion.regionAt(pos.getX(), pos.getZ());
        double dist = Math.hypot(pos.getX(), pos.getZ());
        String zone = dist > JiuzhouRegion.OUTER_SEA_START_BLOCKS ? "Outer Sea" : "Core Continent";
        info.add("Jiuzhou Region: " + r.id() + " (" + zone + ", r=" + Math.round(dist) + ")");
    }
}
