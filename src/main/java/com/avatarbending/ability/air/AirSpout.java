package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxEmitter;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.core.air.bending.FloatGrants;
import com.avatarbending.core.air.bending.HoverMath;
import com.avatarbending.entity.air.CloudPlatformConstruct;
import com.avatarbending.primitive.AirWorldEdit;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Air spec ability 12, Air Spout (master bracket; ADEPT per R-BRACKET-TIER). Canon: <i>air
 * spout</i>; <i>levitation</i>; <i>cloudbending / cloud manipulation</i>.
 * <ul>
 *   <li>PRIMARY - rise on a rotating column of air to {@link #BASE_HEIGHT}-10 blocks above the
 *       ground (the hold raises it) and hover there as long as it is maintained (a MOVEMENT
 *       channel, 10-30 s; R4B-FLOAT): the column's foot blows out fires and scatters snow. Press
 *       again or sneak to come down; the way down is soft.</li>
 *   <li>MODIFIER {@link #LEVITATION} - a cloud-like board underfoot, surfing through the air where
 *       the bender looks (server-driven velocity every {@link #BOARD_STEER_TICKS} ticks; it may
 *       stutter under lag - labelled).</li>
 *   <li>SHIFT {@link #CLOUD} - cloudbending: lay a cloud platform others can stand on, for 30 s,
 *       where the bender looks (on the surface hit within 8 blocks, else 4 blocks out in mid-air).</li>
 * </ul>
 * Looks ({@link AirMobilityVfx}): the rise throws grit out from under the feet and streaks straight
 * up; the column is stacked orbits flaring toward the top with streaks racing up its core, re-sent as
 * its height changes; the board is a disc of cloud under the soles; the platform a slab of cloud.
 * Sound: {@code air_spout_start} at the rise, the hollow {@code air_spout_loop} while held,
 * {@code air_spout_cloud_release} as the cloud forms. Animation: feet together, arms spiralling
 * downward past the hips in continuous circles, the bender turning slowly on the column's axis; the
 * board a surfer's stance. Spiral technique (R4B-SPIRAL).
 */
public final class AirSpout {
    public static final String ID = "avatarbending:air_spout";
    public static final String LEVITATION = "avatarbending:air_spout_levitation";
    public static final String CLOUD = "avatarbending:air_spout_cloud";
    /** CONSTANT: the column's height above the ground, tapped; a full hold adds {@link #HELD_HEIGHT}. */
    public static final float BASE_HEIGHT = 6f;
    public static final float HELD_HEIGHT = 4f;
    /** CONSTANT: a spout lasts 10 s tapped, 30 s held; a board 10-20 s. */
    public static final int SPOUT_BASE_TICKS = 200;
    public static final int SPOUT_HELD_TICKS = 400;
    public static final int BOARD_BASE_TICKS = 200;
    public static final int BOARD_HELD_TICKS = 200;
    /** CONSTANT: the board's speed along the look (blocks/tick) and its steepest climb or dive. */
    public static final double BOARD_SPEED = 0.55;
    public static final double BOARD_MAX_CLIMB = 0.3;
    static final int BOARD_STEER_TICKS = 2;
    /** CONSTANT: a cloud platform lasts 30 s. */
    public static final int CLOUD_TICKS = 600;
    /** CONSTANT: a cloud laid on a surface hangs this far above it (blocks): a platform, not a pile on the floor. */
    public static final double CLOUD_LIFT = 1.2;
    /** CONSTANT: the way down after a spout or a board is soft for 3 s. */
    public static final int SOFT_LANDING_TICKS = 60;
    /** CONSTANT: block edits per spout at the column's foot (R-WORLD caps). */
    static final int EDIT_BUDGET = 16;
    /** CONSTANT: re-send the column's look when its height changed by this much. */
    static final float RESHAPE = 0.75f;

    private AirSpout() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, AirSpout::spout);
        AirAbilities.add(registry, animations, LEVITATION, AirSpout::board);
        AirAbilities.add(registry, animations, CLOUD, AirSpout::cloud);
    }

    // ------------------------------------------------------------------ numbers (pure)

    /** The column's height above the ground for a hold of {@code charge}, before the staff focus. */
    static float spoutHeight(float charge) { return BASE_HEIGHT + HELD_HEIGHT * clamp(charge); }

    static int spoutTicks(float charge) { return SPOUT_BASE_TICKS + Math.round(SPOUT_HELD_TICKS * clamp(charge)); }

    static int boardTicks(float charge) { return BOARD_BASE_TICKS + Math.round(BOARD_HELD_TICKS * clamp(charge)); }

    /** CONSTANT: the board never skims lower than this over the ground (blocks). */
    public static final double BOARD_RIDE_HEIGHT = 1.2;

    /** The board's velocity along {@code look}: full speed level, the climb or dive capped. */
    static Vec3 boardVelocity(Vec3 look) {
        double y = Math.max(-BOARD_MAX_CLIMB, Math.min(BOARD_MAX_CLIMB, look.y * 0.35));
        return new Vec3(look.x * BOARD_SPEED, y, look.z * BOARD_SPEED);
    }

    /**
     * As {@link #boardVelocity}, lifted off the ground: closer than {@link #BOARD_RIDE_HEIGHT} above
     * it ({@code aboveGround}), the board climbs back to that height whatever the look says.
     */
    static Vec3 boardVelocity(Vec3 look, double aboveGround) {
        Vec3 v = boardVelocity(look);
        if (aboveGround < BOARD_RIDE_HEIGHT) {
            v = new Vec3(v.x, Math.max(v.y, HoverMath.verticalSpeed(aboveGround, BOARD_RIDE_HEIGHT)), v.z);
        }
        return v;
    }

    // ------------------------------------------------------------------ bodies

    static void spout(AirCast c) {
        double target = AirMotion.groundBelow(c.player(), 24) + c.range(spoutHeight(c.charge()));
        c.startChannel(new SpoutChannel(c, target), spoutTicks(c.charge()));
        c.cue(AirLinks.Phase.RELEASE);
        c.castLook(AirMobilityVfx.spoutRise(c.feet(), c.charge()));
    }

    static void board(AirCast c) {
        c.startChannel(new BoardChannel(c), boardTicks(c.charge()));
        c.cue(AirLinks.Phase.RELEASE);
        c.castLook(AirMobilityVfx.boardForm(c.feet()));
    }

    static void cloud(AirCast c) {
        Vec3 at = cloudSpot(c.player());
        c.atStrike(() -> {
            CloudPlatformConstruct.place(c.player(), c.abilityId(), at, CLOUD_TICKS);
            c.cueAt(at, AirLinks.Phase.RELEASE);
        });
        c.castLook(AirMobilityVfx.cloudGather(c.hand(), at.add(0, 0.25, 0)));
    }

    /** Where the cloud goes: {@link #CLOUD_LIFT} above the surface the bender looks at within 8 blocks, else 4 blocks out in mid-air. */
    static Vec3 cloudSpot(ServerPlayer p) {
        Targeting.SurfacePick pick = Targeting.surfacePick(p, 8);
        if (pick != null) return new Vec3(pick.adjacent().getX() + 0.5, pick.adjacent().getY() + CLOUD_LIFT, pick.adjacent().getZ() + 0.5);
        return p.getEyePosition().add(p.getLookAngle().scale(4)).add(0, -0.25, 0);
    }

    // ------------------------------------------------------------------ channels

    /** The column: rise to {@code targetY} and hover; the column's foot keeps blowing. */
    static final class SpoutChannel implements AirChannel {
        private final double targetY;
        private final VfxEmitter emitter;
        private final BlockEditBudget edits = AirWorldEdit.budget(EDIT_BUDGET);
        @Nullable private VfxHandle vfx;
        private float shownHeight = -1f;
        private boolean shownSand, shownAvatar;
        private final com.avatarbending.core.BenderState state;

        SpoutChannel(AirCast c, double targetY) {
            this.targetY = targetY;
            this.emitter = c.ctx().vfx();
            this.state = c.state();
        }

        /** Sand, red sand, dirt, gravel or clay under the column's foot: the column is carried in dust. */
        private static boolean dusty(ServerPlayer p, double ground) {
            net.minecraft.world.level.block.state.BlockState s = p.level().getBlockState(BlockPos.containing(p.getX(), ground - 0.1, p.getZ()));
            return s.is(net.minecraft.tags.BlockTags.SAND) || s.is(net.minecraft.tags.BlockTags.DIRT)
                    || s.is(net.minecraft.world.level.block.Blocks.GRAVEL) || s.is(net.minecraft.world.level.block.Blocks.SANDSTONE)
                    || s.is(net.minecraft.world.level.block.Blocks.RED_SANDSTONE);
        }

        @Override public Slot slot() { return Slot.MOVEMENT; }

        @Override
        public void start(ServerPlayer p) {
            AirMotion.gravity(p, 0.0);
            AirMotion.grantFloat(p, FloatGrants.Reason.SPOUT);
        }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            AirMotion.velocity(p, new Vec3(0, HoverMath.verticalSpeed(p.getY(), targetY), 0));
            p.resetFallDistance();
            double ground = AirMotion.groundBelow(p, 24);
            float height = (float) Math.max(0.5, p.getY() - ground);
            boolean sand = dusty(p, ground);
            boolean avatar = state.avatar().inAvatarState();
            if (vfx == null || Math.abs(height - shownHeight) > RESHAPE || sand != shownSand || avatar != shownAvatar) {
                shownHeight = height;
                shownSand = sand;
                shownAvatar = avatar;
                if (vfx == null) vfx = emitter.startAnchored(AirMobilityVfx.spoutColumn(height, sand, avatar));
                else vfx.update(AirMobilityVfx.spoutColumn(height, sand, avatar));
            } else {
                AirVfx.keepAlive(vfx, AirMobilityVfx.spoutColumn(shownHeight, shownSand, shownAvatar), age);
            }
            if (age % 10 == 0 && !edits.exhausted()) {
                BlockPos base = BlockPos.containing(p.getX(), ground + 0.01, p.getZ()); // the column's foot (an area)
                for (BlockPos q : BlockPos.betweenClosed(base.offset(-1, 0, -1), base.offset(1, 0, 1))) {
                    AirWorldEdit.extinguish(p.serverLevel(), p, q.immutable(), Direction.UP, edits);
                    AirWorldEdit.scatterSnow(p.serverLevel(), p, q.immutable(), Direction.UP, edits);
                }
            }
            return true;
        }

        @Override
        public void end(ServerPlayer p, ChannelRules.EndReason why) {
            if (shownHeight > 0f) { // the column ends: a ring of dust thrown out at its foot
                double ground = p.getY() - shownHeight;
                emitter.play(AirMobilityVfx.spoutBlast(new Vec3(p.getX(), ground, p.getZ()), shownSand, shownAvatar));
            }
            AirMotion.clearGravity(p);
            AirMotion.revokeFloat(p, FloatGrants.Reason.SPOUT);
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SOFT_LANDING_TICKS, 0, false, false));
        }

        @Nullable @Override public VfxHandle sustained() { return vfx; }
    }

    /** The board: surf where the bender looks. */
    static final class BoardChannel implements AirChannel {
        private final VfxEmitter emitter;
        @Nullable private VfxHandle vfx;

        BoardChannel(AirCast c) { this.emitter = c.ctx().vfx(); }

        @Override public Slot slot() { return Slot.MOVEMENT; }

        @Override
        public void start(ServerPlayer p) {
            AirMotion.gravity(p, 0.0);
            AirMotion.grantFloat(p, FloatGrants.Reason.BOARD);
            vfx = emitter.startAnchored(AirMobilityVfx.board(p.getLookAngle()));
        }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            if (age % BOARD_STEER_TICKS == 1) {
                AirMotion.velocity(p, boardVelocity(p.getLookAngle(), p.getY() - AirMotion.groundBelow(p, 8)));
            }
            p.resetFallDistance();
            if (vfx != null && age % 4 == 0) vfx.update(AirMobilityVfx.board(p.getLookAngle())); // re-aim, renew
            return true;
        }

        @Override
        public void end(ServerPlayer p, ChannelRules.EndReason why) {
            AirMotion.clearGravity(p);
            AirMotion.revokeFloat(p, FloatGrants.Reason.BOARD);
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SOFT_LANDING_TICKS, 0, false, false));
        }

        @Nullable @Override public VfxHandle sustained() { return vfx; }
    }

    private static float clamp(float v) { return Float.isNaN(v) ? 0f : Math.max(0f, Math.min(1f, v)); }
}
