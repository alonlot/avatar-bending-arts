package com.avatarbending.entity.fire;

import com.avatarbending.ability.fire.JetPropulsionMath;
import com.avatarbending.ability.fire.JetPropulsionVfx;
import com.avatarbending.core.sound.Beat;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.FireEntities;
import com.avatarbending.sound.FireCues;
import com.avatarbending.sound.LoopingSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The timer behind every multi-tick Jet Propulsion (canon "jet propulsion / jet flight;
 * jet-stepping; wall run", Fire spec ability 12, MASTER tier): an invisible, unsaved construct that
 * follows its caster and, each tick for a bounded number of ticks, writes their velocity from the
 * pure {@link JetPropulsionMath} and flags it for sync ({@code hurtMarked}, so the client takes it
 * instead of its own prediction). One class, three {@link Mode}s:
 * <ul>
 *   <li>{@link Mode#FLIGHT} (the primary): steered flight along the look vector, speed capped,
 *       ends when the thrust ticks run out, on landing, or on entering water or lava;</li>
 *   <li>{@link Mode#AIR_WALK} (the R variant, "jet-stepping"): a level walk on bursts of flame, a
 *       step every few ticks, ending on landing once it has left the ground;</li>
 *   <li>{@link Mode#WALL_RUN} (the shift variant): climbs while a wall stays in front of the caster
 *       (probed on the SERVER every tick) and hops over the top when the wall ends.</li>
 * </ul>
 * Every mode resets the caster's fall distance while it thrusts (the cushion of jets) and is
 * bounded by its tick budget, which the ability has already limited by the fuel rule
 * ({@link JetPropulsionMath#grant}). It ends at once if the caster dies, disconnects, changes
 * dimension or can no longer be moved ({@link FireMovementConstruct}). Exhaust and step bursts are
 * construct-emitter plays (they are not cast starts, R29); the cast-time burst is the ability's.
 * Jet Propulsion deals no damage and edits no blocks (the plan's version did neither).
 */
public class JetPropulsionConstruct extends FireMovementConstruct {

    /** Which jet this construct runs. */
    public enum Mode { FLIGHT, AIR_WALK, WALL_RUN }

    private boolean configured;
    private Mode mode = Mode.FLIGHT;
    private double vx, vy, vz;
    private double wallDx, wallDz;
    private VfxRamp ramp = VfxRamp.FIRE;
    private int elapsed;
    private int runTicks;
    private boolean descending;
    private int descentTick;
    private Vec3 lastPos;

    public JetPropulsionConstruct(EntityType<? extends JetPropulsionConstruct> type, Level level) {
        super(type, level);
    }

    /**
     * Starts a jet for {@code owner} that runs {@code ticks} ticks (already limited by fuel).
     * {@code velocity} is the launch velocity the owner has just been given (the FLIGHT mode
     * carries on from it); {@code wallDx, wallDz} is the inward direction of the wall (WALL_RUN
     * only). Cancels any other movement effect of the owner first.
     */
    public static JetPropulsionConstruct begin(ServerPlayer owner, ResourceLocation abilityId, Mode mode,
                                               int ticks, double[] velocity, double wallDx, double wallDz,
                                               VfxRamp ramp) {
        cancelMovementOf(owner);
        return spawn(owner.serverLevel(), FireEntities.JET_PROPULSION_CONSTRUCT.get(), owner, abilityId,
                owner.position(),
                Math.max(1, ticks) + (mode == Mode.WALL_RUN ? JetPropulsionMath.WALL_DESCENT_TICKS : 0)
                        + (mode == Mode.FLIGHT ? JetPropulsionMath.FLIGHT_COAST_TICKS : 0), c -> {
                    c.configured = true;
                    c.runTicks = Math.max(1, ticks);
                    c.mode = mode;
                    c.vx = velocity[0];
                    c.vy = velocity[1];
                    c.vz = velocity[2];
                    c.wallDx = wallDx;
                    c.wallDz = wallDz;
                    c.ramp = ramp;
                });
    }

    public Mode mode() { return mode; }

    /** True once a wall run has left the wall (vault or fuel out) and is coming down on braking pulses. */
    public boolean descending() { return descending; }

    /** Ticks this jet has run. */
    public int elapsedTicks() { return elapsed; }

    @Override
    protected void constructTick() {
        ServerPlayer owner = configured ? movableOwner() : null;
        if (owner == null || !(level() instanceof ServerLevel level)) {
            discard(); // caster gone, dead, changed dimension or cannot be moved: end quietly
            return;
        }
        setPos(owner.position()); // stay with the caster so the effects below reach their viewers
        int tick = elapsed++;
        if (owner.isInWater() || owner.isInLava()) { // a jet does not fire under a liquid
            discard();
            return;
        }
        switch (mode) {
            case FLIGHT -> flightTick(level, owner, tick);
            case AIR_WALK -> airWalkTick(level, owner, tick);
            case WALL_RUN -> wallRunTick(level, owner, tick);
        }
    }

    private void flightTick(ServerLevel level, ServerPlayer owner, int tick) {
        Vec3 pos = owner.position();
        Vec3 moved = lastPos == null ? Vec3.ZERO : pos.subtract(lastPos);
        lastPos = pos;
        boolean fists = runTicks >= JetPropulsionMath.FLIGHT_FIST_JET_TICKS;
        if (tick > 3 && owner.onGround()) { // landed: the flight is over, with a short flare
            if (tick > 6) vfx().play(JetPropulsionVfx.landingBurst(pos, ramp));
            discard();
            return;
        }
        if (tick >= runTicks) { // the thrust is spent: coast on the jets' fading flame while still fast
            double speed = moved.length();
            if (speed < JetPropulsionMath.COAST_MIN_SPEED) {
                discard();
                return;
            }
            owner.resetFallDistance();
            if (tick % 2 == 0) {
                float fade = (float) Math.min(1.0, 0.45 + speed / 1.2);
                vfx().play(JetPropulsionVfx.exhaust(pos, moved, ramp, fists, fade));
            }
            return;
        }
        Vec3 look = owner.getLookAngle();
        double[] v = JetPropulsionMath.flightStep(vx, vy, vz, look.x, look.y, look.z);
        vx = v[0];
        vy = v[1];
        vz = v[2];
        push(owner, v);
        if (tick % 2 == 0) vfx().play(JetPropulsionVfx.exhaust(pos, new Vec3(vx, vy, vz), ramp, fists));
        if (tick == 0) {
            // The thrust loop sounds for as long as this jet burns: it follows the construct and ends with it.
            LoopingSounds.startBeat(this, "loop", abilityId().toString(), Beat.LOOP, lifeTicks() + 2);
        }
    }

    private void airWalkTick(ServerLevel level, ServerPlayer owner, int tick) {
        if (tick >= JetPropulsionMath.STEP_PERIOD && owner.onGround()) { // came back down: over
            discard();
            return;
        }
        Vec3 look = owner.getLookAngle();
        push(owner, JetPropulsionMath.airWalkVelocity(tick, look.x, look.z));
        if (JetPropulsionMath.isStepTick(tick)) {
            vfx().play(JetPropulsionVfx.step(owner.position(), ramp));
            FireCues.playBeat(level, owner, abilityId().toString(), Beat.LOOP);
        }
    }

    private void wallRunTick(ServerLevel level, ServerPlayer owner, int tick) {
        if (descending) {
            descentTick(owner);
            return;
        }
        boolean wallGone = !wallStillThere(level, owner);
        if (wallGone && tick < JetPropulsionMath.MIN_TICKS_FOR_VAULT) { // never got going
            discard();
            return;
        }
        if (wallGone || tick >= runTicks) {
            if (wallGone) { // the top: hop over the ledge on a heavy burst from the feet
                push(owner, JetPropulsionMath.vaultVelocity(wallDx, wallDz));
                vfx().play(JetPropulsionVfx.vaultBurst(owner.position(), wallDx, wallDz, ramp));
            }
            descending = true; // fuel out mid-wall falls through the same braked descent
            descentTick = 0;
            return;
        }
        push(owner, JetPropulsionMath.wallRunVelocity(wallDx, wallDz));
        if (JetPropulsionMath.isWallBurstTick(tick)) {
            vfx().play(JetPropulsionVfx.wallBurst(owner.position(), wallDx, wallDz, ramp));
        }
        if (tick == 0) {
            // A wall run thrusts like the jet it is a variant of (the family root's loop cue).
            LoopingSounds.startBeat(this, "loop", abilityId().toString(), Beat.LOOP, runTicks + 2);
        }
    }

    /** Coming down after the climb: foot-jet braking pulses while falling, a landing burst on touchdown. */
    private void descentTick(ServerPlayer owner) {
        int t = ++descentTick;
        if (t >= 3 && owner.onGround()) {
            vfx().play(JetPropulsionVfx.landingBurst(owner.position(), ramp));
            discard();
            return;
        }
        owner.resetFallDistance();
        Vec3 v = owner.getDeltaMovement();
        if (JetPropulsionMath.isBrakeTick(t) && v.y < -JetPropulsionMath.BRAKE_FALL_SPEED) {
            owner.setDeltaMovement(v.x, -JetPropulsionMath.BRAKE_FALL_SPEED, v.z);
            owner.hurtMarked = true;
            vfx().play(JetPropulsionVfx.brakePulse(owner.position(), ramp));
        }
    }

    /** True while the wall the run started on is still within reach of the caster's chest (server-side clip). */
    private boolean wallStillThere(ServerLevel level, ServerPlayer owner) {
        Vec3 chest = owner.position().add(0, 0.9, 0);
        Vec3 end = chest.add(wallDx * JetPropulsionMath.WALL_KEEP_REACH, 0, wallDz * JetPropulsionMath.WALL_KEEP_REACH);
        BlockHitResult hit = level.clip(new ClipContext(chest, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, owner));
        return hit.getType() == HitResult.Type.BLOCK;
    }

    /** Writes the caster's velocity, flags it for the client, and cancels the fall they would otherwise pay for. */
    private static void push(ServerPlayer owner, double[] v) {
        owner.setDeltaMovement(v[0], v[1], v[2]);
        owner.hurtMarked = true;
        owner.resetFallDistance();
    }

    // Not saved (see FireMovementConstruct): nothing to add to or read from NBT.
}
