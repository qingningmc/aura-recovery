package com.qingning.aura_recovery.artifact;

import net.minecraft.util.math.BlockPos;
import org.jspecify.annotations.Nullable;

/**
 * 供公共物品与古琴方块安全唤起客户端零遮挡底栏演奏界面及同步声学余韵槽的桥接器。
 */
public final class InstrumentClientBridge {

    @FunctionalInterface
    public interface Opener {
        void open(boolean flute, ArtifactData data, @Nullable BlockPos placedGuqinPos);
    }

    private static Opener opener = (flute, data, pos) -> {};
    private static Runnable gaugeClearer = () -> {};

    private InstrumentClientBridge() {
    }

    public static void registerOpener(Opener handler) {
        opener = handler;
    }

    public static void registerGaugeClearer(Runnable clearer) {
        gaugeClearer = clearer;
    }

    public static void openInstrumentScreen(boolean flute, ArtifactData data) {
        opener.open(flute, data, null);
    }

    public static void openPlacedGuqinScreen(BlockPos headPos, ArtifactData data) {
        opener.open(false, data, headPos);
    }

    public static void notifySkillConsumedGauges() {
        gaugeClearer.run();
    }
}
