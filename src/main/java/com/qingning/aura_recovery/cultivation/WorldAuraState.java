package com.qingning.aura_recovery.cultivation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 持久化保存在主世界存档中的“世界灵气浓度”与“已解封上古灵脉”记录。
 */
public final class WorldAuraState extends PersistentState {

    /** 末法时代初始世界灵气浓度（天地灵气彻底归零枯竭，仅极少数隐世福地尚存微弱残灵）。 */
    public static final double INITIAL_DENSITY = 0.0;
    public static final double MIN_DENSITY = 0.0;
    public static final double MAX_DENSITY = 4.0;

    private static final Codec<WorldAuraState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.DOUBLE.optionalFieldOf("world_density", INITIAL_DENSITY).forGetter(state -> state.worldDensity),
            Codec.STRING.listOf().optionalFieldOf("unlocked_veins", List.of()).forGetter(state -> new ArrayList<>(state.unlockedVeins))
    ).apply(instance, WorldAuraState::new));

    public static final PersistentStateType<WorldAuraState> TYPE = new PersistentStateType<>(
            "aura_recovery_world_aura",
            WorldAuraState::new,
            CODEC,
            DataFixTypes.LEVEL
    );

    private double worldDensity;
    private final Set<String> unlockedVeins;

    public WorldAuraState() {
        this(INITIAL_DENSITY, List.of());
    }

    public WorldAuraState(double worldDensity, List<String> unlockedVeins) {
        this.worldDensity = clamp(worldDensity);
        this.unlockedVeins = new LinkedHashSet<>(unlockedVeins);
    }

    public double getWorldDensity() {
        return this.worldDensity;
    }

    public Set<String> getUnlockedVeins() {
        return Collections.unmodifiableSet(this.unlockedVeins);
    }

    public boolean isVeinUnlocked(String veinId) {
        return this.unlockedVeins.contains(veinId);
    }

    public int unlockedVeinCount() {
        return this.unlockedVeins.size();
    }

    public WorldAuraEpoch currentEpoch() {
        return WorldAuraEpoch.resolve(this.worldDensity, this.unlockedVeins.size());
    }

    /**
     * 解封一条上古灵脉，返回是否为首次解封该灵脉。
     */
    public boolean unlockVein(String veinId, double minDensityAfterUnlock, double densityBonus) {
        if (veinId == null || veinId.isBlank()) {
            return false;
        }
        boolean firstTime = this.unlockedVeins.add(veinId);
        double target = Math.max(minDensityAfterUnlock, this.worldDensity + Math.max(0.0, densityBonus));
        double clamped = clamp(target);
        if (firstTime || Math.abs(clamped - this.worldDensity) > 1e-6) {
            this.worldDensity = clamped;
            this.markDirty();
        }
        return firstTime;
    }

    public void setWorldDensity(double value) {
        double next = clamp(value);
        if (Math.abs(next - this.worldDensity) > 1e-6) {
            this.worldDensity = next;
            this.markDirty();
        }
    }

    /** 增加世界灵气浓度，受当前纪元软上限约束；返回实际增加的数值。 */
    public double addWorldDensity(double delta) {
        if (delta <= 0.0) {
            return 0.0;
        }
        double cap = Math.min(MAX_DENSITY, currentEpoch().softDensityCap());
        double before = this.worldDensity;
        if (before >= cap - 1e-6) {
            return 0.0;
        }
        double after = Math.min(cap, clamp(before + delta));
        double gained = after - before;
        if (gained > 1e-6) {
            this.worldDensity = after;
            this.markDirty();
        }
        return gained;
    }

    private static double clamp(double value) {
        return Math.max(MIN_DENSITY, Math.min(MAX_DENSITY, value));
    }

    public static WorldAuraState get(MinecraftServer server) {
        ServerWorld overworld = server.getWorld(World.OVERWORLD);
        if (overworld == null) {
            return new WorldAuraState();
        }
        return overworld.getPersistentStateManager().getOrCreate(TYPE);
    }
}
