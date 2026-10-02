package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.entity.fire.FireWhipConstruct;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
    @Override public int cooldownTicks() { return 45; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        VfxRamp ramp = FirePassives.blueFireUnlocked(ctx.state().getTier()) ? VfxRamp.BLUE_FIRE : VfxRamp.FIRE;

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double[] shoulder = FireWhipGeometry.shoulder(new double[] {eye.x, eye.y, eye.z},
                new double[] {look.x, look.y, look.z});
        Vec3 base = new Vec3(shoulder[0], shoulder[1], shoulder[2]);

        double[][] fan = FireWhipGeometry.fan(new double[] {look.x, look.y, look.z},
                FireWhipCurve.BARRAGE_LASHES, FireWhipCurve.BARRAGE_STEP_DEGREES);
        List<Vec3> tips = new ArrayList<>(fan.length);
        for (double[] d : fan) {
            tips.add(FireWhipConstruct.reachPoint(player, new Vec3(d[0], d[1], d[2]), FireWhipCurve.BARRAGE_REACH));
        }

        float damage = FireDamage.scale(player, ctx.state().getTier(), FireWhipCurve.DAMAGE);
        FireWhipConstruct.lash(player, ctx.abilityId(), base, tips, false, damage,
                FireWhipCurve.BARRAGE_REACH, ramp, 0f);

        // A player-emitter play at cast time is the cast start (R29): it is what carries this
        // variant's release clip to every viewer.
        ctx.vfx().play(FireWhipVfx.cast(base, look, ramp));

        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 0.6f);
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0f, 0.7f);
    }
}
