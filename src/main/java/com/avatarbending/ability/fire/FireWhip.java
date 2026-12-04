package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.entity.fire.FireWhipConstruct;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.server.DelayedCasts;
import com.avatarbending.sound.FireCues;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Canon: "fire whip / fire lashes / fire ribbon" - a big circular arc from the shoulder, the torso
 * whipping through; Zuko countering Katara's water whip in Ba Sing Se. Fire spec
 * (docs/superpowers/specs/2026-09-17-fire-nation-design.md), ability 6, Adept tier: "L:
 * semi-tactile lash, grabs and pulls - hold: longer reach - R: multiple lashes blanketing an
 * area". This is the family root, the spec's <b>L</b>; the R variant is {@link FireWhipBarrage}
 * (MODIFIER). Learning the root teaches both (ruling R-F).
 *
 * <p>One cast spawns one {@link FireWhipConstruct} carrying a single lash: it unfurls from the
 * shoulder to {@link FireWhipCurve#reach} blocks (6 for a tap up to 12 at full charge; the engine's
 * held-charge convention - an ability resolves once at release with the accumulated charge), or
 * to the first wall, hurts the creatures it crosses once each, and grabs the first one it hurts
 * and drags it toward the caster. See the construct's javadoc for the full life of a lash, the
 * rules it follows (fire damage via {@code FireDamage}, a refused hit does not grab, no hitting
 * through cover) and its labelled limits. The visuals are the construct's own anchored effect
 * ({@link FireWhipVfx#lash}) plus a cast-time shoulder flare through {@code ctx.vfx()}; at Master
 * the blue ramp is used ({@link FirePassives#rampFor(com.avatarbending.core.BenderState)}). Chi, cooldown and tier are
 * enforced by {@code AbilityCaster} before this runs. Sound is layered vanilla.
 *
 * <p><b>Deviations from the plan's draft (labelled):</b> (1) the plan hit-tested a fat bounding
 * box around base and tip; this sweeps the drawn curve (see {@link FireWhipGeometry}); (2) the
 * plan applied one velocity nudge on every tick of contact; this holds a real tether
 * ({@code Targeting.tether}) for up to {@link FireWhipCurve#PULL_TICKS} ticks, on a landed hit
 * only; (3) the lash ignites nothing, as in the plan.
 *
 * <p><b>Animation.</b> Clips {@code fire_whip_windup} / {@code fire_whip_charge_loop} /
 * {@code fire_whip_release} / {@code fire_whip_barrage_release}. Pose reference FA-2 (Zuko
 * firebending, 2.2) - deep lunge, torso upright, rear fist raised at head height, lead arm swung
 * low and across with a big crescent sweeping from low to high - section 5.2 row 6 (Fire Whip:
 * windup FA-2, release FA-2, recover none; strength "partial"). The pose doc has no still with
 * elbow-level detail of a whip and the vanilla rig has no elbow bend, so the lead arm is a rigid
 * low-to-high sweep and the hold is the lead arm drawn back with the torso wound (the spec's
 * "torso whipping through, real follow-through" is the master spec 7.1 Northern Shaolin reading:
 * whole-body rotation, the torso continues past the strike before recovering).
 */
public class FireWhip implements ServerAbility {

    public static final String ID = "avatarbending:fire_whip";

    /** Animation clip ids (assets/avatarbending/player_animation/). */
    public static final String WINDUP_CLIP = "avatarbending:fire_whip_windup";
    public static final String LOOP_CLIP = "avatarbending:fire_whip_charge_loop";
    public static final String RELEASE_CLIP = "avatarbending:fire_whip_release";
    public static final String BARRAGE_RELEASE_CLIP = "avatarbending:fire_whip_barrage_release";

    /**
     * Seconds into {@link #RELEASE_CLIP} of the strike beat: the release first cocks the lash arm
     * back (the anticipation), then the arm sweeps through and the lash is spawned. Must match the
     * clip's keyframe (fire_whip.py, COCK -> LOW).
     */
    public static final float STRIKE_SECONDS = FireTimings.FIRE_WHIP_STRIKE_SECONDS;
    /** {@link #STRIKE_SECONDS} in server ticks (as {@code AnimationBinding.strikeTicks} rounds it). */
    public static final int STRIKE_TICKS = Math.round(STRIKE_SECONDS * AnimationBinding.TICKS_PER_SECOND);

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 9f; }
    @Override public int cooldownTicks() { return FireTimings.cooldown(id()); }
    /** The reach/size/damage grow with the held charge, so chi is billed for it too. */
    @Override public boolean usesCharge() { return true; }

    /**
     * Registers the family (root + barrage variant) and the animation clips: the ONE call
     * {@code FireAbilities.bootstrap} makes (ruling R-MS).
     *
     * <p>Clip layout (as Fire Blade): the held ability is the family root, so the windup and the
     * charge-hold loop are stamped under the root. The release clip depends on which id the cast
     * packet carries: the root's own for the lash, and the barrage's for the barrage (its cast-time
     * shoulder flare is a player-emitter spec stamped with the VARIANT id), so each has its own
     * binding; the root's {@code modifier} slot also names the barrage clip so the family documents
     * every pose it has. The root's {@code strikeSeconds} is {@link #STRIKE_SECONDS}: the release clip
     * opens with a 0.4 s cock-back and the server spawns the lash on the strike keyframe (it then
     * unfurls over {@link FireWhipCurve#EXTEND_TICKS} ticks, the arm's sweep). The barrage's strike beat is
     * {@link FireWhipBarrage#STRIKE_SECONDS}: its clip opens with a 0.3 s cock-back, then the lashes are
     * thrown two ticks apart.
     */
    public static void register(AbilityRegistry registry, AnimationBinding animations) {
        FireWhip root = new FireWhip();
        FireWhipBarrage barrage = new FireWhipBarrage();
        registry.register(root);
        registry.register(barrage);
        animations.register(root.id(),
                new AnimationClipSet(WINDUP_CLIP, LOOP_CLIP, RELEASE_CLIP, BARRAGE_RELEASE_CLIP), STRIKE_SECONDS);
        animations.register(barrage.id(),
                new AnimationClipSet(WINDUP_CLIP, null, BARRAGE_RELEASE_CLIP, null), FireWhipBarrage.STRIKE_SECONDS);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float charge = FireWhipCurve.clamp(ctx.charge());
        VfxRamp ramp = FirePassives.rampFor(ctx.state());

        double reach = FireWhipCurve.reach(charge);
        // One scale for the cast (planted form, blue fire, sun); fire damage delivered by the bender.
        float damage = FireDamage.scale(player, ctx.state(), FireWhipCurve.DAMAGE);
        var abilityId = ctx.abilityId();

        // The lash leaves on the release clip's strike beat, after the cock-back; the aim is read then.
        DelayedCasts.schedule(player.server, STRIKE_TICKS, player, () -> {
            if (player.isRemoved() || !player.isAlive() || player.serverLevel() != level) return;
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            double[] shoulder = FireWhipGeometry.shoulder(new double[] {eye.x, eye.y, eye.z},
                    new double[] {look.x, look.y, look.z});
            Vec3 base = new Vec3(shoulder[0], shoulder[1], shoulder[2]);
            Vec3 tip = FireWhipConstruct.reachPoint(player, look, reach);
            FireWhipConstruct.lash(player, abilityId, base, List.of(tip), true, damage, reach, ramp, charge);
            // A whoosh under a fire flare; the crack itself (fire_whip.impact) is played by the lash
            // when it reaches full length.
            FireCues.play(level, player, "fire_whip.cast");
        });

        // A player-emitter play at cast time is the cast start (R29): it carries the release clip
        // (the client holds the flare itself until the strike beat).
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double[] shoulder = FireWhipGeometry.shoulder(new double[] {eye.x, eye.y, eye.z},
                new double[] {look.x, look.y, look.z});
        ctx.vfx().play(FireWhipVfx.cast(new Vec3(shoulder[0], shoulder[1], shoulder[2]), look, ramp));
    }
}
