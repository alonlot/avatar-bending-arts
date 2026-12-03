package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.avatar.AvatarState;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.npc.NpcAnimations;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.npc.NpcCaster;
import com.avatarbending.npc.NpcRank;
import com.avatarbending.npc.NpcRole;
import com.avatarbending.registry.NpcEntities;
import com.avatarbending.server.AbilityCaster;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.IntConsumer;

/**
 * Staged story scenes for the trailer ({@code scene:story_dawn}, {@code story_raid}, {@code story_defend_earth},
 * {@code story_defend_water}, {@code story_defend_air}, {@code story_avatar}): the Earth Kingdom walled town, with
 * existing NPCs and abilities only. The town is placed by {@link WaterScenes} (the template views' machinery); this
 * class supplies the actors and a script that runs on the capture clock (tick 0 = about the take's release).
 *
 * <p>Coordinates here are template coordinates (x east, y up, z south); the street is at y 0, so actors stand at
 * y 1. The market plaza (x 20-70, z 19-33) lies behind the north gate road (x 53-57) and in front of the
 * southern building row (z 34). Cameras live in {@code build_scripts/trailer/campaths_story.json}.
 */
final class StoryScenes {
    static final String TEMPLATE = "earth/walled_town";
    private static final int START = 16;
    /** Server-side state to put back: doFireTick before the raid scene switched it. */
    private static Boolean fireTickBefore;

    private StoryScenes() {}

    /** A scene's actors: called once the town stands; schedules its script on the capture clock. */
    interface Hook { void run(ServerLevel level, ServerPlayer player, BlockPos origin); }

    private static void story(String name, double[] caster, double[] eye, double[] look, double fov, int ticks, Hook hook) {
        WaterScenes.addStory(name, TEMPLATE, caster, 180f, eye, look, fov, 520, ticks, 12, hook);
    }

    static void register() {
        story("story_dawn", new double[]{45.5, 1, 31.5}, new double[]{36, 10.5, 27}, new double[]{52, 1.5, 25}, 56, 150, StoryScenes::dawn);
        story("story_raid", new double[]{45.5, 1, 31.5}, new double[]{54.5, 1.5, 32.5}, new double[]{52.5, 3.2, 20}, 66, 130, StoryScenes::raid);
        story("story_defend_earth", new double[]{45.5, 1, 31.5}, new double[]{55.5, 1.3, 32.8}, new double[]{53.5, 2.4, 22}, 58, 90, StoryScenes::defendEarth);
        story("story_defend_water", new double[]{45.5, 1, 31.5}, new double[]{57.5, 1.3, 32.5}, new double[]{53.5, 2.2, 23}, 58, 90, StoryScenes::defendWater);
        story("story_defend_air", new double[]{45.5, 1, 31.5}, new double[]{55.5, 1.3, 32.8}, new double[]{53.5, 2.4, 23}, 58, 90, StoryScenes::defendAir);
        story("story_avatar", new double[]{54.5, 1, 31.5}, new double[]{54.5, 1.7, 36}, new double[]{54.5, 1.7, 30}, 54, 190, StoryScenes::avatar);
    }

    /** Called when a scene is cleaned up: the rules the raid touched go back. */
    static void cleanup(ServerLevel level) {
        if (fireTickBefore != null) {
            level.getGameRules().getRule(GameRules.RULE_DOFIRETICK).set(fireTickBefore, level.getServer());
            fireTickBefore = null;
        }
    }

    // ------------------------------------------------------------------ helpers

    private static Vec3 at(BlockPos origin, double x, double y, double z) {
        return new Vec3(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
    }

    private static void sky(ServerLevel level, long dayTime) {
        level.setDayTime(dayTime);
        level.setWeatherParameters(1_000_000, 0, false, false);
    }

    /** The player stands aside, unseen (the camera is the eye); no bending. */
    private static void unseenPlayer(ServerPlayer player) {
        BenderData.of(player).ifPresent(d -> {
            BenderState s = d.state();
            s.forceElement(Element.NONE);
            s.restoreEquipped("");
        });
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20 * 120, 0, false, false));
        // invisible players still show their armour: take it off
        for (net.minecraft.world.entity.EquipmentSlot slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            if (slot.getType() == net.minecraft.world.entity.EquipmentSlot.Type.ARMOR) player.setItemSlot(slot, net.minecraft.world.item.ItemStack.EMPTY);
        }
        BenderCapability.sync(player);
    }

    private static NpcBenderEntity spawn(ServerLevel level, BlockPos origin, EntityType<NpcBenderEntity> type, double x, double z,
                                         float yaw, NpcRank rank, NpcRole role, int skin, String... abilityIds) {
        NpcBenderEntity npc = type.create(level);
        if (npc == null) throw new IllegalStateException("npc type");
        Vec3 p = at(origin, x, 1, z);
        npc.moveTo(p.x, p.y, p.z, yaw, 0f);
        npc.setYHeadRot(yaw);
        npc.setYBodyRot(yaw);
        npc.configure(rank, role);
        npc.setSkin(skin);
        npc.setPersistenceRequired();
        BenderState s = npc.state();
        if (abilityIds.length > 0) {
            s.setTier(MasteryTier.MASTER);
            for (String id : abilityIds) {
                Abilities.REGISTRY.get(id).ifPresentOrElse(
                        a -> s.learn(a.family(), npc.nation().element(), a.requiredTier()),
                        () -> AvatarBending.LOGGER.warn("[showcase] story: ability {} is not registered", id));
            }
        }
        // No wandering, no fighting on its own: the script decides everything.
        npc.goalSelector.removeAllGoals(g -> true);
        npc.targetSelector.removeAllGoals(g -> true);
        level.addFreshEntity(npc);
        return npc;
    }

    private static EntityType<NpcBenderEntity> fire() { return NpcEntities.FIRE_NATION_BENDER.get(); }
    private static EntityType<NpcBenderEntity> earth() { return NpcEntities.EARTH_KINGDOM_BENDER.get(); }
    private static EntityType<NpcBenderEntity> water() { return NpcEntities.WATER_TRIBE_BENDER.get(); }
    private static EntityType<NpcBenderEntity> air() { return NpcEntities.AIR_NOMAD_BENDER.get(); }

    private static void turn(NpcBenderEntity npc, float yaw) {
        npc.setYRot(yaw);
        npc.setYHeadRot(yaw);
        npc.setYBodyRot(yaw);
        npc.yRotO = yaw;
    }

    /** Points the NPC at a world point (yaw, pitch, head, body). */
    private static void aim(NpcBenderEntity npc, Vec3 target) {
        Vec3 d = target.subtract(npc.getEyePosition());
        double horiz = Math.sqrt(d.x * d.x + d.z * d.z);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        turn(npc, yaw);
        npc.setXRot((float) -Math.toDegrees(Math.atan2(d.y, horiz)));
    }

    /** The nation's long anticipation clip; the cast follows ~12 ticks later. */
    private static void windup(NpcBenderEntity npc) {
        NpcAnimations.send(npc, NpcAnimations.windupClip(npc.nation()));
    }

    private static void cast(NpcBenderEntity npc, String id, Vec3 target, float charge) {
        aim(npc, target);
        var result = NpcCaster.cast(npc, id, charge);
        AvatarBending.LOGGER.info("[showcase] story: {} {} -> fired {} {}", npc.nation(), id, result.fired(), result.refusal());
        Abilities.ANIMATIONS.clipFor(id, com.avatarbending.primitive.AnimationPhase.RELEASE)
                .ifPresent(clip -> NpcAnimations.send(npc, clip));
    }

    /** Runs {@code script(k)} every capture tick from the take's start (k = 0) for {@code length} ticks. */
    private static void script(int length, IntConsumer script) {
        WaterScenes.schedule(START, now -> {
            int k = (int) (WaterScenes.captureElapsed() - START);
            if (k < 0) return false;
            script.accept(k);
            return k >= length;
        });
    }

    private static void smoke(ServerLevel level, Vec3 p, ParticleOptions kind, int n, double spread, double rise) {
        level.sendParticles(kind, p.x, p.y, p.z, n, spread, 0.2, spread, rise);
    }

    /** Fire blocks on the exposed tops of the town within {@code radius} of (x, z), nearest first, {@code count} of them. */
    private static List<BlockPos> igniteSpots(ServerLevel level, BlockPos origin, double cx, double cz, double radius, int count,
                                              boolean woodOnly) {
        List<BlockPos> spots = new ArrayList<>();
        int x0 = origin.getX() + (int) (cx - radius), x1 = origin.getX() + (int) (cx + radius);
        int z0 = origin.getZ() + (int) (cz - radius), z1 = origin.getZ() + (int) (cz + radius);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                double dx = x - origin.getX() - cx, dz = z - origin.getZ() - cz;
                if (dx * dx + dz * dz > radius * radius) continue;
                for (int y = origin.getY() + 30; y > origin.getY(); y--) {
                    BlockPos p = new BlockPos(x, y, z);
                    BlockState s = level.getBlockState(p);
                    if (s.isAir()) continue;
                    if (s.isFaceSturdy(level, p, net.minecraft.core.Direction.UP) && level.getBlockState(p.above()).isAir()
                            && (!woodOnly || s.is(net.minecraft.tags.BlockTags.PLANKS) || s.is(net.minecraft.tags.BlockTags.LOGS))) {
                        spots.add(p.above());
                    }
                    break;
                }
            }
        }
        final double fx = origin.getX() + cx, fz = origin.getZ() + cz;
        spots.sort(Comparator.comparingDouble(p -> (p.getX() - fx) * (p.getX() - fx) + (p.getZ() - fz) * (p.getZ() - fz)));
        // spread them: every other cell, so it reads as patches of flame and not a carpet
        List<BlockPos> out = new ArrayList<>();
        for (int i = 0; i < spots.size() && out.size() < count; i += 2) out.add(spots.get(i));
        return out;
    }

    private static void fireAt(ServerLevel level, BlockPos p) {
        if (level.getBlockState(p).isAir()) level.setBlock(p, Blocks.FIRE.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    // ------------------------------------------------------------------ 1. dawn

    private static void dawn(ServerLevel level, ServerPlayer player, BlockPos origin) {
        sky(level, 23700);
        unseenPlayer(player);
        // Six townsfolk on their errands along the market street: {x0, z0, x1, z1, skin}.
        double[][] walks = {
                {47, 20, 47, 31, 0}, {50, 31, 50, 20, 1}, {54, 20, 54, 31, 0}, {57, 31, 57, 21, 1}, {53, 23, 58, 23, 0}, {56, 28, 50, 28, 1}};
        List<NpcBenderEntity> folk = new ArrayList<>();
        for (int i = 0; i < walks.length; i++) {
            double[] w = walks[i];
            float yaw = (float) Math.toDegrees(Math.atan2(-(w[2] - w[0]), w[3] - w[1]));
            NpcBenderEntity npc = spawn(level, origin, earth(), w[0], w[1], yaw, NpcRank.RECRUIT, NpcRole.CIVILIAN, (int) w[4]);
            folk.add(npc);
            Vec3 to = at(origin, w[2], 1, w[3]);
            npc.getNavigation().moveTo(to.x, to.y, to.z, 0.55);
        }
        script(150, k -> {
            // turn about at the far end of the walk
            if (k % 20 == 0) {
                for (int i = 0; i < folk.size(); i++) {
                    NpcBenderEntity n = folk.get(i);
                    double[] w = walks[i];
                    if (n.getNavigation().isDone()) {
                        boolean atEnd = n.distanceToSqr(at(origin, w[2], 1, w[3])) < 9;
                        Vec3 to = atEnd ? at(origin, w[0], 1, w[1]) : at(origin, w[2], 1, w[3]);
                        n.getNavigation().moveTo(to.x, to.y, to.z, 0.55);
                    }
                }
            }
            // chimney smoke over the roofs, a few columns
            if (k % 6 == 0) {
                for (double[] c : new double[][]{{40, 11, 27}, {44, 8, 38}, {62, 10, 40}, {58, 9, 50}}) {
                    smoke(level, at(origin, c[0], c[1], c[2]), ParticleTypes.CAMPFIRE_COSY_SMOKE, 0, 0.0, 0.05);
                }
            }
            return;
        });
    }

    // ------------------------------------------------------------------ 2. raid

    private static final double[] LINE_X = {47, 50, 53, 56, 58};

    private static void raid(ServerLevel level, ServerPlayer player, BlockPos origin) {
        sky(level, 23900);
        unseenPlayer(player);
        GameRules.BooleanValue fireTick = level.getGameRules().getRule(GameRules.RULE_DOFIRETICK);
        if (fireTickBefore == null) fireTickBefore = fireTick.get();
        fireTick.set(false, level.getServer()); // the flames the scene places stay where they are
        banners(level, origin, new double[]{46, 60}, new double[]{22, 25, 28});
        double zStart = 19.5, zStop = 25.5;
        List<NpcBenderEntity> line = new ArrayList<>();
        for (double x : LINE_X) {
            line.add(spawn(level, origin, fire(), x, zStart, 0f, NpcRank.SOLDIER, NpcRole.WARRIOR, 0,
                    "avatarbending:fire_stream", "avatarbending:fireball_barrage"));
        }
        List<BlockPos> blaze = new ArrayList<>();
        blaze.addAll(igniteSpots(level, origin, 63, 36, 6, 16, false));
        script(130, k -> {
            // march: a step every tick, 0.11 blocks (about 2.2 blocks a second), all in step
            if (k <= 52) {
                for (NpcBenderEntity n : line) {
                    double z = Math.min(zStop, zStart + k * 0.12);
                    n.setPos(n.getX(), n.getY(), origin.getZ() + z);
                    turn(n, 0f);
                }
            }
            // smoke rising behind the line, from the gate road
            if (k % 3 == 0) {
                smoke(level, at(origin, 55, 1.5, 15), ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, 0, 0.0, 0.08);
                smoke(level, at(origin, 52, 1.5, 17), ParticleTypes.LARGE_SMOKE, 2, 1.5, 0.02);
                smoke(level, at(origin, 58, 1.5, 17), ParticleTypes.LARGE_SMOKE, 2, 1.5, 0.02);
            }
            if (k == 54) for (NpcBenderEntity n : line) windup(n);
            if (k == 66) {
                for (int i = 0; i < line.size(); i++) {
                    NpcBenderEntity n = line.get(i);
                    Vec3 target = at(origin, 61 + i * 1.5, 7, 36);
                    cast(n, i % 2 == 0 ? "avatarbending:fire_stream" : "avatarbending:fireball_barrage", target, 0.8f);
                }
            }
            // the roofs catch: a few patches every tick from k = 104
            if (k >= 76 && k < 76 + blaze.size() * 2) {
                int i = (k - 76) * 1;
                if (i < blaze.size()) fireAt(level, blaze.get(i));
                if (i + 1 < blaze.size() && k % 2 == 0) fireAt(level, blaze.get(i + 1));
            }
            if (k >= 72 && k % 4 == 0) {
                for (BlockPos b : blaze) {
                    if (level.getBlockState(b).is(Blocks.FIRE)) smoke(level, Vec3.atCenterOf(b).add(0, 0.6, 0), ParticleTypes.LARGE_SMOKE, 1, 0.3, 0.05);
                }
            }
        });
    }

    /** Red banners on tall posts along both sides of the road (cloth faces the camera: south). */
    private static void banners(ServerLevel level, BlockPos origin, double[] xs, double[] zs) {
        BlockState post = Blocks.DARK_OAK_FENCE.defaultBlockState();
        BlockState banner = Blocks.RED_BANNER.defaultBlockState().setValue(BannerBlock.ROTATION, 0);
        for (double x : xs) {
            for (double z : zs) {
                BlockPos base = origin.offset((int) x, 1, (int) z);
                for (int y = 0; y < 3; y++) level.setBlock(base.above(y), post, Block.UPDATE_CLIENTS);
                level.setBlock(base.above(3), banner, Block.UPDATE_CLIENTS);
            }
        }
    }

    // ------------------------------------------------------------------ 3. defence

    /** Three fire soldiers at z = 21 facing south and the defender (placed by the caller) at z = 28 facing north. */
    private static List<NpcBenderEntity> soldiers(ServerLevel level, BlockPos origin, double z) {
        List<NpcBenderEntity> out = new ArrayList<>();
        for (double x : new double[]{50, 53, 56}) {
            out.add(spawn(level, origin, fire(), x, z, 0f, NpcRank.SOLDIER, NpcRole.WARRIOR, 0, "avatarbending:fire_stream"));
        }
        return out;
    }

    private static void volley(ServerLevel level, BlockPos origin, List<NpcBenderEntity> soldiers, int k, int at, Vec3 target) {
        if (k == at - 10) for (NpcBenderEntity n : soldiers) windup(n);
        if (k == at) for (NpcBenderEntity n : soldiers) cast(n, "avatarbending:fire_stream", target, 0.8f);
    }

    private static void defendEarth(ServerLevel level, ServerPlayer player, BlockPos origin) {
        sky(level, 200);
        unseenPlayer(player);
        List<NpcBenderEntity> soldiers = soldiers(level, origin, 20.5);
        NpcBenderEntity earth = spawn(level, origin, earth(), 53, 29.5, 180f, NpcRank.NAMED_MASTER, NpcRole.WARRIOR, 0,
                "avatarbending:earth_wall");
        Vec3 chest = at(origin, 53, 2, 29.5);
        script(100, k -> {
            volley(level, origin, soldiers, k, 14, chest);
            if (k == 4) windup(earth);
            if (k == 16) cast(earth, "avatarbending:earth_wall", at(origin, 53, 0.2, 25.5), 1.0f);
            if (k == 40) for (NpcBenderEntity n : soldiers) { windup(n); }
            if (k == 52) for (NpcBenderEntity n : soldiers) cast(n, "avatarbending:fire_stream", chest, 0.8f);
        });
    }

    private static void defendWater(ServerLevel level, ServerPlayer player, BlockPos origin) {
        sky(level, 200);
        unseenPlayer(player);
        // a small pool at the defender's side: the water the whip is drawn from
        for (int x = 55; x <= 56; x++) for (int z = 29; z <= 30; z++) {
            level.setBlock(origin.offset(x, 0, z), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        List<NpcBenderEntity> soldiers = soldiers(level, origin, 22.5);
        NpcBenderEntity water = spawn(level, origin, water(), 53, 28.5, 180f, NpcRank.NAMED_MASTER, NpcRole.WARRIOR, 0,
                "avatarbending:water_whip");
        Vec3 first = at(origin, 53, 2, 22.5);
        script(100, k -> {
            volley(level, origin, soldiers, k, 14, at(origin, 53, 2, 28.5));
            if (k == 2) windup(water);
            if (k == 32) cast(water, "avatarbending:water_whip", first, 0.8f);
        });
    }

    private static void defendAir(ServerLevel level, ServerPlayer player, BlockPos origin) {
        sky(level, 200);
        unseenPlayer(player);
        List<NpcBenderEntity> soldiers = soldiers(level, origin, 22.5);
        NpcBenderEntity air = spawn(level, origin, air(), 53, 28.5, 180f, NpcRank.NAMED_MASTER, NpcRole.MONK, 0,
                "avatarbending:air_blast");
        Vec3 mid = at(origin, 53, 2, 22.5);
        script(100, k -> {
            volley(level, origin, soldiers, k, 14, at(origin, 53, 2, 28.5));
            if (k == 6) windup(air);
            if (k == 24) cast(air, "avatarbending:air_blast", mid, 1.0f);
        });
    }

    // ------------------------------------------------------------------ 4. the Avatar

    private static void avatar(ServerLevel level, ServerPlayer player, BlockPos origin) {
        sky(level, 400);
        ShowcaseStage.dressTrailerMonk(player);
        player.removeAllEffects();
        BenderData.of(player).ifPresent(d -> {
            BenderState s = d.state();
            s.forceElement(Element.FIRE);
            s.setTier(MasteryTier.MASTER);
            s.avatar().setAvatar(true);
            for (Element e : new Element[]{Element.AIR, Element.WATER, Element.EARTH}) {
                s.avatar().openElement(e);
                s.avatar().setExtraTier(e, MasteryTier.MASTER);
            }
            s.avatar().setStateTicks(0);
            s.avatar().setStateReadyAt(0);
            s.restoreLearned(Set.of());
            for (String id : new String[]{"avatarbending:air_blast", "avatarbending:fire_stream", "avatarbending:earth_wall"}) {
                Abilities.REGISTRY.get(id).ifPresent(a -> s.learn(a.family(), a.element(), MasteryTier.MASTER));
            }
            s.restoreEquipped("");
        });
        BenderCapability.sync(player);
        List<NpcBenderEntity> line = new ArrayList<>();
        for (double x : new double[]{47, 50, 53, 56, 58}) {
            line.add(spawn(level, origin, fire(), x, 19.5, 0f, NpcRank.SOLDIER, NpcRole.WARRIOR, 0,
                    "avatarbending:fire_stream", "avatarbending:fireball_barrage"));
        }
        Vec3 avatarChest = at(origin, 54.5, 2, 31.5);
        script(190, k -> {
            if (k == 2) for (NpcBenderEntity n : line) windup(n);
            if (k == 14) for (int i = 0; i < line.size(); i++) {
                cast(line.get(i), i % 2 == 0 ? "avatarbending:fire_stream" : "avatarbending:fireball_barrage", avatarChest, 0.8f);
            }
            if (k == 30) AvatarBending.LOGGER.info("[showcase] story_avatar: Avatar State -> {}", AvatarState.tryEnter(player, false));
            if (k == 62) {
                // the big move: the Avatar turns to the line and blasts the wind
                player.teleportTo(level, player.getX(), player.getY(), player.getZ(), 180f, -2f);
                player.setYHeadRot(180f);
                BenderState st = BenderData.of(player).map(BenderData::state).orElseThrow(IllegalStateException::new);
                st.equip(Abilities.REGISTRY.get("avatarbending:air_blast").map(Ability::family).orElse(""));
                var r = AbilityCaster.cast(player, st, "avatarbending:air_blast", 1.0f);
                AvatarBending.LOGGER.info("[showcase] story_avatar: air_blast -> {} {}", r.fired(), r.refusal());
            }
            if (k >= 68 && k % 4 == 0 && k < 100) {
                // the soldiers break and run for the gate
                for (NpcBenderEntity n : line) {
                    Vec3 to = at(origin, 55.5, 1, 12);
                    n.getNavigation().moveTo(to.x, to.y, to.z, 1.2);
                }
            }
        });
    }
}
