package com.qingning.aura_recovery.registry;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.world.tree.oriental.LightningStruckTreeDecorator;
import com.qingning.aura_recovery.world.tree.oriental.ResinHollowTreeDecorator;
import com.qingning.aura_recovery.world.tree.peach.PeachBlossomTreeDecorator;
import com.qingning.aura_recovery.world.tree.willow.WillowStrandTreeDecorator;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.world.gen.treedecorator.TreeDecoratorType;

/** 注册自定义树装饰器类型（和 AuraRecoveryTrunkProvider 同一套路）。 */
public class AuraRecoveryTreeDecoratorProvider {

    public static final TreeDecoratorType<PeachBlossomTreeDecorator> PEACH_BLOSSOM_DECORATOR =
            Registry.register(Registries.TREE_DECORATOR_TYPE,
                    Identifier.of(Aura_Recovery.MOD_ID, "peach_blossom"),
                    new TreeDecoratorType<>(PeachBlossomTreeDecorator.CODEC));

    public static final TreeDecoratorType<WillowStrandTreeDecorator> WILLOW_STRAND_DECORATOR =
            Registry.register(Registries.TREE_DECORATOR_TYPE,
                    Identifier.of(Aura_Recovery.MOD_ID, "willow_strand"),
                    new TreeDecoratorType<>(WillowStrandTreeDecorator.CODEC));

    public static final TreeDecoratorType<ResinHollowTreeDecorator> RESIN_HOLLOW_DECORATOR =
            Registry.register(Registries.TREE_DECORATOR_TYPE,
                    Identifier.of(Aura_Recovery.MOD_ID, "resin_hollow"),
                    new TreeDecoratorType<>(ResinHollowTreeDecorator.CODEC));

    public static final TreeDecoratorType<LightningStruckTreeDecorator> LIGHTNING_STRUCK_DECORATOR =
            Registry.register(Registries.TREE_DECORATOR_TYPE,
                    Identifier.of(Aura_Recovery.MOD_ID, "lightning_struck"),
                    new TreeDecoratorType<>(LightningStruckTreeDecorator.CODEC));

    public static void register() {
    }
}
