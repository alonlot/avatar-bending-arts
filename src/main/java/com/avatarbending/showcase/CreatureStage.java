package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.creatures.FlyingBisonEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import com.avatarbending.entity.creatures.WingedLemurEntity;
import com.avatarbending.registry.CreatureEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Server half of a creature take (creatures lane; dev tooling like the rest of the recorder).
 * Spawns the take's creature on the freshly reset arena, puts the recorder's player where the take
 * needs it (a spectator off to the side, or the rider), and then directs the creature tick by tick
 * through a small scripted performance (walk a line, fly a circuit, slam its tail) so every take
 * shows the same thing every run.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class CreatureStage {
    /** One running performance: called once per server tick with the tick since staging. */
    private interface Performance {
        void tick(int t);
    }

    private static final List<Running> RUNNING = new ArrayList<>();

    private record Running(Mob subject, Performance perf, int[] clock) {}

    private CreatureStage() {}

    /** Stages {@code take} on the reset arena whose floor is at {@code y0}; returns the subject's spot. */
    public static ShowcaseStage.Placement stage(ServerPlayer player, ShowcaseRoster.Take take, int y0) {
        RUNNING.clear();
        // creatures from earlier takes that wandered or flew off the arena (they persist in the save)
        for (net.minecraft.world.entity.Entity old : player.serverLevel().getEntities((net.minecraft.world.entity.Entity) null,
                player.getBoundingBox().inflate(256, 128, 256),
                e -> e.getType().getDescriptionId().startsWith("entity.avatarbending.") && e instanceof Mob)) {
            old.discard();
        }
        // an earlier eel hound take's pool reaches one block below what the arena reset restores
        net.minecraft.core.BlockPos.MutableBlockPos q = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int dx = -8; dx <= 8; dx++) for (int dz = -13; dz <= 17; dz++) {
            player.serverLevel().setBlock(q.set(ShowcaseStage.CASTER_X + dx, y0 - 2, ShowcaseStage.CASTER_Z + dz),
                    net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(), 2);
            // (an early version of the pool dug through the bedrock; restore it)
            player.serverLevel().setBlock(q.set(ShowcaseStage.CASTER_X + dx, y0 - 3, ShowcaseStage.CASTER_Z + dz),
                    net.minecraft.world.level.block.Blocks.BEDROCK.defaultBlockState(), 2);
        }
        // an earlier polar bear dog take's snow strip reaches past the arena: back to grass (inside the arena the reset restores the floor)
        for (int dx = -5; dx <= 5; dx++) for (int dz = -30; dz <= 60; dz++) {
            q.set(ShowcaseStage.CASTER_X + dx, y0, dz);
            if (player.serverLevel().getBlockState(q).is(net.minecraft.world.level.block.Blocks.SNOW_BLOCK)) {
                player.serverLevel().setBlock(q, net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            }
        }
        CreatureTakes.Spec spec = CreatureTakes.spec(take).orElseThrow(
                () -> new IllegalArgumentException("no creature take " + take.profile()));
        ServerLevel level = player.serverLevel();
        double x = ShowcaseStage.CASTER_X + 0.5, y = y0 + 1, z = ShowcaseStage.CASTER_Z + 0.5;

        player.stopRiding();
        player.removeAllEffects();
        player.getInventory().clearContent();
        player.setHealth(player.getMaxHealth());
        player.setGameMode(spec.ridden() ? GameType.CREATIVE : GameType.SPECTATOR);
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        player.teleportTo(level, x, y, z - (spec.ridden() ? 0 : 3), 0f, 0f);
        player.setYHeadRot(0f);
        player.setDeltaMovement(Vec3.ZERO);

        Mob subject = switch (spec.species()) {
            case "flying_bison" -> bison(level, player, spec, x, y, z);
            case "ostrich_horse" -> mount(level, player, spec, CreatureEntities.OSTRICH_HORSE.get(), x, y, z);
            case "polar_bear_dog" -> mount(level, player, spec, CreatureEntities.POLAR_BEAR_DOG.get(), x, y, z);
            case "komodo_rhino" -> mount(level, player, spec, CreatureEntities.KOMODO_RHINO.get(), x, y, z);
            case "eel_hound" -> eelHound(level, player, spec, x, y, z);
            case "turtle_duck" -> turtleDuck(level, spec, x, y, z);
            case "koi" -> koi(level, x, y, z);
            case "spirit_koi" -> spiritKoi(level, x, y, z);
            case "winged_lemur" -> lemur(level, player, spec, x, y, z);
            case "armadillo_lion" -> armadilloLion(level, spec, x, y, z);
            case "hog_monkey" -> hogMonkey(level, spec, x, y, z);
            case "cat_owl" -> catOwl(level, spec, x, y, z);
            case "lion_turtle" -> lionTurtle(level, x, y, z);
            case "badgermole" -> badgermole(level, spec, x, y, z);
            default -> throw new IllegalArgumentException("no staging for " + spec.species());
        };
        AvatarBending.LOGGER.info("Showcase staged creature take {} ({}) at {},{},{}", take.label(),
                subject.getType().getDescriptionId(), x, y, z);
        double lift = spec.species().equals("cat_owl") ? OWL_POST_HEIGHT : 0;
        return new ShowcaseStage.Placement(x, y + lift, z, 0f, 0f);
    }

    /** Half the size of the sea the Lion Turtle stands in: out past the camera, round the whole creature. */
    private static final int OCEAN_X0 = -150, OCEAN_X1 = 150, OCEAN_Z0 = -165, OCEAN_Z1 = 150;

    /**
     * The Lion Turtle standing in open sea, facing the camera's side (its own entity type, not a creature
     * species). The arena's pillars and walls are taken down and the floor becomes water three blocks deep, so
     * nothing stands between the camera and the creature; it is placed with its feet on the sea bed.
     */
    private static com.avatarbending.avatar.LionTurtleEntity lionTurtle(ServerLevel level, double x, double y, double z) {
        int y0 = (int) Math.floor(y) - 1;
        net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos();
        net.minecraft.world.level.block.state.BlockState air = Blocks.AIR.defaultBlockState();
        net.minecraft.world.level.block.state.BlockState water = Blocks.WATER.defaultBlockState();
        for (int bx = ShowcaseStage.CASTER_X - 16; bx <= ShowcaseStage.CASTER_X + 16; bx++) {
            for (int bz = ShowcaseStage.CASTER_Z - 10; bz <= ShowcaseStage.CASTER_Z + 24; bz++) {
                for (int dy = 1; dy <= 8; dy++) level.setBlock(p.set(bx, y0 + dy, bz), air, 2 | 16); // the arena's landmarks
            }
        }
        for (int bx = OCEAN_X0; bx <= OCEAN_X1; bx++) {
            for (int bz = OCEAN_Z0; bz <= OCEAN_Z1; bz++) {
                for (int dy = -2; dy <= 0; dy++) level.setBlock(p.set(bx, y0 + dy, bz), water, 2 | 16);
            }
        }
        var t = spawn(level, com.avatarbending.registry.AvatarItems.LION_TURTLE.get(), x, y - com.avatarbending.avatar.LionTurtleEntity.SUBMERGED, z - 4, 0f);
        t.setSilent(true);
        scaleReferences(level, y0, x, y, z);
        return t;
    }

    /**
     * Things of a known size near the head, in front of the camera: a pier with a villager on it and a
     * rowing boat with another, so the head can be read against a person (1.9 blocks tall).
     */
    private static void scaleReferences(ServerLevel level, int y0, double x, double y, double z) {
        net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos();
        int px = (int) Math.floor(x) - 62, pz = (int) Math.floor(z) + 66;
        for (int dx = 0; dx < 3; dx++) for (int dz = 0; dz < 8; dz++) {
            level.setBlock(p.set(px + dx, y0 + 1, pz + dz), Blocks.SPRUCE_PLANKS.defaultBlockState(), 2 | 16);
        }
        for (int dz : new int[]{0, 7}) for (int dx : new int[]{0, 2}) {
            level.setBlock(p.set(px + dx, y0 + 2, pz + dz), Blocks.SPRUCE_FENCE.defaultBlockState(), 2 | 16);
            level.setBlock(p.set(px + dx, y0, pz + dz), Blocks.SPRUCE_LOG.defaultBlockState(), 2 | 16);
        }
        var onPier = spawn(level, net.minecraft.world.entity.EntityType.VILLAGER, px + 1.5, y0 + 2, pz + 3.5, 150f);
        onPier.setNoAi(true);
        onPier.setSilent(true);
        var boat = new net.minecraft.world.entity.vehicle.Boat(level, px + 5.5, y, pz + 4.5);
        boat.setVariant(net.minecraft.world.entity.vehicle.Boat.Type.OAK);
        boat.setYRot(70f);
        level.addFreshEntity(boat);
        var rower = spawn(level, net.minecraft.world.entity.EntityType.VILLAGER, px + 5.5, y, pz + 4.5, 70f);
        rower.setNoAi(true);
        rower.setSilent(true);
        rower.startRiding(boat, true);
    }

    /** Puts the grass and dirt back where a Lion Turtle take made sea (the arena reset only restores the arena). */
    public static void restoreOcean(ServerLevel level, int y0) {
        net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos();
        if (!level.getBlockState(p.set(OCEAN_X1 - 2, y0, OCEAN_Z1 - 2)).is(Blocks.WATER)) return;
        for (int bx = OCEAN_X0; bx <= OCEAN_X1; bx++) {
            for (int bz = OCEAN_Z0; bz <= OCEAN_Z1; bz++) {
                level.setBlock(p.set(bx, y0, bz), Blocks.GRASS_BLOCK.defaultBlockState(), 2 | 16);
                level.setBlock(p.set(bx, y0 - 1, bz), Blocks.DIRT.defaultBlockState(), 2 | 16);
                level.setBlock(p.set(bx, y0 - 2, bz), Blocks.DIRT.defaultBlockState(), 2 | 16);
            }
        }
    }

    private static <T extends Mob> T spawn(ServerLevel level, EntityType<T> type, double x, double y, double z, float yaw) {
        T mob = type.create(level);
        if (mob == null) throw new IllegalStateException("could not create " + type);
        mob.moveTo(x, y, z, yaw, 0f);
        mob.setYHeadRot(yaw);
        mob.setYBodyRot(yaw);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.COMMAND, null, null);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
        return mob;
    }

    private static void run(Mob subject, Performance perf) {
        RUNNING.add(new Running(subject, perf, new int[1]));
    }

    // ------------------------------------------------------------------ flying bison

    private static FlyingBisonEntity bison(ServerLevel level, ServerPlayer player, CreatureTakes.Spec spec,
                                           double x, double y, double z) {
        FlyingBisonEntity b = spawn(level, CreatureEntities.FLYING_BISON.get(), x, y, z, 0f);
        b.setAge(0);
        b.goalSelector.removeAllGoals(g -> true);
        switch (spec.action()) {
            case "idle" -> run(b, t -> {
                if (t == 45) level.broadcastEntityEvent(b, FlyingBisonEntity.EVENT_GROAN);
                if (t == 100) level.broadcastEntityEvent(b, FlyingBisonEntity.EVENT_GRAZE);
            });
            case "calf" -> {
                b.setAge(FlyingBisonEntity.CALF_AGE);
                // the calf stands at the stage spot facing the camera a little off-axis (front 3/4); the mother
                // stays well behind it, to the side, partly in frame for scale
                b.moveTo(x, y, z, 14f, 0f);
                b.setYHeadRot(14f);
                b.setYBodyRot(14f);
                FlyingBisonEntity mother = spawn(level, CreatureEntities.FLYING_BISON.get(), x - 5.0, y, z - 9.0, 270f);
                mother.setAge(0);
                mother.goalSelector.removeAllGoals(g -> true);
                run(b, t -> {
                    if (t == 30) level.broadcastEntityEvent(b, FlyingBisonEntity.EVENT_GROAN);
                    if (t < 58) {
                        // hold the pose and the stance: no wandering before the walk
                        b.setYRot(14f);
                        b.setYBodyRot(14f);
                    } else if (t < 150) {
                        // turn slowly and walk a few blocks across the camera's view (about two blocks), then stop
                        b.getMoveControl().setWantedPosition(x + 1.8, y, z, 0.9);
                    }
                });
            }
            case "move" -> {
                b.moveTo(x, y, z - 8, 0f, 0f);
                run(b, t -> {
                    if (t > 10) b.getMoveControl().setWantedPosition(x, y, z + 12, 1.0);
                });
            }
            case "fly" -> {
                // sky flight: the take starts 22 blocks above the arena floor and stays there
                double cx = x - 2, cz = z + 6, r = 11, alt = y + 22;
                b.moveTo(cx, alt, cz - r, 90f, 0f);
                b.setYBodyRot(90f);
                b.setYHeadRot(90f);
                run(b, t -> {
                    if (t == 1) b.setFlying(true);
                    if (t >= 1) {
                        double a = t * 0.022;
                        b.flyToward(new Vec3(cx + Math.sin(a) * r, alt + Math.sin(a * 3) * 1.2, cz - Math.cos(a) * r), 0.55);
                    }
                });
            }
            case "attack" -> {
                // the target stands behind the bison, about four blocks past the tail tip: the slam is the answer
                net.minecraft.world.entity.monster.Husk target = spawn(level, EntityType.HUSK, x, y, z - 7.5, 0f);
                target.setNoAi(true);
                target.setSilent(true);
                target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(60.0);
                target.setHealth(60f);
                run(b, t -> {
                    if (t == 34) level.broadcastEntityEvent(b, FlyingBisonEntity.EVENT_TAIL_SLAM);
                    if (t == 46) { // the windup of the real defend-owner goal is 12 ticks
                        target.setNoAi(false);
                        target.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
                        b.tailSlam(target);
                    }
                });
            }
            case "ride" -> {
                b.tame(player);
                b.setSaddled(true);
                player.startRiding(b, true);
                run(b, t -> { });
            }
            default -> throw new IllegalArgumentException("no bison action " + spec.action());
        }
        return b;
    }

    // ------------------------------------------------------------------ the nation mounts

    /** The arena's landmark pillars and low back wall out of a travelling take's way and background. */
    private static void openArena(ServerLevel level, int floorY) {
        net.minecraft.core.BlockPos.MutableBlockPos q = new net.minecraft.core.BlockPos.MutableBlockPos();
        int[][] pillars = {{5, 3}, {9, 6}, {-9, 14}};
        for (int[] p : pillars) for (int dy = 1; dy <= 6; dy++) {
            level.setBlock(q.set(ShowcaseStage.CASTER_X + p[0], floorY + dy, ShowcaseStage.CASTER_Z + p[1]), Blocks.AIR.defaultBlockState(), 2);
        }
        for (int x = -5; x <= 5; x++) for (int dy = 1; dy <= 3; dy++) {
            level.setBlock(q.set(ShowcaseStage.CASTER_X + x, floorY + dy, ShowcaseStage.CASTER_Z + 15), Blocks.AIR.defaultBlockState(), 2);
        }
    }

    /** A strip of snow blocks then packed ice, x -4..4, z -19..18, level with the arena floor. */
    private static void snowStrip(ServerLevel level, int floorY) {
        net.minecraft.core.BlockPos.MutableBlockPos q = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int dx = -5; dx <= 5; dx++) for (int z = -30; z <= 60; z++) {
            level.setBlock(q.set(ShowcaseStage.CASTER_X + dx, floorY, z),
                    Blocks.SNOW_BLOCK.defaultBlockState(), 2);
        }
    }

    private static <T extends com.avatarbending.entity.creatures.CreatureMount> T mount(ServerLevel level,
            ServerPlayer player, CreatureTakes.Spec spec, EntityType<T> type, double x, double y, double z) {
        int floorY = (int) Math.floor(y) - 1;
        if (!spec.action().equals("idle") && !spec.action().equals("ride")) openArena(level, floorY);
        if (spec.action().equals("swim")) pool(level, x, y, z);
        if (spec.action().equals("snow")) snowStrip(level, floorY);
        boolean runUp = spec.action().equals("jump") || spec.action().equals("snow") || spec.action().equals("swim");
        T m = spawn(level, type, x, y, runUp ? z - (spec.action().equals("swim") ? 9 : 8) : z, 0f);
        m.setAge(0);
        m.goalSelector.removeAllGoals(g -> true);
        m.targetSelector.removeAllGoals(g -> true);
        switch (spec.action()) {
            case "idle" -> run(m, t -> {
                if (t == 50) m.level().broadcastEntityEvent(m, com.avatarbending.entity.creatures.CreatureMount.EVENT_CALL);
                if (t == 100) m.level().broadcastEntityEvent(m, com.avatarbending.entity.creatures.CreatureMount.EVENT_ATTACK);
            });
            case "move" -> {
                m.moveTo(x, y, z - 7, 0f, 0f);
                run(m, t -> {
                    if (t > 10) m.getMoveControl().setWantedPosition(x, y, z + 8, 1.0);
                });
            }
            case "ride", "charge", "jump", "snow", "swim" -> {
                if (spec.action().equals("jump")) {
                    // a 3-block wall across the run, 5 blocks wide (x -2..2), one thick
                    net.minecraft.core.BlockPos.MutableBlockPos w = new net.minecraft.core.BlockPos.MutableBlockPos();
                    for (int dx = -2; dx <= 2; dx++) for (int dy = 1; dy <= 3; dy++) {
                        level.setBlock(w.set(ShowcaseStage.CASTER_X + dx, floorY + dy, ShowcaseStage.CASTER_Z + 8),
                                Blocks.STONE_BRICKS.defaultBlockState(), 2);
                    }
                }
                if (spec.action().equals("charge")) {
                    // open ground ahead: take the arena's low back wall out of the run
                    net.minecraft.core.BlockPos.MutableBlockPos q = new net.minecraft.core.BlockPos.MutableBlockPos();
                    for (int dx = -6; dx <= 6; dx++) for (int dy = 1; dy <= 4; dy++) for (int dz = 14; dz <= 16; dz++) {
                        level.setBlock(q.set(ShowcaseStage.CASTER_X + dx, (int) y - 1 + dy, ShowcaseStage.CASTER_Z + dz),
                                Blocks.AIR.defaultBlockState(), 2);
                    }
                }
                m.tameWithName(player);
                m.equipSaddle(null);
                player.startRiding(m, true);
                if (spec.action().equals("charge")) {
                    // open ground: the targets stand in the line of the run, well short of the arena's back wall
                    for (int i = 0; i < 3; i++) {
                        net.minecraft.world.entity.monster.Husk target = spawn(level, EntityType.HUSK, x + (i - 1) * 2.2, y, z + 17 + (i == 1 ? 0 : 1.5), 180f);
                        target.goalSelector.removeAllGoals(g -> true);
                        target.targetSelector.removeAllGoals(g -> true);
                        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(80.0);
                        target.setHealth(80f);
                        target.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
                        target.setSilent(true);
                    }
                }
                run(m, t -> { });
            }
            default -> throw new IllegalArgumentException("no mount action " + spec.action());
        }
        return m;
    }

    // ------------------------------------------------------------------ eel hound

    /** A pool in the arena floor: x -7..7, z -12..16 around the stage spot, three blocks deep, over the bedrock. */
    private static void pool(ServerLevel level, double x, double y, double z) {
        pool(level, x, y, z, -7, 7, -12, 16);
    }

    /**
     * The eel hound ride's own pool: 21 wide (x -10..10) and 44 long (z -18..25 around the stage spot, so about
     * z -24..19 in the world: it runs past the arena platform's back edge into the cleared margin).
     */
    private static final int[] RIDE_POOL = {-10, 10, -18, 25};

    private static void pool(ServerLevel level, double x, double y, double z, int dx0, int dx1, int dz0, int dz1) {
        int y0 = (int) Math.floor(y) - 1;
        net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int dx = dx0; dx <= dx1; dx++) for (int dz = dz0; dz <= dz1; dz++) {
            int bx = (int) Math.floor(x) + dx, bz = (int) Math.floor(z) + dz;
            boolean rim = dx == dx0 || dx == dx1 || dz == dz0 || dz == dz1;
            // the superflat world's bedrock is 3 blocks under the floor: never dig through it
            for (int dy = -2; dy <= 0; dy++) {
                level.setBlock(p.set(bx, y0 + dy, bz), rim ? net.minecraft.world.level.block.Blocks.PRISMARINE_BRICKS.defaultBlockState()
                        : net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(), 2);
            }
        }
    }

    private static com.avatarbending.entity.creatures.EelHoundEntity eelHound(ServerLevel level, ServerPlayer player,
            CreatureTakes.Spec spec, double x, double y, double z) {
        boolean ride = spec.action().equals("ride");
        if (ride) {
            pool(level, x, y, z, RIDE_POOL[0], RIDE_POOL[1], RIDE_POOL[2], RIDE_POOL[3]);
            // the arena's landmark pillars and back wall stand inside this pool: clear them
            openArena(level, (int) Math.floor(y) - 1);
        } else {
            pool(level, x, y, z);
        }
        // the ride starts at the pool's near end, off to one side: the one left turn then ends in mid-pool
        var h = spawn(level, CreatureEntities.EEL_HOUND.get(), ride ? x - 6 : x, y - 1.4, ride ? z - 16 : z, 0f);
        h.setAge(0);
        h.setInvulnerable(true); // spawn inside the pool wall (in-wall damage) flashed the hound red
        switch (spec.action()) {
            case "idle" -> {
                h.goalSelector.removeAllGoals(g -> true);
                h.moveTo(x + 9.5, y, z + 2, 270f, 0f); // resting on the floor beside the pool
                run(h, t -> {
                    if (t == 40) level.broadcastEntityEvent(h, com.avatarbending.entity.creatures.EelHoundEntity.EVENT_CALL);
                });
            }
            case "swim" -> {
                h.goalSelector.removeAllGoals(g -> true);
                run(h, t -> {
                    double a = t * 0.045;
                    h.getMoveControl().setWantedPosition(x + Math.sin(a) * 4.5, y - 1.8 + Math.sin(a * 2) * 0.5,
                            z + 2 - Math.cos(a) * 9, 1.6);
                });
            }
            case "ride" -> {
                h.goalSelector.removeAllGoals(g -> true);
                h.tame(player);
                h.setSaddled(true);
                player.teleportTo(level, h.getX(), y, h.getZ(), 0f, 0f);
                player.startRiding(h, true);
                run(h, t -> { });
            }
            default -> throw new IllegalArgumentException("no eel hound action " + spec.action());
        }
        return h;
    }

    // ------------------------------------------------------------------ pond fauna

    private static com.avatarbending.entity.creatures.TurtleDuckEntity turtleDuck(ServerLevel level, CreatureTakes.Spec spec,
                                                                                double x, double y, double z) {
        if (spec.action().equals("idle")) {
            var d = spawn(level, CreatureEntities.TURTLE_DUCK.get(), x, y, z, 30f);
            d.setAge(0);
            d.goalSelector.removeAllGoals(g -> true);
            run(d, t -> {
                if (t == 60) level.broadcastEntityEvent(d, com.avatarbending.entity.creatures.TurtleDuckEntity.EVENT_DABBLE);
            });
            return d;
        }
        pool(level, x, y, z);
        var mother = spawn(level, CreatureEntities.TURTLE_DUCK.get(), x, y - 0.2, z, 0f);
        mother.setAge(0);
        mother.goalSelector.removeAllGoals(g -> true);
        for (int i = 0; i < 3; i++) {
            var duckling = spawn(level, CreatureEntities.TURTLE_DUCK.get(), x + 0.6 * (i - 1), y - 0.2, z - 0.8, 0f);
            duckling.setAge(-24000);
            duckling.goalSelector.removeAllGoals(g -> true);
        }
        run(mother, t -> mother.getMoveControl().setWantedPosition(x + Math.sin(t * 0.03) * 2.5, y - 0.2,
                z + 2 - Math.cos(t * 0.03) * 2.5, 0.8));
        return mother;
    }

    /** The koi take's pond: one block of clear water over light sand, so the patterns read from straight above. */
    private static void shallowPond(ServerLevel level, double x, double y, double z) {
        int y0 = (int) Math.floor(y) - 1;
        int cx = (int) Math.floor(x), cz = (int) Math.floor(z);
        net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int dx = -8; dx <= 8; dx++) for (int dz = -8; dz <= 8; dz++) {
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d <= 4.6) {
                level.setBlock(p.set(cx + dx, y0, cz + dz), Blocks.WATER.defaultBlockState(), 2);
                level.setBlock(p.set(cx + dx, y0 - 1, cz + dz), Blocks.SAND.defaultBlockState(), 2);
                // lily pads float at the rim only, so the middle of the pond stays open
                if (d > 3.7 && (dx * 3 + dz * 5) % 4 == 0)
                    level.setBlock(p.set(cx + dx, y0 + 1, cz + dz), Blocks.LILY_PAD.defaultBlockState(), 2);
            } else if (d <= 6.5) {
                level.setBlock(p.set(cx + dx, y0, cz + dz), Blocks.SAND.defaultBlockState(), 2);
            }
        }
        clearWaterBiome(level, cx, cz);
    }

    /**
     * Water takes its colour from the biome it sits in; the stage's default biome paints it deep blue over the
     * fish and the sand. Staging the pond's chunks in the mod's pale-water pond biome and resending them to the viewer
     * leaves a pale, clear pond.
     */
    private static void clearWaterBiome(ServerLevel level, int cx, int cz) {
        var biome = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME)
                .getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME,
                        new net.minecraft.resources.ResourceLocation("avatarbending", "koi_pond")));
        java.util.Set<net.minecraft.world.level.ChunkPos> chunks = new java.util.HashSet<>();
        for (int dx = -9; dx <= 9; dx += 3) for (int dz = -9; dz <= 9; dz += 3)
            chunks.add(new net.minecraft.world.level.ChunkPos(net.minecraft.core.BlockPos.containing(cx + dx, 0, cz + dz)));
        for (var cp : chunks) {
            var chunk = level.getChunk(cp.x, cp.z);
            for (var section : chunk.getSections())
                for (int bx = 0; bx < 4; bx++) for (int by = 0; by < 4; by++) for (int bz = 0; bz < 4; bz++)
                    ((net.minecraft.world.level.chunk.PalettedContainer<net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>>) section.getBiomes()).getAndSetUnchecked(bx, by, bz, biome);
            chunk.setUnsaved(true);
            var packet = new net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket(chunk, level.getLightEngine(), null, null);
            for (var player : level.getChunkSource().chunkMap.getPlayers(cp, false)) player.connection.send(packet);
        }
    }

    private static com.avatarbending.entity.creatures.KoiEntity koi(ServerLevel level, double x, double y, double z) {
        shallowPond(level, x, y, z);
        com.avatarbending.entity.creatures.KoiEntity first = null;
        java.util.List<com.avatarbending.entity.creatures.KoiEntity> school = new ArrayList<>();
        var patterns = com.avatarbending.entity.creatures.KoiEntity.Pattern.values();
        for (int i = 0; i < patterns.length; i++) {
            var k = spawn(level, CreatureEntities.KOI.get(), x + 0.6 * i - 0.9, y - 0.22, z + (i % 2), 0f);
            k.setPattern(patterns[i]);
            k.setCirclingAnchor(net.minecraft.core.BlockPos.containing(x, y - 0.5, z + 1), 0.6 + 0.28 * i);
            school.add(k);
            if (first == null) first = k;
        }
        // they swim with their backs at the surface (half out of the water), so the water does not wash the patterns out
        run(first, t -> {
            for (var k : school) {
                k.setPos(k.getX(), y - 0.22, k.getZ());
                net.minecraft.world.phys.Vec3 v = k.getDeltaMovement();
                k.setDeltaMovement(v.x, 0, v.z);
            }
        });
        return first;
    }

    // ------------------------------------------------------------------ spirit koi (water lane's Tui and La)

    /** A round pond: a block of water over a light sand floor, a grass rim with a few flowers (like the Spirit Oasis). */
    private static void pond(ServerLevel level, double x, double y, double z) {
        int y0 = (int) Math.floor(y) - 1; // the arena floor block
        int cx = (int) Math.floor(x), cz = (int) Math.floor(z);
        net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos();
        net.minecraft.world.level.block.Block[] flowers = {Blocks.POPPY, Blocks.DANDELION, Blocks.AZURE_BLUET, Blocks.BLUE_ORCHID};
        for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d <= 3.5) {
                level.setBlock(p.set(cx + dx, y0, cz + dz), Blocks.WATER.defaultBlockState(), 2);
                level.setBlock(p.set(cx + dx, y0 - 1, cz + dz), Blocks.SAND.defaultBlockState(), 2);
            } else if (d <= 5.0) {
                level.setBlock(p.set(cx + dx, y0, cz + dz), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                int h = Math.floorMod(dx * 73 + dz * 151 + dx * dz * 7, 11);
                if (h < 4) level.setBlock(p.set(cx + dx, y0 + 1, cz + dz), flowers[h].defaultBlockState(), 2);
                else if (h == 4) level.setBlock(p.set(cx + dx, y0 + 1, cz + dz), Blocks.GRASS.defaultBlockState(), 2);
            }
        }
    }

    private static com.avatarbending.entity.water.SpiritKoi spiritKoi(ServerLevel level, double x, double y, double z) {
        pond(level, x, y, z);
        com.avatarbending.entity.water.SpiritKoi tui = null;
        for (int i = 0; i < 2; i++) {
            var k = spawn(level, com.avatarbending.registry.WaterWorldEntities.SPIRIT_KOI.get(), x, y - 0.55, z, 0f);
            k.setVariant(i == 0 ? com.avatarbending.entity.water.SpiritKoi.TUI : com.avatarbending.entity.water.SpiritKoi.LA);
            // one circle, opposite sides, the same direction: the pair chases its own tail like a yin-yang
            k.setCircle(1.7f, (float) (i * Math.PI));
            if (tui == null) tui = k;
        }
        run(tui, t -> { });
        return tui;
    }

    // ------------------------------------------------------------------ winged lemur

    private static WingedLemurEntity lemur(ServerLevel level, ServerPlayer player, CreatureTakes.Spec spec,
                                           double x, double y, double z) {
        WingedLemurEntity l = spawn(level, CreatureEntities.WINGED_LEMUR.get(), x, y, z, 0f);
        l.setAge(0);
        l.goalSelector.removeAllGoals(g -> true);
        switch (spec.action()) {
            case "idle" -> run(l, t -> {
                if (t == 95) level.broadcastEntityEvent(l, WingedLemurEntity.EVENT_EAT);
            });
            case "move", "glide" -> {
                // a ten-block pillar: the lemur leaps off the top and glides down across the arena (a longer,
                // higher glide, so the chase camera below it stays above the floor for most of the take)
                int bx = net.minecraft.util.Mth.floor(x), bz = net.minecraft.util.Mth.floor(z) - (spec.action().equals("glide") ? 10 : 5);
                int pillar = spec.action().equals("glide") ? 16 : 10;
                for (int i = 0; i < pillar; i++) {
                    level.setBlockAndUpdate(new net.minecraft.core.BlockPos(bx, (int) y + i, bz),
                            net.minecraft.world.level.block.Blocks.OAK_LOG.defaultBlockState());
                }
                l.moveTo(bx + 0.5, y + pillar, bz + 0.5, 0f, 0f);
                Vec3[] landed = {null};
                int leapAt = spec.action().equals("glide") ? 18 : 30;
                run(l, t -> {
                    if (t < leapAt) {
                        l.setYRot(0f);
                        l.setYBodyRot(0f);
                        l.setYHeadRot(0f);
                    }
                    if (t == leapAt) l.leap(new Vec3(0, 0, 1), 0.22);
                    if (t == 65) l.flap();
                    if (t == 72) l.flap();
                    if (l.onGround() && t > 50 && landed[0] == null) {
                        landed[0] = l.position();
                    }
                    if (landed[0] != null && t < 150) {
                        // a few hops on after landing, then it stops
                        l.getMoveControl().setWantedPosition(landed[0].x + 0.5, y, landed[0].z + 3.0, 1.0);
                    }
                });
            }
            case "fetch" -> {
                player.setGameMode(GameType.CREATIVE);
                player.teleportTo(level, x - 1.5, y, z - 1.0, 0f, 10f);
                l.tame(player);
                l.moveTo(x, y, z, 0f, 0f);
                net.minecraft.world.entity.item.ItemEntity apple = new net.minecraft.world.entity.item.ItemEntity(
                        level, x + 1.0, y, z + 5.0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE));
                apple.setDeltaMovement(Vec3.ZERO);
                level.addFreshEntity(apple);
                run(l, t -> {
                    if (t == 50) l.goalSelector.addGoal(3, newFetchGoal(l)); // after the recording starts
                    // the creative player would pick the fruit up at once: keep it on the floor for the camera
                    for (net.minecraft.world.entity.item.ItemEntity e : level.getEntitiesOfClass(
                            net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(12))) {
                        e.setPickUpDelay(40);
                    }
                });
            }
            case "shoulder" -> {
                player.setGameMode(GameType.CREATIVE);
                player.teleportTo(level, x, y, z, 0f, 0f);
                l.tame(player);
                l.moveTo(x + 1.0, y, z, 0f, 0f);
                run(l, t -> {
                    if (t >= 2 && t < 40 && !l.isRemoved() && player.onGround()) l.setEntityOnShoulder(player);
                });
            }
            default -> throw new IllegalArgumentException("no lemur action " + spec.action());
        }
        return l;
    }

    /** The lemur's real fetch goal, re-added after the stage clears its goals. */
    private static net.minecraft.world.entity.ai.goal.Goal newFetchGoal(WingedLemurEntity l) {
        return WingedLemurEntity.fetchGoal(l);
    }

    // ------------------------------------------------------------------ the earth lane's badgermole (ruling C-16)

    private static com.avatarbending.entity.earth.BadgermoleEntity badgermole(ServerLevel level,
            CreatureTakes.Spec spec, double x, double y, double z) {
        var mole = spawn(level, com.avatarbending.registry.EarthEntities.BADGERMOLE.get(), x, y, z, 0f);
        mole.goalSelector.removeAllGoals(g -> true);
        mole.targetSelector.removeAllGoals(g -> true);
        switch (spec.action()) {
            case "idle" -> run(mole, t -> { });
            case "calm" -> {
                // PacifiedUntil far in the future: the same state the music sets
                mole.pacify(level.getGameTime() + 1_000_000L);
                run(mole, t -> { });
            }
            case "attack" -> {
                // the badgermole does not dig on its own: its attack is the stamp, aimed at a target standing in front of it
                var husk = spawn(level, EntityType.HUSK, x, y, z + 3.4, 180f);
                husk.setNoAi(true);
                husk.setSilent(true);
                husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(80.0);
                husk.setHealth(80f);
                mole.setTarget(husk);
                run(mole, t -> {
                    if (t == 30 || t == 80) mole.doHurtTarget(husk);
                });
            }
            default -> throw new IllegalArgumentException("no badgermole action " + spec.action());
        }
        return mole;
    }

    // ------------------------------------------------------------------ wild creatures (spec 3.8, 3.11)

    private static com.avatarbending.entity.creatures.ArmadilloLionEntity armadilloLion(ServerLevel level,
            CreatureTakes.Spec spec, double x, double y, double z) {
        var lion = spawn(level, CreatureEntities.ARMADILLO_LION.get(), x, y, z, 0f);
        lion.goalSelector.removeAllGoals(g -> true);
        // the attack takes run across the open floor toward -X (the staged frame's right), clear of
        // the arena's pillars and back wall
        switch (spec.action()) {
            case "idle" -> run(lion, t -> { });
            case "roar_roll" -> {
                // a husk that stands its ground (it keeps its AI so the hit can knock it back)
                lion.moveTo(x, y, z + 2, 90f, 0f);
                lion.setYBodyRot(90f);
                lion.setYHeadRot(90f);
                var husk = spawn(level, EntityType.HUSK, x - 10, y, z + 2, 270f);
                husk.goalSelector.removeAllGoals(g -> true);
                husk.targetSelector.removeAllGoals(g -> true);
                husk.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
                husk.setSilent(true);
                run(lion, t -> {
                    if (t == 20) lion.hunt(husk);
                });
            }
            case "move" -> {
                // a walk that turns into the low stalk when it spots a sheep ahead, ending in a roar
                lion.moveTo(x + 8, y, z + 2, 90f, 0f);
                var sheep = spawn(level, EntityType.SHEEP, x - 17, y, z + 2, 270f);
                sheep.goalSelector.removeAllGoals(g -> true);
                sheep.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
                run(lion, t -> {
                    if (t > 10 && t < 55) lion.getMoveControl().setWantedPosition(x - 4, y, z + 2, 1.0);
                    if (t == 55) lion.hunt(sheep);
                });
            }
            default -> throw new IllegalArgumentException("no armadillo lion action " + spec.action());
        }
        return lion;
    }

    private static com.avatarbending.entity.creatures.HogMonkeyEntity hogMonkey(ServerLevel level,
            CreatureTakes.Spec spec, double x, double y, double z) {
        var m = spawn(level, CreatureEntities.HOG_MONKEY.get(), x, y, z, 0f);
        m.goalSelector.removeAllGoals(g -> true);
        switch (spec.action()) {
            case "idle" -> run(m, t -> { });
            case "move" -> {
                // across the frame toward -X in a walk with two bounding leaps
                m.moveTo(x + 4, y, z, 90f, 0f);
                run(m, t -> {
                    if (t > 5 && t < 100) m.getMoveControl().setWantedPosition(x - 5, y, z, 1.0);
                    if ((t == 28 || t == 62) && m.onGround()) m.leap();
                });
            }
            default -> throw new IllegalArgumentException("no hog monkey action " + spec.action());
        }
        return m;
    }

    /** Height of the owl's post (a log under leaves): the owl sits on top of it. */
    private static final int OWL_POST_HEIGHT = 2;

    private static BlockPos owlPost(ServerLevel level, double x, double y, double z) {
        BlockPos base = BlockPos.containing(x, y, z);
        level.setBlock(base, Blocks.SPRUCE_LOG.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(base.above(), Blocks.SPRUCE_LEAVES.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), Block.UPDATE_CLIENTS);
        return base.above();
    }

    private static com.avatarbending.entity.creatures.CatOwlEntity catOwl(ServerLevel level, CreatureTakes.Spec spec,
                                                                          double x, double y, double z) {
        BlockPos top = owlPost(level, x, y, z);
        double oy = top.getY() + 1.0;
        switch (spec.action()) {
            case "perch" -> {
                var owl = spawn(level, CreatureEntities.CAT_OWL.get(), x, oy, z, 20f);
                owl.goalSelector.removeAllGoals(g -> true);
                owl.stayAwake(1000);
                run(owl, t -> {
                    if (t == 70) owl.playAmbientSound();
                });
                return owl;
            }
            case "sleep" -> {
                var owl = spawn(level, CreatureEntities.CAT_OWL.get(), x, oy, z, 20f);
                owl.goalSelector.removeAllGoals(g -> true);
                run(owl, t -> { });
                return owl;
            }
            case "fly" -> {
                // startled by day (the owl's own day and night rules are untouched): awake and flying
                // in good light, so the wing pattern reads
                BlockPos other = owlPost(level, x, y, z + 8);
                var owl = spawn(level, CreatureEntities.CAT_OWL.get(), x, oy, z, 0f);
                owl.stayAwake(1000);
                owl.rest(40);
                run(owl, t -> {
                    if (t == 25) owl.sendTo(other);
                });
                return owl;
            }
            case "wings" -> {
                // held in flight in place close to the camera: beating, then gliding. Gravity is off and
                // the owl is put back every tick; a downward motion (alternating a hair so it is
                // re-sent each tick) makes the client play the glide.
                var owl = spawn(level, CreatureEntities.CAT_OWL.get(), x, oy + 1.4, z, 0f);
                owl.goalSelector.removeAllGoals(g -> true);
                owl.stayAwake(1000);
                owl.setNoGravity(true);
                final double hy = oy + 1.4;
                run(owl, t -> {
                    owl.setPos(x, hy, z);
                    if (t < 70) owl.setDeltaMovement(0, 0, 0);
                    else owl.setDeltaMovement(0, (t % 2 == 0) ? -0.30 : -0.31, 0);
                });
                return owl;
            }
            default -> throw new IllegalArgumentException("no cat owl action " + spec.action());
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || RUNNING.isEmpty()) return;
        for (Running r : List.copyOf(RUNNING)) {
            if (!r.subject().isAlive()) {
                RUNNING.remove(r);
                continue;
            }
            r.perf().tick(r.clock()[0]++);
        }
    }
}
