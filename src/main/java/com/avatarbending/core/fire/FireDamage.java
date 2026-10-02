package com.avatarbending.core.fire;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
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
 * The one damage helper every fire-bending ability uses (Plan 1D Amendment 1, ruling R-B).
 *
 * <p>Fire bending damage is the data-driven damage type {@code avatarbending:fire_bending}
 * ({@code data/avatarbending/damage_type/fire_bending.json}), which is added to the vanilla
 * {@code minecraft:is_fire} damage-type tag. Being in {@code is_fire} is what makes bending fire
 * behave like fire everywhere vanilla asks "is this fire?": Fire Resistance negates it,
 * fire-immune mobs (blazes, magma cubes, wither skeletons, the Wither, striders) ignore it, and
 * Fire Protection mitigates it (on top of plain Protection, as for any fire).
 * Never deal fire bending damage through {@code damageSources().playerAttack(...)}: that type is
 * not in {@code is_fire}, so it would hurt a blaze and ignore Fire Resistance.
 *
 * <p>Death messages use the vanilla key convention for the type's {@code message_id}
 * ({@code avatarbending.fire_bending}): {@code death.attack.avatarbending.fire_bending}
 * (victim, bender), {@code .item} (victim, bender, the bender's renamed held item) and
 * {@code .player} (victim, kill-credit entity - only reached when a source carries no entity at
 * all). Always pass the bending player as the causing entity so kill credit, mob aggro and the
 * death message name them.
 *
 * <p>Damage scaling: every ability's base damage goes through {@link #scale} exactly once, which
 * applies the fire passives - proper form (planted vs sprinting), blue fire (opt-in Master) and solar
 * attunement (sun height, zero during a solar eclipse). The arithmetic is the pure
 * {@link FireScaling}; this class only reads the player and the level.
 */
public final class FireDamage {

    /** Registry key of the {@code avatarbending:fire_bending} damage type. */
    public static final ResourceKey<DamageType> FIRE_BENDING = ResourceKey.create(
            Registries.DAMAGE_TYPE, new ResourceLocation(AvatarBending.MODID, "fire_bending"));

    private FireDamage() {}

    /**
     * A fire bending damage source.
     *
     * @param level   the server level whose (datapack-loaded) damage-type registry resolves the type
     * @param direct  the entity that physically delivered the fire (the bender for a direct blast,
     *                or a fire construct/projectile entity), or {@code null}
     * @param causing the bender responsible, or {@code null}; pass the bender whenever one exists
     *                so kill credit, aggro and the death message name them
     */
    public static DamageSource source(ServerLevel level, @Nullable Entity direct,
                                      @Nullable Entity causing) {
        return new DamageSource(
                level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(FIRE_BENDING),
                direct, causing);
    }

    /**
     * Applies fire's passives to {@code baseDamage}: proper form (a planted stance - on the ground,
     * not sprinting - hits harder than mid-sprint), blue fire (only a MASTER who opted in, see
     * {@link FirePassives#usesBlueFire}) and solar attunement (scales with sun height; zero during a
     * solar eclipse). Call once per hit, on the base damage.
     */
    public static float scale(ServerPlayer player, BenderState state, float baseDamage) {
        return scale(player, FirePassives.usesBlueFire(state), baseDamage);
    }

    /** As {@link #scale(ServerPlayer, BenderState, float)} with the blue-fire decision already made. */
    public static float scale(ServerPlayer player, boolean blueFire, float baseDamage) {
        ServerLevel level = player.serverLevel();
        boolean planted = player.onGround() && !player.isSprinting();
        return FireScaling.scale(baseDamage, planted, blueFire,
                FireChiSampler.sunHeight(level), FireChiSampler.isEclipseNow(level));
    }

    /** A fire bending damage source dealt directly by {@code caster} (direct = causing = caster). */
    public static DamageSource source(ServerPlayer caster) {
        return source(caster.serverLevel(), caster, caster);
    }
}
