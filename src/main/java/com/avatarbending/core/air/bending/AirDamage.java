package com.avatarbending.core.air.bending;

import com.avatarbending.AvatarBending;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * Air bending damage (ruling R4B-AIRDAMAGE; mirrors core/fire/FireDamage, Plan 1D Amendment 1).
 * Type {@code avatarbending:air_bending}: not fire, not a projectile tag. Always pass the bender as
 * the causing entity: kill credit, aggro, the death message and Plan 4A's kill attachment all read it.
 */
public final class AirDamage {
    public static final ResourceKey<DamageType> AIR_BENDING = ResourceKey.create(
            Registries.DAMAGE_TYPE, new ResourceLocation(AvatarBending.MODID, "air_bending"));

    /**
     * Aircupressure's bullets (review M2): same look and death message, but tagged
     * {@code minecraft:bypasses_cooldown}, so every bullet of a burst lands without anyone writing to
     * the target's hurt cooldown by hand.
     */
    public static final ResourceKey<DamageType> AIR_BULLET = ResourceKey.create(
            Registries.DAMAGE_TYPE, new ResourceLocation(AvatarBending.MODID, "air_bending_bullet"));

    private AirDamage() {}

    public static DamageSource bulletSource(ServerLevel level, @Nullable Entity direct, @Nullable Entity causing) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(AIR_BULLET), direct, causing);
    }

    public static DamageSource source(ServerLevel level, @Nullable Entity direct, @Nullable Entity causing) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(AIR_BENDING), direct, causing);
    }

    public static DamageSource source(ServerPlayer caster) { return source(caster.serverLevel(), caster, caster); }
}
