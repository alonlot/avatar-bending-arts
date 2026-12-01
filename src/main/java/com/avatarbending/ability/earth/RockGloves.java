package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.RockGlovesRules;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import com.avatarbending.world.earth.RockGlovesVfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Earth spec ability 9, <b>Rock Gloves</b> - canon <i>rock gloves</i> (Long Feng and the Dai Li at
 * Lake Laogai). L: two stone hands are torn from the floor beside the bender's feet, rise to the
 * palms, and are pushed away as <b>detachable stone hands</b> that fly to the target, clamp on to
 * either side of its body and restrain it at a distance until the grip ends; then the stone falls
 * and becomes a block again. With no target the hands fly where the bender looks and land.
 *
 * <p>Animation (the spec's declared exception to Hung Gar): Dai Li posture - upright, minimal, the
 * opposite of Hung Gar's heaviness. Windup {@code rock_gloves_windup}: the hands drawn back to the
 * hips, palms up, head level. Release {@code rock_gloves_release}: the palms rise with the stone
 * (the hands come up out of the floor beside them), then a single flat forward push of both palms
 * launches the hands at {@link #STRIKE_SECONDS}; the arms stay out a beat, then fold back to
 * stillness. The rise lasts {@link #LIFT_TICKS}, so the hands leave exactly on the push.
 */
public class RockGloves extends EarthAbility {
    public static final String WINDUP_CLIP = "avatarbending:rock_gloves_windup";
    public static final String RELEASE_CLIP = "avatarbending:rock_gloves_release";
    /**
     * Sustained poses the client plays while earth holds a bender (rock shoes / magnetization), keyed
     * off the synced grip ({@code client.earth.ClientEarthStatuses}); not part of a cast binding.
     */
    public static final String WALL_HANG_CLIP = "avatarbending:rock_gloves_wall_hang";
    public static final String CEILING_HANG_CLIP = "avatarbending:rock_gloves_ceiling_hang";
    public static final String WALL_WALK_CLIP = "avatarbending:rock_gloves_wall_walk";
    public static final String CEILING_WALK_CLIP = "avatarbending:rock_gloves_ceiling_walk";
    public static final List<String> POSE_CLIPS =
            List.of(WALL_HANG_CLIP, CEILING_HANG_CLIP, WALL_WALK_CLIP, CEILING_WALK_CLIP);

    /** Ticks the hands rise beside the palms before the push: the release clip's push beat. */
    public static final int LIFT_TICKS = 9;
    public static final float STRIKE_SECONDS = LIFT_TICKS / 20f;
    /** From the floor block's bottom to just below the palms. */
    static final double LIFT_HEIGHT = 1.75;
    static final double RANGE = 20.0;
    static final double CONE_DEGREES = 12.0;
    static final double HAND_SPEED = 1.25;
    static final float HAND_SCALE = 0.6f;
    static final float HAND_DAMAGE = 1f;
    /** The grip at 1.0 release; scaled by the release up to {@link #MAX_GRIP_TICKS}. */
    static final int GRAB_TICKS = 60;
    static final int MAX_GRIP_TICKS = 200;
    static final int HAND_LIFE = 200;
    static final int SOURCE_RADIUS = 2;
    /** Each hand clamps this far to its side of the body's centre line, at this fraction of its height. */
    static final double GRIP_SIDE = 0.4;
    static final double GRIP_HEIGHT = 0.55;

    public RockGloves() {
        super("rock_gloves", "rock_gloves", AbilityVariant.PRIMARY, MasteryTier.ADEPT, 12f, 40);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        LivingEntity target = target(player);
        List<EarthBlockConstruct> hands = new ArrayList<>();
        try (EarthEditSession session = EarthWorldEdit.begin(level, player, id(), 2)) {
            for (int side : new int[]{+1, -1}) {
                BlockPos src = handSource(player, session, side);
                if (src == null) continue;
                EarthEditSession.Take take = session.take(src, Direction.UP);
                if (!take.construct()) continue;
                RockGlovesVfx.handTearOut(level, src, take.state());
                EarthBlockConstruct hand = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                        Vec3.atBottomCenterOf(src), take.state(), id(), HAND_LIFE);
                hand.damage(EarthRules.scaled(HAND_DAMAGE, release), 0.0)
                        .grab(EarthRules.scaledTicks(GRAB_TICKS, release, MAX_GRIP_TICKS))
                        .grip(GRIP_SIDE * -side, GRIP_HEIGHT)
                        .scaled(HAND_SCALE)
                        .hand(player.getYRot())
                        .aimAt(target)
                        .rise(LIFT_TICKS, HAND_SPEED, Direction.UP, LIFT_HEIGHT);
                if (take.phantom()) hand.phantom();
                hands.add(hand);
            }
        }
        if (hands.isEmpty()) {
            RockGlovesVfx.fizzle(level, player.position(), groundState(player));
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.7f);
            return;
        }
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.8f, 1.15f);
        EarthScheduler.schedule(level, LIFT_TICKS, () -> {
            for (EarthBlockConstruct hand : hands) {
                if (hand.isRemoved()) continue;
                RockGlovesVfx.handLaunch(level, hand.position().add(0, hand.getBbHeight() / 2.0, 0), hand.carried());
            }
            EarthSoundCues.play(level, player.position(), familyPath(), "release", 0.9f, 1.25f);
        });
    }

    /** The creature in the bender's sights (the look ray first, then a narrow cone), or null. */
    @Nullable
    static LivingEntity target(ServerPlayer player) {
        LivingEntity hit = Targeting.raycastEntity(player, RANGE);
        if (hit != null) return hit;
        List<LivingEntity> cone = Targeting.cone(player, RANGE, CONE_DEGREES);
        return cone.isEmpty() ? null : cone.get(0);
    }

    /**
     * The ground block beside the feet the hand on {@code side} (+1 left, -1 right) is torn from:
     * the bendable surface block nearest one block to that side and half a block ahead
     * ({@link RockGlovesRules#handCost}). Works looking level on flat ground.
     */
    @Nullable
    static BlockPos handSource(ServerPlayer player, EarthEditSession session, int side) {
        Vec3 fwd = EarthTargets.horizontalLook(player);
        Vec3 left = new Vec3(fwd.z, 0, -fwd.x);
        BlockPos best = null;
        double bestCost = Double.POSITIVE_INFINITY;
        for (BlockPos c : EarthTargets.bendableSurfaceAround(player, session, SOURCE_RADIUS, 24)) {
            Vec3 rel = Vec3.atBottomCenterOf(c).subtract(player.position());
            double cost = RockGlovesRules.handCost(rel.dot(left), rel.dot(fwd), side);
            if (cost < bestCost) {
                bestCost = cost;
                best = c;
            }
        }
        return best;
    }

    static BlockState groundState(ServerPlayer player) {
        BlockPos g = EarthTargets.groundUnder(player, 2);
        BlockState s = g == null ? null : player.level().getBlockState(g);
        return s == null || s.isAir() ? Blocks.DIRT.defaultBlockState() : s;
    }
}
