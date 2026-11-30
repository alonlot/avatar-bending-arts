package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.creatures.BadgermoleEntity;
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
            case "badgermole" -> badgermole(level, player, spec, x, y, z);
            default -> throw new IllegalArgumentException("no staging for " + spec.species());
        };
        AvatarBending.LOGGER.info("Showcase staged creature take {} ({}) at {},{},{}", take.label(),
                subject.getType().getDescriptionId(), x, y, z);
        return new ShowcaseStage.Placement(x, y, z, 0f, 0f);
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
                FlyingBisonEntity mother = spawn(level, CreatureEntities.FLYING_BISON.get(), x + 3.5, y, z + 7.5, 200f);
                mother.setAge(0);
                mother.goalSelector.removeAllGoals(g -> true);
                run(b, t -> {
                    if (t == 30) level.broadcastEntityEvent(b, FlyingBisonEntity.EVENT_GROAN);
                    if (t > 50 && t < 110) b.getMoveControl().setWantedPosition(x - 1.5, y, z + 3, 1.2);
                });
            }
            case "move" -> {
                b.moveTo(x, y, z - 8, 0f, 0f);
                run(b, t -> {
                    if (t > 10) b.getMoveControl().setWantedPosition(x, y, z + 12, 1.0);
                });
            }
            case "fly" -> run(b, t -> {
                if (t == 15) b.setFlying(true);
                if (t >= 15 && t < 250) {
                    double a = (t - 15) * 0.022;
                    double cx = x - 2, cz = z + 6, r = 11;
                    double ty = y + Math.min(9, (t - 15) * 0.08);
                    b.flyToward(new Vec3(cx + Math.sin(a) * r, ty, cz - Math.cos(a) * r), 0.55);
                } else if (t >= 250) {
                    b.flyToward(new Vec3(b.getX() + b.getDeltaMovement().x * 6, b.groundY() - 0.5,
                            b.getZ() + b.getDeltaMovement().z * 6), 0.3);
                    if (b.onGround() && b.isFlying()) b.setFlying(false);
                }
            });
            case "attack" -> {
                Zombie zombie = spawn(level, EntityType.ZOMBIE, x - 3.5, y, z + 4.5, 140f);
                zombie.setNoAi(true);
                zombie.setSilent(true);
                run(b, t -> {
                    b.getLookControl().setLookAt(zombie, 30f, 30f);
                    if (t == 20) level.broadcastEntityEvent(b, FlyingBisonEntity.EVENT_TAIL_SLAM);
                    if (t == 32) {
                        zombie.setNoAi(false);
                        zombie.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
                        b.tailSlam(zombie);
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

    // ------------------------------------------------------------------ badgermole

    private static BadgermoleEntity badgermole(ServerLevel level, ServerPlayer player, CreatureTakes.Spec spec,
                                               double x, double y, double z) {
        BadgermoleEntity b = spawn(level, CreatureEntities.BADGERMOLE.get(), x, y, z, 0f);
        b.goalSelector.removeAllGoals(g -> true);
        switch (spec.action()) {
            case "idle" -> run(b, t -> { });
            case "move" -> {
                b.moveTo(x, y, z - 7, 0f, 0f);
                run(b, t -> {
                    if (t > 10) b.getMoveControl().setWantedPosition(x, y, z + 5, 1.0);
                });
            }
            case "dig" -> {
                // a stone wall across its path (one ore inside, which must stay standing)
                BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
                int bx = (int) Math.floor(x), by = (int) Math.floor(y), bz = (int) Math.floor(z);
                for (int dx = -3; dx <= 3; dx++) {
                    for (int dy = 0; dy < 4; dy++) {
                        for (int dz = 4; dz <= 9; dz++) {
                            level.setBlock(p.set(bx + dx, by + dy, bz + dz), (dy == 3 ? Blocks.COBBLESTONE
                                    : dz % 4 == 0 ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState(), Block.UPDATE_CLIENTS);
                        }
                    }
                }
                level.setBlock(p.set(bx - 1, by + 2, bz + 6), Blocks.IRON_ORE.defaultBlockState(), Block.UPDATE_CLIENTS);
                b.tame(player);
                b.setSaddled(true);
                player.startRiding(b, true);
                run(b, t -> { });
            }
            case "warn" -> {
                Villager walker = spawn(level, EntityType.VILLAGER, x - 1.5, y, z + 11, 180f);
                run(b, t -> {
                    if (t % 10 == 0 && t < 100) {
                        walker.getBrain().setMemory(MemoryModuleType.WALK_TARGET,
                                new WalkTarget(new Vec3(x - 1.0, y, z + 3.2), 0.55f, 0));
                    }
                    if (t > 20) b.getLookControl().setLookAt(walker, 30f, 30f);
                    if (t == 45 || t == 100) b.warn(walker);
                });
            }
            case "tranquil" -> run(b, t -> {
                if (t == 25) {
                    BlockPos jb = BlockPos.containing(x + 2.5, y, z + 3.0);
                    level.setBlock(jb, Blocks.JUKEBOX.defaultBlockState(), Block.UPDATE_ALL);
                    if (level.getBlockEntity(jb) instanceof JukeboxBlockEntity box) {
                        box.setItem(0, new ItemStack(Items.MUSIC_DISC_CAT));
                    }
                }
            });
            default -> throw new IllegalArgumentException("no badgermole action " + spec.action());
        }
        return b;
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
