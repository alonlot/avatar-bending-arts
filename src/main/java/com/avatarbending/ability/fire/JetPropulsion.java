package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.fire.JetPropulsionConstruct;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: "jet propulsion / jet flight; jet-stepping; wall run" - Azula over the Boiling Rock lake,
 * Jeong Jeong's rising jets. Fire spec (docs/superpowers/specs/2026-09-17-fire-nation-design.md),
 * ability 12, <b>MASTER</b> tier: "L hold: flight - R: brief air-walk on flame bursts - shift: run
 * up a vertical surface"; the pose line is "Arms and legs angled back, body leaning into travel."
 * This is the family root, the spec's <b>L</b> (hold to charge a longer flight); the spec's <b>R</b>
 * is {@link JetPropulsionAirWalk} ("jet-stepping", MODIFIER) and its <b>shift</b> is
 * {@link JetPropulsionWallRun} (SHIFT). Learning this root teaches all three; the server checks the
 * tier per variant, and all three are Master (ruling R-F).
 *
 * <p><b>What one cast does.</b> A launch ({@link JetPropulsionMath#boostVelocity}, a push forward and
 * a lift that grow with the charge, capped at {@link JetPropulsionMath#MAX_BOOST_SPEED}) and then
 * steered flight for {@link JetPropulsionMath#flightTicks} ticks (10 for a tap, 40 for a full charge): a
 * {@link JetPropulsionConstruct} writes the caster's velocity each tick from
 * {@link JetPropulsionMath#flightStep} (they fly where they look, speed capped at
 * {@link JetPropulsionMath#MAX_FLIGHT_HORIZONTAL} blocks/tick) and flags it for the client
 * ({@code hurtMarked = true}). A Slow Falling effect (thrust ticks plus a fixed tail, bounded) cushions
 * the landing.
 *
 * <p><b>No infinite flight.</b> One cast is at most {@link JetPropulsionMath#FLIGHT_MAX_TICKS} ticks, and
 * all three jets together may burn at most {@link JetPropulsionMath#AIR_BUDGET_TICKS} ticks of fuel between
 * touches of the ground ({@link JetPropulsionMath#grant}): the fuel used is stored on the player
 * ({@value #FUEL_KEY} in their persistent data) and refilled by a cast made from solid ground
 * ({@link JetPropulsionMath#fuelUsedAtCast}; the client's {@code onGround} claim only counts when the server also sees support under the feet, {@link JetPropulsionMath#standsOnSolidGround}). A cast with an empty tank does nothing and is refunded
 * ({@link MovementCast#refund}). The fuel is paid when the jet is granted, so ending a flight early
 * (landing, a liquid) does not hand it back. Fall damage is not removed by any other route: the effect
 * and the fall-distance reset last only while a jet fires and the slow fall is bounded.
 *
 * <p><b>Safety.</b> Every velocity is finite and capped ({@link MovementRules}, {@link JetPropulsionMath});
 * a caster who is riding, gliding on an elytra, a spectator, asleep or dead is never moved (the cast does
 * nothing and is refunded); casting cancels any other movement effect; the jet ends at once if the
 * caster dies, disconnects or changes dimension, enters water or lava, or lands.
 *
 * <p>Deviations from the plan's draft (all labelled): (1) the plan applied ONE impulse
 * ({@code look * (1 + 1.5 * charge)} plus up to 1.6 upward, unbounded by any cap) and slow falling; here
 * flight is steered and sustained, bounded and fuel-limited. (2) The Air Walk was only a Slow Falling
 * effect; here it is a real level walk on air with bursts. (3) The Wall Run probed with
 * {@code BlockPos.containing(lookPoint)} (R-D: the wrong block for rays travelling in the negative
 * directions) and climbed for one impulse; here it probes on the server every tick and climbs while the
 * wall lasts. (4) Casts that cannot do anything are refunded. No damage and no world edit (neither is in
 * the spec text).
 *
 * <h2>Animation</h2>
 * Clips are registered in {@link #register}. Pose reference
 * {@code docs/superpowers/specs/2026-10-02-animation-pose-reference.md} section 5.2 row 12 gives
 * <b>FA-6</b> ([S], Jeong Jeong's jet propulsion: body vertical, <b>arms straight overhead</b>, legs
 * together trailing down, jets below, seen from the front as he rises vertically). The pose doc maps it
 * to the vertical rise (the primary launch) and to the wall run, and notes that the Fire spec's "arms and
 * legs angled back" describes the HORIZONTAL flight (Azula), not the still. So: the primary release and
 * the wall-run release use FA-6 (arms overhead, legs together / pumping up the wall); the Air Walk
 * release is the spec's horizontal posture, a forward-leaning body with arms and legs angled back. The
 * windup is the squat of the jets gathering (arms swept down and back, a crouch) that FA-6 rises from;
 * the charge loop holds that squat. FA-6 shows no windup, so that part follows the Northern Shaolin
 * description (master spec 7.1: low stances before an explosive linear rise). The {@code body} bone
 * pitches the whole model (see {@link FlameCharge}); the lean's sign is derived from the loader and
 * vanilla's swimming transform, not seen in game.
 */
public class JetPropulsion implements ServerAbility {

    public static final String ID = "avatarbending:jet_propulsion";

    /** Animation clip ids (assets/avatarbending/player_animation/). */
    public static final String WINDUP_CLIP = "avatarbending:jet_propulsion_windup";
    public static final String CHARGE_LOOP_CLIP = "avatarbending:jet_propulsion_charge_loop";
    public static final String RELEASE_CLIP = "avatarbending:jet_propulsion_release";
    public static final String AIR_WALK_RELEASE_CLIP = "avatarbending:jet_propulsion_air_walk_release";
    public static final String WALL_RUN_RELEASE_CLIP = "avatarbending:jet_propulsion_wall_run_release";

    /** Key in the player's persistent data holding the jet fuel burned since they last cast from the ground. */
    static final String FUEL_KEY = "avatarbending_jet_fuel_used";
    /** How far below the feet the server looks for support when deciding a refill (blocks). */
    static final double SUPPORT_PROBE = 0.2;

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.MASTER; }
    @Override public float chiCost() { return 14f; }
    @Override public int cooldownTicks() { return 30; }
    /** Held charge lengthens the flight, so chi is billed for it too (parallel-rules addendum 3). */
    @Override public boolean usesCharge() { return true; }

    /**
     * Registers the family root, its two variants and the animation clips (ruling R-MS: the one call
     * {@code FireAbilities.bootstrap} makes).
     *
     * <p>Clip layout: the held ability is the family root, so the windup (the squat) and the charge loop
     * are stamped under the root and shared by all three casts; the release clip depends on which id the
     * cast packet carries, and each member emits a cast-time player-emitter spec stamped with its own id,
     * so each has its own binding (the root's {@code modifier} slot names the Air Walk clip, the
     * MODIFIER variant's pose). {@code strikeSeconds} 0 for all: the impulse is applied on the server in
     * the cast tick and the server never waits for an animation beat.
     */
    public static void register(AbilityRegistry registry, AnimationBinding animations) {
        JetPropulsion root = new JetPropulsion();
        JetPropulsionAirWalk airWalk = new JetPropulsionAirWalk();
        JetPropulsionWallRun wallRun = new JetPropulsionWallRun();
        registry.register(root);
        registry.register(airWalk);
        registry.register(wallRun);
        animations.register(root.id(),
                new AnimationClipSet(WINDUP_CLIP, CHARGE_LOOP_CLIP, RELEASE_CLIP, AIR_WALK_RELEASE_CLIP), 0f);
        animations.register(airWalk.id(),
                new AnimationClipSet(WINDUP_CLIP, CHARGE_LOOP_CLIP, AIR_WALK_RELEASE_CLIP, null), 0f);
        animations.register(wallRun.id(),
                new AnimationClipSet(WINDUP_CLIP, CHARGE_LOOP_CLIP, WALL_RUN_RELEASE_CLIP, null), 0f);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        VfxRamp ramp = MovementCast.rampFor(ctx);

        int granted = MovementCast.movable(player)
                ? grantFuel(player, JetPropulsionMath.flightTicks(ctx.charge())) : 0;
        if (granted <= 0) {
            fizzle(ctx, this, ramp);
            return;
        }

        Vec3 look = player.getLookAngle();
        double[] v = JetPropulsionMath.boostVelocity(look.x, look.y, look.z, ctx.charge());
        player.setDeltaMovement(v[0], v[1], v[2]);
        player.hurtMarked = true;
        slowFall(player, JetPropulsionMath.slowFallTicks(granted, JetPropulsionMath.FLIGHT_SLOW_FALL_TAIL_TICKS));
        JetPropulsionConstruct.begin(player, ctx.abilityId(), JetPropulsionConstruct.Mode.FLIGHT, granted, v,
                0, 0, ramp);

        // A player-emitter play at cast time is the cast start (R29): it carries the release clip.
        ctx.vfx().play(JetPropulsionVfx.liftoff(player.position(), ramp));
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0f, 0.5f);
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.6f, 0.7f);
    }

    // ---- helpers shared by the three members (package-private: the variants are in their own files) ----

    /** The fuel the player has burned since they last cast from the ground (0 if none is recorded). */
    public static int fuelUsed(ServerPlayer player) {
        return Math.max(0, player.getPersistentData().getInt(FUEL_KEY));
    }

    /** Test/support hook: sets the stored fuel use (clamped to the whole tank). */
    public static void setFuelUsed(ServerPlayer player, int ticks) {
        player.getPersistentData().putInt(FUEL_KEY,
                Math.max(0, Math.min(JetPropulsionMath.AIR_BUDGET_TICKS, ticks)));
    }

    /**
     * Pays for a jet: refills the tank if the caster is on solid ground, then takes up to
     * {@code requested} ticks from what is left and records them as used.
     *
     * @return the ticks granted, 0 if the tank is empty (nothing is recorded then)
     */
    static int grantFuel(ServerPlayer player, int requested) {
        boolean grounded = JetPropulsionMath.standsOnSolidGround(player.onGround(), serverSeesSupport(player));
        int used = JetPropulsionMath.fuelUsedAtCast(grounded, fuelUsed(player));
        int granted = JetPropulsionMath.grant(requested, used);
        setFuelUsed(player, granted > 0 ? used + granted : used);
        return granted;
    }

    /**
     * Server-side support check: is there a collision shape in the 0.2 blocks directly under the feet?
     * The client-reported {@code onGround} alone is never trusted for the tank refill.
     */
    static boolean serverSeesSupport(ServerPlayer player) {
        AABB box = player.getBoundingBox();
        AABB below = new AABB(box.minX, box.minY - SUPPORT_PROBE, box.minZ, box.maxX, box.minY, box.maxZ);
        return !player.level().noCollision(player, below);
    }

    /** A cast that has nothing to do (no fuel, no wall, cannot be moved): a puff of smoke and the charge handed back. */
    static void fizzle(AbilityContext ctx, Ability ability, VfxRamp ramp) {
        MovementCast.refund(ctx, ability);
        ServerPlayer player = ctx.player();
        // Still a cast-time player-emitter play, so the client's windup pose is resolved.
        ctx.vfx().play(JetPropulsionVfx.fizzle(player.position().add(0, 1.0, 0), ramp));
    }

    /** Slow Falling for {@code ticks} ticks (no particles, no icon), the cushion after the jets stop. */
    static void slowFall(ServerPlayer player, int ticks) {
        if (ticks > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, ticks, 0, false, false));
        }
    }
}
