package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.entity.fire.FireBreathConstruct;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: "fire breathing" - Iroh's deep inhale, a held beat, then an explosive exhale with the head
 * driving forward; <b>zero arm motion</b>, which is why it still works when the arms are bound.
 * Fire spec (docs/superpowers/specs/2026-09-17-fire-nation-design.md), ability 11, Master tier:
 * "L hold: mouth cone - hold: wider - R: wall of breath - shift: obscuring smoke". This is the
 * family root, the spec's <b>L</b>; the R variant is {@link FireBreathingWall} (MODIFIER) and the
 * shift variant {@link FireBreathingSmoke} (SHIFT). Learning the root teaches all three (ruling
 * R-F).
 *
 * <p>One cast spawns one {@link FireBreathConstruct} in CONE mode at the caster's eye: a cone of
 * fire out of the mouth that follows the head for {@value FireBreathCurve#CONE_LIFE_TICKS} ticks and
 * widens and hits harder with the held charge ({@link FireBreathCurve#coneRadius},
 * {@link FireBreathCurve#coneDamage}: the engine's held-charge convention - an ability resolves once at release with the accumulated charge). See the
 * construct's javadoc for the full rules (fire damage via {@code FireDamage}, once per creature, no
 * ignition on a refused hit, cover, the owner gone, blocks only through {@code FireWorldEdit}). The
 * visuals are the construct's own anchored effect plus a cast-time burst at the mouth through
 * {@code ctx.vfx()}; at Master (the only tier this can be cast at) the blue ramp is used
 * ({@link FirePassives#blueFireUnlocked}). Chi, cooldown and tier are enforced by
 * {@code AbilityCaster} before this runs. Sound is layered vanilla.
 *
 * <p><b>Deviations from the plan's draft (labelled):</b> (1) the plan hit a fat axis-aligned box
 * around the whole breath; this tests a real cone ({@link FireBreathGeometry}); (2) the plan
 * ignited nobody and nothing; here a creature the breath actually hurt burns and the spot the flame
 * ends on is lit, both only through the vetoable routines; (3) the plan's cloud and wall followed
 * the caster's head; here only the cone does.
 *
 * <p><b>Animation.</b> Clips {@code fire_breathing_windup} / {@code fire_breathing_charge_loop} /
 * {@code fire_breathing_release} / {@code fire_breathing_wall_release} /
 * {@code fire_breathing_smoke_release}. Pose reference FA-17 (Iroh's fire breath: face close-up,
 * mouth wide, head driving forward; no arm motion shown) - section 5.2 row 11, rated "head only".
 * The rig has no head keys in this mod's clips (the head is never keyed so looking always works),
 * so the head drive is approximated by the TORSO: a slight backward arch for the inhale, then a
 * snap to a forward hunch for the exhale. The arms are keyed to rest and never move (the spec's
 * "zero arm motion"; the air spec's AA-7 conflict note does not apply to Fire). Fire = Northern
 * Shaolin (master spec 7.1) only in the explosive linear snap.
 */
public class FireBreathing implements ServerAbility {

    public static final String ID = "avatarbending:fire_breathing";

    /** Animation clip ids (assets/avatarbending/player_animation/). */
    public static final String WINDUP_CLIP = "avatarbending:fire_breathing_windup";
    public static final String LOOP_CLIP = "avatarbending:fire_breathing_charge_loop";
    public static final String RELEASE_CLIP = "avatarbending:fire_breathing_release";
    public static final String WALL_RELEASE_CLIP = "avatarbending:fire_breathing_wall_release";
    public static final String SMOKE_RELEASE_CLIP = "avatarbending:fire_breathing_smoke_release";

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.MASTER; }
    @Override public float chiCost() { return 12f; }
    @Override public int cooldownTicks() { return 30; }
    /** The cone's width and damage grow with the held charge ("hold: wider"), so chi is billed for it too. */
    @Override public boolean usesCharge() { return true; }

    /**
     * Registers the family (root + wall + smokescreen) and the animation clips: the ONE call
     * {@code FireAbilities.bootstrap} makes (ruling R-MS).
     *
     * <p>Clip layout (as Fire Whip / Blazing Ring): the held ability is the family root, so the
     * windup (the inhale) and the charge-hold loop are stamped under the root. The release clip
     * depends on which id the cast packet carries: each of the three emits a cast-time burst from the
     * player emitter stamped with ITS OWN id, so each has its own binding (the root's
     * {@code modifier} slot also names the wall clip so the family documents its R pose; the shift
     * variant has no slot of its own). {@code strikeSeconds} is 0 for all: the breath is a
     * server-side entity whose own effect is visible at once and the server never waits for an
     * animation beat.
     */
    public static void register(AbilityRegistry registry, AnimationBinding animations) {
        FireBreathing root = new FireBreathing();
        FireBreathingWall wall = new FireBreathingWall();
        FireBreathingSmoke smoke = new FireBreathingSmoke();
        registry.register(root);
        registry.register(wall);
        registry.register(smoke);
        animations.register(root.id(),
                new AnimationClipSet(WINDUP_CLIP, LOOP_CLIP, RELEASE_CLIP, WALL_RELEASE_CLIP), 0f);
        animations.register(wall.id(), new AnimationClipSet(WINDUP_CLIP, null, WALL_RELEASE_CLIP, null), 0f);
        animations.register(smoke.id(), new AnimationClipSet(WINDUP_CLIP, null, SMOKE_RELEASE_CLIP, null), 0f);
    }

    @Override
    public void execute(AbilityContext ctx) {
        breathe(ctx, FireBreathMode.CONE, ctx.charge());
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        // Layered vanilla (CONTROLLER_RULES sound policy): a low ghast roar under a fire crackle.
        level.playSound(null, player.blockPosition(), SoundEvents.GHAST_SHOOT, SoundSource.PLAYERS, 1.0f, 0.6f);
        level.playSound(null, player.blockPosition(), SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 1.0f, 0.8f);
    }

    /**
     * What every member does: spawn the breath in {@code mode} and play the cast-time burst at the
     * mouth (a player-emitter play at cast time is the cast start, R29: it is what carries the
     * release clip to every viewer). The damage ({@link FireBreathCurve#damage}: the cone's base grows
     * with the held charge, the wall's is fixed) is scaled once, here, by {@code FireDamage.scale}.
     */
    static void breathe(AbilityContext ctx, FireBreathMode mode, float charge) {
        ServerPlayer player = ctx.player();
        VfxRamp ramp = FirePassives.blueFireUnlocked(ctx.state().getTier()) ? VfxRamp.BLUE_FIRE : VfxRamp.FIRE;
        float damage = FireDamage.scale(player, ctx.state().getTier(), FireBreathCurve.damage(mode, charge));
        FireBreathConstruct.breathe(player, ctx.abilityId(), mode, charge, damage, ramp);

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double[] m = FireBreathGeometry.mouth(new double[] {eye.x, eye.y, eye.z}, new double[] {look.x, look.y, look.z});
        ctx.vfx().play(FireBreathVfx.cast(mode, new Vec3(m[0], m[1], m[2]), look, ramp));
    }
}
