package com.qingning.aura_recovery.client.compat;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Yes Steve Model (YSM) 软兼容检测：
 * <ul>
 *   <li>若玩家安装了 YSM 模组，则礼貌让出原版 {@code PlayerEntityModel} 的多关节与肢体骨骼覆写，
 *       保证玩家的二次元 YSM 模型动作自然流畅、不穿模；</li>
 *   <li>同时完整保留本模组的御剑高度与位移、飞剑模型、剑光刀芒、打坐高度与灵气粒子效果！</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class YsmCompat {

    private static final boolean YSM_LOADED = detectYsm();
    private static volatile boolean manualYieldOverride = false;

    private YsmCompat() {
    }

    private static boolean detectYsm() {
        FabricLoader loader = FabricLoader.getInstance();
        return loader.isModLoaded("yes_steve_model")
                || loader.isModLoaded("ysm")
                || loader.isModLoaded("customplayer");
    }

    /** 是否应将玩家人形模型骨骼控制权让渡给 YSM 等外部二次元玩家模型模组。 */
    public static boolean shouldYieldPlayerModel() {
        return YSM_LOADED || manualYieldOverride;
    }

    public static boolean isYsmLoaded() {
        return YSM_LOADED;
    }

    public static void setManualYieldOverride(boolean yield) {
        manualYieldOverride = yield;
    }
}
