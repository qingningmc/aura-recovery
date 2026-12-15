package com.qingning.aura_recovery.compendium;

import java.util.function.Consumer;

/**
 * 客户端指导典籍界面桥接器（隔离服务端类加载，免除 EnvType 类引用污染）。
 */
public final class CompendiumClientBridge {

    private static volatile Consumer<CompendiumType> opener = type -> {
    };

    private CompendiumClientBridge() {
    }

    public static void registerOpener(Consumer<CompendiumType> screenOpener) {
        opener = screenOpener != null ? screenOpener : (type -> {
        });
    }

    public static void open(CompendiumType type) {
        opener.accept(type);
    }
}
