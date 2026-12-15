package com.qingning.aura_recovery.incense;

/**
 * 服务端安全桥接：在客户端注册打开「打香篆」互动界面的回调。
 */
public final class IncenseClientBridge {

    private static Runnable screenOpener = () -> {};

    private IncenseClientBridge() {
    }

    public static void registerOpener(Runnable opener) {
        screenOpener = opener != null ? opener : () -> {};
    }

    public static void openScreen() {
        screenOpener.run();
    }
}
