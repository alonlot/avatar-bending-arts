package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.entity.fire.FireCrescentConstruct;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.server.DelayedCasts;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.sound.FireCues;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Canon: "fire blade / fire pinwheel" - a crescent arm slash with a tight, sharp stop (the
 * "condensing" beat); Azula cutting open a wall. Fire spec
 * (docs/superpowers/specs/2026-09-17-fire-nation-design.md), ability 7, Adept tier.
 *
 * <p>This is the family root, the spec's <b>L</b>: "condensed arc that slices without
 * destroying". It is an INSTANT melee crescent, not a projectile: every creature the eye can see
 * inside the arc ({@link FireBladeArc#inArc}: {@value FireBladeCurve#ARC_RANGE} blocks, a wide
 * sweep either side of the look) takes {@link FireBladeCurve#ARC_DAMAGE} fire damage, once. It
 * deliberately <b>ignites nothing and edits no blocks</b> - neither the target nor the world -
 * because the canon technique slices without destroying (unlike Fire Fists). The variant is the
 * spec's <b>R</b>, {@link FireBladeDisc}: the whirling long-range disc.
 *
 * <p><b>Rules followed.</b> Damage is {@code FireDamage.source(...)} (type
 * {@code avatarbending:fire_bending}, in {@code minecraft:is_fire}; direct and causing entity are
 * the caster, as for any melee) scaled once by {@code FireDamage.scale}; a refused hit
 * ({@code hurt} false: PvP off, a claim mod, Fire Resistance, a fire-immune mob) does nothing
 * more. Cover matters: a block between the eye and the target stops the slash (same
 * no-hitting-through-cover rule as {@code Targeting.cone}). Visuals go through the VfxSpec seam
 * ({@link FireBladeVfx#slash}); this class imports nothing from the client packages.
 *
 * <p><b>Deviation from the plan's draft (labelled):</b> the plan used a plain 40 degree cone on
 * the target's feet position; this uses a wider, flatter swept arc on the target's box (see
 * {@link FireBladeArc}) with a line-of-sight test.
 *
 * <p><b>Animation.</b> Clips {@code fire_blade_windup} / {@code fire_blade_release} /
 * {@code fire_blade_disc_release}. Pose reference: FA-2 (Zuko firebending, 2.2) - deep lunge,
 * torso upright, rear fist raised at head height, lead arm swung low and across with a crescent
 * sweeping from low to high - section 5.2 row 7 (Fire Blade: windup FA-2, release FA-2, recover
 * none). The pose doc rates this row WEAK: the still is S~ (stylised, too small for elbow
 * angles), and the spec's "tight, sharp stop" is the master spec 7.1 Northern Shaolin reading
 * (whole-body rotation, explosive linear attack, low stance), not something visible in the image.
 */
public class FireBlade implements ServerAbility {

    public static final String ID = "avatarbending:fire_blade";

    static final String WINDUP_CLIP = "avatarbending:fire_blade_windup";
    static final String RELEASE_CLIP = "avatarbending:fire_blade_release";
    static final String DISC_RELEASE_CLIP = "avatarbending:fire_blade_disc_release";

    /**
     * Seconds into {@code fire_blade_release} at which both arms finish the swing (the "sharp stop"):
     * 0.35 s, a visible two-arm swing in a horse stance. The server resolves the close slash and
     * throws the travelling crescent on this beat ({@code DelayedCasts}, as the disc), and the
     * client holds the effect back to it. Whole ticks (7).
     */
    public static final float STRIKE_SECONDS = FireTimings.FIRE_BLADE_STRIKE_SECONDS;
    /** Server ticks between the cast and the strike beat. */
    public static final int STRIKE_DELAY_TICKS = Math.round(STRIKE_SECONDS * 20);
    /**
     * The disc's registered strike beat: 0.35 s (7 ticks). The release clip opens with a 0.25 s
     * coil (the arm cocks back and the body winds), then the arm whips through at the beat; the
     * server spawns the disc on that tick ({@code DelayedCasts}, as Fire Whip's lash) and the
     * client holds the muzzle flourish to it.
     */
    public static final float DISC_STRIKE_SECONDS = FireTimings.FIRE_BLADE_DISC_STRIKE_SECONDS;
    /** The beat inside {@code fire_blade_disc_release} where the arm is fully extended (the throw):
     *  the strike keyframe. */
    public static final float DISC_THROW_BEAT_SECONDS = DISC_STRIKE_SECONDS;

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 8f; }
    @Override public int cooldownTicks() { return FireTimings.cooldown(id()); }

    /**
     * Registers the family (root + disc variant) and the animation clips: the ONE call
     * {@code FireAbilities.bootstrap} makes (ruling R-MS).
     *
     * <p>Clip layout: the held ability is the family root, so the windup (the hold pose) is
     * stamped under the root. The release clip depends on which id the cast packet carries: the
     * root's own for the slash, and the variant's for the disc (its cast-time throw flourish is a
     * player-emitter spec stamped with the variant id). Each therefore has its own binding. The
     * root's {@code modifier} slot also names the disc clip, so the family's clip set documents
     * every pose the ability has.
     */
    public static void register(AbilityRegistry registry, AnimationBinding animations) {
        FireBlade root = new FireBlade();
        FireBladeDisc disc = new FireBladeDisc();
        registry.register(root);
        registry.register(disc);
        animations.register(root.id(),
                new AnimationClipSet(WINDUP_CLIP, null, RELEASE_CLIP, DISC_RELEASE_CLIP), STRIKE_SECONDS);
        animations.register(disc.id(),
                new AnimationClipSet(WINDUP_CLIP, null, DISC_RELEASE_CLIP, null), DISC_STRIKE_SECONDS);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        // Blue fire is an opt-in for Masters (Azula's trait): the same FirePassives rule that adds its damage bonus.
        VfxRamp ramp = FirePassives.rampFor(ctx.state());
        // Same stance/sun/tier scaling for every creature this one swing cuts: computed once.
        float damage = FireDamage.scale(player, ctx.state(), FireBladeCurve.ARC_DAMAGE);
        float crescentDamage = FireDamage.scale(player, ctx.state(), FireSheetMath.CRESCENT_DAMAGE);
        var abilityId = ctx.abilityId();

        // The swing takes 0.35 s: the close slash and the thrown crescent come on its strike beat, the
        // aim read then (as the disc and Fire Whip). Chi and cooldown were settled at the cast.
        DelayedCasts.schedule(player.server, STRIKE_DELAY_TICKS, player, () -> {
            if (player.isRemoved() || !player.isAlive() || player.serverLevel() != level) return;
            strike(player, level, abilityId, damage, crescentDamage, ramp);
        });

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        // A player-emitter play at cast time is the cast start (R29): it carries the release clip. The
        // client holds it to the strike beat: the close slash and a small ring of flame at the waist.
        Vec3 waist = player.position().add(0, 1.0, 0);
        ctx.vfx().play(FireBladeVfx.slash(eye, look, ramp).and(FireSheetVfx.wrap(waist, look, ramp)));
    }

    /** The strike beat: the close slash (instant arc) and the crescent thrown from the waist. */
    private void strike(ServerPlayer player, ServerLevel level, net.minecraft.resources.ResourceLocation abilityId,
                        float damage, float crescentDamage, VfxRamp ramp) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        DamageSource source = FireDamage.source(player);
        double[] eyeV = {eye.x, eye.y, eye.z};
        double[] lookV = {look.x, look.y, look.z};

        // The thrown crescent first, so the close slash can tell it who it has already cut.
        double[] d = FireSheetMath.horizontal(lookV, player.getYRot());
        var params = new FireProjectileConstruct.Params(
                new Vec3(d[0], 0, d[2]),
                FireSheetMath.CRESCENT_SPEED,
                FireSheetMath.CRESCENT_RANGE,
                0f,   // the box is grown by the sheet's width and height instead (FireSheetConstruct)
                crescentDamage,
                0,    // slices without destroying: ignites no creature...
                0,    // ...and no block
                0,
                ramp,
                1f);
        int life = FireSheetMath.lifeTicks(FireSheetMath.CRESCENT_RANGE, FireSheetMath.CRESCENT_SPEED);
        // A volley of claw arcs on ticks 0, 2, 4; they share one hit set so each creature is cut once in all.
        java.util.Set<java.util.UUID> volleyHits = new java.util.HashSet<>();
        FireCrescentConstruct crescent = FireCrescentConstruct.throwCrescent(player, abilityId, params, life);
        crescent.shareHits(volleyHits);
        for (int k = 1; k < FireSheetMath.CRESCENT_ARCS; k++) {
            DelayedCasts.schedule(player.server, k * FireSheetMath.CRESCENT_ARC_STAGGER_TICKS, player, () -> {
                if (player.isRemoved() || !player.isAlive() || player.serverLevel() != level) return;
                FireCrescentConstruct next = FireCrescentConstruct.throwCrescent(player, abilityId, params, life);
                next.shareHits(volleyHits);
            });
        }

        AABB reach = new AABB(eye, eye).inflate(FireBladeCurve.ARC_RANGE);
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, reach,
                e -> e.isAlive() && !e.isSpectator() && e != player && !sharesVehicleWith(player, e));
        for (LivingEntity target : candidates) {
            AABB box = target.getBoundingBox();
            if (!FireBladeArc.inArc(eyeV, lookV,
                    new double[] {box.minX, box.minY, box.minZ}, new double[] {box.maxX, box.maxY, box.maxZ},
                    FireBladeCurve.ARC_RANGE, FireBladeCurve.ARC_YAW_HALF_DEGREES,
                    FireBladeCurve.ARC_PITCH_HALF_DEGREES)) {
                continue;
            }
            if (!canSee(level, player, eye, target)) continue;
            // "Slices without destroying": damage only - no setSecondsOnFire, no block edit.
            target.hurt(source, damage);
            // This creature has been cut by the close slash: the crescent flying on does not cut it again.
            crescent.markHit(target.getUUID());
        }

        // Layered vanilla (CONTROLLER_RULES sound policy): a blade whoosh over a fire flare.
        FireCues.play(level, player, "fire_blade.cast");
    }

    /** A rider's own mount (or a boat's other passengers) is never cut by its own rider. */
    private static boolean sharesVehicleWith(ServerPlayer player, Entity other) {
        return other == player.getRootVehicle() || player.isPassengerOfSameVehicle(other);
    }

    /**
     * Whether the eye can see the target: a collider block clip from the eye to the centre of its
     * box, or to its own eyes, must not hit anything first.
     */
    private static boolean canSee(ServerLevel level, ServerPlayer player, Vec3 eye, LivingEntity target) {
        return clear(level, player, eye, target.getBoundingBox().getCenter())
                || clear(level, player, eye, target.getEyePosition());
    }

    private static boolean clear(ServerLevel level, ServerPlayer player, Vec3 from, Vec3 to) {
        BlockHitResult hit = level.clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS;
    }
}
