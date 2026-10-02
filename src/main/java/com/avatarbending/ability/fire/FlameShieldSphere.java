package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.fire.FlameShieldConstruct;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: "disappearing fire" (Flame Shield): the spec's <b>shift (master): sphere of fire that
 * masks an escape</b>. Fire spec ability 8; the spec marks this variant "(master)" explicitly, so
 * it alone requires {@link MasteryTier#MASTER} even though it shares a scroll with the other two
 * (the server checks the tier per variant, learning teaches the whole family). SHIFT variant of the
 * family root {@code avatarbending:flame_shield} (chosen by sneaking on release, ruling R-INPUT).
 *
 * <p>A ball of flame of {@value FlameShieldMath#SPHERE_RADIUS} blocks round the caster that follows
 * them for {@value FlameShieldMath#SPHERE_LIFE_TICKS} ticks: a {@link FlameShieldConstruct}
 * ({@code Mode.SPHERE}). It stops projectiles from every direction, burns and throws back
 * creatures that touch it, and its inside is thick with vanilla smoke so the caster cannot be seen
 * through it ("masks an escape"). Labelled deviation: the masking is VISUAL only (the plan's
 * LARGE_SMOKE burst); mobs' targeting is not touched, because no invented mechanic is added beyond
 * the spec's description.
 *
 * <p><b>Animation.</b> Pose reference FA-5 (pose doc section 5.2 row 8) for the stance, the arms
 * sweeping out and round in a circle before closing overhead (the circular parry of the canon
 * description). The cast emits a flourish from the player emitter, so the packet is stamped with
 * THIS id and plays {@code flame_shield_sphere_release}. See {@link FlameShield}.
 */
public class FlameShieldSphere implements ServerAbility {

    public static final String ID = "avatarbending:flame_shield_sphere";

    @Override public String id() { return ID; }
    @Override public String family() { return FlameShield.ID; }
    @Override public AbilityVariant variant() { return AbilityVariant.SHIFT; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.MASTER; }
    @Override public float chiCost() { return 16f; }
    @Override public int cooldownTicks() { return 100; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 centre = new Vec3(player.getX(), player.getY() + player.getBbHeight() * 0.5, player.getZ());

        FlameShieldConstruct.spawnShield(player, ctx.abilityId(), FlameShieldConstruct.Mode.SPHERE, centre,
                FlameShieldMath.SPHERE_LIFE_TICKS,
                FireDamage.scale(player, ctx.state().getTier(), FlameShieldMath.SPHERE_DAMAGE),
                FlameShield.ramp(ctx), 0.0, 1.0);

        // The flourish: flame spreading out to the sphere's edge and a puff of smoke. A player-emitter
        // play at cast time is the cast start (R29): it carries this variant's release clip.
        ctx.vfx().play(FlameShieldVfx.cast(centre, FlameShield.ramp(ctx), FlameShieldMath.SPHERE_RADIUS));

        // Layered vanilla: a hiss of extinguished fire under a blaze breath (the smoke screen).
        level.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0f, 0.6f);
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_AMBIENT, SoundSource.PLAYERS, 0.8f, 0.6f);
    }
}
