package com.avatarbending.ability.earth;

import com.avatarbending.core.earth.EarthFistsRules;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.world.earth.EarthLook;
import com.avatarbending.world.earth.EarthScheduler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * The low rolling dust wall of a charged Earth Fists throw (show gap 11: "a waist-high wall of dust rolls
 * over him and pushes him out of the ring"). It rolls along the throw line with the rock - about
 * {@link EarthFistsRules#WALL_HEIGHT} blocks high and {@link EarthFistsRules#WALL_WIDTH} wide - and gives
 * every creature it reaches (other than the caster) one small extra shove along the line, on top of the
 * rock's own blow. It ends when the rock does (hit, landed or gone), after one last shove at the end point.
 */
public final class EarthFistsDustWall {
    /** Ticks the wall is willing to follow a rock. */
    static final int MAX_TICKS = 60;
    /** How far ahead of the rock's centre the wall's middle rolls (it arrives with, not after, the rock). */
    static final double LEAD = 0.3;
    /** Ticks the wall rolls on after its rock has struck or landed, to reach (and pass) what it struck. */
    static final int AFTER_TICKS = 3;

    /** The last creatures a wall shoved (a test hook, like the VFX emission counter): bounded. */
    private static final java.util.Set<UUID> RECENT = java.util.Collections.newSetFromMap(
            new java.util.LinkedHashMap<UUID, Boolean>() {
                @Override
                protected boolean removeEldestEntry(java.util.Map.Entry<UUID, Boolean> eldest) {
                    return size() > 128;
                }
            });

    private EarthFistsDustWall() {}

    /** True when a dust wall has shoved this creature recently (test hook). */
    public static synchronized boolean wasShoved(UUID id) { return RECENT.contains(id); }

    /** {@code v} flattened to a unit horizontal vector (the zero vector stays zero). */
    private static Vec3 horizontal(Vec3 v) {
        Vec3 flat = new Vec3(v.x, 0, v.z);
        return flat.lengthSqr() < 1.0E-8 ? Vec3.ZERO : flat.normalize();
    }

    /** Starts the wall on the tick the rock leaves (it is called {@code delay} ticks before that beat's end). */
    static void follow(ServerLevel level, ServerPlayer owner, EarthBlockConstruct rock, int delay) {
        Vec3 start = horizontal(owner.getLookAngle());
        if (start.lengthSqr() < 0.5) start = new Vec3(0, 0, 1);
        BlockState state = rock.carried();
        Wall w = new Wall(level, owner, rock, state, start);
        EarthScheduler.schedule(level, Math.max(1, delay), w::tick);
    }

    private static final class Wall {
        final ServerLevel level;
        final ServerPlayer owner;
        final EarthBlockConstruct rock;
        final BlockState state;
        final Random rnd = new Random();
        final Set<UUID> shoved = new HashSet<>();
        Vec3 dir;
        Vec3 last;
        /** Blocks the rock moved on its last tick (the wall's final step carries this far on). */
        double speed = 1.0;
        int age;
        int stopped;
        Vec3 centre;
        Vec3 ground;

        Wall(ServerLevel level, ServerPlayer owner, EarthBlockConstruct rock, BlockState state, Vec3 dir) {
            this.level = level;
            this.owner = owner;
            this.rock = rock;
            this.state = state;
            this.dir = dir;
        }

        void tick() {
            boolean following = !rock.isRemoved() && age++ <= MAX_TICKS
                    && rock.mode() != EarthBlockConstruct.Mode.FALL && rock.mode() != EarthBlockConstruct.Mode.PLATFORM;
            if (following) {
                Vec3 now = rock.position().add(0, rock.getBbHeight() / 2.0, 0);
                if (last != null) {
                    Vec3 step = horizontal(now.subtract(last));
                    if (step.lengthSqr() > 1.0E-6) {
                        dir = step;
                        speed = Math.max(0.3, Math.hypot(now.x - last.x, now.z - last.z));
                    }
                }
                last = now;
                ground = last;
                centre = new Vec3(last.x + dir.x * LEAD, 0, last.z + dir.z * LEAD);
            } else {
                // The rock struck (it drops where it hit, or is gone): the wall does not stop with it. It rolls on
                // at the rock's speed for a few more ticks, over whatever the rock hit and on past it.
                stopped++;
                if (centre == null) return;
                centre = new Vec3(centre.x + dir.x * speed, 0, centre.z + dir.z * speed);
            }
            Vec3 foot = new Vec3(centre.x, EarthLook.floorY(level, ground), centre.z);
            EarthLook.dustWall(level, foot, dir.x, dir.z, state, rnd);
            shoveAll(level, owner, foot, dir, shoved);
            if (following || stopped < AFTER_TICKS) EarthScheduler.schedule(level, 1, this::tick);
        }
    }

    /** Pushes each creature inside the wall (foot centre {@code foot}, travelling along {@code dir}) once. */
    public static int shoveAll(ServerLevel level, ServerPlayer owner, Vec3 foot, Vec3 dir, Set<UUID> already) {
        AABB box = new AABB(foot, foot).inflate(EarthFistsRules.WALL_WIDTH / 2.0 + 0.5, 0, EarthFistsRules.WALL_WIDTH / 2.0 + 0.5)
                .expandTowards(0, EarthFistsRules.WALL_HEIGHT + 1.0, 0);
        int n = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> x != owner && x.isAlive())) {
            if (already.contains(e.getUUID())) continue;
            // the body's knee-to-chest span is what the wall rolls over
            double mid = e.getY() + e.getBbHeight() * 0.3;
            if (!EarthFistsRules.wallCovers(foot.x, foot.y, foot.z, dir.x, dir.z, e.getX(), mid, e.getZ())) continue;
            already.add(e.getUUID());
            // the rolling dust wall shoves: a skid away from its travel (no raw knockback)
            com.avatarbending.server.combat.HitReactions.apply(e, com.avatarbending.core.combat.HitReaction.SKID,
                    e.position().subtract(dir.x, 0, dir.z), com.avatarbending.core.Element.EARTH);
            synchronized (EarthFistsDustWall.class) { RECENT.add(e.getUUID()); }
            n++;
        }
        return n;
    }
}
