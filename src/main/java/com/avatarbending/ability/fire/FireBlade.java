package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
     * Seconds into {@code fire_blade_release} at which the arm reaches the end of the crescent
     * (the "sharp stop"). Only the CLIENT's effect is held back to this beat; the damage is
     * resolved by the server at the instant of the cast (never delayed). Whole ticks (3).
     */
    public static final float STRIKE_SECONDS = 0.15f;
    /**
     * The disc's registered strike beat: 0, i.e. its cast-time flourish is NOT held back. The disc
     * is a server-side entity that is already flying and visible in the tick of the throw (never
     * delay a server-authoritative effect, parallel-rules "Animation"), so a delayed flourish would
     * show the disc leaving before the arm throws it.
     */
    public static final float DISC_STRIKE_SECONDS = 0f;
    /**
     * The beat inside {@code fire_blade_disc_release} where the arm is fully extended (the throw):
     * a clip keyframe (2 ticks), not a delay - see {@link #DISC_STRIKE_SECONDS}.
     */
    public static final float DISC_THROW_BEAT_SECONDS = 0.1f;

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 8f; }
    @Override public int cooldownTicks() { return 15; }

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
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();

        // Same stance/sun/tier scaling for every creature this one slash cuts: computed once.
        float damage = FireDamage.scale(player, ctx.state().getTier(), FireBladeCurve.ARC_DAMAGE);
        DamageSource source = FireDamage.source(player);
        double[] eyeV = {eye.x, eye.y, eye.z};
        double[] lookV = {look.x, look.y, look.z};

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
        }

        // Master tier cuts in blue fire (R-C): the same FirePassives rule that adds its damage bonus.
        VfxRamp ramp = FirePassives.blueFireUnlocked(ctx.state().getTier()) ? VfxRamp.BLUE_FIRE : VfxRamp.FIRE;
        // A player-emitter play at cast time is the cast start (R29): it carries the release clip.
        ctx.vfx().play(FireBladeVfx.slash(eye, look, ramp));

        // Layered vanilla (CONTROLLER_RULES sound policy): a blade whoosh over a fire flare.
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.7f, 1.4f);
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.5f, 1.7f);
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
