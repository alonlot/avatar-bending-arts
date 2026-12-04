package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.combat.HitReaction;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.primitive.Targeting;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Earthquake Stomp's R modifier - canon <i>earth bomb</i>: a rock is torn out of the ground in
 * front of the bender, levitated over their head ({@link #RISE_TICKS}, held a moment as the palms
 * come up), thrown over the aimed spot on the clip's launch beat ({@link #LAUNCH_SECONDS}) and driven
 * down into the ground: an area knockdown, a 3x3 crater, and the bomb rock settles at its centre
 * (the construct's BOMB mode does the flight and the blast; this class stages and watches it).
 * The target is the creature in the aim, else the aimed block's surface, else (a level look over
 * open ground) the ground {@link #LEVEL_REACH} blocks out; never closer than {@link #MIN_RANGE}.
 *
 * <p>Animation (Hung Gar, spec EA-5): the bender sinks, lifts the rock with both palms rising from
 * the horse stance onto the toes, throws it with the palms, and both fists are driven down to the
 * hips in a deep stomp as it lands ({@code earthquake_stomp_earth_bomb}).
 */
public class EarthquakeStompEarthBomb extends EarthAbility {
    public static final String CLIP = "avatarbending:earthquake_stomp_earth_bomb";
    /** Seconds into the clip where the palms throw the rock over the target. */
    public static final float LAUNCH_SECONDS = 1.2f;
    public static final int LAUNCH_TICKS = Math.round(LAUNCH_SECONDS * 20f);
    /**
     * Knee-and-stomp windup: the rock sits in its hole this many ticks, then comes out of the ground and over the
     * bender's head in {@link #OUT_TICKS} (show: 1-2, 5 at most), so it is up at {@link #RISE_TICKS} and hovers
     * until {@link #LAUNCH_TICKS} (12 ticks, show 10-22: the launch stays on the clip's throw beat, so the shorter rise lengthens the hover).
     */
    public static final int STOMP_TICKS = 10;
    public static final int OUT_TICKS = 2;
    public static final int RISE_TICKS = STOMP_TICKS + OUT_TICKS;
    static final double RISE_HEIGHT = 2.6;
    /** The rock is drawn this many blocks across (a thick disc about 2.2 x 2.2 x 0.6 blocks, as in the show). */
    static final float BOMB_SCALE = 2.25f;
    /** Once the tear-out clears the ground the rock glides to over the bender's head, its foot this high above their feet. */
    static final double OVERHEAD_BOTTOM = 2.6;
    static final int CARRY_FROM_TICK = STOMP_TICKS;
    /** Looking up more than this many degrees, the rock is thrown along the look (it can hit fliers), not lobbed. */
    public static final float SKY_PITCH = 30f;
    static final double SKY_RANGE = 16.0, SKY_SPEED = 1.3;
    static final int SKY_LIFE = 13;

    /** True when a look pitch (Minecraft: negative is up) is steeply upward enough for the straight throw. */
    public static boolean skyShot(float pitchDeg) {
        return pitchDeg < -SKY_PITCH;
    }
    static final double RANGE = 14.0;
    static final double LEVEL_REACH = 8.0;
    static final double MIN_RANGE = 2.5;
    static final float DAMAGE = 5f;
    /** Longest a bomb is watched for its landing (ticks after the cast). */
    static final int WATCH_TICKS = 100;

    public EarthquakeStompEarthBomb() {
        super("earthquake_stomp_earth_bomb", "earthquake_stomp", AbilityVariant.MODIFIER, MasteryTier.NOVICE, 14f, 60);
    }

    private record Aim(Vec3 point) {}

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        double range = EarthCastContext.range(player, RANGE);
        boolean sky = skyShot(player.getXRot());
        Aim aim = sky ? null : aim(player, level, range);
        if (!sky && aim == null) {
            fizzle(player, level);
            return;
        }
        float radius = EarthRules.bombRadius(release);
        EarthBlockConstruct bomb;
        Vec3 mouth;
        BlockState rockState;
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), 2)) {
            EarthTargets.Source source = EarthTargets.bendableSourceHit(player, s, 5.0);
            if (source == null) {
                fizzle(player, level);
                return;
            }
            EarthEditSession.Take take = s.take(source.pos(), source.face());
            if (!take.construct()) {
                fizzle(player, level);
                return;
            }
            rockState = take.state();
            mouth = Vec3.atBottomCenterOf(source.pos());
            bomb = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player, mouth, rockState,
                            id(), WATCH_TICKS + 60)
                    .damage(EarthRules.scaled(DAMAGE, release), 0)
                    .rise(LAUNCH_TICKS + 3, 0.0, Direction.UP, RISE_HEIGHT)
                    .delayRise(STOMP_TICKS)
                    .drawScale(BOMB_SCALE)
                    .disc();
            if (take.phantom()) bomb.phantom();
        }
        // the stomp: the ground tears and the rock is out of it in OUT_TICKS
        EarthScheduler.schedule(level, STOMP_TICKS, () -> {
            if (bomb.isRemoved()) return;
            EarthquakeStompVfx.bombTearOut(level, mouth, rockState);
            EarthSoundCues.play(level, mouth, familyPath(), "windup", 1.0f, 0.8f);
        });
        for (int t = RISE_TICKS; t < LAUNCH_TICKS; t += 2) {
            EarthScheduler.schedule(level, t, () -> {
                if (!bomb.isRemoved()) EarthquakeStompVfx.bombHover(level, bomb.position().add(0, 0.5, 0), rockState);
            });
        }
        for (int t = CARRY_FROM_TICK; t < LAUNCH_TICKS; t++) {
            EarthScheduler.schedule(level, t, () -> {
                if (bomb.isRemoved() || player.isRemoved() || bomb.mode() == EarthBlockConstruct.Mode.BOMB) return;
                Vec3 over = player.position().add(0, OVERHEAD_BOTTOM, 0);
                Vec3 glide = bomb.position().add(over.subtract(bomb.position()).scale(0.7)); // out of the ground and overhead in 2 ticks
                bomb.hold(glide, BOMB_SCALE);
            });
        }
        if (sky) {
            EarthScheduler.schedule(level, LAUNCH_TICKS, () -> {
                if (bomb.isRemoved() || player.isRemoved()) return;
                bomb.phantom().reaction(HitReaction.KNOCKDOWN)
                        .hurl(player.getLookAngle().scale(SKY_SPEED), EarthRules.scaled(DAMAGE, release), 0, SKY_LIFE);
                EarthSoundCues.play(level, bomb.position(), familyPath(), "release", 1.0f, 0.8f);
            });
            return;
        }
        BlockPos under = EarthTargets.groundBelow(level, BlockPos.containing(aim.point().x, aim.point().y - 0.5,
                aim.point().z), 3);
        BlockState groundState = under == null ? rockState : level.getBlockState(under);
        EarthScheduler.schedule(level, LAUNCH_TICKS, () -> {
            if (bomb.isRemoved() || player.isRemoved()) return;
            bomb.bomb(aim.point(), radius);
            EarthSoundCues.play(level, bomb.position(), familyPath(), "release", 1.0f, 0.8f);
            watch(level, player, bomb, aim.point(), radius, groundState, LAUNCH_TICKS);
        });
    }

    /** Polls the bomb each tick; when it is gone near the target, it landed: the slam's own show. */
    private void watch(ServerLevel level, ServerPlayer player, EarthBlockConstruct bomb, Vec3 point, float radius,
                       BlockState ground, int age) {
        EarthScheduler.schedule(level, 1, () -> {
            if (!bomb.isRemoved()) {
                if (age < WATCH_TICKS) watch(level, player, bomb, point, radius, ground, age + 1);
                return;
            }
            if (player.isRemoved() || bomb.position().distanceToSqr(point) > (radius + 4.0) * (radius + 4.0)) return;
            EarthquakeStompVfx.bombSlam(level, player, id(), point, radius, ground);
            EarthSoundCues.play(level, point, familyPath(), "impact", 1.1f, 0.7f);
        });
    }

    @Nullable
    private static Aim aim(ServerPlayer player, ServerLevel level, double range) {
        Vec3 point = null;
        LivingEntity target = Targeting.raycastEntity(player, range, e -> e != player.getVehicle());
        if (target != null) {
            BlockPos g = EarthTargets.groundUnder(target, 4);
            point = g == null ? target.position() : new Vec3(target.getX(), g.getY() + 1.0, target.getZ());
        } else {
            BlockHitResult hit = Targeting.raycastBlock(player, range);
            if (hit.getType() == HitResult.Type.BLOCK) {
                BlockPos p = hit.getBlockPos();
                if (hit.getDirection() == Direction.UP) {
                    point = new Vec3(p.getX() + 0.5, p.getY() + 1.0, p.getZ() + 0.5);
                } else {
                    BlockPos side = p.relative(hit.getDirection());
                    BlockPos g = EarthTargets.groundBelow(level, side, 6);
                    if (g != null) point = new Vec3(side.getX() + 0.5, g.getY() + 1.0, side.getZ() + 0.5);
                }
            } else {
                BlockPos g = RockColumn.groundUnderAim(player, Math.min(range, LEVEL_REACH));
                if (g != null) {
                    Vec3 flat = EarthTargets.horizontalLook(player).scale(Math.min(range, LEVEL_REACH));
                    point = new Vec3(player.getX() + flat.x, g.getY() + 1.0, player.getZ() + flat.z);
                }
            }
        }
        if (point == null) return null;
        Vec3 flatTo = new Vec3(point.x - player.getX(), 0, point.z - player.getZ());
        if (flatTo.length() < MIN_RANGE) {
            Vec3 look = EarthTargets.horizontalLook(player).scale(MIN_RANGE);
            BlockPos g = EarthTargets.groundBelow(level, BlockPos.containing(player.getX() + look.x,
                    player.getY() + 1.5, player.getZ() + look.z), 4);
            point = new Vec3(player.getX() + look.x, g == null ? player.getY() : g.getY() + 1.0, player.getZ() + look.z);
        }
        return new Aim(point);
    }

    private void fizzle(ServerPlayer player, ServerLevel level) {
        EarthquakeStompVfx.fizzle(level, player.position(), EarthFists.groundState(player));
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
    }
}
