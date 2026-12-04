package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.entity.fire.FireBladeDiscConstruct;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.core.sound.Beat;
import com.avatarbending.sound.FireCues;
import com.avatarbending.sound.LoopingSounds;
import com.avatarbending.server.DelayedCasts;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: "fire blade / fire pinwheel" - the spec's <b>R</b>: "whirling long-range disc". Fire spec
 * (docs/superpowers/specs/2026-09-17-fire-nation-design.md), ability 7, Adept tier. The MODIFIER
 * variant of {@link FireBlade} (family root {@code avatarbending:fire_blade}; chosen by holding the
 * modifier key on release, ruling R-INPUT).
 *
 * <p>The disc is a real travelling projectile built on {@link FireProjectileConstruct} (ruling
 * R-PROJ) through {@link FireBladeDiscConstruct}: it flies {@link FireBladeCurve#DISC_RANGE} blocks
 * at {@link FireBladeCurve#DISC_SPEED} blocks per tick, <b>cuts through every creature in its
 * path, hitting each once</b> (the plan: "travels the full distance, hitting each target once"),
 * and stops at the first wall. Like the arc it slices without destroying: it ignites neither
 * creatures nor blocks. Damage is {@code FireDamage.source(level, disc, caster)} scaled once at
 * launch; a refused hit does nothing and still counts as that creature's one hit.
 *
 * <p><b>Deviation from the plan's draft (labelled):</b> the plan resolved the whole 24 blocks in
 * one instant pass; a flying disc is what the canon technique looks like and what the project's
 * other projectile (Fire Fists) was converted to.
 *
 * <p><b>Animation.</b> The cast emits a small throw flourish from the player emitter, so the
 * packet is stamped with THIS id and plays {@code fire_blade_disc_release} (a flung sidearm throw,
 * distinct from the slash). Pose reference FA-2 only (section 5.2 row 7, WEAK): the disc has no
 * image of its own; see {@link FireBlade}.
 */
public class FireBladeDisc implements ServerAbility {

    public static final String ID = "avatarbending:fire_blade_disc";

    /** Server ticks between the cast and the disc leaving the hand: the clip's strike beat. */
    public static final int THROW_DELAY_TICKS = Math.round(FireBlade.DISC_STRIKE_SECONDS * 20);

    @Override public String id() { return ID; }
    @Override public String family() { return FireBlade.ID; }
    @Override public AbilityVariant variant() { return AbilityVariant.MODIFIER; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 12f; }
    @Override public int cooldownTicks() { return FireTimings.cooldown(id()); }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        VfxRamp ramp = FirePassives.rampFor(ctx.state());
        var abilityId = ctx.abilityId();
        float damage = FireDamage.scale(player, ctx.state(), FireBladeCurve.DISC_DAMAGE);

        // The disc leaves the hand on the release clip's strike beat, after the coil: the aim is
        // read then (same pattern as Fire Whip). Chi and cooldown were settled at the cast.
        DelayedCasts.schedule(player.server, THROW_DELAY_TICKS, player, () -> {
            if (player.isRemoved() || !player.isAlive() || player.serverLevel() != level) return;
            Vec3 look = player.getLookAngle();
            var params = new FireProjectileConstruct.Params(
                    look,
                    FireBladeCurve.DISC_SPEED,
                    FireBladeCurve.DISC_RANGE,
                    FireBladeCurve.DISC_HIT_RADIUS,
                    damage,
                    0,   // slices without destroying: ignites no creature...
                    0,   // ...and no block
                    0,
                    ramp,
                    1f);
            FireBladeDiscConstruct disc = FireBladeDiscConstruct.throwDisc(player, abilityId, params,
                    FireBladeCurve.discLifeTicks());
            FireCues.play(level, player, "fire_blade_disc.cast");
            // The disc whirrs for as long as it flies; the loop follows it and ends when it is gone.
            LoopingSounds.startBeat(disc, "loop", abilityId.toString(), Beat.LOOP, FireBladeCurve.discLifeTicks() + 2);
        });

        // The throw flourish at the muzzle. A player-emitter play at cast time is the cast start
        // (R29): it is what carries this variant's release clip to every viewer (the client holds
        // the flare itself until the strike beat).
        Vec3 look = player.getLookAngle();
        ctx.vfx().play(FireBladeVfx.discThrow(
                player.getEyePosition().add(look.scale(FireProjectileConstruct.MUZZLE_OFFSET)), look, ramp));
    }
}
