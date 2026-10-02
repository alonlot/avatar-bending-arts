package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.primitive.Targeting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: "fire bomb" - a downward explosive thrust. Fire spec, ability 9, the spec's <b>shift</b>
 * of Leg Forms: a SHIFT variant of the family root {@code avatarbending:leg_forms} (chosen by
 * holding sneak on release, ruling R-INPUT), still Adept, not a separate unlock.
 *
 * <p><b>Where it goes off.</b> On the ground, at the caster's feet. In the air, on the ground BELOW
 * them: a collider clip straight down from the feet up to {@value LegFormsMath#BOMB_DROP_REACH}
 * blocks finds the surface, the blast is centred on it, and the caster is thrown down toward it at
 * {@link LegFormsMath#slamVelocityY} (the thrust of the legs; a fall is never slowed and the caster
 * is never boosted up). With no ground that close it goes off in the air at the caster's feet and
 * leaves no fire (there is nothing to burn) and no slam. This is the plan's "ignites the ground
 * around the landing" read literally; the plan's draft burst only ever at the caster's own
 * position (labelled deviation).
 *
 * <p><b>The blast.</b> Every creature within {@value LegFormsMath#BOMB_RADIUS} blocks of the centre
 * ({@code Targeting.sphere}, with a clear line from just above the centre, so cover matters) takes
 * {@code FireDamage.scale}d fire damage once and, only if {@code hurt()} accepted it, is ignited
 * and thrown outward (resistance-scaled, finite for a target exactly on the centre). Then a ring of
 * at most {@value LegFormsMath#BOMB_BLOCK_BUDGET} fires is left on the ground at the blast's edge,
 * through {@code FireWorldEdit.ignite} (vetoable with the caster as actor, never a block entity, no
 * drops) with each fire's real support face. The plan's fire seeds {@code BlockPos.containing} at the
 * caster's Y on the ring, which finds no air-on-ground at a different height; the ground spot is
 * searched one block up or down (R-D).
 *
 * <p><b>Animation.</b> No image reference covers a downward thrust (pose reference section 5.2
 * row 9 lists FA-3 / FA-13 for the windup, FA-12 / FA-13 for the release): the clip is the WINDUP's
 * raised kicking leg (FA-3) stamped straight down into a low landing, the arms flung out wide, as
 * in the other ground-burst release ({@code BlazingRing}); the body drops hard on the beat.
 * {@code leg_forms_fire_bomb_release}. See {@link LegForms}.
 */
public class LegFormsFireBomb implements ServerAbility {

    public static final String ID = "avatarbending:leg_forms_fire_bomb";

    /** Seconds into {@code leg_forms_fire_bomb_release} at which the stamp lands (3 ticks). */
    public static final float STRIKE_SECONDS = 0.15f;

    @Override public String id() { return ID; }
    @Override public String family() { return LegForms.ID; }
    @Override public AbilityVariant variant() { return AbilityVariant.SHIFT; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 13f; }
    @Override public int cooldownTicks() { return 45; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();

        Vec3 centre = player.position();
        boolean slam = false;
        if (!player.onGround()) {
            BlockHitResult below = level.clip(new ClipContext(centre,
                    centre.add(0, -LegFormsMath.BOMB_DROP_REACH, 0),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (below.getType() == HitResult.Type.BLOCK) {
                centre = below.getLocation();
                slam = true;
            }
        }

        float damage = FireDamage.scale(player, ctx.state().getTier(), LegFormsMath.BOMB_DAMAGE);
        DamageSource source = FireDamage.source(level, player, player);
        Vec3 from = centre.add(0, 0.9, 0);
        for (LivingEntity target : Targeting.sphere(level, centre.add(0, 0.5, 0), LegFormsMath.BOMB_RADIUS, player)) {
            if (LegFormsSupport.sharesVehicleWith(player, target)) continue;
            if (!LegFormsSupport.canReach(level, player, from, target)) continue;
            if (!target.hurt(source, damage)) continue; // refused: no burning, no knockback either
            target.setSecondsOnFire(LegFormsMath.BOMB_IGNITE_SECONDS);
            LegFormsSupport.shove(target, LegFormsMath.outwardPush(target.getX() - centre.x, target.getZ() - centre.z,
                    LegFormsMath.BOMB_KNOCKBACK, LegFormsMath.BOMB_LIFT, LegFormsSupport.resistanceOf(target)));
        }

        LegFormsSupport.igniteRing(level, player, centre, from, LegFormsMath.BOMB_RADIUS);

        if (slam) {
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x, LegFormsMath.slamVelocityY(v.y), v.z);
            player.hurtMarked = true;
        }

        // A player-emitter play at cast time is the cast start (R29): it carries this variant's clip.
        ctx.vfx().play(LegFormsVfx.fireBomb(centre, LegForms.rampFor(ctx)));

        level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.6f, 1.4f);
        level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8f, 0.7f);
    }
}
