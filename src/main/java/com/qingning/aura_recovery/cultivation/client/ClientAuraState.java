package com.qingning.aura_recovery.cultivation.client;

import com.qingning.aura_recovery.cultivation.WorldAuraEpoch;
import com.qingning.aura_recovery.cultivation.WorldAuraManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * 客户端缓存的当前世界灵气浓度、区块灵气浓度与天地灵潮纪元，由 {@code AuraDensitySyncPayload} 更新。
 */
@Environment(EnvType.CLIENT)
public final class ClientAuraState {

    private static WorldAuraManager.AuraReading current = new WorldAuraManager.AuraReading(1.0, 0.0, 1.0);
    private static WorldAuraEpoch currentEpoch = WorldAuraEpoch.DEPLETED;

    private ClientAuraState() {
    }

    public static void update(double worldDensity, double chunkBonus, double totalDensity, int epochOrdinal) {
        current = new WorldAuraManager.AuraReading(worldDensity, chunkBonus, totalDensity);
        WorldAuraEpoch[] values = WorldAuraEpoch.values();
        currentEpoch = values[Math.clamp(epochOrdinal, 0, values.length - 1)];
    }

    public static void reset() {
        current = new WorldAuraManager.AuraReading(1.0, 0.0, 1.0);
        currentEpoch = WorldAuraEpoch.DEPLETED;
    }

    public static WorldAuraManager.AuraReading current() {
        return current;
    }

    public static WorldAuraEpoch epoch() {
        return currentEpoch;
    }
}
