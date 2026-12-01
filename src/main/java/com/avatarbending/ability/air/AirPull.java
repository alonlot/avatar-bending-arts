package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.Targeting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Air spec ability 5, Air Pull (Novice). Canon: <i>air pull / suction</i>; <i>air manipulation</i>
 * (augmenting thrown objects).
 * <ul>
 *   <li>PRIMARY - suction: yanks the creature or dropped item on the look line toward the bender (Zaheer
 *       recalling his staff mid-fight; whichever of the two is nearer). Held, it reaches further and
 *       pulls harder. The yank is sized to the distance, so a near target is drawn in, not flung past.</li>
 *   <li>MODIFIER {@link #AUGMENT} - adds momentum ({@link #AUGMENT_FACTOR}) to everything the bender
 *       has thrown or shot that is still in flight within reach: arrows, tridents, snowballs, thrown
 *       items. Never anyone else's.</li>
 *   <li>SHIFT {@link #GATHER} - pulls every loose item in range at once (Aang snatching up the dropped
 *       fans on Kyoshi Island), and the small creatures among them (the R4B-LEVITATE-SMALL size, never a
 *       player), all drawn together at the bender's feet.</li>
 * </ul>
 * Animation (no still): the arm extends open-palmed, then closes into a hooking retraction as the
 * bender spins away - the pull is the bender's own turn, not a tug; every effect lands on the release
 * clip's strike keyframe ({@link AirCast#atStrike}, ruling R-AIR-STRIKE). Looks: visible suction -
 * streaks running in toward the palm ({@link AirVfx#pullRelease}), the grip on what is caught
 * ({@link AirVfx#pullDrag}), the augment's fresh tail ({@link AirVfx#augmentTail}), the gather's ring
 * of inward streaks ({@link AirVfx#gatherRelease}). Sound per beat: {@code air_windup_gather} on the
 * reach, {@code air_pull_release} (pull, augment) / {@code air_pull_gather_release} on the strike,
 * {@code air_impact_gust} as the pull catches its target.
 *
 * <p>The numbers are pure ({@link #pullSpeed}, {@link #gatherSpeed}, {@link #augmented}) so the
 * definition test pins them.
 */
public final class AirPull {
    public static final String ID = "avatarbending:air_pull";
    public static final String AUGMENT = "avatarbending:air_pull_augment";
    public static final String GATHER = "avatarbending:air_pull_gather";
    /** CONSTANT: an augmented projectile flies this much faster. */
    public static final double AUGMENT_FACTOR = 1.6;
    /** CONSTANT: the augment never makes anything faster than this (blocks/tick): recasting is not a railgun. */
    public static final double MAX_AUGMENT_SPEED = 4.0;
    /** CONSTANT: how far the augment reaches for the bender's things in flight (before the focus). */
    static final float AUGMENT_REACH = 24f;
    /** CONSTANT: a thrown thing slower than this (blocks/tick) has landed. */
    static final double MIN_FLIGHT_SPEED = 0.05;
    /** CONSTANT: the pull's reach: a tap 10 blocks, a full hold 16 (before the focus). */
    static final float PULL_RANGE = 10f;
    static final float PULL_HELD_RANGE = 6f;
    /** CONSTANT: the lift of a pull and of a gather (blocks/tick), so the target leaves the ground. */
    static final double PULL_LIFT = 0.25;
    static final double GATHER_LIFT = 0.2;
    /** CONSTANT: the gather's radius: a tap 8 blocks, a full hold 12 (before the focus). */
    static final float GATHER_RADIUS = 8f;
    static final float GATHER_HELD_RADIUS = 4f;

    private AirPull() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, AirPull::pull);
        AirAbilities.add(registry, animations, AUGMENT, AirPull::augment);
        AirAbilities.add(registry, animations, GATHER, AirPull::gather);
    }

    // ------------------------------------------------------------------ numbers (pure)

    /** The pull's yank (blocks/tick) on a target {@code distance} away: up to 0.8 (1.4 held), less when it is near. */
    static double pullSpeed(double distance, float charge) {
        return Math.min(0.8 + 0.6 * clamp(charge), 0.15 * Math.max(0.0, distance) + 0.2);
    }

    /** The gather's draw (blocks/tick) on a thing {@code distance} away: sized to land it near the feet. */
    static double gatherSpeed(double distance, float charge) {
        return Math.min(0.7 + 0.3 * clamp(charge), 0.1 * Math.max(0.0, distance) + 0.05);
    }

    /** The augmented velocity: {@link #AUGMENT_FACTOR} faster, never past {@link #MAX_AUGMENT_SPEED}. */
    static Vec3 augmented(Vec3 v) {
        Vec3 out = v.scale(AUGMENT_FACTOR);
        double len = out.length();
        return len > MAX_AUGMENT_SPEED ? out.scale(MAX_AUGMENT_SPEED / len) : out;
    }

    // ------------------------------------------------------------------ bodies

    static void pull(AirCast c) {
        float p = c.charge();
        float range = c.range(PULL_RANGE + PULL_HELD_RANGE * p);
        c.atStrike(() -> {
            ServerPlayer bender = c.player();
            Entity target = pullTarget(bender, range);
            if (target != null) {
                Vec3 toward = bender.position().subtract(target.position());
                AirForce.push(bender, target, AirForce.along(toward, pullSpeed(toward.length(), p), PULL_LIFT), AirLinks.Hit.GUST);
                Vec3 at = target.getBoundingBox().getCenter();
                c.ctx().vfx().play(AirVfx.pullDrag(at, toward));
                c.cueAt(at, AirLinks.Phase.IMPACT);
            }
            c.cue(AirLinks.Phase.RELEASE);
        });
        c.castLook(AirVfx.pullRelease(c.hand(), c.look(), reachOnTheLook(c.player(), range), c.feet(), p));
    }

    static void augment(AirCast c) {
        c.atStrike(() -> {
            for (Entity e : thrownBy(c.player(), c.range(AUGMENT_REACH))) {
                Vec3 v = augmented(e.getDeltaMovement());
                AirMotion.velocity(e, v);
                c.ctx().vfx().play(AirVfx.augmentTail(e.position(), v));
            }
            c.cue(AirLinks.Phase.RELEASE);
        });
        c.castLook(AirVfx.augmentRelease(c.hand(), c.look()));
    }

    static void gather(AirCast c) {
        float p = c.charge();
        float r = c.radius(GATHER_RADIUS + GATHER_HELD_RADIUS * p);
        c.atStrike(() -> {
            ServerPlayer bender = c.player();
            Vec3 home = bender.position().add(0, 0.5, 0);
            for (Entity e : gatherable(bender, home, r)) {
                Vec3 toward = home.subtract(e.position());
                AirForce.push(bender, e, AirForce.along(toward, gatherSpeed(toward.length(), p), GATHER_LIFT), AirLinks.Hit.GUST);
                c.castLook(AirVfx.gatherPull(e.getBoundingBox().getCenter(), bender.getBoundingBox().getCenter()));
            }
            c.cue(AirLinks.Phase.RELEASE);
        });
        c.castLook(AirVfx.gatherRelease(c.player().getBoundingBox().getCenter(), c.feet(), r, p));
    }

    // ------------------------------------------------------------------ what is pulled

    /** The creature on the look line or the dropped item on it, whichever is nearer; null for neither. */
    @Nullable
    static Entity pullTarget(ServerPlayer player, float range) {
        LivingEntity living = Targeting.raycastEntity(player, range,
                e -> e != player.getRootVehicle() && !player.isPassengerOfSameVehicle(e));
        ItemEntity item = itemOnTheLook(player, range);
        if (living == null) return item;
        if (item == null) return living;
        Vec3 eye = player.getEyePosition();
        return item.distanceToSqr(eye) < living.distanceToSqr(eye) ? item : living;
    }

    @Nullable
    private static ItemEntity itemOnTheLook(ServerPlayer player, float range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = Targeting.raycastBlock(player, range).getLocation();
        return player.serverLevel().getEntitiesOfClass(ItemEntity.class, new AABB(eye, end).inflate(1.0),
                        i -> i.isAlive() && i.getBoundingBox().inflate(0.5).clip(eye, end).isPresent())
                .stream().min(Comparator.comparingDouble(i -> i.distanceToSqr(eye))).orElse(null);
    }

    /** How far the suction's look reaches: to the block in the way, else the full range. */
    private static float reachOnTheLook(ServerPlayer player, float range) {
        return (float) Targeting.raycastBlock(player, range).getLocation().distanceTo(player.getEyePosition());
    }

    /** Everything {@code player} threw or shot that is still flying within {@code reach}. */
    static List<Entity> thrownBy(ServerPlayer player, float reach) {
        AABB box = player.getBoundingBox().inflate(reach);
        return player.level().getEntities(player, box, e -> e.isAlive()
                && ((e instanceof Projectile pr && pr.getOwner() == player) || (e instanceof ItemEntity i && i.getOwner() == player))
                && e.getDeltaMovement().length() > MIN_FLIGHT_SPEED);
    }

    /** Loose items within {@code r} of {@code home}, and the small creatures (never a player) among them. */
    public static List<Entity> gatherable(ServerPlayer player, Vec3 home, float r) {
        ServerLevel level = player.serverLevel();
        List<Entity> out = new ArrayList<>();
        for (Entity e : AirForce.looseNear(level, home, r, player)) if (e instanceof ItemEntity) out.add(e);
        for (LivingEntity e : Targeting.sphere(level, home, r, player)) {
            if (!(e instanceof Player) && e != player.getRootVehicle() && AirForce.liftable(e)
                    && AirBall.isSmall(e.getBbWidth(), e.getBbHeight())) out.add(e);
        }
        return out;
    }

    private static float clamp(float v) { return Float.isNaN(v) ? 0f : Math.max(0f, Math.min(1f, v)); }
}
