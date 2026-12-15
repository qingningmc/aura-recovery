package com.qingning.aura_recovery.item.custom;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.Structure;

/**
 * 寻脉罗盘：观气寻龙、定位最近的「九锁封脉古洞」，并释放青金寻脉灵光指引方向。
 */
public class VeinCompassItem extends Item {

    public static final TagKey<Structure> SEALED_VEIN_TAG = TagKey.of(
            RegistryKeys.STRUCTURE,
            Identifier.of(Aura_Recovery.MOD_ID, "sealed_vein_chamber"));

    private static final int COOLDOWN_TICKS = 60; // 3 秒

    public VeinCompassItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        if (!(world instanceof ServerWorld sw) || !(user instanceof ServerPlayerEntity sp)) {
            return ActionResult.PASS;
        }
        if (!sw.getRegistryKey().equals(World.OVERWORLD)) {
            sp.sendMessage(Text.translatable("item.aura_recovery.vein_compass.wrong_dim").withColor(0xFFE08B8B), true);
            return ActionResult.FAIL;
        }

        sp.getItemCooldownManager().set(sp.getStackInHand(hand), COOLDOWN_TICKS);

        BlockPos found = sw.locateStructure(SEALED_VEIN_TAG, sp.getBlockPos(), 100, false);
        if (found == null) {
            sp.sendMessage(Text.translatable("item.aura_recovery.vein_compass.not_found").withColor(0xFFB8C4CC), false);
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, SoundCategory.PLAYERS, 0.5F, 0.65F);
            return ActionResult.SUCCESS;
        }

        double dx = found.getX() + 0.5 - sp.getX();
        double dz = found.getZ() + 0.5 - sp.getZ();
        double horizDist = Math.hypot(dx, dz);
        String dirKey = compassDirectionKey(dx, dz);

        sp.sendMessage(Text.translatable(
                "item.aura_recovery.vein_compass.found",
                Text.translatable(dirKey),
                Math.round(horizDist)
        ).withColor(0xFF7BF2DE), false);

        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.85F, 1.15F);

        // 射出一道指向目标方位的青金寻脉灵光粒子流
        Vec3d dir = new Vec3d(dx, 0.0, dz).normalize();
        Vec3d start = sp.getEyePos().add(0.0, -0.25, 0.0);
        SpiritAuraParticleEffect goldFx = new SpiritAuraParticleEffect(SpiritElement.GOLD.color());
        SpiritAuraParticleEffect jadeFx = new SpiritAuraParticleEffect(0x7BF2DE);
        for (int i = 1; i <= 16; i++) {
            double step = i * 0.55;
            double lift = Math.sin(i * 0.22) * 0.35 + 0.15;
            Vec3d p = start.add(dir.multiply(step)).add(0.0, lift, 0.0);
            sw.spawnParticles(i % 2 == 0 ? goldFx : jadeFx, p.x, p.y, p.z, 1, 0.04, 0.04, 0.04, 0.005);
        }
        return ActionResult.SUCCESS;
    }

    private static String compassDirectionKey(double dx, double dz) {
        double angle = Math.toDegrees(Math.atan2(dz, dx)); // 0=东, 90=南, -90=北, +-180=西
        if (angle >= -22.5 && angle < 22.5) return "compass.aura_recovery.dir.east";
        if (angle >= 22.5 && angle < 67.5) return "compass.aura_recovery.dir.southeast";
        if (angle >= 67.5 && angle < 112.5) return "compass.aura_recovery.dir.south";
        if (angle >= 112.5 && angle < 157.5) return "compass.aura_recovery.dir.southwest";
        if (angle >= 157.5 || angle < -157.5) return "compass.aura_recovery.dir.west";
        if (angle >= -157.5 && angle < -112.5) return "compass.aura_recovery.dir.northwest";
        if (angle >= -112.5 && angle < -67.5) return "compass.aura_recovery.dir.north";
        return "compass.aura_recovery.dir.northeast";
    }
}
