package com.qingning.aura_recovery.world.tree;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.world.ModConfiguredFeatures;
import net.minecraft.block.SaplingGenerator;

import java.util.Optional;

public class ModTreeGenerator {

        public static final SaplingGenerator SPIRIT_TREE = new SaplingGenerator(
                Aura_Recovery.MOD_ID + ":spirit_tree",
                Optional.empty(),
                Optional.of(ModConfiguredFeatures.SPIRIT_TREE_KEY),
                Optional.empty()
        );
        public static final SaplingGenerator PEACH_TREE = new SaplingGenerator(
                Aura_Recovery.MOD_ID + ":peach_tree",
                Optional.empty(),
                Optional.of(ModConfiguredFeatures.PEACH_TREE_KEY),
                Optional.empty()
        );
        public static final SaplingGenerator CRIMSON_MAPLE_TREE = new SaplingGenerator(
                Aura_Recovery.MOD_ID + ":crimson_maple_tree",
                Optional.empty(),
                Optional.of(ModConfiguredFeatures.CRIMSON_MAPLE_TREE_KEY),
                Optional.empty()
        );
        public static final SaplingGenerator ANCIENT_CYPRESS_TREE = new SaplingGenerator(
                Aura_Recovery.MOD_ID + ":ancient_cypress_tree",
                Optional.empty(),
                Optional.of(ModConfiguredFeatures.ANCIENT_CYPRESS_TREE_KEY),
                Optional.empty()
        );
        public static final SaplingGenerator SPIRIT_WILLOW_TREE = new SaplingGenerator(
                Aura_Recovery.MOD_ID + ":spirit_willow_tree",
                Optional.empty(),
                Optional.of(ModConfiguredFeatures.YUNMENG_WILLOW_TREE_KEY),
                Optional.empty()
        );
        public static final SaplingGenerator JADE_FRUIT_TREE = new SaplingGenerator(
                Aura_Recovery.MOD_ID + ":jade_fruit_tree",
                Optional.empty(),
                Optional.of(ModConfiguredFeatures.JADE_FRUIT_TREE_KEY),
                Optional.empty()
        );

}
