package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.server.DelayedCasts;
import com.avatarbending.sound.FireCues;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
 * <p><b>The move.</b> Cast on the ground, the caster LEAPS ({@link LegFormsMath#BOMB_HOP_SPEED}),
 * is thrown DOWN at {@link LegFormsMath#BOMB_DIVE_TICKS} ticks (a fall is never slowed) and the
 * ground goes off where they land, {@link #IMPACT_TICKS} ticks after the cast, on the release
 * clip's strike beat ({@code DelayedCasts}). Cast already airborne, the dive and the blast are
 * immediate, centred on the ground below (a collider clip down {@value LegFormsMath#BOMB_DROP_REACH}
 * blocks); with no ground that close it goes off in the air and slams nobody.
 *
 * <p><b>The blast.</b> Every creature within {@value LegFormsMath#BOMB_RADIUS} blocks of the centre
 * ({@code Targeting.sphere}, with a clear line from just above the centre, so cover matters) takes
 * {@code FireDamage.scale}d fire damage once and, only if {@code hurt()} accepted it, is ignited
 * and thrown outward (resistance-scaled, finite for a target exactly on the centre). No vanilla
 * fire block is placed: the look is a shockwave ring racing out along the ground and a char mark
 * ({@link LegFormsVfx#fireBomb}).
 *
 * <p><b>Animation.</b> No image reference covers a downward thrust (pose reference section 5.2
 * row 9 lists FA-3 / FA-13 for the windup, FA-12 / FA-13 for the release): the clip is the WINDUP's
 * raised kicking leg (FA-3) stamped straight down into a low landing, the arms flung out wide, as
 * in the other ground-burst release ({@code BlazingRing}); the body drops hard on the beat.
 * {@code leg_forms_fire_bomb_release}. See {@link LegForms}.
 */
public class LegFormsFireBomb implements ServerAbility {

    public static final String ID = "avatarbending:leg_forms_fire_bomb";

    /** Seconds into {@code leg_forms_fire_bomb_release} at which the stamp lands (10 ticks). */
    public static final float STRIKE_SECONDS = FireTimings.LEG_FORMS_FIRE_BOMB_STRIKE_SECONDS;
    /** The blast's tick after the cast: the landing, on the clip's strike beat. */
    public static final int IMPACT_TICKS = 10;

    @Override public String id() { return ID; }
    @Override public String family() { return LegForms.ID; }
    @Override public AbilityVariant variant() { return AbilityVariant.SHIFT; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 13f; }
    @Override public int cooldownTicks() { return FireTimings.cooldown(id()); }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float damage = FireDamage.scale(player, ctx.state(), LegFormsMath.BOMB_DAMAGE);
        VfxRamp ramp = LegForms.rampFor(ctx);

        if (player.onGround()) {
            // The jump and the dive, then the blast on the landing: the legs launch the caster, a
            // beat later they are thrust down, and the ground goes off where they land. The beats
            // match leg_forms_fire_bomb_release (rise, dive, stamp at STRIKE_SECONDS).
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x, LegFormsMath.BOMB_HOP_SPEED, v.z);
            player.hurtMarked = true;
            ctx.vfx().play(LegFormsVfx.launch(player.position(), ramp));
            DelayedCasts.schedule(player.server, LegFormsMath.BOMB_DIVE_TICKS, player, () -> {
                if (!alive(player, level)) return;
                dive(level, player, ramp);
            });
            DelayedCasts.schedule(player.server, IMPACT_TICKS, player, () -> {
                if (!alive(player, level)) return;
                detonate(level, player, damage, ramp, false);
            });
            return;
        }

        // Already airborne: the dive is now, and the blast goes off on the ground below.
        ctx.vfx().play(LegFormsVfx.launch(player.position(), ramp));
        detonate(level, player, damage, ramp, true);
    }

    /** The caster is thrown down (a fall is never slowed) with a streak of fire behind the feet. */
    private static void dive(ServerLevel level, ServerPlayer player, VfxRamp ramp) {
        if (player.onGround()) return;
        Vec3 v = player.getDeltaMovement();
        player.setDeltaMovement(v.x, LegFormsMath.slamVelocityY(v.y), v.z);
        player.hurtMarked = true;
        Vec3 feet = player.position();
        new ServerVfxEmitter(player, new ResourceLocation(ID)).play(LegFormsVfx.dive(feet, ramp));
    }

    private static boolean alive(ServerPlayer player, ServerLevel level) {
        return !player.isRemoved() && player.isAlive() && player.serverLevel() == level;
    }

    /**
     * The blast: on the ground at the feet, or on the ground below an airborne caster (a collider
     * clip straight down); with no ground in reach it goes off in the air and slams nobody.
     * {@code slam} throws a caster who is still in the air down at the spot (the airborne cast; the
     * grounded cast already dived). No fire block is placed: the ring is the effect's own.
     */
    private static void detonate(ServerLevel level, ServerPlayer player, float damage, VfxRamp ramp, boolean slam) {
        Vec3 centre = player.position();
        boolean ground = player.onGround();
        if (!ground) {
            BlockHitResult below = level.clip(new ClipContext(centre,
                    centre.add(0, -LegFormsMath.BOMB_DROP_REACH, 0),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (below.getType() == HitResult.Type.BLOCK) {
                centre = below.getLocation();
                ground = true;
            } else {
                slam = false;
            }
        }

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

        if (slam) {
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x, LegFormsMath.slamVelocityY(v.y), v.z);
            player.hurtMarked = true;
        }

        if (ground) {
            new ServerVfxEmitter(player, new ResourceLocation(ID)).play(LegFormsVfx.fireBomb(centre, ramp));
        }
        FireCues.play(level, centre, "leg_forms_fire_bomb.cast");
    }
}
