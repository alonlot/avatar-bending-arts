package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.entity.fire.FireballVolleyConstruct;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.server.DelayedCasts;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.core.sound.Beat;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.sound.FireCues;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: "fireball barrage / cloud of flame darts" - a rapid volley of small fire blasts. Fire spec
 * (docs/superpowers/specs/2026-09-17-fire-nation-design.md), ability 3, Novice tier:
 * "L: volley of small blasts - R: scattering darts that start fires"; the pose line is "Rapid
 * alternating jabs while stepping forward, shoulders snapping." This is the family root, the
 * spec's <b>L</b>; the spec's <b>R</b> is {@link FireballBarrageScatter} (the MODIFIER variant;
 * learning this root teaches both, ruling R-F).
 *
 * <p><b>What one cast does.</b> A volley of small darts
 * ({@link FireballBarrageCurve#PRIMARY}): five jabs, one every 3 ticks, one dart each in a tight
 * cone (3 degrees of jitter). Jab 0 leaves in the cast tick; the rest are thrown by a
 * {@link FireballVolleyConstruct} on later ticks, each along the caster's look vector at that
 * moment (the volley follows the aim). Every dart is a real travelling
 * {@link com.avatarbending.entity.fire.FireDartConstruct} (ruling R-PROJ: reuse of
 * {@link FireProjectileConstruct}, swept collision, owner immunity): it hurts the first creature in
 * its path once with fire damage ({@code FireDamage.source(level, dart, bender)}, scaled once per
 * dart by {@code FireDamage.scale}) and is destroyed; a wall stops it. The primary's darts ignite
 * neither creatures nor blocks - the plan's "damages once and disappears"; the fires are the
 * variant's job. Chi, cooldown and tier are enforced by {@code AbilityCaster} before this runs.
 *
 * <p><b>Deviations from the plan's draft (all labelled):</b> (1) the plan's bolts were
 * hand-rolled entities that moved with {@code Entity.move} and were all spawned inside one
 * {@code execute()}; here they are the shared projectile and are staggered over ticks, which is
 * what "rapid alternating jabs" means. (2) A dart's hit ignores the target's hurt frames
 * ({@link FireProjectileConstruct#ignoresHurtFrames}, a base-class hook): otherwise the second to
 * fifth dart at one creature would be swallowed by the first one's 10-tick immunity window and a
 * "barrage" would deal one dart of damage. To keep that fair a dart is small:
 * {@link FireballBarrageCurve#PRIMARY} damage 2.5 (the plan had 4.0 per bolt, which with the hurt
 * frames ignored would be 20 at point blank for 9 chi), so five darts all connecting deal 12.5.
 * (3) Held charge does nothing: the barrage is a tap ability (the plan gave it no charge scaling).
 *
 * <p>Visuals go through the VfxSpec seam only ({@link FireballBarrageVfx}); this class imports
 * nothing from the client packages. Blue fire is an opt-in for Masters ({@link FirePassives#usesBlueFire}).
 * Sound is vanilla (a firecharge pop per jab, played by the volley code).
 *
 * <p><b>Animation</b> (clips registered in {@link #register}): Fireball Barrage has NO image
 * reference in the pose doc ({@code docs/superpowers/specs/2026-10-02-animation-pose-reference.md}
 * section 5.2 rows 3 and 4: "none / no image"), so the clips are authored from the spec's pose
 * line and the Northern Shaolin description (master spec 7.1: whole-body rotation, explosive linear
 * attacks, low stances), borrowing the FA-1 chamber idea (both fists chambered at the ribs in a
 * low bow stance; FA-1 = Fire Fists release row, section 5.2 row 1): the windup is that chamber;
 * the release is five alternating straight jabs (right, left, right, left, right), one per dart,
 * the torso snapping into each and the legs swapping lead on every other jab to read as "stepping
 * forward". Where a pose is a guess it is the description's, not the image's. The clips are generated
 * by {@code build_scripts/fire_anim/families/fireball_barrage.py} (Northern Shaolin pass: easeOutExpo
 * snaps, the torso whipping +-26 deg into each jab, the head keyed).
 */
public class FireballBarrage implements ServerAbility {

    public static final String ID = "avatarbending:fireball_barrage";

    /** Animation clip ids (assets/avatarbending/player_animation/). */
    public static final String WINDUP_CLIP = "avatarbending:fireball_barrage_windup";
    public static final String RELEASE_CLIP = "avatarbending:fireball_barrage_release";
    public static final String SCATTER_RELEASE_CLIP = "avatarbending:fireball_barrage_scatter_release";

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 9f; }
    @Override public int cooldownTicks() { return FireTimings.cooldown(id()); }

    /**
     * Registers the family root, its scatter variant and the animation clips (ruling R-MS: the one
     * call {@code FireAbilities.bootstrap} makes).
     *
     * <p>Clip layout: the held ability is the family root, so the windup (the chamber) is stamped
     * under the root; the release clip depends on which id the cast packet carries. Both members
     * emit a cast-time player-emitter muzzle spec stamped with THEIR OWN id, so each has its own
     * binding (the root's {@code modifier} slot also names the scatter clip, documenting every pose
     * the family has). No loop clip: it does not charge. {@code strikeSeconds} 0: the first dart
     * is thrown on the server in the cast tick and its flare shows at once; the server never waits
     * for an animation beat.
     */
    public static void register(AbilityRegistry registry, AnimationBinding animations) {
        FireballBarrage root = new FireballBarrage();
        FireballBarrageScatter scatter = new FireballBarrageScatter();
        registry.register(root);
        registry.register(scatter);
        animations.register(root.id(),
                new AnimationClipSet(WINDUP_CLIP, null, RELEASE_CLIP, SCATTER_RELEASE_CLIP), 0f);
        animations.register(scatter.id(),
                new AnimationClipSet(WINDUP_CLIP, null, SCATTER_RELEASE_CLIP, null),
                FireballBarrageCurve.SCATTER_STRIKE_TICKS / (float) AnimationBinding.TICKS_PER_SECOND);
    }

    @Override
    public void execute(AbilityContext ctx) {
        cast(ctx, FireballBarrageCurve.PRIMARY, 8f);
    }

    /** The cast both members share: jab 0 now, the rest from the volley construct, plus the cast flare. */
    static void cast(AbilityContext ctx, FireballBarrageCurve.Shape shape, float flareConeDegrees) {
        ServerPlayer player = ctx.player();
        boolean blueFire = FirePassives.usesBlueFire(ctx.state());
        // Blue fire is an opt-in for Masters: the same FirePassives rule that adds its damage bonus.
        VfxRamp ramp = FirePassives.rampFor(ctx.state());

        var level = player.serverLevel();
        var abilityId = ctx.abilityId();
        // The scatter leaves on the strike beat of its release clip (after the 0.3 s cock-back); the
        // primary throws in the cast tick. The aim is read when the volley leaves.
        DelayedCasts.schedule(player.server, FireballBarrageCurve.strikeTicks(shape), player, () -> {
            if (player.isRemoved() || !player.isAlive() || player.serverLevel() != level) return;
            FireballVolleyConstruct.begin(player, abilityId, shape, blueFire, ramp);
            // The whole volley sounds once here; each jab adds its own pop (FireballVolleyConstruct.throwJab).
            FireCues.playBeat(level, player, abilityId.toString(), Beat.CAST);
        });

        // A player-emitter play at cast time is the cast start (R29): it carries the release clip.
        Vec3 look = player.getLookAngle();
        Vec3 at = player.getEyePosition().add(look.scale(FireProjectileConstruct.MUZZLE_OFFSET));
        if (shape.dartsPerJab() > 1) at = FireballBarrageVfx.handAt(player.getEyePosition(), look);
        ctx.vfx().play(shape.dartsPerJab() > 1 ? FireballBarrageVfx.fanMuzzle(at, look, ramp)
                : FireballBarrageVfx.muzzle(at, look, ramp, flareConeDegrees));
    }
}
