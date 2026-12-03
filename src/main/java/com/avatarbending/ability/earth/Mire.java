package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.block.earth.QuicksandBlock;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.QuicksandMath;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStates;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Earth spec ability 7, <b>Mire</b> - canon <i>quicksand</i>. L: the aimed patch of soil or sand
 * (3x3, two deep) turns to quicksand that swallows whoever stands on it; hold: a wider 5x5 patch
 * (a full-Jing release widens either by one ring). Cast while falling from a height (not on the
 * ground, fall distance over {@link #SOFT_LANDING_FALL}) and the ground beneath the bender turns
 * to a one-deep quicksand pool instead - "also a soft landing for yourself from a height": sinking into it
 * cancels the fall. Only soil and sand can be mired ({@code EarthStates.mireable}); stone is left
 * alone. The patch is a real, permanent world edit (journalled, vetoable, capped) and stays
 * bendable. Canon: Toph and Katara pushing the drill slurry back; Toph in the swamp with Korra.
 *
 * <p>Aim (lane ruling LB-2: it must work when the caster looks level at a target): the creature
 * in a narrow cone of the look first (the ground under it), else the ground face the look ray
 * hits, else the ground a few blocks straight ahead.
 *
 * <p>Animation (spec: "palms down and low, fingers spread, wrists rolling in small alternating
 * circles - the one earth form with a wet, churning quality"), legs rooted in a wide low horse:
 * {@code mire_windup} sinks the stance and lowers the palms, {@code mire_churn_loop} rolls the
 * wrists in alternating circles while held (the server shows the aimed ground churning:
 * {@link MireCharge}), {@code mire_release} presses both palms down and spreads them as the ground
 * gives way.
 */
public class Mire extends EarthAbility {
    public static final String WINDUP_CLIP = "avatarbending:mire_windup";
    public static final String CHURN_LOOP_CLIP = "avatarbending:mire_churn_loop";
    public static final String RELEASE_CLIP = "avatarbending:mire_release";
    /** Seconds into the release clip where both palms press flat into the ground. */
    public static final float STRIKE_SECONDS = 0.25f;

    static final double RANGE = 12.0;
    /** Cells one cast may convert (5x5 two deep at full Jing is 98: the cap bounds it). */
    static final int CAP = 100;
    static final int DEPTH = 2;
    static final float SOFT_LANDING_FALL = 3f;
    /** The landing pool is one block deep: it catches the bender to the waist, it does not bury them. */
    static final int SOFT_LANDING_DEPTH = 1;
    static final int SOFT_LANDING_REACH = 24;
    static final double CONE_DEGREES = 10.0;
    static final double AHEAD = 5.0;
    /** Bubble passes over a fresh patch after the cast, {@link #CHURN_EVERY} ticks apart. */
    static final int CHURN_PASSES = 6;
    static final int CHURN_EVERY = 5;

    public Mire() {
        super("mire", "mire", AbilityVariant.PRIMARY, MasteryTier.ADEPT, 12f, 60);
    }

    /** Hold-L widens the patch (R-INPUT: hold = PRIMARY cast with charge). */
    @Override
    public boolean usesCharge() {
        return true;
    }

    /** Hold feedback: the aimed ground churns while the charge builds (shared EarthChargeTicker hook). */
    @Override
    protected void chargingTick(ServerPlayer player, int ticksHeld) {
        MireCharge.tick(player, ticksHeld);
    }

    /** True while the bender is falling from a height: Mire becomes a soft landing. */
    static boolean falling(ServerPlayer player) {
        return !player.onGround() && player.fallDistance > SOFT_LANDING_FALL;
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        boolean softLanding = falling(player);
        BlockPos centre = softLanding
                ? EarthTargets.groundBelow(level, player.blockPosition(), SOFT_LANDING_REACH)
                : aimPatch(player, EarthCastContext.range(player, RANGE));
        if (centre == null) {
            fizzle(player, level);
            return;
        }
        int r = softLanding ? 1 : EarthRules.held(ctx.charge()) ? 2 : 1;
        if (!softLanding && EarthCastContext.release(player) > 1f) r++;
        BlockState was = level.getBlockState(centre);
        int converted = 0;
        BlockState shown = null;
        java.util.Map<BlockPos, BlockState> origin = new java.util.LinkedHashMap<>();
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), CAP)) {
            for (int depth = 0; depth < (softLanding ? SOFT_LANDING_DEPTH : DEPTH); depth++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        BlockPos p = centre.offset(dx, -depth, dz);
                        BlockState from = level.getBlockState(p);
                        if (!EarthStates.mireable(from)) continue;
                        BlockState to = quicksandFor(from);
                        if (s.convert(p, to, Direction.UP) == EarthEditSession.Outcome.EDITED) {
                            converted++;
                            origin.put(p.immutable(), from);
                            if (shown == null) shown = to;
                        }
                    }
                }
            }
        }
        if (converted == 0) {
            fizzle(player, level);
            return;
        }
        BlockState now = shown;
        Vec3 at = Vec3.atCenterOf(centre);
        MireVfx.liquefy(level, centre, r, was, now);
        EarthSoundCues.play(level, at, familyPath(), "release", 1.0f, softLanding ? 0.8f : 1.0f - 0.08f * (r - 1));
        if (softLanding) {
            MireVfx.softLanding(level, centre, now);
            EarthSoundCues.play(level, at, familyPath(), "impact", 0.9f, 0.7f);
            releaseCaster(player, level, origin);
        }
        int radius = r;
        for (int pass = 1; pass <= CHURN_PASSES; pass++) {
            int n = pass;
            EarthScheduler.schedule(level, pass * CHURN_EVERY, () -> MireVfx.churn(level, centre, radius, now, n));
        }
        EarthScheduler.schedule(level, 8, () -> EarthSoundCues.play(level, at, familyPath(), "loop", 0.7f, 0.9f));
    }

    /**
     * The soft landing must not trap the caster in their own patch: for {@link QuicksandMath#FREE_TICKS}
     * the quicksand lets them go (a synced status, so the client agrees), and once they have been
     * seen waist deep they are thrown out of the pool along their look.
     */
    static void releaseCaster(ServerPlayer player, ServerLevel level, java.util.Map<BlockPos, BlockState> origin) {
        com.avatarbending.world.earth.EarthStatuses.apply(player, com.avatarbending.core.earth.EarthStatus.MIRE_FREED,
                QuicksandMath.FREE_TICKS, 1f);
        awaitLanding(player, level, 0, origin);
    }

    /** The cast comes while still falling: wait (up to {@link #LANDING_WAIT}) until the bender is in the pool, then lift. */
    private static void awaitLanding(ServerPlayer player, ServerLevel level, int waited,
                                     java.util.Map<BlockPos, BlockState> origin) {
        EarthScheduler.schedule(level, 1, () -> {
            if (!player.isAlive() || player.hasDisconnected() || waited > LANDING_WAIT) return;
            if (!level.getBlockState(player.blockPosition()).is(EarthBlocks.QUICKSAND.get())) {
                awaitLanding(player, level, waited + 1, origin);
                return;
            }
            EarthScheduler.schedule(level, QuicksandMath.LIFT_DELAY_TICKS, () -> {
                if (!player.isAlive() || player.hasDisconnected()) return;
                Vec3 look = EarthTargets.horizontalLook(player);
                double[] v = QuicksandMath.liftVelocity(look.x, look.z);
                player.setDeltaMovement(v[0], v[1], v[2]);
                player.hurtMarked = true;
                player.fallDistance = 0f;
                harden(player, level, origin);
            });
        });
    }

    /**
     * The pool that caught the caster sets firm again the moment they are thrown out of it, so they come
     * down on solid ground, never back into their own mire: each cell goes back to the soil or sand it was.
     */
    static void harden(ServerPlayer player, ServerLevel level, java.util.Map<BlockPos, BlockState> origin) {
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, "avatarbending:mire", CAP)) {
            for (java.util.Map.Entry<BlockPos, BlockState> e : origin.entrySet()) {
                BlockPos p = e.getKey();
                if (!level.getBlockState(p).is(EarthBlocks.QUICKSAND.get())) continue;
                if (s.convert(p, e.getValue(), Direction.UP) == EarthEditSession.Outcome.EDITED) {
                    com.avatarbending.world.earth.EarthParticles.crumble(level, Vec3.atCenterOf(p).add(0, 0.5, 0), e.getValue(), 3);
                }
            }
        }
    }

    /** Ticks to wait for the falling bender to reach the pool they made. */
    static final int LANDING_WAIT = 60;

    /** The quicksand made from {@code from}: pale and grainy from sand, a brown slurry from soil. */
    static BlockState quicksandFor(BlockState from) {
        boolean sandy = from.is(Blocks.SAND) || from.is(Blocks.RED_SAND)
                || (from.is(EarthBlocks.QUICKSAND.get()) && from.getValue(QuicksandBlock.SANDY));
        return EarthBlocks.QUICKSAND.get().defaultBlockState().setValue(QuicksandBlock.SANDY, sandy);
    }

    /**
     * The ground block at the centre of the patch the bender means: the creature in a narrow cone
     * of the look (the ground under it), else the top face the look ray hits, else the ground
     * {@link #AHEAD} blocks straight ahead (so a level look still works). Null when there is no
     * ground at all.
     */
    @Nullable
    static BlockPos aimPatch(ServerPlayer player, double range) {
        List<LivingEntity> seen = Targeting.cone(player, range, CONE_DEGREES);
        for (LivingEntity target : seen) {
            BlockPos under = EarthTargets.groundUnder(target, 3);
            if (under != null) return under;
        }
        Targeting.SurfacePick pick = Targeting.surfacePick(player, range);
        if (pick != null && pick.face() == Direction.UP) return pick.surface();
        Vec3 ahead = player.position().add(EarthTargets.horizontalLook(player).scale(Math.min(AHEAD, range)));
        return EarthTargets.groundBelow(player.level(), BlockPos.containing(ahead.x, ahead.y + 1.0, ahead.z), 4);
    }

    private void fizzle(ServerPlayer player, ServerLevel level) {
        MireVfx.fizzle(level, player.position(), EarthFists.groundState(player));
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
    }
}
