package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import net.minecraft.core.Holder;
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
 * Earthbending damage (ruling R-B pattern, Plan 1D's {@code FireDamage}). Blunt earth blows use
 * {@code avatarbending:earth_bending} (no vanilla tag); a construct striking in flight uses
 * {@code avatarbending:earth_bending_projectile}, which is in {@code minecraft:is_projectile}, so
 * Projectile Protection and projectile rules apply to a thrown rock exactly as to an arrow.
 * Neither is fire. Always pass the bender as the causing entity so kill credit, aggro and the
 * death message name them.
 */
public final class EarthDamage {
    public static final ResourceKey<DamageType> EARTH_BENDING = ResourceKey.create(
            Registries.DAMAGE_TYPE, new ResourceLocation(AvatarBending.MODID, "earth_bending"));
    public static final ResourceKey<DamageType> EARTH_BENDING_PROJECTILE = ResourceKey.create(
            Registries.DAMAGE_TYPE, new ResourceLocation(AvatarBending.MODID, "earth_bending_projectile"));

    private EarthDamage() {}

    public static DamageSource source(ServerLevel level, @Nullable Entity direct, @Nullable Entity causing) {
        return new DamageSource(holder(level, EARTH_BENDING), direct, causing);
    }

    public static DamageSource source(ServerPlayer caster) {
        return source(caster.serverLevel(), caster, caster);
    }

    public static DamageSource projectile(ServerLevel level, Entity construct, @Nullable Entity owner) {
        return new DamageSource(holder(level, EARTH_BENDING_PROJECTILE), construct, owner);
    }

    private static Holder<DamageType> holder(ServerLevel level, ResourceKey<DamageType> key) {
        return level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key);
    }
}
