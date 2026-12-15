package com.qingning.aura_recovery.artifact.client;

import com.qingning.aura_recovery.artifact.ArtifactPoseType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.jspecify.annotations.Nullable;

/**
 * 客户端专属的第一人称外部动作钩子注册表（隔离 {@link MatrixStack} 避免公共类在专用服加载客户端类）。
 */
@Environment(EnvType.CLIENT)
public final class ArtifactFirstPersonHookRegistry {

    @FunctionalInterface
    public interface ExternalFirstPersonHook {
        /**
         * @return 返回 {@code true} 表示外部自定义动作系统已接管第一人称武器/法宝动作矩阵。
         */
        boolean applyCustomFirstPerson(PlayerEntity player, Hand hand, ItemStack stack,
                                       ArtifactPoseType pose, float progress, MatrixStack matrices);
    }

    private static volatile @Nullable ExternalFirstPersonHook externalFirstPersonHook = null;

    private ArtifactFirstPersonHookRegistry() {
    }

    /** 供日后自定义动作系统注册第一人称持器接管钩子。 */
    public static void setExternalFirstPersonHook(@Nullable ExternalFirstPersonHook hook) {
        externalFirstPersonHook = hook;
    }

    public static @Nullable ExternalFirstPersonHook getExternalFirstPersonHook() {
        return externalFirstPersonHook;
    }
}
