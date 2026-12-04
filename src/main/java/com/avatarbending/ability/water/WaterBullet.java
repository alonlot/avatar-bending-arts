package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.BigWaterRules;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.core.water.WaterBulletRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct.Kind;
import com.avatarbending.entity.water.WaterWardConstruct;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * #2 Water Bullet (Novice). Canon: <i>water bullet</i>; <i>water blast</i>; <i>snowball</i>;
 * <i>ice projectiles</i>.
 * <ul>
 *   <li>L: compress the held mass (#1's) and drive it out - or, with nothing held, draw one real
 *       source block and drive that; a bigger held mass is a bigger, harder bullet. Hold L: a
 *       scaled-up, wave-like water blast with knockback that drenches every creature around the
 *       one it hits and splashes the world wider.</li>
 *   <li>R: throw it frozen - the mass leaves as a solid ice slug that shatters brittle blocks
 *       (the {@code water_shatterable} tag) and leaves ice on the struck face. A held mass that is
 *       already ice is thrown as the slug by L too (Pakku: freeze, then throw).</li>
 *   <li>shift: snowball - snow biomes only (the cast gate); cheap, low damage, chills the target.</li>
 * </ul>
 * Animation (spec): <b>Grasp Sparrow's Tail, Push (Lan Ch'iao Wei, An)</b> - weight rocks back onto
 * the rear leg while both palms draw in and down past the ribs, then the rear leg drives the hips
 * forward and both palms press out at chest height; the water goes where the palms go. Hama's water
 * bullet at Katara; Sangok's snowball. Keyed from the scroll WS-8 fig 21 -> 22 (R-T1-9), clips in
 * {@link WaterAnimations}.
 */
public final class WaterBullet extends WaterAbility {
    public static final Spec DRIVE = new Spec("water_bullet", AbilityVariant.PRIMARY, 8f, 16, WaterPhase.LIQUID);
    public static final Spec FROZEN = new Spec("water_bullet_frozen", AbilityVariant.MODIFIER, 10f, 20, WaterPhase.ICE);
    public static final Spec SNOWBALL = new Spec("water_bullet_snowball", AbilityVariant.SHIFT, 2f, 8, WaterPhase.ICE);
    static final String FAMILY = "water_bullet";
    private static final ResourceLocation DRIVE_ID = new ResourceLocation(WaterAbilityIds.id(DRIVE.name()));

    public WaterBullet(Spec spec) { super(spec); }

    /**
     * The family's three registered instances (L, R, shift), root first. Named {@code variants()}
     * because {@code family()} is {@code Ability}'s instance method (the family root id).
     */
    public static List<WaterAbility> variants() {
        return List.of(new WaterBullet(DRIVE), new WaterBullet(FROZEN), new WaterBullet(SNOWBALL));
    }

    /** Only L reads the hold (the blast); R and shift are presses. */
    @Override
    public boolean usesCharge() { return variant() == AbilityVariant.PRIMARY; }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "windup", 0.7f);
        if (variant() == AbilityVariant.MODIFIER) {
            WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_FREEZE, 0.8f); // spec 7: every R press
        }
        // Where the water comes from (not for the snowball, a held mass or a spent ring): the draw runs through the
        // windup and reaches the hands on the strike beat. The charged blast next to a lake draws from it as well.
        if (variant() != AbilityVariant.SHIFT && WaterConstructs.heldMass(player) == null
                && !WaterRings.isFiringPlatform(player, "water_bullet", 0f) && !WaterSourceDraw.takeHeldDrawn(this, player)) {
            WaterSourceDraw.playFor(this, player);
        }
        // The palms draw in and press out: the shot leaves on the clip's strike beat, not at the key
        // press (ruling T9-5 applied to the bullet).
        WaterStrikes.onStrike(player, id(), () -> shoot(ctx, power), refundOnDrop(ctx));
    }

    private void shoot(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterBulletRules.Input input = switch (variant()) {
            case PRIMARY -> WaterBulletRules.Input.L;
            case MODIFIER -> WaterBulletRules.Input.R;
            case SHIFT -> WaterBulletRules.Input.SHIFT;
        };
        WaterMassConstruct held = input == WaterBulletRules.Input.SHIFT ? null : WaterConstructs.heldMass(player);
        WaterBulletRules.Shot shot = WaterBulletRules.shotFor(input, held != null && held.phase() == WaterPhase.ICE,
                held(ctx));

        float heldSize = Float.NaN;
        WaterMassReturn.Taken taken = null;
        Vec3 hands = WaterProjectileConstruct.muzzle(player, player.getLookAngle());
        if (shot != WaterBulletRules.Shot.SNOWBALL) {
            if (held != null) {
                heldSize = held.size();
                taken = WaterMassReturn.take(held); // compressed into the shot; it coils back after the strike
            } else if (!spendRing(player)) { // #12: a ring of water is a firing platform - no source drawn
                BlockPos source = WaterSources.nearestDrawable(player, WaterSources.DRAW_RADIUS);
                if (source != null) { // the ribbon from it was drawn during the windup (WaterSourceDraw)
                    WaterWorldEdit.drawSource(level, player, source, StreamTheWater.faceToward(player, source),
                            WaterWorldEdit.budget(1));
                }
            }
        }
        float size = WaterBulletRules.size(shot, heldSize, power.scale());
        WaterPhase phase = shot.ice() ? WaterPhase.ICE : WaterPhase.LIQUID;
        // Round-2 items 02 / 15: the charged blast next to a LARGE source is a foam-crested ground wave that climbs
        // steps (it replaces the torrent there; a torrent is kept everywhere else).
        WaterProjectileConstruct p = shot == WaterBulletRules.Shot.BLAST && phase == WaterPhase.LIQUID
                && WaterSources.isLargeSource(level, player.blockPosition())
                ? fireGroundWave(player, ctx.abilityId(), WaterCast.aim(player, power.spreadDegrees()), size,
                        power.damage(Kind.GROUND_WAVE.baseDamage()) * WaterBulletRules.massFactor(size))
                : fire(player, ctx.abilityId(), kindOf(shot), phase, size, power);
        // (the ground wave is its own body: no muzzle ribbon left hanging at the hands)
        if (p.kind() != Kind.GROUND_WAVE) ctx.vfx().play(WaterProjectileVfx.muzzle(hands, p.velocity(), phase, size));
        // Fight feel 2.2: a plain bullet takes the held mass and the water coils back to the hands after the
        // strike. Not when it left as ice (slug, frozen) or was spent in the big blast / ground wave.
        boolean spent = shot == WaterBulletRules.Shot.BLAST || shot.ice() || p.kind() == Kind.GROUND_WAVE;
        WaterMassReturn.afterProjectile(ctx, player, p, taken, spent, ctx.abilityId());
    }

    /**
     * Sends a ground wave from the bender's feet along {@code aim} flattened to the floor: {@code size} sets its width
     * ({@link BigWaterRules#waveWidth}), {@code damage} 0 makes it a harmless flood that only shoves. Used by the big-source
     * blast and by the water curtain's crash.
     */
    public static WaterProjectileConstruct fireGroundWave(ServerPlayer player, ResourceLocation abilityId, Vec3 aim,
                                                          float size, float damage) {
        ServerLevel level = player.serverLevel();
        Vec3 flat = new Vec3(aim.x, 0, aim.z);
        Vec3 dir = flat.lengthSqr() < 1e-9 ? Vec3.directionFromRotation(0, player.getYRot()) : flat.normalize();
        return fireGroundWave(player, abilityId, player.position().add(dir.scale(1.4)), dir, size, damage);
    }

    /** {@link #fireGroundWave(ServerPlayer, ResourceLocation, Vec3, float, float)} from an explicit foot point. */
    public static WaterProjectileConstruct fireGroundWave(ServerPlayer player, ResourceLocation abilityId, Vec3 from,
                                                          Vec3 dir, float size, float damage) {
        ServerLevel level = player.serverLevel();
        WaterProjectileConstruct p = WaterConstruct.spawnFor(level, WaterEntities.WATER_PROJECTILE.get(), player,
                abilityId, from, WaterProjectileConstruct.LIFE_TICKS, WaterPhase.LIQUID, size);
        p.launch(Kind.GROUND_WAVE, dir, damage);
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "release", 1f);
        return p;
    }

    /** Water Rings (#12) "a firing platform": the bullet spends one of the bender's rings as its water. */
    private static boolean spendRing(ServerPlayer player) {
        for (WaterWardConstruct ring : WaterConstructs.ownedBy(player, WaterWardConstruct.class)) {
            if (ring.kind() == WaterWardConstruct.Kind.RINGS && ring.spendRing()) return true;
        }
        return false;
    }

    static Kind kindOf(WaterBulletRules.Shot shot) {
        return switch (shot) {
            case BULLET -> Kind.BULLET;
            case BLAST -> Kind.BLAST;
            case ICE_SLUG -> Kind.ICE_SLUG;
            case SNOWBALL -> Kind.SNOWBALL;
        };
    }

    /** {@link #fire(ServerPlayer, ResourceLocation, Kind, WaterPhase, float, WaterCast.Power)} as Water Bullet's own shot. */
    public static WaterProjectileConstruct fire(ServerPlayer player, Kind kind, WaterPhase phase, float size,
                                                WaterCast.Power power) {
        return fire(player, DRIVE_ID, kind, phase, size, power);
    }

    /**
     * Spawns and launches one projectile from the bender's hands along their (emotion-jittered)
     * aim: guarded muzzle, damage {@code power.damage(kind.baseDamage())} times the mass factor of
     * its size, the release beat of the casting family. Ice spears (#7) and other families throw
     * through here with their own ability id.
     */
    public static WaterProjectileConstruct fire(ServerPlayer player, ResourceLocation abilityId, Kind kind,
                                                WaterPhase phase, float size, WaterCast.Power power) {
        ServerLevel level = player.serverLevel();
        Vec3 dir = WaterCast.aim(player, power.spreadDegrees());
        WaterProjectileConstruct p = WaterConstruct.spawnFor(level, WaterEntities.WATER_PROJECTILE.get(), player,
                abilityId, WaterProjectileConstruct.muzzle(player, dir), WaterProjectileConstruct.LIFE_TICKS, phase, size);
        p.launch(kind, dir, power.damage(kind.baseDamage()) * WaterBulletRules.massFactor(size));
        String family;
        try {
            family = WaterAbilityIds.familyOf(abilityId.getPath()).root();
        } catch (IllegalArgumentException notWater) {
            family = FAMILY;
        }
        WaterSoundCues.playFamily(level, player.position(), family, "release", 0.9f);
        return p;
    }
}
