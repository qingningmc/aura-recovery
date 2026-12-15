package com.qingning.aura_recovery.tea;

/**
 * 服务端/通用物品侧到客户端点茶界面的安全桥接器。
 */
public final class TeaClientBridge {

    private static Runnable opener = () -> {};

    private TeaClientBridge() {
    }

    public static void registerOpener(Runnable handler) {
        opener = handler != null ? handler : () -> {};
    }

    public static void open() {
        opener.run();
    }
}
