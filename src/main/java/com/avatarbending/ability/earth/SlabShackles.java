package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.SlabShacklesRules;
import com.avatarbending.entity.earth.RockBindingConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Earth spec ability 6, <b>Slab Shackles</b> - canon <i>rock cuff</i> and <i>earth sinking</i>
 * (Aang pinning Ozai; Lin and Suyin on Zaheer; General Fong on Katara).
 * <ul>
 *   <li>L: <b>rock cuffs</b> - plates of the ground under the target snap up round its feet and
 *       hold it to the spot ({@link EarthBindings.Kind#ROCK_CUFFS}). The rock is a construct; no
 *       world write. Also what an armed earth glyph does to whoever steps on it (#4).</li>
 *   <li>Hold: <b>earth sinking</b> - the ground under the target is dug away (one block past the
 *       hold threshold, two at a deep hold), the target is forced down into the pit over a few
 *       ticks and the earth closes round it at the surface; it is held there
 *       ({@link EarthBindings.Kind#EARTH_SINKING}). The pit is a real, journalled edit and stays
 *       (permanent tier). Where the ground under the target cannot be dug, the earth still grips
 *       it: the hold falls back to rock cuffs.</li>
 * </ul>
 * The R modifier is {@link SlabShacklesSlabShackles}.
 *
 * <p>Animation (Hung Gar, spec #6): both hands snap from open to closed fists at the same height, a
 * short sharp clap of the wrists - a praying-mantis trap gesture even in the Hung Gar set; earth
 * sinking is a slow two-palm press downward from chest to knee in a widening horse stance, the
 * whole body sinking with it. Clips {@code slab_shackles_windup} (the mantis guard),
 * {@code slab_shackles_sink_loop} (the press, held while charging) and {@code slab_shackles_release}
 * (the wrist clap, then the fists drive down); the cuffs snap shut on the clap
 * ({@link SlabShacklesRules#CUFF_SNAP_TICK}).
 */
public class SlabShackles extends EarthAbility {
    public static final String ID = "avatarbending:slab_shackles";
    public static final String WINDUP_CLIP = "avatarbending:slab_shackles_windup";
    public static final String SINK_LOOP_CLIP = "avatarbending:slab_shackles_sink_loop";
    public static final String RELEASE_CLIP = "avatarbending:slab_shackles_release";
    /** Seconds into the release clip where the wrists clap shut. */
    public static final float STRIKE_SECONDS = SlabShacklesRules.CUFF_CLAP_TICK / 20f;

    static final double RANGE = 12.0;
    /** Half-angle (degrees) of the forgiving aim (spec passive "lack of need for precision"). */
    static final double AIM_CONE = 10.0;

    public SlabShackles() {
        super("slab_shackles", "slab_shackles", AbilityVariant.PRIMARY, MasteryTier.ADEPT, 12f, 60);
    }

    /** Hold L is earth sinking (R-INPUT: hold = PRIMARY cast with charge). */
    @Override
    public boolean usesCharge() {
        return true;
    }

    /** LB-2: the ground visibly grips the aimed creature while the bender holds (every second tick). */
    @Override
    protected void chargingTick(ServerPlayer player, int ticksHeld) {
        if (ticksHeld < 3 || (ticksHeld & 1) != 0) return;
        float charge = Math.min(1f, ticksHeld / (float) ChargeClock.MAX_CHARGE_TICKS);
        SlabShacklesVfx.holding(player, charge, ticksHeld);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        if (release > 1f) SlabShacklesVfx.jingRelease(level, player.position(), groundState(player));
        LivingEntity target = aim(player, EarthCastContext.range(player, RANGE));
        if (target == null || groundBelowFeet(target) == null) {
            fizzle(player, level, target == null ? player.position() : target.position());
            return;
        }
        double amount = SlabShacklesRules.sinkAmount(ctx.charge(), target.getBbHeight());
        if (amount > 0 && sink(player, level, target, amount, ctx.charge(), release)) return;
        if (!cuff(level, player, target, SlabShacklesRules.bindTicks(SlabShacklesRules.CUFF_TICKS, release), id())) {
            fizzle(player, level, target.position());
        }
    }

    /**
     * Rock cuffs on {@code target}: binds it and raises the cuffs out of the bendable ground under
     * (or right beside) its feet. Shared with the earth glyph trap (#4); {@code owner} may be null
     * (an offline glyph maker): the target is still cuffed, with grit but no drawn rock.
     *
     * @return false when there is no bendable ground at the target's feet (nothing happens)
     */
    public static boolean cuff(ServerLevel level, @Nullable ServerPlayer owner, LivingEntity target,
                               int ticks, String abilityId) {
        BlockState rock = cuffRock(level, target);
        if (rock == null) return false;
        int t = Math.max(1, Math.min(ticks, SlabShacklesRules.MAX_TICKS));
        EarthBindings.bind(target, EarthBindings.Kind.ROCK_CUFFS, t, owner);
        Vec3 feet = target.position();
        SlabShacklesVfx.cuffsRise(level, feet, rock, target.getBbWidth());
        EarthSoundCues.play(level, feet, "slab_shackles", "release", 0.9f, 1.15f);
        if (owner != null) {
            RockBindingConstruct.create(level, EarthEntities.ROCK_BINDING.get(), owner, abilityId, target,
                    RockBindingConstruct.Shape.CUFFS, rock, target.getY(), t + 10);
        }
        EarthScheduler.schedule(level, SlabShacklesRules.CUFF_SNAP_TICK, () -> {
            if (!target.isAlive()) return;
            SlabShacklesVfx.cuffsSnap(level, target.position(), rock);
            EarthSoundCues.play(level, target.position(), "slab_shackles", "impact", 1.0f, 1.2f);
        });
        return true;
    }

    /** Digs the pit, binds, and forces the target down into it over a few ticks. False if nothing could be dug. */
    private boolean sink(ServerPlayer player, ServerLevel level, LivingEntity target, double amount, float charge,
                         float release) {
        BlockPos under = groundBelowFeet(target);
        if (under == null) return false;
        BlockState first = null;
        int dug = 0;
        int pit = SlabShacklesRules.pitBlocks(amount);
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), pit)) {
            for (int d = 0; d < pit; d++) {
                BlockPos p = under.below(d);
                if (!s.canBend(p)) break;
                BlockState was = level.getBlockState(p);
                if (s.remove(p, Direction.UP) != EarthEditSession.Outcome.EDITED) break;
                if (first == null) first = was;
                dug++;
            }
        }
        if (dug == 0) return false;
        BlockState rock = first;
        int ticks = SlabShacklesRules.sinkTicks(charge, release);
        RockBindingConstruct.Shape collar = SlabShacklesRules.deepSink(charge)
                ? RockBindingConstruct.Shape.SINK_DEEP : RockBindingConstruct.Shape.SINK;
        EarthBindings.bind(target, EarthBindings.Kind.EARTH_SINKING, ticks, player);
        double width = target.getBbWidth();
        double x = target.getX();
        double z = target.getZ();
        double y0 = target.getY();
        Vec3 surface = new Vec3(x, under.getY() + 1.02, z);
        SlabShacklesVfx.sinkStart(level, target.position(), rock, width);
        EarthSoundCues.hero(level, target.position(), "earth_grind_loop", 0.9f, 0.85f);
        EarthSoundCues.play(level, target.position(), familyPath(), "release", 1.0f, 0.75f);
        // The body goes down to its height minus HEAD_OUT (only the head out), no further than the pit allows.
        double depthDug = Math.min(amount, dug);
        int total = SlabShacklesRules.sinkDuration(depthDug);
        for (int t = 1; t <= total; t++) {
            int tick = t;
            EarthScheduler.schedule(level, tick, () -> {
                if (!target.isAlive() || !EarthBindings.isBound(target)) return;
                // The earth carries the body down at its own pace (gravity would drop it at once).
                double want = y0 - SlabShacklesRules.sunkAt(tick, depthDug);
                target.teleportTo(x, want, z);
                target.setDeltaMovement(0, 0, 0);
                if ((tick & 1) == 0) SlabShacklesVfx.sinkChurn(level, surface, rock, width);
            });
        }
        // Stuck: the pit floor can be half a block below the sunk feet, so hold the body at its depth until
        // the binding ends (otherwise it would settle onto the floor and its head would drop into the surface).
        double holdY = y0 - depthDug;
        for (int t = total + 1; t <= ticks; t++) {
            EarthScheduler.schedule(level, t, () -> {
                if (!target.isAlive() || !EarthBindings.isBound(target)) return;
                if (Math.abs(target.getY() - holdY) > 1e-3) target.teleportTo(x, holdY, z);
                target.setDeltaMovement(0, 0, 0);
            });
        }
        // The ground starts closing in round the body as it goes down (the collar grows over the sinking).
        RockBindingConstruct.create(level, EarthEntities.ROCK_BINDING.get(), player, id(), target,
                collar, rock, surface.y - 0.02, ticks + 10);
        EarthScheduler.schedule(level, total, () -> {
            if (!target.isAlive() || !EarthBindings.isBound(target)) return;
            SlabShacklesVfx.sinkClosed(level, surface, rock, width);
            EarthSoundCues.play(level, surface, familyPath(), "impact", 1.0f, 0.7f);
        });
        return true;
    }

    private void fizzle(ServerPlayer player, ServerLevel level, Vec3 at) {
        SlabShacklesVfx.fizzle(level, at, groundState(player));
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
    }

    // ------------------------------------------------------------------ shared helpers (also for R and #4)

    /**
     * The creature the bender means: the one on the look ray, else the nearest within a narrow
     * cone (earth spec passive "lack of need for precision": earth is the forgiving art to aim).
     */
    @Nullable
    static LivingEntity aim(ServerPlayer player, double range) {
        LivingEntity hit = Targeting.raycastEntity(player, range);
        if (hit != null) return hit;
        List<LivingEntity> cone = Targeting.cone(player, range, AIM_CONE);
        for (LivingEntity e : cone) {
            if (e != player && !(e instanceof Player p && p.isSpectator())) return e;
        }
        return null;
    }

    /** The ground block directly under a creature's feet (it must be standing on or just above it). */
    @Nullable
    static BlockPos groundBelowFeet(LivingEntity target) {
        return EarthTargets.groundUnder(target, 1);
    }

    /** The rock the cuffs are made of: the ground under the feet, else a bendable block right beside it. */
    @Nullable
    static BlockState cuffRock(ServerLevel level, LivingEntity target) {
        BlockPos under = groundBelowFeet(target);
        if (under == null) return null;
        if (EarthTargets.bendableAt(level, under)) return level.getBlockState(under);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos p = under.offset(dx, 0, dz);
                if (EarthTargets.bendableAt(level, p) && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) {
                    return level.getBlockState(p);
                }
            }
        }
        return null;
    }

    static BlockState groundState(ServerPlayer player) {
        BlockPos g = EarthTargets.groundUnder(player, 2);
        BlockState s = g == null ? null : player.level().getBlockState(g);
        return s == null || s.isAir() ? Blocks.DIRT.defaultBlockState() : s;
    }
}
