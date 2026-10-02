package com.avatarbending.core.water;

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
 * The one damage helper every waterbending ability and construct uses — the water counterpart of
 * Plan 1D's {@code FireDamage} (Amendment 1, ruling R-B), built the same way.
 *
 * <p>{@code avatarbending:water_bending} ({@code data/avatarbending/damage_type/water_bending.json})
 * deliberately joins no vanilla damage-type tag (ruling R-D4): not {@code is_drowning} (the
 * drowningDamage game rule would switch water combat off), not {@code is_freezing} (the
 * freezeDamage game rule, x5 against blazes), not {@code is_projectile}, not {@code is_fire}.
 * Ice constructs use the same type: a flung ice slug is kinetic force, and Ice Breath's cold is
 * applied as real freeze ticks rather than as a damage type.
 *
 * <p>Death messages: {@code death.attack.avatarbending.water_bending} (+ {@code .player},
 * {@code .item}) — same key semantics 1D's F1 report verified for {@code fire_bending}. Always
 * pass the bender as the causing entity.
 */
public final class WaterDamage {
    public static final ResourceKey<DamageType> WATER_BENDING = ResourceKey.create(
            Registries.DAMAGE_TYPE, new ResourceLocation(AvatarBending.MODID, "water_bending"));

    private WaterDamage() {}

    /**
     * @param direct  the entity that physically struck (a construct, or the bender for a melee lash)
     * @param causing the bender responsible — pass it whenever one exists
     */
    public static DamageSource source(ServerLevel level, @Nullable Entity direct, @Nullable Entity causing) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(WATER_BENDING), direct, causing);
    }

    /** Dealt directly by {@code caster} (direct = causing = caster). */
    public static DamageSource source(ServerPlayer caster) {
        return source(caster.serverLevel(), caster, caster);
    }
}
