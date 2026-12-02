package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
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
 * stays), leaving a trench on the line and a ridge beside it. Anyone standing on or beside the strip is thrown to the right with the
 * moving ground, nauseated and slowed; the ground under them slides too.
 *
 * <p>Animation (Hung Gar): from the bow stance a flat palm sweeps across the body at hip height,
 * left to right ({@code rock_column_ground_shift}).
 */
public class RockColumnGroundShift extends EarthAbility {
    public static final String SHIFT_CLIP = "avatarbending:rock_column_ground_shift";
    /** Seconds into the clip where the sweeping palm crosses the body's centre line. */
    public static final float STRIKE_SECONDS = 0.4f;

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
    static final int SLIDE_TICKS = 4;

    public RockColumnGroundShift() {
        super("rock_column_ground_shift", "rock_column", AbilityVariant.MODIFIER, MasteryTier.NOVICE, 10f, 40);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        int length = (int) Math.floor(EarthCastContext.range(player, RANGE));
        Direction right = player.getDirection().getClockWise();
        Vec3 side = new Vec3(right.getStepX(), 0, right.getStepZ());
        Vec3 ahead = EarthTargets.horizontalLook(player);
        Vec3 start = player.position();
        Vec3 push = side.scale(1.1 * release).add(0, 0.42, 0);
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
                if (ground != null && !stoodOn.containsValue(ground)) skid(level, player, session, ground, right, side, slid);
                if (dist == START) EarthSoundCues.play(level, at, familyPath(), "loop", 1.0f, 0.75f);
                for (LivingEntity t : hit) {
                    shoved.add(t.getUUID());
                    BlockPos under = stoodOn.get(t.getUUID());
                    if (under != null) {
                        slide(level, session, under, right, side, slid);
                        carry(level, t, under, right);
                    }
                    t.setDeltaMovement(t.getDeltaMovement().add(push));
                    t.hurtMarked = true;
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
     * The ground under {@code t} slid away to the right: they go with it, set down on top of the
     * block one cell to the right (when there is room), before the shove throws them on.
     */
    private static void carry(ServerLevel level, LivingEntity t, BlockPos under, Direction right) {
        BlockPos moved = under.relative(right).above();
        if (!level.getBlockState(under).isAir() || level.getBlockState(moved).isAir()) return;
        double dx = right.getStepX(), dz = right.getStepZ(), dy = moved.getY() + 1.0 - t.getY();
        if (!level.noCollision(t, t.getBoundingBox().move(dx, dy, dz))) return;
        t.teleportTo(t.getX() + dx, t.getY() + dy, t.getZ() + dz);
    }

    /**
     * One loose surface block skids sideways (once per cell): taken off the ground, drawn as a moving
     * block gliding one cell to the right along a low line of dust, then set down on its neighbour.
     * Where the edit is not allowed as a real block (caps, constructs-only) only the skid is seen.
     */
    private static void skid(ServerLevel level, ServerPlayer player, EarthEditSession session, BlockPos ground,
                             Direction right, Vec3 side, Set<BlockPos> slid) {
        if (!slid.add(ground)) return;
        EarthEditSession.Take take = session.take(ground, Direction.UP);
        if (!take.construct()) return;
        BlockState state = take.state();
        BlockPos dest = ground.relative(right).above();
        EarthBlockConstruct mover = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                        Vec3.atBottomCenterOf(ground), state, "avatarbending:rock_column_ground_shift", SLIDE_TICKS + 20)
                .rise(SLIDE_TICKS, 0.0, right, 1.0);
        if (take.phantom()) mover.phantom();
        RockColumnVfx.skidLine(level, Vec3.atBottomCenterOf(ground), side, state);
        EarthScheduler.schedule(level, SLIDE_TICKS, () -> {
            mover.discard();
            BlockPos cell = session.isPlaceable(dest) ? dest : (session.isPlaceable(ground) ? ground : null);
            boolean set = cell != null && !take.phantom()
                    && session.place(cell, state, Direction.UP) == EarthEditSession.Outcome.EDITED;
            RockColumnVfx.shift(level, Vec3.atCenterOf(dest).add(0, 0.5, 0), side, state, set);
        });
    }

    /** One surface block slides at once onto its right-hand neighbour (the ground under a creature, once per cell). */
    private static void slide(ServerLevel level, EarthEditSession session, BlockPos ground, Direction right, Vec3 side,
                              Set<BlockPos> slid) {
        if (!slid.add(ground)) return;
        BlockState state = level.getBlockState(ground);
        EarthEditSession.Outcome out = session.move(ground, ground.relative(right).above(), Direction.UP);
        RockColumnVfx.shift(level, Vec3.atCenterOf(ground).add(0, 0.5, 0), side, state,
                out == EarthEditSession.Outcome.EDITED);
    }
}
