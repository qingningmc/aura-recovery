package com.qingning.aura_recovery.sword;

import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.particle.ModParticles;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 剑修核心战斗与心境系统：
 * <ul>
 *   <li>草木皆剑：任意原版剑类与本命飞剑均可积累剑势、触发剑心加成与拔剑术；</li>
 *   <li>养剑 + 拔剑术：随身携剑但不握在主手时自动养剑，出鞘首击爆发拔剑弧斩；</li>
 *   <li>剑鸣：临近强敌或古剑碑时佩剑自鸣，瞬增剑势；</li>
 *   <li>剑心抗性：剑心通明以上自动净化失明/黑暗/反胃/虚弱等精神负面状态；</li>
 *   <li>剑意解放 & 万剑归宗：剑势蓄满 100 时按主动功法键（G）解放剑意，剑心无垢时并起万剑归宗！</li>
 * </ul>
 */
public final class SwordManager {

    private static final ThreadLocal<Boolean> IN_BONUS_DAMAGE = ThreadLocal.withInitial(() -> false);
    private static final Map<UUID, Long> LAST_COMBAT_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_RESONANCE_TICK = new ConcurrentHashMap<>();
    private static final List<MyriadVolley> ACTIVE_VOLLEYS = new ArrayList<>();

    private SwordManager() {
    }

    public static void clear() {
        LAST_COMBAT_TICK.clear();
        LAST_RESONANCE_TICK.clear();
        ACTIVE_VOLLEYS.clear();
    }

    /** 判断某物品是否属于「剑」（本命飞剑或任意原版剑类，贯彻草木皆剑理念）。 */
    public static boolean isSword(ItemStack stack) {
        return !stack.isEmpty() && (stack.isOf(ModItems.FLYING_SWORD) || stack.isIn(ItemTags.SWORDS));
    }

    /** 检查玩家身上（副手或背包）是否携带有剑。 */
    public static boolean hasSwordInInventory(PlayerEntity player) {
        if (isSword(player.getOffHandStack())) {
            return true;
        }
        for (int i = 0; i < player.getInventory().size(); i++) {
            if (isSword(player.getInventory().getStack(i))) {
                return true;
            }
        }
        return false;
    }

    public static void tick(MinecraftServer server) {
        long now = server.getTicks();
        tickMyriadVolleys(server);

        if (now % 20 != 0) {
            return;
        }

        boolean checkResonance = (now % 40 == 0);
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (!player.isAlive()) {
                continue;
            }
            boolean holdingSword = isSword(player.getMainHandStack());
            boolean hasSword = holdingSword || hasSwordInInventory(player);

            // 1. 养剑机制：剑在鞘中（背包/副手，未握主手）时每秒 +4 养剑值
            int curNurture = SwordData.nurture(player);
            if (!holdingSword && hasSword) {
                if (curNurture < 100) {
                    int next = Math.min(100, curNurture + 4);
                    SwordData.setNurture(player, next);
                    if (next == 100) {
                        player.getEntityWorld().playSound(null, player.getBlockPos(),
                                SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.55F, 1.45F);
                        player.sendMessage(Text.translatable("sword.aura_recovery.nurture_ready").withColor(0xFF8EF4E6), true);
                    }
                }
            } else if (!hasSword && curNurture > 0) {
                SwordData.setNurture(player, Math.max(0, curNurture - 6));
            }

            // 2. 剑势脱战衰减（脱战 6 秒后每秒 -6）
            int curMomentum = SwordData.momentum(player);
            if (curMomentum > 0) {
                long lastHit = LAST_COMBAT_TICK.getOrDefault(player.getUuid(), 0L);
                if (now - lastHit > 120L) {
                    SwordData.setMomentum(player, Math.max(0, curMomentum - 6));
                }
            }

            // 3. 剑心精神抗性
            SwordHeartRealm realm = SwordData.realm(player);
            if (realm.ordinal() >= SwordHeartRealm.FORMED.ordinal()) {
                player.removeStatusEffect(StatusEffects.BLINDNESS);
                player.removeStatusEffect(StatusEffects.DARKNESS);
                player.removeStatusEffect(StatusEffects.NAUSEA);
            }
            if (realm.ordinal() >= SwordHeartRealm.LUCID.ordinal()) {
                player.removeStatusEffect(StatusEffects.WEAKNESS);
            }

            // 4. 剑鸣感应（临近强敌或古剑碑，25 秒冷却）
            if (checkResonance && hasSword) {
                long lastRes = LAST_RESONANCE_TICK.getOrDefault(player.getUuid(), -1000L);
                if (now - lastRes >= 500L && isResonanceTriggered(player)) {
                    LAST_RESONANCE_TICK.put(player.getUuid(), now);
                    LAST_COMBAT_TICK.put(player.getUuid(), now);
                    int nextMom = Math.min(100, SwordData.momentum(player) + 20);
                    SwordData.setMomentum(player, nextMom);
                    ServerWorld sw = player.getEntityWorld();
                    sw.playSound(null, player.getBlockPos(),
                            SoundEvents.BLOCK_BELL_RESONATE, SoundCategory.PLAYERS, 0.55F, 1.55F);
                    sw.spawnParticles(ModParticles.swordGlint(SwordData.intent(player).rgb(), 1.3F),
                            player.getX(), player.getY() + 1.15, player.getZ(), 3, 0.35, 0.25, 0.35, 0.02);
                    sw.spawnParticles(ModParticles.runeGlyph(SwordData.intent(player).rgb(), 1.0F),
                            player.getX(), player.getY() + 1.3, player.getZ(), 4, 0.45, 0.35, 0.45, 0.02);
                    player.sendMessage(Text.translatable("sword.aura_recovery.resonance", nextMom).withColor(0xFF9DE6FF), true);
                }
            }
        }
    }

    private static boolean isResonanceTriggered(ServerPlayerEntity player) {
        ServerWorld sw = player.getEntityWorld();
        Box search = player.getBoundingBox().expand(12.0, 6.0, 12.0);
        for (LivingEntity e : sw.getEntitiesByClass(LivingEntity.class, search,
                ent -> ent != player && ent.isAlive() && ent instanceof HostileEntity && ent.getMaxHealth() >= 40.0F)) {
            return true;
        }
        BlockPos origin = player.getBlockPos();
        for (int dx = -6; dx <= 6; dx += 2) {
            for (int dy = -3; dy <= 3; dy += 2) {
                for (int dz = -6; dz <= 6; dz += 2) {
                    if (sw.getBlockState(origin.add(dx, dy, dz)).isOf(ModBlocks.ANCIENT_SWORD_STELE)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** 玩家持剑命中目标时调用（支持本命飞剑与所有原版剑类）。 */
    public static void onSwordHit(ServerPlayerEntity player, LivingEntity target, ItemStack weapon) {
        if (IN_BONUS_DAMAGE.get() || target == player || !isSword(weapon)) {
            return;
        }
        ServerWorld sw = player.getEntityWorld();
        LAST_COMBAT_TICK.put(player.getUuid(), (long) sw.getServer().getTicks());

        // 1. 剑心感悟积累
        int xpGain = target.getMaxHealth() >= 40.0F ? 8 : (target instanceof HostileEntity ? 3 : 1);
        SwordHeartRealm promoted = SwordData.addSwordHeartXp(player, xpGain);
        if (promoted != null) {
            announceSwordHeartBreakthrough(player, promoted);
        }

        // 2. 剑势积累
        int prevMom = SwordData.momentum(player);
        int nextMom = Math.min(100, prevMom + 14);
        SwordData.setMomentum(player, nextMom);
        if (prevMom < 100 && nextMom == 100) {
            sw.playSound(null, player.getBlockPos(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.75F, 1.5F);
            player.sendMessage(Text.translatable("sword.aura_recovery.momentum_full").withColor(0xFFFFE07A), true);
        }

        SwordIntentStyle style = SwordData.intent(player);
        SwordHeartRealm realm = SwordData.realm(player);

        IN_BONUS_DAMAGE.set(true);
        try {
            // 3. 拔剑术爆发（养剑 >= 40 时出鞘首击触发）
            int nurture = SwordData.nurture(player);
            if (nurture >= 40) {
                SwordData.setNurture(player, 0);
                float drawDmg = 3.0F + nurture * 0.08F;
                target.damage(sw, sw.getDamageSources().magic(), drawDmg);
                Vec3d slashPos = target.getEyePos().subtract(0, 0.3, 0);
                sw.spawnParticles(ModParticles.SWORD_SLASH, slashPos.x, slashPos.y, slashPos.z, 2, 0.25, 0.15, 0.25, 0.0);
                sw.spawnParticles(ModParticles.swordGlint(style.rgb(), 1.65F),
                        slashPos.x, slashPos.y, slashPos.z, 3, 0.20, 0.18, 0.20, 0.02);
                sw.spawnParticles(ModParticles.inkWisp(style.rgb(), 1.05F),
                        target.getX(), target.getY() + 1.0, target.getZ(), 8, 0.35, 0.35, 0.35, 0.04);
                sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, SoundCategory.PLAYERS, 1.0F, 1.35F);
                player.sendMessage(Text.translatable("sword.aura_recovery.sword_draw", Math.round(drawDmg))
                        .withColor(style.accentColor()), true);
            }

            // 4. 剑心加成 & 草木皆剑基础剑气
            if (realm != SwordHeartRealm.NONE) {
                float heartBonus = 1.5F + realm.damageBonus() * 6.0F;
                target.damage(sw, sw.getDamageSources().magic(), heartBonus);
                sw.spawnParticles(new SpiritAuraParticleEffect(style.rgb()),
                        target.getX(), target.getY() + 1.0, target.getZ(), 6, 0.25, 0.3, 0.25, 0.03);
            }
        } finally {
            IN_BONUS_DAMAGE.set(false);
        }
    }

    /**
     * 尝试解放剑意（由主动功法键 G 触发）：
     * 需要手持剑且剑势满 100（创造模式有剑心即可随时测试）。
     */
    public static boolean tryUnleashSwordIntent(ServerPlayerEntity player) {
        if (!isSword(player.getMainHandStack())) {
            return false;
        }
        int momentum = SwordData.momentum(player);
        SwordHeartRealm realm = SwordData.realm(player);
        if (momentum < 100 && !(player.isCreative() && realm != SwordHeartRealm.NONE)) {
            return false;
        }

        SwordData.setMomentum(player, 0);
        ServerWorld sw = player.getEntityWorld();
        SwordIntentStyle style = SwordData.intent(player);

        IN_BONUS_DAMAGE.set(true);
        try {
            switch (style) {
                case SHARP -> castSharpIntent(sw, player, realm);
                case AZURE_LOTUS -> castAzureLotusIntent(sw, player, realm);
                case FROST_THUNDER -> castFrostThunderIntent(sw, player, realm);
                case RIGHTEOUS -> castRighteousIntent(sw, player, realm);
            }
        } finally {
            IN_BONUS_DAMAGE.set(false);
        }

        player.sendMessage(Text.translatable("sword.aura_recovery.unleash",
                Text.translatable(style.translationKey())).withColor(style.accentColor()), true);

        // 剑心无垢：解放剑意时同步开启「万剑归宗」
        if (realm == SwordHeartRealm.IMMACULATE) {
            ACTIVE_VOLLEYS.add(new MyriadVolley(player.getUuid(), 12, 0, style.rgb()));
            player.sendMessage(Text.translatable("sword.aura_recovery.myriad_swords").withColor(0xFFFFE07A), false);
            sw.playSound(null, player.getBlockPos(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 0.65F, 1.35F);
        }
        return true;
    }

    private static void castSharpIntent(ServerWorld sw, ServerPlayerEntity player, SwordHeartRealm realm) {
        Vec3d start = player.getEyePos();
        Vec3d dir = player.getRotationVec(1.0F).normalize();
        double range = 22.0;
        Vec3d end = start.add(dir.multiply(range));
        int rgb = SwordIntentStyle.SHARP.rgb();

        for (int i = 1; i <= 26; i++) {
            Vec3d p = start.lerp(end, i / 26.0);
            sw.spawnParticles(new SpiritAuraParticleEffect(rgb), p.x, p.y, p.z, 3, 0.04, 0.04, 0.04, 0.01);
        }
        Vec3d slash = start.add(dir.multiply(2.2));
        sw.spawnParticles(ModParticles.SWORD_SLASH, slash.x, slash.y, slash.z, 2, 0.1, 0.1, 0.1, 0.0);

        float dmg = 12.0F + realm.ordinal() * 4.0F;
        Box box = player.getBoundingBox().stretch(dir.multiply(range)).expand(1.3);
        for (LivingEntity e : sw.getEntitiesByClass(LivingEntity.class, box, ent -> ent != player && ent.isAlive())) {
            if (e.getBoundingBox().expand(0.6).raycast(start, end).isPresent()) {
                e.damage(sw, sw.getDamageSources().magic(), dmg);
                sw.spawnParticles(new SpiritAuraParticleEffect(rgb), e.getX(), e.getY() + 1.0, e.getZ(), 18, 0.35, 0.4, 0.35, 0.06);
            }
        }
        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.1F, 1.6F);
    }

    private static void castAzureLotusIntent(ServerWorld sw, ServerPlayerEntity player, SwordHeartRealm realm) {
        double radius = 6.2;
        int rgb = SwordIntentStyle.AZURE_LOTUS.rgb();
        Vec3d c = new Vec3d(player.getX(), player.getY() + 0.9, player.getZ());

        for (int ring = 1; ring <= 3; ring++) {
            double r = ring * 1.9;
            for (int i = 0; i < 16; i++) {
                double a = (Math.PI * 2.0 * i) / 16.0;
                double yOff = Math.sin(a * 4.0) * 0.35;
                sw.spawnParticles(ModParticles.petalLeaf(rgb, 1.25F),
                        c.x + Math.cos(a) * r, c.y + yOff, c.z + Math.sin(a) * r,
                        1, 0.06, 0.06, 0.06, 0.02);
            }
        }
        com.qingning.aura_recovery.cultivation.VfxBroadcast.groundBaguaRing(sw, player.getX(), player.getY(), player.getZ(), rgb, 4.8F, 26, -1);
        sw.spawnParticles(ModParticles.SWORD_SLASH, c.x, c.y, c.z, 3, 1.2, 0.2, 1.2, 0.0);

        float dmg = 10.0F + realm.ordinal() * 3.5F;
        Box box = player.getBoundingBox().expand(radius, 2.5, radius);
        for (LivingEntity e : sw.getEntitiesByClass(LivingEntity.class, box, ent -> ent != player && ent.isAlive())) {
            if (e.squaredDistanceTo(player) <= radius * radius) {
                e.damage(sw, sw.getDamageSources().magic(), dmg);
                e.takeKnockback(0.5, player.getX() - e.getX(), player.getZ() - e.getZ());
            }
        }
        player.heal(3.0F + realm.ordinal());
        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.0F, 1.2F);
    }

    private static void castFrostThunderIntent(ServerWorld sw, ServerPlayerEntity player, SwordHeartRealm realm) {
        int rgb = SwordIntentStyle.FROST_THUNDER.rgb();
        Box box = player.getBoundingBox().expand(14.0, 6.0, 14.0);
        List<LivingEntity> targets = sw.getEntitiesByClass(LivingEntity.class, box,
                ent -> ent != player && ent.isAlive() && ent instanceof HostileEntity);
        targets.sort(Comparator.comparingDouble(e -> e.squaredDistanceTo(player)));

        float dmg = 11.0F + realm.ordinal() * 3.5F;
        int limit = Math.min(4, targets.size());
        for (int i = 0; i < limit; i++) {
            LivingEntity e = targets.get(i);
            e.damage(sw, sw.getDamageSources().magic(), dmg);
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 2));
            Vec3d dst = e.getEntityPos().add(0.0, e.getHeight() * 0.55, 0.0);
            com.qingning.aura_recovery.cultivation.VfxBroadcast.lightningArc(sw,
                    dst.add(0.0, 9.0, 0.0), dst, rgb, 0.13F, 12, 2);
            sw.spawnParticles(ModParticles.frostFlake(0x88EEFF, 1.3F), dst.x, dst.y, dst.z, 14, 0.35, 0.45, 0.35, 0.06);
        }
        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 0.55F, 1.45F);
    }

    private static void castRighteousIntent(ServerWorld sw, ServerPlayerEntity player, SwordHeartRealm realm) {
        double radius = 7.5;
        int rgb = SwordIntentStyle.RIGHTEOUS.rgb();
        sw.spawnParticles(ModParticles.SHOCKWAVE_RING, player.getX(), player.getY() + 0.25, player.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        for (int i = 0; i < 32; i++) {
            double a = (Math.PI * 2.0 * i) / 32.0;
            sw.spawnParticles(new SpiritAuraParticleEffect(rgb),
                    player.getX() + Math.cos(a) * radius * 0.7, player.getY() + 0.8, player.getZ() + Math.sin(a) * radius * 0.7,
                    2, 0.1, 0.25, 0.1, 0.02);
        }

        float baseDmg = 9.0F + realm.ordinal() * 3.5F;
        Box box = player.getBoundingBox().expand(radius, 3.0, radius);
        for (LivingEntity e : sw.getEntitiesByClass(LivingEntity.class, box, ent -> ent != player && ent.isAlive())) {
            if (e.squaredDistanceTo(player) > radius * radius) {
                continue;
            }
            boolean undead = e.getType().isIn(EntityTypeTags.UNDEAD);
            e.damage(sw, sw.getDamageSources().magic(), undead ? baseDmg * 1.75F : baseDmg);
            e.takeKnockback(0.9, player.getX() - e.getX(), player.getZ() - e.getZ());
        }
        player.removeStatusEffect(StatusEffects.POISON);
        player.removeStatusEffect(StatusEffects.WITHER);
        player.removeStatusEffect(StatusEffects.WEAKNESS);
        player.removeStatusEffect(StatusEffects.SLOWNESS);
        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLOCK_BELL_USE, SoundCategory.PLAYERS, 1.0F, 1.25F);
    }

    private static void tickMyriadVolleys(MinecraftServer server) {
        if (ACTIVE_VOLLEYS.isEmpty()) {
            return;
        }
        Iterator<MyriadVolley> it = ACTIVE_VOLLEYS.iterator();
        while (it.hasNext()) {
            MyriadVolley v = it.next();
            if (v.cooldown > 0) {
                v.cooldown--;
                continue;
            }
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(v.playerId);
            if (player == null || !player.isAlive() || v.remaining <= 0) {
                it.remove();
                continue;
            }
            v.remaining--;
            v.cooldown = 2; // 每 2 tick 飞出一道剑光，共 12 道
            ServerWorld sw = player.getEntityWorld();

            double angle = (v.remaining * Math.PI * 2.0) / 12.0;
            Vec3d spawn = new Vec3d(
                    player.getX() + Math.cos(angle) * 2.2,
                    player.getY() + 2.2 + (v.remaining % 3) * 0.35,
                    player.getZ() + Math.sin(angle) * 2.2);

            Box search = player.getBoundingBox().expand(16.0, 8.0, 16.0);
            List<LivingEntity> hostiles = sw.getEntitiesByClass(LivingEntity.class, search,
                    ent -> ent != player && ent.isAlive() && ent instanceof HostileEntity);
            LivingEntity target = hostiles.isEmpty() ? null : hostiles.get(v.remaining % hostiles.size());

            Vec3d dest = target != null
                    ? target.getEyePos().subtract(0, 0.3, 0)
                    : player.getEyePos().add(player.getRotationVec(1.0F).multiply(14.0));

            // 升级为半透明立体分化飞剑虚影齐射 + 十字寒芒 + 莲瓣/云烟尾迹
            com.qingning.aura_recovery.cultivation.VfxBroadcast.spellConstruct(
                    sw, com.qingning.aura_recovery.network.SpawnVfxPayload.CONSTRUCT_PHANTOM_SWORD,
                    spawn, dest, v.rgb, 1.15F, 10);
            sw.spawnParticles(ModParticles.swordGlint(v.rgb, 1.25F), spawn.x, spawn.y, spawn.z, 1, 0.05, 0.05, 0.05, 0.01);
            for (int s = 1; s <= 5; s++) {
                Vec3d p = spawn.lerp(dest, s / 6.0);
                sw.spawnParticles(ModParticles.petalLeaf(v.rgb, 0.85F), p.x, p.y, p.z, 1, 0.04, 0.04, 0.04, 0.01);
            }
            if (target != null) {
                IN_BONUS_DAMAGE.set(true);
                try {
                    target.damage(sw, sw.getDamageSources().magic(), 5.5F);
                    sw.spawnParticles(ModParticles.swordGlint(v.rgb, 1.35F), dest.x, dest.y, dest.z, 2, 0.15, 0.15, 0.15, 0.02);
                } finally {
                    IN_BONUS_DAMAGE.set(false);
                }
            }
            sw.playSound(null, spawn.x, spawn.y, spawn.z,
                    SoundEvents.ENTITY_ARROW_SHOOT, SoundCategory.PLAYERS, 0.45F, 1.7F);

            if (v.remaining <= 0) {
                it.remove();
            }
        }
    }

    public static void announceSwordHeartBreakthrough(ServerPlayerEntity player, SwordHeartRealm realm) {
        Text name = Text.translatable(realm.translationKey()).withColor(realm.color());
        com.qingning.aura_recovery.network.XianxiaBannerPayload.send(
                player,
                Text.translatable("sword.aura_recovery.breakthrough.title", name),
                Text.translatable(realm.descKey()),
                realm.color(),
                80
        );
        player.getEntityWorld().playSound(null, player.getBlockPos(),
                SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.9F, 1.35F);
        player.sendMessage(Text.translatable("sword.aura_recovery.breakthrough.chat", name), false);
    }

    private static final class MyriadVolley {
        final UUID playerId;
        int remaining;
        int cooldown;
        final int rgb;

        MyriadVolley(UUID playerId, int remaining, int cooldown, int rgb) {
            this.playerId = playerId;
            this.remaining = remaining;
            this.cooldown = cooldown;
            this.rgb = rgb;
        }
    }
}
