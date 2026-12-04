package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.combat.HitReaction;
import com.avatarbending.server.combat.HitReactions;
import com.avatarbending.core.earth.FlyingIsland;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthEntities;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Rock Column's R modifier - canon <i>ground shift</i>: slide the ground itself sideways to shove
 * and disorient. A strip of ground straight ahead, from {@link #START} out to {@link #RANGE},
 * slides one block to the bender's right, near to far, one block per tick: each surface block of
 * the strip is lifted off its cell as a moving block, skids a block sideways along the ground
 * ({@link #SLIDE_TICKS}) over a low line of dust, and sets down on its right-hand neighbour (and
 * settles back), so the ground stays flush. Anyone standing on or beside the strip is thrown to the right with the
 * moving ground, nauseated and slowed; the ground under them slides too.
 *
 * <p>On a Jing-full release (the modifier has no held charge; the neutral-jing meter is its "held" path) the ground is
 * not slid but lifted: see {@link RockColumnIsland} (the flying island). The plain tap keeps the slide.
 *
 * <p>Animation (Hung Gar): from the bow stance a flat palm sweeps across the body at hip height,
 * left to right ({@code rock_column_ground_shift}).
 */
public class RockColumnGroundShift extends EarthAbility {
    public static final String SHIFT_CLIP = "avatarbending:rock_column_ground_shift";
    /** Seconds into the clip where the sweeping palm crosses the body's centre line. */
    public static final float STRIKE_SECONDS = 0.4f;

    /** Animation-only binding of the flying island's heave-and-push clip (started by {@link RockColumnIsland}). */
    public static final String ISLAND_CLIP = "avatarbending:rock_column_island";
    public static final String ISLAND_BINDING = "avatarbending:rock_column_island";
    /** Seconds into the island clip where the arm is thrown up and the heap leaves the ground. */
    public static final float ISLAND_STRIKE_SECONDS = 0.4f;

    static final int START = 2;
    static final double RANGE = 10.0;
    /** Sideways reach of the shove from the strip's line (blocks). */
    static final double BAND = 1.3;
    static final int CAP = 40;
    static final int CONFUSION_TICKS = 80;
    static final int SLOW_TICKS = 40;
    /** Ticks before the first block slides: the palm's sweep reaches the strip. */
    static final int LEAD_TICKS = 6;
    /** Ticks a loose surface block takes to skid one block sideways before it sets down on its neighbour. */
    static final int OUT_TICKS = 6;
    /** How far a surface block glides sideways before it glides back and settles (blocks). */
    static final double GLIDE_BLOCKS = 1.5;
    /** Ticks from a block being taken until it is set down again. */
    static final int SLIDE_TICKS = 2 * OUT_TICKS;
    /** The sliding plate rides this far above the flush ground, so the moved layer reads as offset. */
    static final double PLATE_LIFT = 0.14;

    public RockColumnGroundShift() {
        super("rock_column_ground_shift", "rock_column", AbilityVariant.MODIFIER, MasteryTier.NOVICE, 10f, 40);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        if (FlyingIsland.isIsland(release)) { // Jing full: the ground is lifted and flown away as an island
            RockColumnIsland.raise(player, level);
            return;
        }
        int length = (int) Math.floor(EarthCastContext.range(player, RANGE));
        Direction right = player.getDirection().getClockWise();
        Vec3 side = new Vec3(right.getStepX(), 0, right.getStepZ());
        Vec3 ahead = EarthTargets.horizontalLook(player);
        Vec3 start = player.position();
        BlockState feet = EarthFists.groundState(player);
        RockColumnVfx.sweep(level, start, side, feet);
        EarthSoundCues.play(level, start, familyPath(), "windup", 0.9f, 0.8f);
        EarthEditSession session = EarthWorldEdit.begin(level, player, id(), CAP);
        Set<UUID> shoved = new HashSet<>();
        Set<BlockPos> slid = new HashSet<>();
        for (int d = START; d <= length; d++) {
            final int dist = d;
            EarthScheduler.schedule(level, LEAD_TICKS + (d - START), () -> {
                Vec3 at = start.add(ahead.scale(dist));
                BlockPos ground = EarthTargets.groundBelow(level, BlockPos.containing(at.x, start.y + 1.5, at.z), 4);
                AABB band = new AABB(at.x - 0.5, start.y - 1.0, at.z - 0.5, at.x + 0.5, start.y + 2.5, at.z + 0.5)
                        .inflate(Math.abs(side.x) * BAND + Math.abs(ahead.x) * 0.1, 0,
                                Math.abs(side.z) * BAND + Math.abs(ahead.z) * 0.1);
                List<LivingEntity> hit = level.getEntitiesOfClass(LivingEntity.class, band,
                        e -> e != player && e.isAlive() && !e.isSpectator() && !shoved.contains(e.getUUID()));
                Map<UUID, BlockPos> stoodOn = new HashMap<>();
                for (LivingEntity t : hit) {
                    BlockPos under = EarthTargets.groundUnder(t, 2);
                    if (under != null) stoodOn.put(t.getUUID(), under);
                }
                if (ground != null) skid(level, player, session, ground, right, side, slid);
                if (dist == START) EarthSoundCues.play(level, at, familyPath(), "loop", 1.0f, 0.75f);
                for (LivingEntity t : hit) {
                    shoved.add(t.getUUID());
                    BlockPos under = stoodOn.get(t.getUUID());
                    if (under != null) {
                        skid(level, player, session, under, right, side, slid);
                        carry(level, t, side, under.getY() + 1.0 + PLATE_LIFT);
                    }
                    EarthScheduler.schedule(level, under != null ? OUT_TICKS + 1 : 0, () -> {
                        // the plate slides them sideways: a skid along the slide (no raw push)
                        HitReactions.apply(t, HitReaction.SKID, t.position().subtract(side), Element.EARTH);
                    });
                    t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, CONFUSION_TICKS, 0));
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_TICKS, 1));
                    RockColumnVfx.shoved(level, t.position(), side, feet);
                    RockColumnVfx.shoveShake(player, id(), t.position());
                    EarthSoundCues.play(level, t.position(), familyPath(), "impact", 0.9f, 0.85f);
                }
            });
        }
        EarthScheduler.schedule(level, LEAD_TICKS + (length - START) + SLIDE_TICKS + 2, session::close);
    }

    /**
     * The creature is carried sideways on the sliding ground: every tick of the glide it moves with the
     * strip (flat, not launched), then the shove takes over.
     */
    private static void carry(ServerLevel level, LivingEntity t, Vec3 side, double surfaceY) {
        double per = GLIDE_BLOCKS / OUT_TICKS;
        for (int i = 1; i <= OUT_TICKS; i++) {
            EarthScheduler.schedule(level, i, () -> {
                if (!t.isAlive()) return;
                double nx = t.getX() + side.x * per, nz = t.getZ() + side.z * per;
                if (!level.noCollision(t, t.getBoundingBox().move(side.x * per, surfaceY - t.getY(), side.z * per))) return;
                t.setDeltaMovement(0, 0, 0);
                t.teleportTo(nx, surfaceY, nz);
                t.hurtMarked = true;
            });
        }
    }

    /**
     * One loose surface block skids sideways (once per cell) and settles: taken off the ground, drawn as a
     * moving block gliding {@link #GLIDE_BLOCKS} to the right at ground level along a line of dust, then
     * gliding back and set down in its own cell so the ground is flush again. Where the edit is not
     * allowed as a real block (caps, constructs-only) only the skid is seen.
     */
    private static void skid(ServerLevel level, ServerPlayer player, EarthEditSession session, BlockPos ground,
                             Direction right, Vec3 side, Set<BlockPos> slid) {
        if (!slid.add(ground)) return;
        EarthEditSession.Take take = session.take(ground, Direction.UP);
        if (!take.construct()) return;
        BlockState state = take.state();
        Vec3 base = Vec3.atBottomCenterOf(ground);
        Vec3 plate = base.add(0, PLATE_LIFT, 0);
        EarthBlockConstruct out = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                        plate, state, "avatarbending:rock_column_ground_shift", OUT_TICKS + 2)
                .rise(OUT_TICKS, 0.0, right, GLIDE_BLOCKS);
        if (take.phantom()) out.phantom();
        RockColumnVfx.skidLine(level, base, side, state);
        RockColumnVfx.seam(level, base, side);
        for (int i = 2; i < OUT_TICKS; i += 3) {
            final double reach = GLIDE_BLOCKS * i / OUT_TICKS;
            EarthScheduler.schedule(level, i, () -> {
                RockColumnVfx.skidLine(level, base.add(side.scale(reach + 0.5)), side, state);
                RockColumnVfx.seam(level, base.add(side.scale(reach)), side);
            });
        }
        EarthScheduler.schedule(level, OUT_TICKS, () -> {
            out.discard();
            EarthBlockConstruct back = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                            plate.add(side.scale(GLIDE_BLOCKS)), state, "avatarbending:rock_column_ground_shift", OUT_TICKS + 2)
                    .rise(OUT_TICKS, 0.0, right.getOpposite(), GLIDE_BLOCKS);
            if (take.phantom()) back.phantom();
            EarthScheduler.schedule(level, OUT_TICKS, () -> {
                back.discard();
                boolean set = !take.phantom() && session.isPlaceable(ground)
                        && session.place(ground, state, Direction.UP) == EarthEditSession.Outcome.EDITED;
                RockColumnVfx.shift(level, Vec3.atCenterOf(ground).add(0, 0.5, 0), side, state, set);
            });
        });
    }
}
