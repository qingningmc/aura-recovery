package com.qingning.aura_recovery.cultivation.client;

import com.qingning.aura_recovery.artifact.SwordFlightManager;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.network.CultivationInstinctPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * 修仙四大境界本能客户端输入与轻身手感预测：
 * <ul>
 *   <li>炼气期起：空中二次按下跳跃触发「踏气二段提纵」；</li>
 *   <li>筑基期起：疾跑踏水客户端平滑托浮（与服务端踏水无痕完美同步）；</li>
 *   <li>金丹期起：高空下落按住跳跃键触发「凭虚御风缓降」。</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class CultivationInstinctClient {

    private static boolean prevJumpPressed = false;
    private static boolean airJumpAvailable = true;
    private static int airborneTicks = 0;
    private static boolean glidingSent = false;

    private CultivationInstinctClient() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(CultivationInstinctClient::onClientTick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            prevJumpPressed = false;
            airJumpAvailable = true;
            airborneTicks = 0;
            glidingSent = false;
        });
    }

    private static void onClientTick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || client.isPaused() || player.isSpectator()) {
            prevJumpPressed = false;
            return;
        }

        boolean jumpPressed = client.currentScreen == null && client.options.jumpKey.isPressed();
        boolean jumpJustPressed = jumpPressed && !prevJumpPressed;
        prevJumpPressed = jumpPressed;

        CultivationStage stage = CultivationData.stage(player);
        boolean onGroundOrWater = player.isOnGround() || player.isTouchingWater() || player.isClimbing();
        if (onGroundOrWater) {
            airJumpAvailable = true;
            airborneTicks = 0;
        } else {
            airborneTicks++;
        }

        boolean flying = player.getAbilities().flying || SwordFlightManager.isClientFlying(player.getId());

        // 1. 炼气期起：空中二段提纵
        if (jumpJustPressed
                && airJumpAvailable
                && airborneTicks >= 2
                && !onGroundOrWater
                && !flying
                && !player.hasVehicle()
                && stage.ordinal() >= CultivationStage.QI_REFINING.ordinal()
                && (player.isCreative() || CultivationData.qi(player) >= 3.0)) {
            airJumpAvailable = false;
            Vec3d vel = player.getVelocity();
            Vec3d look = player.getRotationVec(1.0F);
            player.setVelocity(vel.x + look.x * 0.14, 0.56, vel.z + look.z * 0.14);
            if (ClientPlayNetworking.canSend(CultivationInstinctPayload.ID)) {
                ClientPlayNetworking.send(new CultivationInstinctPayload(CultivationInstinctPayload.ACTION_AIR_JUMP));
            }
        }

        // 2. 筑基期起：踏水无痕客户端平滑托浮预测
        if (stage.ordinal() >= CultivationStage.FOUNDATION_ESTABLISHMENT.ordinal()
                && player.isSprinting()
                && !player.isSneaking()
                && !flying
                && !player.hasVehicle()
                && (player.isCreative() || CultivationData.qi(player) > 2.0)
                && !player.isSubmergedIn(FluidTags.WATER)) {
            BlockPos feetPos = player.getBlockPos();
            BlockPos belowPos = BlockPos.ofFloored(player.getX(), player.getY() - 0.15, player.getZ());
            FluidState atFeet = client.world.getFluidState(feetPos);
            FluidState below = client.world.getFluidState(belowPos);
            if (atFeet.isIn(FluidTags.WATER) || below.isIn(FluidTags.WATER)) {
                Vec3d vel = player.getVelocity();
                if (vel.y < 0.02) {
                    player.setVelocity(vel.x, 0.02, vel.z);
                }
            }
        }

        // 3. 金丹期起：凭虚御风缓降
        boolean shouldGlide = jumpPressed
                && !onGroundOrWater
                && !flying
                && !player.hasVehicle()
                && airborneTicks >= 4
                && player.getVelocity().y < -0.18
                && stage.ordinal() >= CultivationStage.GOLDEN_CORE.ordinal()
                && (player.isCreative() || CultivationData.qi(player) >= 0.5);

        if (shouldGlide) {
            Vec3d vel = player.getVelocity();
            player.setVelocity(vel.x, -0.18, vel.z);
        }

        if (shouldGlide != glidingSent) {
            glidingSent = shouldGlide;
            if (ClientPlayNetworking.canSend(CultivationInstinctPayload.ID)) {
                ClientPlayNetworking.send(new CultivationInstinctPayload(
                        shouldGlide ? CultivationInstinctPayload.ACTION_GLIDE_START : CultivationInstinctPayload.ACTION_GLIDE_STOP));
            }
        }
    }
}
