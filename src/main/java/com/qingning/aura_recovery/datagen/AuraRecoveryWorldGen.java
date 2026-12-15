package com.qingning.aura_recovery.datagen;


import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;
import net.minecraft.registry.*;

import java.util.concurrent.CompletableFuture;

public class AuraRecoveryWorldGen extends FabricDynamicRegistryProvider {
    public AuraRecoveryWorldGen(FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> registriesFuture) {
        super(output,registriesFuture);
    }

    @Override
    protected void configure(RegistryWrapper.WrapperLookup registries, Entries entries) {
        entries.addAll(registries.getOrThrow(RegistryKeys.CONFIGURED_CARVER));
        entries.addAll(registries.getOrThrow(RegistryKeys.CONFIGURED_FEATURE));
        entries.addAll(registries.getOrThrow(RegistryKeys.PLACED_FEATURE));
        entries.addAll(registries.getOrThrow(RegistryKeys.BIOME));


    }


//    public static final TrunkPlacerType<SpiritTrunkPlacer> SPIRIT_TRUNK_PLACER = register(
//            "spirit_trunk_placer",
//            SpiritTrunkPlacer.CODEC
//    );
//    public static final FoliagePlacerType<SpiritFoliagePlacer> SPIRIT_FOLIAGE_PLACER = registerFoliage(
//            "spirit_foliage_placer",
//            SpiritFoliagePlacer.CODEC
//    );

    // 2. 注册辅助方法
//    private static <P extends TrunkPlacer> TrunkPlacerType<P> register(String id, Codec<P> codec) {
//        // 强制转换
//        return Registry.register(Registries.TRUNK_PLACER_TYPE, Identifier.of(Aura_Recovery.MOD_ID, id), new TrunkPlacerType<>((MapCodec<P>) codec));
//    }
//
//    private static <P extends FoliagePlacer> FoliagePlacerType<P> registerFoliage(String id, Codec<P> codec) {
//        return Registry.register(Registries.FOLIAGE_PLACER_TYPE, Identifier.of(Aura_Recovery.MOD_ID, id), new FoliagePlacerType<>((MapCodec<P>) codec));
//    }


    @Override
    public String getName() {
        return "WorldGen Provider";
    }

//    public static void registerPlacers() {
//        // 只需要调用一次 register 方法即可，静态变量会自动初始化
//        // 这里留空或者打印日志均可
//        System.out.println("注册自定义树干生成器: " + Registries.TRUNK_PLACER_TYPE.getId(SPIRIT_TRUNK_PLACER));
////        System.out.println("注册自定义树叶生成器: " + Registries.TRUNK_PLACER_TYPE.getId(SPIRIT_FOLIAGE_PLACER));
//    }
}
