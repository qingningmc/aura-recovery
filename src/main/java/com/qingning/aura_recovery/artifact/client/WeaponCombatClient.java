package com.qingning.aura_recovery.artifact.client;

import com.qingning.aura_recovery.artifact.ArtifactPoseType;
import com.qingning.aura_recovery.artifact.ForgingWeaponType;
import com.qingning.aura_recovery.artifact.PlayerArtifactPoseManager;
import com.qingning.aura_recovery.cultivation.client.CultivationKeybinds;
import com.qingning.aura_recovery.cultivation.client.ShenShiFreecam;
import com.qingning.aura_recovery.item.custom.FlyingSwordItem;
import com.qingning.aura_recovery.network.WeaponCombatPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.Util;
import net.minecraft.util.hit.HitResult;
import org.lwjgl.glfw.GLFW;

/**
 * 客户端四兵动作连招预测与独立【兵器招架 / 弹反】快捷键（默认 B，与识海 R / 神识 V / 打坐 Z / 神通 G 完全零冲突）。
 */
@Environment(EnvType.CLIENT)
public final class WeaponCombatClient {

    private static KeyBinding parryKey;
    private static boolean holdingParry = false;

    private static int predictedComboStage = 0;
    private static ForgingWeaponType lastPredictedWeapon = ForgingWeaponType.FLYING_SWORD;
    private static long lastPredictedSwingMs = 0L;

    private WeaponCombatClient() {
    }

    public static boolean isParrying() {
        return holdingParry;
    }

    public static void register() {
        parryKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aura_recovery.weapon_parry",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_B,
                CultivationKeybinds.CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientPlayerEntity player = client.player;
            if (player == null || client.currentScreen != null || ShenShiFreecam.isActive()) {
                if (holdingParry) {
                    holdingParry = false;
                    if (player != null && ClientPlayNetworking.canSend(WeaponCombatPayload.ID)) {
                        ClientPlayNetworking.send(new WeaponCombatPayload(WeaponCombatPayload.ACTION_PARRY_RELEASE));
                    }
                }
                return;
            }

            boolean hasWeapon = player.getMainHandStack().getItem() instanceof FlyingSwordItem;
            boolean wantParry = hasWeapon && parryKey.isPressed();

            if (wantParry && !holdingParry) {
                holdingParry = true;
                PlayerArtifactPoseManager.updateClientPose(player.getId(), ArtifactPoseType.WEAPON_PARRY_GUARD, 36);
                if (ClientPlayNetworking.canSend(WeaponCombatPayload.ID)) {
                    ClientPlayNetworking.send(new WeaponCombatPayload(WeaponCombatPayload.ACTION_PARRY_START));
                }
            } else if (!wantParry && holdingParry) {
                holdingParry = false;
                PlayerArtifactPoseManager.ActivePose cur = PlayerArtifactPoseManager.getClientPose(player.getId());
                if (cur != null && cur.pose() == ArtifactPoseType.WEAPON_PARRY_GUARD) {
                    PlayerArtifactPoseManager.updateClientPose(player.getId(), ArtifactPoseType.NONE, 0);
                }
                if (ClientPlayNetworking.canSend(WeaponCombatPayload.ID)) {
                    ClientPlayNetworking.send(new WeaponCombatPayload(WeaponCombatPayload.ACTION_PARRY_RELEASE));
                }
            }
        });
    }

    /**
     * 在 {@code MinecraftClient#doAttack} 头部调用：
     * 若主手握持四类灵兵且并非挖掘方块，立即在本地零延迟触发三段连招挥砍动画并同步发包至服务端！
     *
     * @return 返回 {@code true} 表示当前正处于横兵架招中，拦截原版普攻。
     */
    public static boolean onClientDoAttack(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || player.isSpectator() || player.isRiding()) {
            return false;
        }
        ItemStack mainStack = player.getMainHandStack();
        if (mainStack.isEmpty()) {
            return handleBareFistClientAttack(client, player);
        }
        if (!(mainStack.getItem() instanceof FlyingSwordItem weapon)) {
            return false;
        }
        if (holdingParry) {
            return true; // 架招格挡期间不可同时普攻
        }
        HitResult hit = client.crosshairTarget;
        if (hit != null && hit.getType() == HitResult.Type.BLOCK) {
            return false; // 对着方块左键属于敲击/挖掘方块，不触发战斗连段
        }
        if (player.getAttackCooldownProgress(0.5F) < 0.65F) {
            return false; // 尊重武器攻速节奏，防止狂点跳过连招动作
        }

        long nowMs = Util.getMeasuringTimeMs();
        ForgingWeaponType wType = weapon.getWeaponType();
        var artType = com.qingning.aura_recovery.cultivation.CultivationTechniques.WeaponArtType.fromForgingType(wType);
        String activeArt = artType != null
                ? com.qingning.aura_recovery.cultivation.CultivationData.activeWeaponArt(player, artType)
                : "";
        boolean isAzureSword = wType == ForgingWeaponType.FLYING_SWORD
                && activeArt.equals(com.qingning.aura_recovery.cultivation.CultivationTechniques.AZURE_SWORD_ART.id().toString());
        boolean isThunderSword = wType == ForgingWeaponType.FLYING_SWORD
                && activeArt.equals(com.qingning.aura_recovery.cultivation.CultivationTechniques.THUNDER_SWIFT_SWORD.id().toString());
        boolean isRagingSaber = wType == ForgingWeaponType.SPIRIT_SABER
                && activeArt.equals(com.qingning.aura_recovery.cultivation.CultivationTechniques.RAGING_WAVE_SABER.id().toString());

        long minMs = switch (wType) {
            case FLYING_SWORD -> isThunderSword ? 220L : 280L;
            case SPIRIT_SPEAR -> 330L;
            case SPIRIT_SABER -> 380L;
            case SPIRIT_HAMMER -> 520L;
        };
        if (nowMs - lastPredictedSwingMs < minMs) {
            return false;
        }

        int maxStages = isAzureSword ? 4 : 3;
        if (wType != lastPredictedWeapon || nowMs - lastPredictedSwingMs > 1500L) {
            predictedComboStage = 1;
        } else {
            predictedComboStage = (predictedComboStage % maxStages) + 1;
        }
        lastPredictedWeapon = wType;
        lastPredictedSwingMs = nowMs;

        int poseStage = Math.min(3, predictedComboStage);
        ArtifactPoseType clip = ArtifactPoseType.comboClipFor(wType, poseStage);
        int ticks = Math.max(7, Math.round(clip.durationSeconds() * 20.0F));
        PlayerArtifactPoseManager.updateClientPose(player.getId(), clip, ticks);

        // 本地零延迟生成贴身帧级近战弧光（飞剑清冽纤细 / 惊雷紫白 / 狂澜刀罡 +20% 半径）
        if (wType == ForgingWeaponType.FLYING_SWORD || wType == ForgingWeaponType.SPIRIT_SABER) {
            boolean isSaber = wType == ForgingWeaponType.SPIRIT_SABER;
            int color = isThunderSword ? 0xB86BFF
                    : (isAzureSword ? 0x4CE09B : FlyingSwordItem.getData(mainStack).accentColor());
            float roll;
            float sweepSign;
            float radius;
            float chordScale;
            int dur;
            if (isSaber) {
                roll = poseStage == 1 ? -14.0F : (poseStage == 2 ? 34.0F : 86.0F);
                sweepSign = poseStage == 2 ? -1.0F : 1.0F;
                radius = (poseStage == 1 ? 2.25F : (poseStage == 2 ? 2.35F : 2.75F)) * (isRagingSaber ? 1.20F : 1.0F);
                chordScale = poseStage == 3 ? 1.25F : (poseStage == 2 ? 1.05F : 1.00F);
                dur = poseStage == 3 ? 10 : 8;
            } else {
                roll = predictedComboStage == 1 ? -28.0F : (predictedComboStage == 2 ? 30.0F : (predictedComboStage == 4 ? 14.0F : -8.0F));
                sweepSign = predictedComboStage == 2 ? -1.0F : 1.0F;
                radius = predictedComboStage == 1 ? 2.05F : (predictedComboStage == 2 ? 2.15F : 2.55F);
                chordScale = predictedComboStage >= 3 ? 1.15F : (predictedComboStage == 2 ? 0.96F : 0.92F);
                dur = predictedComboStage >= 3 ? 9 : 7;
            }
            com.qingning.aura_recovery.client.vfx.ClientVfxManager.add(
                    new com.qingning.aura_recovery.client.vfx.BladeSweepVfx(
                            player.getId(),
                            isSaber ? com.qingning.aura_recovery.entity.custom.SlashArcEntity.STYLE_SABER_CLEAVE
                                    : com.qingning.aura_recovery.entity.custom.SlashArcEntity.STYLE_SWORD_QI,
                            player.getYaw(),
                            player.getPitch(),
                            roll,
                            radius,
                            poseStage,
                            sweepSign,
                            color,
                            chordScale,
                            dur
                    )
            );
        }

        if (ClientPlayNetworking.canSend(WeaponCombatPayload.ID)) {
            ClientPlayNetworking.send(new WeaponCombatPayload(WeaponCombatPayload.ACTION_COMBO_SWING));
        }
        // 当准星悬空（MISS）时也确保客户端重置攻击冷却条并挥手，手感与命中实体完全一致
        if (hit == null || hit.getType() == HitResult.Type.MISS) {
            player.swingHand(Hand.MAIN_HAND);
        }
        return false;
    }

    /** 体修空手三段武学连招客户端预测（需已学任一拳诀或肉身境 >= 铜皮铁骨）。 */
    private static boolean handleBareFistClientAttack(MinecraftClient client, ClientPlayerEntity player) {
        HitResult hit = client.crosshairTarget;
        if (hit != null && hit.getType() == HitResult.Type.BLOCK) {
            return false;
        }
        boolean hasFistArt = !com.qingning.aura_recovery.cultivation.CultivationData
                .activeWeaponArt(player, com.qingning.aura_recovery.cultivation.CultivationTechniques.WeaponArtType.BARE_FIST)
                .isEmpty();
        boolean copperBody = com.qingning.aura_recovery.body.BodyData.realm(player).ordinal()
                >= com.qingning.aura_recovery.body.BodyRealm.IRON_SKIN.ordinal();
        if (!hasFistArt && !copperBody) {
            return false;
        }
        long nowMs = Util.getMeasuringTimeMs();
        if (nowMs - lastPredictedSwingMs < 260L) {
            return false;
        }
        if (nowMs - lastPredictedSwingMs > 1500L) {
            predictedComboStage = 1;
        } else {
            predictedComboStage = (predictedComboStage % 3) + 1;
        }
        lastPredictedSwingMs = nowMs;
        if (ClientPlayNetworking.canSend(WeaponCombatPayload.ID)) {
            ClientPlayNetworking.send(new WeaponCombatPayload(WeaponCombatPayload.ACTION_COMBO_SWING));
        }
        if (hit == null || hit.getType() == HitResult.Type.MISS) {
            player.swingHand(Hand.MAIN_HAND);
        }
        return false;
    }
}
