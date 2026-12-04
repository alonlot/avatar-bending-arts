package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.entity.fire.BlazingRingConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.server.DelayedCasts;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.sound.FireCues;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: the Sun Warriors' suspended burning circle ("blazing rings and arcs / ring of flames"):
 * the spec's <b>R</b> of Blazing Ring, "Sun Warrior suspended burning circle". Fire spec
 * (docs/superpowers/specs/2026-09-17-fire-nation-design.md), ability 5, still Novice tier: the
 * scroll teaches the technique and this is a MODIFIER variant of the same technique (family root
 * {@code avatarbending:blazing_ring}, chosen by holding the modifier key on release, ruling
 * R-INPUT), not a separate unlock.
 *
 * <p>It spawns a {@link BlazingRingConstruct}, this plan's second {@code BendingConstruct} user:
 * a horizontal circle of fire hanging where the caster is looking (on the surface they aim at,
 * else in the air {@value BlazingRingMath#RING_RANGE} blocks ahead) for
 * {@value BlazingRingMath#RING_LIFE_TICKS} ticks. It is a persisting hazard, not an instant sweep:
 * anything that touches the flame band is hurt once and thrown outward; the inside of the circle is
 * safe. Damage is scaled once, at cast time, by {@code FireDamage.scale}.
 *
 * <p><b>Placement.</b> {@code Targeting.surfacePick} (Amendment 2: it returns the hit FACE, never
 * {@code BlockPos.containing}): aimed at a floor the circle's centre hangs {@value
 * BlazingRingMath#RING_HANG} block above it, at a ceiling that far below it, at a wall at the hit
 * point; aimed at nothing it hangs in the air at the end of the ray (the plan's "where you were
 * looking"), clamped inside the world's height.
 *
 * <p><b>Animation.</b> Pose reference FA-10 (Sun Warriors' fire circle; pose doc section 5.2 row 5):
 * a low lunge, one arm raised overhead with the palm out, the other flung out horizontally the
 * opposite way, the ring held between them. The cast emits a conjuring flourish from the player
 * emitter, so the packet is stamped with THIS id and plays {@code blazing_ring_sun_warrior_release}.
 * See {@link BlazingRing}.
 */
public class BlazingRingSunWarrior implements ServerAbility {

    public static final String ID = "avatarbending:blazing_ring_sun_warrior";

    @Override public String id() { return ID; }
    @Override public String family() { return BlazingRing.ID; }
    @Override public AbilityVariant variant() { return AbilityVariant.MODIFIER; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 14f; }
    @Override public int cooldownTicks() { return FireTimings.cooldown(id()); }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 centre = ringCentre(level, player);
        VfxRamp ramp = FirePassives.rampFor(ctx.state());

        float damage = FireDamage.scale(player, ctx.state(), BlazingRingMath.RING_DAMAGE);
        ResourceLocation abilityId = ctx.abilityId();

        // The cast tick settles chi and cooldown; the circle itself ignites on the release clip's
        // strike beat (the end of the 0.3 s arm sweep), like the Fire Whip's lash.
        DelayedCasts.schedule(player.server, BlazingRing.SUN_STRIKE_TICKS, player, () -> {
            if (player.isRemoved() || !player.isAlive() || player.serverLevel() != level) return;
            BlazingRingConstruct.spawnRing(player, abilityId, centre, damage, ramp, BlazingRingMath.RING_LIFE_TICKS);
            // Layered vanilla: a deep blaze breath over the ignition.
            FireCues.play(level, player, "blazing_ring_sun_warrior.cast");
        });

        // The conjuring flourish. A player-emitter play at cast time is the cast start (R29): it is
        // what carries this variant's release clip to every viewer, and the client holds the flare
        // itself until the strike beat. The circle is drawn by the ring entity's own anchored effect.
        ctx.vfx().play(BlazingRingVfx.conjure(centre, ramp));
    }

    /** Where the circle hangs; see the class javadoc. */
    static Vec3 ringCentre(ServerLevel level, ServerPlayer player) {
        Targeting.SurfacePick pick = Targeting.surfacePick(player, BlazingRingMath.RING_RANGE);
        Vec3 at;
        if (pick != null) {
            Direction face = pick.face();
            at = pick.location().add(0, BlazingRingMath.hangOffset(face.getStepY()), 0);
        } else {
            at = Targeting.lookPoint(player, BlazingRingMath.RING_RANGE);
        }
        double y = Mth.clamp(at.y, level.getMinBuildHeight() + 1.0, level.getMaxBuildHeight() - 2.0);
        return new Vec3(at.x, y, at.z);
    }
}
