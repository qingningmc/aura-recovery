package com.qingning.aura_recovery.particle;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.Aura_Recovery;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.particle.ParticleType;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModParticles {

    private ModParticles() {
    }

    public static final ParticleType<SpiritAuraParticleEffect> SPIRIT_AURA = Registry.register(
            Registries.PARTICLE_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "spirit_aura"),
            new ParticleType<SpiritAuraParticleEffect>(false) {
                @Override
                public MapCodec<SpiritAuraParticleEffect> getCodec() {
                    return SpiritAuraParticleEffect.CODEC;
                }

                @Override
                public PacketCodec<? super RegistryByteBuf, SpiritAuraParticleEffect> getPacketCodec() {
                    return SpiritAuraParticleEffect.PACKET_CODEC;
                }
            });

    /** 青莲剑气刃光粒子（月牙剑弧）。 */
    public static final SimpleParticleType SWORD_SLASH = Registry.register(
            Registries.PARTICLE_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "sword_slash"),
            FabricParticleTypes.simple(false));

    /** 玄功震地 / 周天破境扩散波纹光环粒子。 */
    public static final SimpleParticleType SHOCKWAVE_RING = Registry.register(
            Registries.PARTICLE_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "shockwave_ring"),
            FabricParticleTypes.simple(false));

    /** 1. 水墨云烟雾缕（吐纳、轻身提纵、踏空云气、水/风系与丹炉仙雾）。 */
    public static final ParticleType<TintedVfxParticleEffect> INK_WISP = registerTinted("ink_wisp");

    /** 2. 流火火星（火系、锻打、刀气、炸炉、雷火超载）。 */
    public static final ParticleType<TintedVfxParticleEffect> EMBER_SPARK = registerTinted("ember_spark");

    /** 3. 六角晶莹霜花（冰系、寒渊、极寒碎冰爆裂）。 */
    public static final ParticleType<TintedVfxParticleEffect> FROST_FLAKE = registerTinted("frost_flake");

    /** 4. 飘旋莲瓣/灵叶（木系、青莲剑诀、桃源与古琴雅乐）。 */
    public static final ParticleType<TintedVfxParticleEffect> PETAL_LEAF = registerTinted("petal_leaf");

    /** 5. 古篆道纹字符（古碑悟道、破境、画符、神魂）。 */
    public static final ParticleType<TintedVfxParticleEffect> RUNE_GLYPH = registerTinted("rune_glyph");

    /** 6. 十字寒芒闪光（拔剑术出鞘、[B] 键精准弹反火花、剑鸣）。 */
    public static final ParticleType<TintedVfxParticleEffect> SWORD_GLINT = registerTinted("sword_glint");

    private static ParticleType<TintedVfxParticleEffect> registerTinted(String path) {
        return Registry.register(
                Registries.PARTICLE_TYPE,
                Identifier.of(Aura_Recovery.MOD_ID, path),
                new ParticleType<TintedVfxParticleEffect>(false) {
                    @Override
                    public MapCodec<TintedVfxParticleEffect> getCodec() {
                        return TintedVfxParticleEffect.createCodec(this);
                    }

                    @Override
                    public PacketCodec<? super RegistryByteBuf, TintedVfxParticleEffect> getPacketCodec() {
                        return TintedVfxParticleEffect.createPacketCodec(this);
                    }
                });
    }

    public static TintedVfxParticleEffect inkWisp(int rgb, float scale) {
        return new TintedVfxParticleEffect(INK_WISP, rgb & 0xFFFFFF, scale);
    }

    public static TintedVfxParticleEffect inkWisp(int rgb) {
        return inkWisp(rgb, 1.0F);
    }

    public static TintedVfxParticleEffect emberSpark(int rgb, float scale) {
        return new TintedVfxParticleEffect(EMBER_SPARK, rgb & 0xFFFFFF, scale);
    }

    public static TintedVfxParticleEffect emberSpark(int rgb) {
        return emberSpark(rgb, 1.0F);
    }

    public static TintedVfxParticleEffect frostFlake(int rgb, float scale) {
        return new TintedVfxParticleEffect(FROST_FLAKE, rgb & 0xFFFFFF, scale);
    }

    public static TintedVfxParticleEffect frostFlake(int rgb) {
        return frostFlake(rgb, 1.0F);
    }

    public static TintedVfxParticleEffect petalLeaf(int rgb, float scale) {
        return new TintedVfxParticleEffect(PETAL_LEAF, rgb & 0xFFFFFF, scale);
    }

    public static TintedVfxParticleEffect petalLeaf(int rgb) {
        return petalLeaf(rgb, 1.0F);
    }

    public static TintedVfxParticleEffect runeGlyph(int rgb, float scale) {
        return new TintedVfxParticleEffect(RUNE_GLYPH, rgb & 0xFFFFFF, scale);
    }

    public static TintedVfxParticleEffect runeGlyph(int rgb) {
        return runeGlyph(rgb, 1.0F);
    }

    public static TintedVfxParticleEffect swordGlint(int rgb, float scale) {
        return new TintedVfxParticleEffect(SWORD_GLINT, rgb & 0xFFFFFF, scale);
    }

    public static TintedVfxParticleEffect swordGlint(int rgb) {
        return swordGlint(rgb, 1.0F);
    }

    public static void register() {
    }
}
