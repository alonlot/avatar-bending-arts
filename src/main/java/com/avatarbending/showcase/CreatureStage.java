package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.creatures.FlyingBisonEntity;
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
            case "winged_lemur" -> lemur(level, player, spec, x, y, z);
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
            case "move" -> {
                // a six-block pillar: the lemur leaps off the top and glides down across the arena
                int bx = net.minecraft.util.Mth.floor(x), bz = net.minecraft.util.Mth.floor(z) - 2;
                for (int i = 0; i < 6; i++) {
                    level.setBlockAndUpdate(new net.minecraft.core.BlockPos(bx, (int) y + i, bz),
                            net.minecraft.world.level.block.Blocks.OAK_LOG.defaultBlockState());
                }
                l.moveTo(bx + 0.5, y + 6, bz + 0.5, 0f, 0f);
                Vec3[] landed = {null};
                run(l, t -> {
                    if (t < 50) {
                        l.setYRot(0f);
                        l.setYBodyRot(0f);
                        l.setYHeadRot(0f);
                    }
                    if (t == 50) l.leap(new Vec3(0, 0, 1), 0.3);
                    if (t == 85) l.flap();
                    if (t == 92) l.flap();
                    if (l.onGround() && t > 60 && landed[0] == null) {
                        landed[0] = l.position();
                    }
                    if (landed[0] != null && t < 170) {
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
