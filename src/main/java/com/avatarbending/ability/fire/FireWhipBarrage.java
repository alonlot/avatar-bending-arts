package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.server.DelayedCasts;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.entity.fire.FireWhipConstruct;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.sound.FireCues;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Canon: "fire whip / fire lashes / fire ribbon" - the spec's <b>R</b>: "multiple lashes
 * blanketing an area". Fire spec (docs/superpowers/specs/2026-09-17-fire-nation-design.md),
 * ability 6, Adept tier. The MODIFIER variant of {@link FireWhip} (family root
 * {@code avatarbending:fire_whip}; chosen by holding the modifier key on release, ruling R-INPUT).
 *
 * <p>{@link FireWhipCurve#BARRAGE_LASHES} lashes fan {@link FireWhipCurve#BARRAGE_STEP_DEGREES}
 * degrees apart about the look, each {@link FireWhipCurve#BARRAGE_REACH} blocks long (or to the first
 * wall along its own direction), carried by ONE {@link FireWhipConstruct}: every creature in the
 * spread is hurt once, however many lashes cross it (labelled deviation: the plan spawned five
 * separate constructs, which would hit a close target up to five times). The barrage does NOT pull:
 * the spec says so and the reason is physical - several simultaneous grapples would fight each
 * other. It ignores charge (the plan gives it a fixed reach).
 *
 * <p><b>Animation.</b> The cast emits a shoulder flare from the player emitter, so the packet is
 * stamped with THIS id and plays {@code fire_whip_barrage_release}: both arms thrown forward and
 * out in a wide V, the torso only half-turning. Pose reference FA-2 only for the windup (section
 * 5.2 row 6); the barrage has no image of its own, so the V is the Northern Shaolin double sweep
 * (master spec 7.1) read from the spec's "blanketing an area", not something visible in a still.
 */
public class FireWhipBarrage implements ServerAbility {

    public static final String ID = "avatarbending:fire_whip_barrage";

    @Override public String id() { return ID; }
    @Override public String family() { return FireWhip.ID; }
    @Override public AbilityVariant variant() { return AbilityVariant.MODIFIER; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 15f; }
    @Override public int cooldownTicks() { return FireTimings.cooldown(id()); }

    /**
     * Seconds into the barrage's release clip of its first strike beat: the clip opens with a 0.3 s
     * cock-back (both arms loaded), then throws a lash every {@link FireWhipCurve#BARRAGE_STAGGER_TICKS}
     * ticks, right hand and left hand in turn. Must match the clip (fire_whip.py, BCOCK).
     */
    public static final float STRIKE_SECONDS = FireTimings.FIRE_WHIP_BARRAGE_STRIKE_SECONDS;
    public static final int STRIKE_TICKS = Math.round(STRIKE_SECONDS * AnimationBinding.TICKS_PER_SECOND);

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        VfxRamp ramp = FirePassives.rampFor(ctx.state());
        float damage = FireDamage.scale(player, ctx.state(), FireWhipCurve.DAMAGE);
        var abilityId = ctx.abilityId();

        // The lashes leave on the release clip's strike beat, after the cock-back; the aim is read then.
        DelayedCasts.schedule(player.server, STRIKE_TICKS, player, () -> {
            if (player.isRemoved() || !player.isAlive() || player.serverLevel() != level) return;
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            double[] e = {eye.x, eye.y, eye.z};
            double[] l = {look.x, look.y, look.z};
            double[] shoulder = FireWhipGeometry.shoulder(e, l);
            Vec3 base = new Vec3(shoulder[0], shoulder[1], shoulder[2]);

            double[][] fan = FireWhipGeometry.fan(l, FireWhipCurve.BARRAGE_LASHES, FireWhipCurve.BARRAGE_STEP_DEGREES);
            List<Vec3> tips = new ArrayList<>(fan.length);
            List<Vec3> roots = new ArrayList<>(fan.length);
            // Thrown outer to inner, the right hand and the left in turn: lash k leaves 2 ticks after k-1.
            for (int k = 0; k < FireWhipCurve.BARRAGE_ORDER.length; k++) {
                double[] d = fan[FireWhipCurve.BARRAGE_ORDER[k]];
                tips.add(FireWhipConstruct.reachPoint(player, new Vec3(d[0], d[1], d[2]), FireWhipCurve.BARRAGE_REACH));
                double[] hand = FireWhipGeometry.shoulder(e, l, k % 2 == 0 ? 1 : -1);
                roots.add(new Vec3(hand[0], hand[1], hand[2]));
            }
            FireWhipConstruct.lash(player, abilityId, base, tips, roots, FireWhipCurve.BARRAGE_STAGGER_TICKS,
                    false, damage, FireWhipCurve.BARRAGE_REACH, ramp, 0f);
            FireCues.play(level, player, "fire_whip_barrage.cast");
        });

        // A player-emitter play at cast time is the cast start (R29): it is what carries this
        // variant's release clip to every viewer.
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double[] shoulder = FireWhipGeometry.shoulder(new double[] {eye.x, eye.y, eye.z},
                new double[] {look.x, look.y, look.z});
        ctx.vfx().play(FireWhipVfx.cast(new Vec3(shoulder[0], shoulder[1], shoulder[2]), look, ramp));
    }
}
