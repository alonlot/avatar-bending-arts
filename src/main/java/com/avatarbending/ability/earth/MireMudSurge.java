package com.avatarbending.ability.earth;

import com.avatarbending.core.Element;
import com.avatarbending.core.combat.HitReaction;
import com.avatarbending.core.earth.MudSurge;
import com.avatarbending.server.combat.HitReactions;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthParticles;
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
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Mire's mudbending on a Jing-full release (the shift variant has no held charge, so the neutral-jing meter is its
 * "held" path, as for the outward surge's palisade and the flying island): the <i>mud surge</i> from the Katara and
 * Toph scene. A {@link MudSurge#WIDTH}-wide, {@link MudSurge#HEIGHT}-high plug of dark wet mud is pushed along the
 * horizontal aim at 3 blocks a second for up to 8 blocks. It carries every creature it touches along with it (a
 * moderate first shove, then it simply pushes), stops and slumps at a wall or at the end of its run, and leaves a short-lived
 * patch of thick mud. If the bender stands in the pool (quicksand, thick mud, mud) the mud also heaves up under them
 * as a flat-topped two-block mesa that holds a few seconds and slumps back. The rules are {@link MudSurge}.
 *
 * <p>The mud leaves a mire source untouched: it works from a pool or wet ground, or from any soil the tap could
 * churn. It draws as lumpy phantom mud (nothing is written to the world for the wall itself); the patch and the mesa
 * are real, journalled blocks that are put back.
 */
final class MireMudSurge {
    /** Animation-only binding (both arms raised, palms pushing forward), started on the cast. */
    static final String BINDING = "avatarbending:mire_mud_surge";
    static final String CLIP = "avatarbending:mire_mud_surge";
    static final float STRIKE_SECONDS = MudSurge.PUSH_TICKS / 20f;
    private static final String RIDER = "avatarbending_mesa_rider";
    private static final double HALF_BOX = 0.49;
    private static final int LIFE = 400;

    private MireMudSurge() {}

    /** Starts the surge; false (nothing happened) when there is no mud to push, so the tap runs instead. */
    static boolean cast(String abilityId, String familyPath, ServerPlayer player, ServerLevel level) {
        BlockPos wet = wetUnder(level, player);
        boolean soil = false;
        if (wet == null) {
            try (EarthEditSession s = EarthWorldEdit.begin(level, player, abilityId, 1)) {
                soil = MireMudbending.mireSource(player, s, EarthCastContext.range(player, MireMudbending.SOURCE_REACH)) != null;
            }
        }
        if (wet == null && !soil) return false;
        double blocks = MudSurge.travelBlocks(EarthCastContext.range(player, MudSurge.MAX_RANGE));
        EarthScheduler.schedule(level, 1, player.getUUID(),
                () -> AnimationSync.broadcastPhase(player, BINDING, AnimationPhase.RELEASE));
        EarthSoundCues.play(level, player.position(), "mire", "windup", 1.0f, 0.7f);
        EarthSoundCues.play(level, player.position(), "mire", "loop", 0.8f, 0.7f);
        BlockPos pool = wet;
        EarthScheduler.schedule(level, MudSurge.PUSH_TICKS, player.getUUID(), () -> push(abilityId, familyPath, player, level, blocks, pool));
        return true;
    }

    private static boolean isWet(BlockState s) {
        return s.is(EarthBlocks.QUICKSAND.get()) || s.is(EarthBlocks.THICK_MUD.get()) || s.is(Blocks.MUD);
    }

    /** The top mud cell the bender stands in or on (feet cell, or one or two below it); null on dry ground. */
    @Nullable
    static BlockPos wetUnder(ServerLevel level, ServerPlayer player) {
        BlockPos feet = BlockPos.containing(player.getX(), player.getY() + 0.1, player.getZ());
        for (int i = 0; i <= 2; i++) {
            BlockPos p = feet.below(i);
            if (isWet(level.getBlockState(p))) return p.immutable();
        }
        return null;
    }

    /** Top of the ground or pool at a column: first cell at or below {@code from} that is solid or mud; y of its top. */
    @Nullable
    private static Integer surface(ServerLevel level, double x, double z, int fromY) {
        for (int y = fromY; y >= fromY - 5; y--) {
            BlockPos p = BlockPos.containing(x, y, z);
            BlockState s = level.getBlockState(p);
            if (!s.getCollisionShape(level, p).isEmpty() || s.is(EarthBlocks.QUICKSAND.get())) return y + 1;
        }
        return null;
    }

    private static void push(String abilityId, String familyPath, ServerPlayer player, ServerLevel level, double blocks,
                             @Nullable BlockPos pool) {
        if (!EarthWave.casterLive(player, level)) return;
        Vec3 dir = EarthTargets.horizontalLook(player);
        Vec3 start = player.position().add(dir.scale(MudSurge.START_AHEAD));
        Integer floor = surface(level, start.x, start.z, (int) Math.floor(player.getY()) + 1);
        double fy = floor == null ? player.getY() : floor;
        Wall wall = new Wall(level, player, abilityId, familyPath, dir, new Vec3(start.x, fy, start.z), blocks);
        EarthSoundCues.play(level, wall.front(0), "mire", "release", 1.0f, 0.7f);
        wall.tick(1);
        if (pool != null) mesa(abilityId, familyPath, player, level, pool);
    }

    // ---------------------------------------------------------------- the wall

    private static final class Wall {
        final ServerLevel level;
        final ServerPlayer player;
        final String abilityId;
        final String family;
        final Vec3 dir;
        final Vec3 side;
        final Vec3 start;
        final double blocks;
        final List<MudSurge.Cube> layout = MudSurge.layout();
        final List<EarthBlockConstruct> cubes = new ArrayList<>();
        final Set<UUID> shoved = new HashSet<>();
        double floorY;
        double lastDist;

        Wall(ServerLevel level, ServerPlayer player, String abilityId, String family, Vec3 dir, Vec3 start, double blocks) {
            this.level = level;
            this.player = player;
            this.abilityId = abilityId;
            this.family = family;
            this.dir = dir;
            this.side = new Vec3(-dir.z, 0, dir.x);
            this.start = start;
            this.blocks = blocks;
            this.floorY = start.y;
            BlockState mud = Blocks.MUD.defaultBlockState();
            BlockState slurry = EarthBlocks.THICK_MUD.get().defaultBlockState();
            for (MudSurge.Cube c : layout) {
                // the brown slurry of the pool, with dark wet mud low at the sides
                BlockState look = (c.layer() == 0 && c.side() != 0) ? mud : slurry;
                EarthBlockConstruct cube = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                        place(c, 0, start.y, 1.0), look, abilityId, LIFE);
                cube.phantom().rise(1, 0.0).delayRise(100000).drawScale((float) c.size());
                cubes.add(cube);
            }
        }

        Vec3 front(double dist) {
            return new Vec3(start.x + dir.x * dist, floorY, start.z + dir.z * dist);
        }

        Vec3 place(MudSurge.Cube c, double dist, double y, double slump) {
            Vec3 f = front(dist);
            double wob = 0.05 * Math.sin(dist * 3.1 + c.side() * 1.7);
            double h = c.y() * slump;
            return new Vec3(f.x + dir.x * c.forward() + side.x * c.side() * 1.05,
                    y + h + wob - HALF_BOX, f.z + dir.z * c.forward() + side.z * c.side() * 1.05);
        }

        AABB box(Vec3 f, double halfDepth, double top) {
            double hx = 1.55 * Math.abs(side.x) + halfDepth * Math.abs(dir.x);
            double hz = 1.55 * Math.abs(side.z) + halfDepth * Math.abs(dir.z);
            return new AABB(f.x - hx, f.y + 0.15, f.z - hz, f.x + hx, f.y + top, f.z + hz);
        }

        void tick(int n) {
            EarthScheduler.schedule(level, 1, () -> {
                if (!EarthWave.casterLive(player, level) && n > 1) {
                    finish(n, false);
                    return;
                }
                double dist = MudSurge.travelled(n, blocks);
                Vec3 f = front(dist);
                Integer fl = surface(level, f.x, f.z, (int) Math.floor(floorY) + 1);
                boolean stop = fl == null || fl - floorY > 1.01 || fl - floorY < -3
                        || (n > 1 && blocked(new Vec3(f.x + dir.x * 0.35, fl, f.z + dir.z * 0.35)));
                if (!stop) floorY = fl;
                if (stop || n > MudSurge.travelTicks(blocks)) {
                    finish(n, true);
                    return;
                }
                lastDist = dist;
                Vec3 now = front(dist);
                for (int i = 0; i < cubes.size(); i++) {
                    EarthBlockConstruct c = cubes.get(i);
                    if (c.isRemoved()) continue;
                    Vec3 p = place(layout.get(i), dist, floorY, 1.0);
                    c.setPos(p.x, p.y, p.z);
                }
                shove(now);
                MireVfx.surgeTrail(level, now, dir, n);
                if (n % 14 == 0) EarthSoundCues.play(level, now, "mire", "loop", 0.7f, 0.65f);
                tick(n + 1);
            });
        }

        boolean blocked(Vec3 f) {
            return level.getBlockCollisions(null, box(f, 0.7, 2.0)).iterator().hasNext();
        }

        void shove(Vec3 now) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box(now, 0.85, 2.0).inflate(0, 0.3, 0),
                    x -> x != player && x.isAlive() && !x.isSpectator())) {
                boolean first = shoved.add(e.getUUID());
                // the wall's first touch is a skid along its run (no raw knockback); a body it carries then keeps pace
                if (first) HitReactions.apply(e, HitReaction.SKID, e.position().subtract(dir), Element.EARTH);
                if (e instanceof Player) {
                    if (!first) {
                        // a player's own movement is theirs: a steady push along the wall's speed
                        e.setDeltaMovement(dir.x * MudSurge.SPEED_PER_TICK * 1.5, e.getDeltaMovement().y,
                                dir.z * MudSurge.SPEED_PER_TICK * 1.5);
                        e.hurtMarked = true;
                    }
                } else {
                    e.move(MoverType.SELF, dir.scale(MudSurge.SPEED_PER_TICK + 0.02));
                }
                e.fallDistance = 0f;
            }
        }

        /** The run is over: slump the lumps away, splat, and leave a short-lived patch of thick mud. */
        void finish(int n, boolean alive) {
            Vec3 now = front(lastDist);
            EarthSoundCues.play(level, now, "mire", "impact", 1.0f, 0.7f);
            for (int t = 0; t <= MudSurge.SLUMP_TICKS; t++) {
                int k = t;
                EarthScheduler.schedule(level, t, () -> {
                    double slump = MudSurge.slumpScale(k);
                    for (int i = 0; i < cubes.size(); i++) {
                        EarthBlockConstruct c = cubes.get(i);
                        if (c.isRemoved()) continue;
                        MudSurge.Cube lump = layout.get(i);
                        Vec3 p = place(lump, lastDist, floorY, slump);
                        c.setPos(p.x, p.y - lump.size() * (1 - slump) * 0.3, p.z);
                        c.drawScale((float) Math.max(0.05, lump.size() * (1.0 + 0.25 * (1 - slump)) * slump + 0.05));
                    }
                    MireVfx.surgeSlump(level, now, dir, k);
                    if (k == MudSurge.SLUMP_TICKS) {
                        cubes.forEach(c -> { if (!c.isRemoved()) c.discard(); });
                        patch(abilityId, player, level, now);
                    }
                });
            }
        }
    }

    /** The patch the mud leaves: the soil under the slump turns to thick mud for a few seconds, then is put back. */
    private static void patch(String abilityId, ServerPlayer player, ServerLevel level, Vec3 at) {
        BlockPos centre = BlockPos.containing(at.x, at.y - 0.5, at.z);
        Map<BlockPos, BlockState> was = new LinkedHashMap<>();
        EarthEditSession s = EarthWorldEdit.begin(level, player, abilityId, 20);
        BlockState thick = EarthBlocks.THICK_MUD.get().defaultBlockState();
        for (int dx = -MudSurge.PATCH_RADIUS; dx <= MudSurge.PATCH_RADIUS; dx++) {
            for (int dz = -MudSurge.PATCH_RADIUS; dz <= MudSurge.PATCH_RADIUS; dz++) {
                BlockPos p = centre.offset(dx, 0, dz);
                BlockState from = level.getBlockState(p);
                if (EarthStates.mireable(from) && s.convert(p, thick, Direction.UP) == EarthEditSession.Outcome.EDITED) {
                    was.put(p.immutable(), from);
                }
            }
        }
        if (was.isEmpty()) {
            s.close();
            return;
        }
        EarthScheduler.schedule(level, MudSurge.PATCH_TICKS, () -> {
            for (Map.Entry<BlockPos, BlockState> e : was.entrySet()) {
                if (level.getBlockState(e.getKey()).is(EarthBlocks.THICK_MUD.get())) {
                    s.convert(e.getKey(), e.getValue(), Direction.UP);
                }
            }
            s.close();
        });
    }

    // ---------------------------------------------------------------- the mesa

    /** The mud heaves up under the bender: a flat-topped two-block mesa, riders carried, then it slumps. */
    private static void mesa(String abilityId, String familyPath, ServerPlayer player, ServerLevel level, BlockPos pool) {
        int base = pool.getY() + 1;
        int cx = (int) Math.floor(player.getX());
        int cz = (int) Math.floor(player.getZ());
        for (int y = base; y <= base + 3; y++) {
            BlockPos p = new BlockPos(cx, y, cz);
            if (y >= base + 2 && !level.getBlockState(p).getCollisionShape(level, p).isEmpty()) return; // no headroom
        }
        Vec3 centre = new Vec3(cx + 0.5, base, cz + 0.5);
        AABB footprint = new AABB(centre.x - MudSurge.MESA_REACH, base - 1.5, centre.z - MudSurge.MESA_REACH,
                centre.x + MudSurge.MESA_REACH, base + 1.5, centre.z + MudSurge.MESA_REACH);
        List<LivingEntity> riders = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class, footprint,
                e -> e.isAlive() && !e.isSpectator()));
        if (!riders.contains(player) && player.isAlive() && footprint.intersects(player.getBoundingBox())) riders.add(player);
        Map<UUID, Double> from = new LinkedHashMap<>();
        for (LivingEntity r : riders) {
            from.put(r.getUUID(), Math.max(r.getY(), base));
            if (!r.isNoGravity()) {
                r.setNoGravity(true);
                r.addTag(RIDER);
            }
        }
        BlockState mud = Blocks.MUD.defaultBlockState();
        List<EarthBlockConstruct> cubes = new ArrayList<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                EarthBlockConstruct cube = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                        new Vec3(cx + 0.5 + dx, base, cz + 0.5 + dz), (dx + dz & 1) == 0 ? mud : EarthBlocks.QUICKSAND.get().defaultBlockState(),
                        abilityId, LIFE);
                cube.phantom().rise(1, 0.0).delayRise(100000).drawScale(1.02f, 0.1f, 1.02f);
                cubes.add(cube);
            }
        }
        EarthSoundCues.play(level, centre, "mire", "release", 1.0f, 0.6f);
        EarthSoundCues.play(level, centre, "mire", "loop", 0.9f, 0.6f);
        riseStep(abilityId, familyPath, player, level, base, cx, cz, centre, riders, from, cubes, 1);
    }

    private static void riseStep(String abilityId, String familyPath, ServerPlayer player, ServerLevel level, int base,
                                 int cx, int cz, Vec3 centre, List<LivingEntity> riders, Map<UUID, Double> from,
                                 List<EarthBlockConstruct> cubes, int n) {
        EarthScheduler.schedule(level, 1, () -> {
            double h = MudSurge.mesaHeight(n);
            int k = 0;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    EarthBlockConstruct c = cubes.get(k++);
                    if (c.isRemoved()) continue;
                    c.drawScale(1.02f, (float) Math.max(0.1, h), 1.02f);
                    c.setPos(cx + 0.5 + dx, base + h / 2.0 - HALF_BOX, cz + 0.5 + dz);
                }
            }
            for (LivingEntity r : riders) {
                if (!r.isAlive()) continue;
                r.fallDistance = 0f;
                moveRider(r, r.getX(), from.get(r.getUUID()) + h, r.getZ());
                Vec3 m = r.getDeltaMovement();
                r.setDeltaMovement(m.x * 0.5, 0, m.z * 0.5);
                r.setOnGround(true);
                r.hurtMarked = true;
            }
            MireVfx.mesaHeave(level, centre, n);
            if (n < MudSurge.MESA_RISE_TICKS) {
                riseStep(abilityId, familyPath, player, level, base, cx, cz, centre, riders, from, cubes, n + 1);
                return;
            }
            set(abilityId, familyPath, player, level, base, cx, cz, centre, riders, cubes);
        });
    }

    private static void moveRider(LivingEntity r, double x, double y, double z) {
        if (r instanceof ServerPlayer sp && sp.connection != null) sp.connection.teleport(x, y, z, sp.getYRot(), sp.getXRot());
        else r.teleportTo(x, y, z);
        r.setPos(x, y, z);
    }

    /** The top of the rise: the mud sets as real blocks under the riders, who are given their weight back. */
    private static void set(String abilityId, String familyPath, ServerPlayer player, ServerLevel level, int base,
                            int cx, int cz, Vec3 centre, List<LivingEntity> riders, List<EarthBlockConstruct> cubes) {
        List<BlockPos> placed = new ArrayList<>();
        EarthEditSession s = EarthWorldEdit.begin(level, player, abilityId, 40);
        BlockState mud = Blocks.MUD.defaultBlockState();
        for (int layer = 0; layer < 2; layer++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = new BlockPos(cx + dx, base + layer, cz + dz);
                    if (s.isPlaceable(p) && s.place(p, mud, Direction.UP) == EarthEditSession.Outcome.EDITED) placed.add(p);
                }
            }
        }
        for (EarthBlockConstruct c : cubes) if (!c.isRemoved()) c.discard();
        for (LivingEntity r : riders) {
            if (r.getTags().contains(RIDER)) {
                r.removeTag(RIDER);
                r.setNoGravity(false);
            }
            r.fallDistance = 0f;
        }
        EarthSoundCues.play(level, centre, "mire", "impact", 0.9f, 0.6f);
        EarthScheduler.schedule(level, MudSurge.MESA_HOLD_TICKS, () -> {
            for (BlockPos p : placed) {
                if (!level.getBlockState(p).is(Blocks.MUD)) continue;
                // the mesa's own blocks go back whether or not the cell counts as bendable ground
                if (s.remove(p, Direction.UP) != EarthEditSession.Outcome.EDITED && level.getBlockState(p).is(Blocks.MUD)) {
                    level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                }
            }
            s.close();
            MireVfx.mesaSlump(level, centre);
            EarthSoundCues.play(level, centre, "mire", "impact", 0.8f, 0.5f);
        });
    }
}
