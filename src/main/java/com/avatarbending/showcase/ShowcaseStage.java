package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.ability.earth.EarthWallRockShield;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.world.earth.EarthScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Set;

/**
 * Server half of the ability recorder (dev tooling): resets the fixed showcase arena and the
 * caster before every take. Never casts anything: the performance itself comes from the client's
 * real input path ({@code ShowcaseDirector}).
 *
 * <p>Stage: a 40 x 40 smooth-stone platform centred on the world origin, flush with the flat
 * world's natural surface, with everything above it cleared (which reverts every world edit of the
 * previous take), a distance scale inlaid in the floor along the line of fire, a few landmark
 * pillars, noon, clear weather, no daylight/weather cycle, no mob spawning, no mob loot. Three armoured dummies
 * stand 7 to 10 blocks in front of the caster, mostly toward its left (away from the camera, so all
 * three stay in frame). The caster is awakened to the ability's element at
 * Master tier with only that family learned and equipped, in creative mode (free casting, no
 * cooldowns), facing the dummies.
 *
 * <p>Ruling R-REC-2: the dummies keep their AI (so knockback and gravity act on them, which a NoAI
 * mob ignores) but have zero movement speed and follow range, so they stand where they were put.
 */
public final class ShowcaseStage {
    /** Half-size of the platform (blocks): x and z in [-HALF, HALF). */
    public static final int HALF = 20;
    /** Extra cleared margin around the platform and clear height above the floor. */
    static final int MARGIN = 6;
    static final int CLEAR_HEIGHT = 34;

    /** Caster block (x, z) relative to the origin; the caster faces +Z (yaw 0). */
    public static final int CASTER_X = 0;
    public static final int CASTER_Z = -6;
    public static final float CASTER_PITCH = 3f;
    /** The note the earth-writing takes spell, and how far ahead the caster looks at the floor. */
    public static final String WRITING_TEXT = "EARTH";
    private static final double WRITING_AIM = 6.0;

    /** Dummies, relative to the caster block: (lateral x, forward z). +x is the caster's left. */
    private static final int[][] DUMMIES = {{0, 7}, {3, 9}, {-1, 10}};
    /** Fire Stream track: the first dummy 27 degrees to the caster's left (inside the 30 degree lock cone), the others outside it. */
    private static final int[][] TRACK_ASIDE_DUMMIES = {{5, 10}, {10, 12}, {-9, 9}};
    /** Combustion dummies: the first stands 15 blocks ahead; the others well to the sides and behind it, out of the blast. */
    private static final int[][] COMBUSTION_DUMMIES = {{0, 15}, {9, 18}, {-9, 18}};
    /** Open-lane dummies: well off to the caster's left (+X), clear of a long flight or walk straight ahead. */
    /** The flying island take: five guards standing together on the patch the plate is cut under. */
    private static final int[][] ISLAND_GUARDS = {{0, 7}, {-1, 7}, {1, 7}, {0, 8}, {1, 6}};
    private static final int[][] OPEN_LANE_DUMMIES = {{7, 12}, {9, 15}, {6, 17}};
    /** Air takes with a staged subject on the lane (levitation, stance, thrown volley): the dummies stand far down it, off to the left, out of the subject's line from the camera. */
    private static final int[][] CLEAR_LANE_DUMMIES = {{3, 16}, {6, 18}, {0, 18}};

    /** Height of the {@link ShowcaseRoster#PROFILE_LEDGE} ledge the caster stands on (air lane). */
    public static final int LEDGE_HEIGHT = 4;

    private static int floorY = Integer.MIN_VALUE;

    private ShowcaseStage() {}

    /** Where a staged caster stands, for the client's camera. */
    public record Placement(double x, double y, double z, float yaw, float pitch) {}

    /** The arena's floor block y: the flat world's natural surface, probed once well outside the arena. */
    public static int floorY(ServerLevel level) {
        if (floorY == Integer.MIN_VALUE) {
            int probe = level.getHeight(Heightmap.Types.WORLD_SURFACE, -HALF - 48, -HALF - 48);
            floorY = probe - 1;
        }
        return floorY;
    }

    /** True when the arena may be built here: a superflat overworld (it clears a 52 x 52 x 34 box). */
    public static boolean allowedIn(ServerLevel level) {
        return level.isFlat() && level.dimension() == ServerLevel.OVERWORLD;
    }

    /**
     * Resets the arena and stages {@code player} for {@code take}.
     *
     * @return where the caster stands
     */
    public static Placement stage(ServerPlayer player, ShowcaseRoster.Take take) {
        ServerLevel level = player.serverLevel();
        int y0 = floorY(level);
        ShowcaseMobilityStage.resetCaster(player); // air mobility: no ride or hover carried into the next take
        NpcScenes.cleanup(level); // the air fight's darkened floor goes back before anything else is staged
        environment(level);
        if (TrailerSets.enabled(take)) TrailerSets.environment(level, take); // trailer element set: its own light and weather
        lavaWorldRules(level, take);
        if (take.abilityId().endsWith("water_rings_suspend_rain")
                || WaterSourceDrawStaging.mode() == WaterSourceDrawStaging.Mode.RAIN) rain(level); // the cast is refused without rain; source-draw rain take
        clearEntities(level, y0);
        CreatureStage.restoreOcean(level, y0); // a Lion Turtle take's sea
        if (TrailerSets.enabled(take)) TrailerSets.build(level, y0, take.element()); // trailer element set (env SET=element)
        else buildArena(level, y0, !ShowcaseRoster.PROFILE_OPEN_LANE.equals(take.profile())
                && !ShowcaseRoster.PROFILE_SAND_RUN.equals(take.profile()));
        // Creature takes (creatures lane): no dummies, the creature is the subject.
        if (CreatureTakes.isCreatureTake(take)) return CreatureStage.stage(player, take, y0);
        // Air gear takes (append-only): no dummies, the gear is the subject.
        if (GearTakes.isGearTake(take)) return GearStage.stage(player, take, y0);
        if (ShowcaseRoster.PROFILE_WALL_AHEAD.equals(take.profile())
                || ShowcaseRoster.PROFILE_WALL_TOUCH.equals(take.profile())
                || ShowcaseRoster.PROFILE_WALL_SIDE.equals(take.profile())) wallAhead(level, y0);
        if (ShowcaseRoster.PROFILE_WALL_SHAFT.equals(take.profile())) wallShaft(level, y0);
        if (ShowcaseRoster.PROFILE_DRILL_WALL.equals(take.profile())) drillWall(level, y0);
        if (ShowcaseRoster.PROFILE_ICE_WALL.equals(take.profile())) iceWall(level, y0);
        if (ShowcaseRoster.PROFILE_IRON_TORCH.equals(take.profile())) ironPlate(level, y0);
        if (ShowcaseRoster.PROFILE_LEDGE.equals(take.profile())) ledge(level, y0); // air lane
        if (take.element() == Element.EARTH) earthGround(level, y0);
        if (ShowcaseRoster.PROFILE_EARTH_DEEP.equals(take.profile())) earthDeep(level, y0);
        boolean combustion = ShowcaseRoster.PROFILE_COMBUSTION_FAR.equals(take.profile())
                || ShowcaseRoster.PROFILE_COMBUSTION_MISFIRE.equals(take.profile());
        spawnDummies(level, y0, ShowcaseRoster.PROFILE_ISLAND.equals(take.profile()) ? ISLAND_GUARDS
                : ShowcaseRoster.PROFILE_OPEN_LANE.equals(take.profile())
                || ShowcaseRoster.PROFILE_SAND_RUN.equals(take.profile()) ? OPEN_LANE_DUMMIES
                : ShowcaseRoster.PROFILE_TRACK_ASIDE.equals(take.profile()) ? TRACK_ASIDE_DUMMIES
                : combustion ? COMBUSTION_DUMMIES
                : AirStaging.clearLane(take.profile()) ? CLEAR_LANE_DUMMIES : DUMMIES);
        if (take.family().equals("avatarbending:mire")) soilPatch(level, y0);
        if (ShowcaseRoster.PROFILE_MUD_SURGE.equals(take.profile())) mudPool(level, y0);
        if (take.abilityId().equals("avatarbending:mire_thick_mud")) thickMudWalker(level, y0);
        if (take.family().equals("avatarbending:sand_spout")) sandPatch(level, y0);
        if (ShowcaseRoster.PROFILE_SAND_RUN.equals(take.profile())) sandRun(level, y0);
        if (take.abilityId().equals("avatarbending:dust_cloud_summon_the_storm")) sandArena(level, y0); // the big sand storm
        if (ShowcaseRoster.PROFILE_GRAVEL_FLOOR.equals(take.profile())) gravelFloor(level, y0);
        if (take.family().equals("avatarbending:slab_shackles")) slabShacklesStage(player, level, y0, take);
        ShowcaseMobilityStage.apply(level, y0, take.profile()); // air mobility takes
        if (take.family().equals("avatarbending:earth_gauntlet")) earthGauntletStage(level, y0, take);
        if (ShowcaseRoster.PROFILE_WRITING_AHEAD.equals(take.profile())
                || ShowcaseRoster.PROFILE_WRITING_TOPDOWN.equals(take.profile())) writingFloor(level, y0);
        if (ShowcaseRoster.PROFILE_STOMP_NEAR.equals(take.profile()) || ShowcaseRoster.PROFILE_WAR_HAMMER.equals(take.profile())) {
            spawnStompNeighbours(level, y0);
        }
        Placement placement = earthStage(player, take, y0, caster(player, take, y0));
        if (take.abilityId().endsWith("earth_fists_earth_smash")) incomingRocks(level, y0);
        if (ShowcaseRoster.PROFILE_FISTS_KICK.equals(take.profile())) { // the kick: the look pitched down at the floor
            player.teleportTo(level, placement.x(), placement.y(), placement.z(), placement.yaw(), ShowcaseRoster.FISTS_KICK_PITCH);
            player.setYHeadRot(placement.yaw());
            placement = new Placement(placement.x(), placement.y(), placement.z(), placement.yaw(), ShowcaseRoster.FISTS_KICK_PITCH);
        }
        if (ShowcaseRoster.PROFILE_WRITING_AHEAD.equals(take.profile())
                || ShowcaseRoster.PROFILE_WRITING_TOPDOWN.equals(take.profile())) placement = writingNote(player, placement);
        if (ShowcaseRoster.PROFILE_JING_FULL.equals(take.profile()) || ShowcaseRoster.PROFILE_ISLAND.equals(take.profile())
                || ShowcaseRoster.PROFILE_MUD_SURGE.equals(take.profile())) { // neutral jing at full: the Jing-full release
            com.avatarbending.core.earth.JingMeter jing = com.avatarbending.world.earth.EarthPlayerTracker.jing(player);
            for (int i = 0; i < com.avatarbending.core.earth.JingMeter.TICKS_TO_FULL; i++) jing.tick(true, false);
        }
        else if (take.abilityId().endsWith("earth_wave_outward_surge") || take.abilityId().endsWith("rock_column_ground_shift")
                || take.abilityId().endsWith("mire_mudbending")) {
            com.avatarbending.world.earth.EarthPlayerTracker.jing(player).interrupt(); // a plain tap: no Jing carried over
        }
        ShowcaseMobilityStage.afterCaster(player, take); // air mobility (the unassisted-flight take)
        if (take.family().equals("avatarbending:mire") && take.abilityId().equals("avatarbending:mire")
                && take.holdKind().equals("tap")) placement = dropFromHeight(player, placement);
        // Meteor fall must still be 3+ blocks up at the tap: wait for the capture much longer than Mire does.
        if (ShowcaseRoster.PROFILE_METEOR_PERCH.equals(take.profile())) placement = dropFromHeight(player, placement, 400, METEOR_PERCH_HEIGHT);
        if (ShowcaseRoster.PROFILE_ROCK_SHIELD_RAISED.equals(take.profile())) rockShieldRaised(player, level);
        if (ShowcaseRoster.PROFILE_FUNNEL_FEED.equals(take.profile())) funnelFeed(level, y0); // air lane
        if (ShowcaseRoster.PROFILE_ARROWS_INCOMING.equals(take.profile())) arrowsIncoming(level, y0); // air lane
        if (ShowcaseRoster.PROFILE_BULLETS_INCOMING.equals(take.profile())) bulletsIncoming(level, y0); // air lane
        airFinalReview(player, level, y0, take); // air lane: what each variant acts on is in the take
        if (ShowcaseRoster.PROFILE_WAR_HAMMER.equals(take.profile())) {
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                    new ItemStack(com.avatarbending.registry.EarthItems.WAR_HAMMER.get()));
        }
        if (ShowcaseRoster.PROFILE_LIGHTNING_INCOMING.equals(take.profile())) LightningStage.stage(player, level, placement); // fire lane
        if (ShowcaseRoster.PROFILE_FIREBALL_INCOMING.equals(take.profile())) FireballStage.stage(player, level, placement, false); // fire lane
        if (ShowcaseRoster.PROFILE_FIREBALL_PARRY.equals(take.profile())) FireballStage.stage(player, level, placement, true); // fire lane
        if (ShowcaseRoster.PROFILE_LIGHTNING_GRAB.equals(take.profile())) LightningStage.stageGrab(player, level, placement); // fire lane
        CombustionStage.arm(player, ShowcaseRoster.PROFILE_COMBUSTION_MISFIRE.equals(take.profile())); // fire lane
        if (WaterScenes.owns(take.profile())) return WaterScenes.apply(player, take, placement); // water lane
        if (FireScenes.owns(take.profile())) FireScenes.apply(player, take, placement); // fire lane (Ran and Shaw)
        else if (take.profile().startsWith(NpcScenes.PREFIX)) NpcScenes.apply(player, take, placement); // NPC/Avatar lane
        if (take.element() == Element.WATER && !WaterMasterStaging.ownsPool(take)) waterPool(level, y0); // water lane: a source to draw from
        WaterMasterStaging.apply(player, take, y0); // water master families (Plan 2D Tasks 15-16)
        if (take.element() == Element.WATER && WaterSourceDrawStaging.active()) WaterSourceDrawStaging.apply(level, player, y0); // source-draw evidence
        if (ShowcaseRoster.PROFILE_SNOW.equals(take.profile())) snowDrift(level, y0); // water: real snow to pack
        if (take.element() == Element.WATER && !WaterMasterStaging.ownsPool(take)) waterPool(level, y0); // water lane: a source to draw from
        return placement;
    }

    /** Clears the arena (blocks and entities) after the last take, leaving the plain platform. */
    public static void finish(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        int y0 = floorY(level);
        NpcScenes.cleanup(level); // NPC lane: the air fight's darkened floor
        WaterScenes.cleanup(level); // water lane: restores the footprint of the last template
        clearEntities(level, y0);
        buildArena(level, y0, true);
        TrailerSets.restore(level); // the water set's snowy biome goes back
        com.avatarbending.world.earth.EarthConfig.overrideWorldEdits(null); // the lava takes' staging override
    }

    /**
     * Lavabending's disc burns planks away, which needs mobGriefing on and real world edits: the showcase
     * world states both for the lava takes (and puts the edit mode back to the config's for every other take),
     * never anywhere else.
     */
    private static void lavaWorldRules(ServerLevel level, ShowcaseRoster.Take take) {
        boolean lava = take.profile().startsWith("lava_");
        if (lava) level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(true, level.getServer());
        com.avatarbending.world.earth.EarthConfig.overrideWorldEdits(
                lava ? com.avatarbending.world.earth.EarthConfig.WorldEditMode.PERMANENT : null);
    }

    private static void environment(ServerLevel level) {
        GameRules rules = level.getGameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, level.getServer());
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
        // A killed dummy drops nothing: loot on the floor is clutter, and it would read as activity.
        rules.getRule(GameRules.RULE_DOMOBLOOT).set(false, level.getServer());
        // VFX work: AVATARBENDING_SHOWCASE_NIGHT=1 stages at midnight (to judge glow and dynamic light).
        level.setDayTime("1".equals(System.getenv("AVATARBENDING_SHOWCASE_NIGHT")) ? 18000L : 6000L);
        level.setWeatherParameters(1_000_000, 0, false, false);
        // The rain level only fades 0.01/tick: zero it now and tell clients, or the next take starts in rain.
        level.setRainLevel(0f);
        level.setThunderLevel(0f);
        broadcastWeather(level, 0f);
    }

    static void broadcastWeather(ServerLevel level, float rain) {
        net.minecraft.server.level.ServerPlayer[] players = level.players().toArray(new net.minecraft.server.level.ServerPlayer[0]);
        for (net.minecraft.server.level.ServerPlayer p : players) {
            if (rain <= 0f) p.connection.send(new net.minecraft.network.protocol.game.ClientboundGameEventPacket(
                    net.minecraft.network.protocol.game.ClientboundGameEventPacket.STOP_RAINING, 0f));
            else p.connection.send(new net.minecraft.network.protocol.game.ClientboundGameEventPacket(
                    net.minecraft.network.protocol.game.ClientboundGameEventPacket.START_RAINING, 0f));
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundGameEventPacket(
                    net.minecraft.network.protocol.game.ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, rain));
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundGameEventPacket(
                    net.minecraft.network.protocol.game.ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE, 0f));
        }
    }

    /** Real rain (the stage is a plains superflat under open sky): the weather cycle is off, so it stays. */
    private static void rain(ServerLevel level) {
        level.setWeatherParameters(0, 1_000_000, true, false);
        level.setRainLevel(1f);
        broadcastWeather(level, 1f);
    }

    private static AABB arenaBox(int y0) {
        int r = HALF + MARGIN;
        return new AABB(-r, y0 - 2, -r, r, y0 + CLEAR_HEIGHT, r);
    }

    private static void clearEntities(ServerLevel level, int y0) {
        List<Entity> doomed = level.getEntities((Entity) null, arenaBox(y0), e -> !(e instanceof Player));
        for (Entity e : doomed) e.discard();
    }

    /** Trailer look (AVATARBENDING_SHOWCASE_TRAILER=1): a natural meadow instead of the test-lab arena. */
    public static boolean trailer() {
        return "1".equals(System.getenv("AVATARBENDING_SHOWCASE_TRAILER"));
    }

    /**
     * Trailer meadow: grass floor everywhere (dirt below), no rim, scale, caster mark, pillars or wall; a few
     * short plants on cells at |x - CASTER_X| >= 7 (clear of every staging helper), and four small trees far
     * behind the dummies. Everything sits inside the box the arena clears each take.
     */
    private static void buildMeadow(ServerLevel level, int y0) {
        int r = HALF + MARGIN;
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -r; x < r; x++) {
            for (int z = -r; z < r; z++) {
                for (int y = y0 + 1; y <= y0 + CLEAR_HEIGHT; y++) set(level, p.set(x, y, z), air);
                set(level, p.set(x, y0, z), Blocks.GRASS_BLOCK.defaultBlockState());
                set(level, p.set(x, y0 - 1, z), Blocks.DIRT.defaultBlockState());
            }
        }
        BlockState[] plants = {Blocks.GRASS.defaultBlockState(), Blocks.FERN.defaultBlockState(),
                Blocks.DANDELION.defaultBlockState(), Blocks.GRASS.defaultBlockState(),
                Blocks.POPPY.defaultBlockState(), Blocks.AZURE_BLUET.defaultBlockState()};
        for (int x = -HALF + 1; x < HALF - 1; x++) {
            for (int z = -HALF + 1; z < HALF - 1; z++) {
                if (Math.abs(x - CASTER_X) < 7) continue;
                int h = Math.floorMod(x * 31 + z * 17 + (x * z) % 7, 23);
                if (h >= plants.length) continue; // about one cell in four
                set(level, p.set(x, y0 + 1, z), plants[h]);
            }
        }
        int tz = CASTER_Z + 20;
        tree(level, p, CASTER_X - 13, tz, y0, 5, true);
        tree(level, p, CASTER_X - 4, tz + 3, y0, 6, false);
        tree(level, p, CASTER_X + 6, tz + 1, y0, 5, true);
        tree(level, p, CASTER_X + 14, tz + 4, y0, 6, false);
    }

    /** A small tree built block by block: a log trunk and a rounded cap of persistent leaves. */
    private static void tree(ServerLevel level, BlockPos.MutableBlockPos p, int x, int z, int y0, int trunk, boolean birch) {
        BlockState log = (birch ? Blocks.BIRCH_LOG : Blocks.OAK_LOG).defaultBlockState();
        BlockState leaves = (birch ? Blocks.BIRCH_LEAVES : Blocks.OAK_LEAVES).defaultBlockState()
                .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
        for (int y = 1; y <= trunk; y++) set(level, p.set(x, y0 + y, z), log);
        for (int dy = -2; dy <= 1; dy++) {
            int rad = dy == 1 ? 1 : dy == 0 ? 2 : 2;
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    if (Math.abs(dx) == rad && Math.abs(dz) == rad && (dy >= 0 || (dx + dz + dy) % 2 == 0)) continue; // round the corners
                    if (dx == 0 && dz == 0 && dy <= 0) continue; // the trunk
                    set(level, p.set(x + dx, y0 + trunk + dy, z + dz), leaves);
                }
            }
        }
    }

    private static void buildArena(ServerLevel level, int y0, boolean landmarks) {
        if (trailer()) { buildMeadow(level, y0); return; }
        int r = HALF + MARGIN;
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -r; x < r; x++) {
            for (int z = -r; z < r; z++) {
                for (int y = y0 + 1; y <= y0 + CLEAR_HEIGHT; y++) set(level, p.set(x, y, z), air);
                boolean inside = x >= -HALF && x < HALF && z >= -HALF && z < HALF;
                boolean rim = inside && (x == -HALF || x == HALF - 1 || z == -HALF || z == HALF - 1);
                BlockState floor = !inside ? Blocks.GRASS_BLOCK.defaultBlockState()
                        : rim ? Blocks.POLISHED_ANDESITE.defaultBlockState()
                        : Blocks.SMOOTH_STONE.defaultBlockState();
                set(level, p.set(x, y0, z), floor);
                set(level, p.set(x, y0 - 1, z), inside ? Blocks.STONE.defaultBlockState()
                        : Blocks.DIRT.defaultBlockState());
            }
        }
        // Distance scale along the line of fire: a mark every block, a red one every 5 blocks.
        for (int d = 1; d <= 12; d++) {
            Block mark = d % 5 == 0 ? Blocks.RED_CONCRETE : Blocks.YELLOW_CONCRETE;
            set(level, p.set(CASTER_X, y0, CASTER_Z + d), mark.defaultBlockState());
        }
        set(level, p.set(CASTER_X, y0, CASTER_Z), Blocks.BLACK_CONCRETE.defaultBlockState());
        if (!landmarks) return; // open lane: nothing along the line of travel for a flight or its camera to hit
        // Landmarks for scale (all on the caster's left, the camera's background, clear of its
        // silhouette): a 3-block pillar between caster and dummies, a 6-block pillar further out,
        // a low back wall behind the dummies.
        pillar(level, p, CASTER_X + 5, CASTER_Z + 3, y0, 3, Blocks.QUARTZ_PILLAR);
        pillar(level, p, CASTER_X + 9, CASTER_Z + 6, y0, 6, Blocks.POLISHED_BLACKSTONE_BRICKS);
        pillar(level, p, CASTER_X - 9, CASTER_Z + 14, y0, 6, Blocks.POLISHED_BLACKSTONE_BRICKS);
        for (int x = -5; x <= 5; x++) {
            pillar(level, p, CASTER_X + x, CASTER_Z + 15, y0, x % 5 == 0 ? 3 : 2, Blocks.STONE_BRICKS);
        }
    }

    /** A 3 x 3 x 3 stone block four blocks ahead on the line of fire (the water drill's target). */
    private static void drillWall(ServerLevel level, int y0) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -1; x <= 1; x++) {
            for (int z = 4; z <= 6; z++) {
                for (int y = 1; y <= 3; y++) set(level, p.set(CASTER_X + x, y0 + y, CASTER_Z + z), Blocks.STONE.defaultBlockState());
            }
        }
    }

    /** A 5 wide, 3 high, 6 deep slab of packed ice from three blocks ahead: ice tunneling bores through it (water #13). */
    private static void iceWall(ServerLevel level, int y0) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -2; x <= 2; x++) {
            for (int z = 3; z <= 8; z++) {
                for (int y = 1; y <= 3; y++) set(level, p.set(CASTER_X + x, y0 + y, CASTER_Z + z), Blocks.PACKED_ICE.defaultBlockState());
            }
        }
    }

    /** Fire lane: a 3 wide, 2 high plate of iron blocks three blocks ahead of the caster (this take only). */
    private static void ironPlate(ServerLevel level, int y0) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -1; x <= 1; x++) {
            for (int y = 1; y <= 2; y++) set(level, p.set(CASTER_X + x, y0 + y, CASTER_Z + 3), Blocks.IRON_BLOCK.defaultBlockState());
        }
    }

    /** Height of the two shaft walls (the runner zig-zags up about 1.8 blocks per kick). */
    static final int SHAFT_HEIGHT = 16;

    /**
     * The wall run's wall-to-wall kicks: the wall ahead (as {@link #wallAhead}, but tall) and a second wall behind the
     * caster, its face 2.2 blocks from the caster's back, both three blocks wide to the caster's left only so the side
     * camera sees the gap between them.
     */
    private static void wallShaft(ServerLevel level, int y0) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = 0; x <= 2; x++) {
            pillar(level, p, CASTER_X + x, CASTER_Z + 1, y0, SHAFT_HEIGHT, Blocks.STONE_BRICKS);
            pillar(level, p, CASTER_X + x, CASTER_Z - 3, y0, SHAFT_HEIGHT, Blocks.POLISHED_ANDESITE);
        }
    }

    private static void wallAhead(ServerLevel level, int y0) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        // Straight ahead and to the caster's left only: a wall on its right would stand between the
        // camera and the caster.
        for (int x = 0; x <= 2; x++) {
            pillar(level, p, CASTER_X + x, CASTER_Z + 1, y0, 5, Blocks.STONE_BRICKS);
        }
    }

    /**
     * Water lane: every water ability manipulates a source, so water takes get a 3x4 pool of water
     * source blocks sunk into the floor just ahead of the caster on its left (+X, the camera's
     * background side, clear of the line of fire at x = 0), within draw range and in plain sight.
     */
    private static void waterPool(ServerLevel level, int y0) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = CASTER_X + 1; x <= CASTER_X + 3; x++) {
            for (int z = CASTER_Z - 1; z <= CASTER_Z + 2; z++) {
                set(level, p.set(x, y0, z), Blocks.WATER.defaultBlockState());
                set(level, p.set(x, y0 - 1, z), Blocks.STONE.defaultBlockState());
            }
        }
    }

    /**
     * Water lane: a drift of real snow blocks and layers just beside the pool (within draw range and
     * in plain sight, off the line of fire) so the snowball's own snow check passes honestly.
     */
    private static void snowDrift(ServerLevel level, int y0) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = CASTER_X + 4; x <= CASTER_X + 5; x++) {
            for (int z = CASTER_Z - 1; z <= CASTER_Z + 1; z++) {
                set(level, p.set(x, y0 + 1, z), Blocks.SNOW_BLOCK.defaultBlockState());
                set(level, p.set(x, y0 + 2, z), Blocks.SNOW.defaultBlockState().setValue(
                        net.minecraft.world.level.block.SnowLayerBlock.LAYERS, 3));
            }
        }
    }

    /** Air lane: a ledge under the caster's block and the one behind it; the caster walks off its front. */
    private static void ledge(ServerLevel level, int y0) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int z = -1; z <= 0; z++) pillar(level, p, CASTER_X, CASTER_Z + z, y0, LEDGE_HEIGHT, Blocks.SMOOTH_SANDSTONE);
    }

    /** Air lane: three lumps of coal on the floor one block ahead, under a placed funnel's intake; never picked up. */
    private static void funnelFeed(ServerLevel level, int y0) {
        for (int i = 0; i < 3; i++) {
            var coal = new net.minecraft.world.entity.item.ItemEntity(level, CASTER_X + 0.3 + 0.2 * i, y0 + 1.0,
                    CASTER_Z + 1.4, new ItemStack(Items.COAL));
            coal.setDeltaMovement(Vec3.ZERO);
            coal.setNeverPickUp();
            level.addFreshEntity(coal);
        }
    }

    /**
     * Air lane: arrows with no gravity fly in at the caster's chest from ten blocks to its left,
     * arriving 48, 64, 80, 96 and 112 ticks after staging (speeds solved for the arrow's 0.99 drag),
     * so some arrive while a cast is active whether it is a tap or a full hold.
     */
    private static void arrowsIncoming(ServerLevel level, int y0) {
        double d = 10;
        for (int t = 48; t <= 112; t += 16) {
            double v0 = d * 0.01 / (1 - Math.pow(0.99, t));
            var arrow = new net.minecraft.world.entity.projectile.Arrow(level, CASTER_X + 0.5 + d, y0 + 2.2, CASTER_Z + 0.5);
            arrow.setNoGravity(true);
            arrow.setDeltaMovement(-v0, 0, 0);
            arrow.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
            level.addFreshEntity(arrow);
        }
    }

    /**
     * A rival's air bullets for the catch (air lane): a staged owner (a fake player, so the bullets are another
     * bender's) fires a bullet every 2 ticks from the caster's left-front at the point just in front of its eye,
     * from 14 ticks after staging for 60 ticks, so the palm's 6-tick window meets some whenever the press lands.
     * They carry no damage: the take is about the catch.
     */
    private static void bulletsIncoming(ServerLevel level, int y0) {
        net.minecraft.world.entity.player.Player rival = net.minecraftforge.common.util.FakePlayerFactory.get(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("showcase-rival".getBytes()), "rival"));
        // Over the quartz pillar's corner no longer: from 5.5 ahead, so the path to the palm stays clear of it.
        Vec3 from = new Vec3(CASTER_X + 0.5 + 6, y0 + 2.4, CASTER_Z + 0.5 + 5.5);
        Vec3 aim = new Vec3(CASTER_X + 0.5, y0 + 2.4, CASTER_Z + 0.5 + 1.2);
        Vec3 dir = aim.subtract(from).normalize();
        var id = new net.minecraft.resources.ResourceLocation(AvatarBending.MODID, "aircupressure");
        // Slow enough to follow on a contact sheet (0.9 blocks/tick, not the real 2.6), one every 3 ticks.
        var b = com.avatarbending.ability.air.Aircupressure.bullet(dir, 8f, 0f, 1f);
        var slow = new com.avatarbending.entity.air.AirProjectileConstruct.Params(b.direction(), 0.9, b.range(),
                b.hitRadius(), 0.2f, 0.2f, b.damage(), b.knockback(), b.lift(), b.pierce(),
                b.editBudget(), b.cuts(), b.shears(), b.gusts(), b.deflects(), 0, b.hit(), b.shape(), b.power());
        for (int t = 20; t <= 76; t += 3) {
            EarthScheduler.schedule(level, t, () -> {
                if (!(rival instanceof ServerPlayer fake)) return;
                fake.moveTo(from.x, from.y - fake.getEyeHeight(), from.z);
                com.avatarbending.entity.air.AirProjectileConstruct.launch(fake, id, from, slow);
            });
        }
    }

    // ------------------------------------------------------------------ air lane: final-review staging
    // Each air variant below acts on something (a projectile, a thrown arrow, a placed funnel, a staff, chimes, a
    // load); the take must contain it. Times are server ticks after staging: the director settles 20 ticks, rolls
    // 10 and presses the key at about tick 31, so a tap's strike falls at about tick 36-46.

    private static void airFinalReview(ServerPlayer player, ServerLevel level, int y0, ShowcaseRoster.Take take) {
        String profile = take.profile();
        if (ShowcaseRoster.PROFILE_ARROWS_RACE.equals(profile)) arrowsRace(level, y0, take.holdTicks());
        if (ShowcaseRoster.PROFILE_SWIPE_INCOMING.equals(profile)) swipeIncoming(level, y0);
        if (ShowcaseRoster.PROFILE_AUGMENT_THROWN.equals(profile)) augmentThrown(player, level, y0);
        if (ShowcaseRoster.PROFILE_FUNNEL_PLACED.equals(profile)) funnelPlaced(player, y0);
        if (ShowcaseRoster.PROFILE_AIR_STAFF.equals(profile)) {
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                    new ItemStack(com.avatarbending.registry.AirItems.AIRBENDER_STAFF.get()));
        }
        if (ShowcaseRoster.PROFILE_CHIMES.equals(profile)) chimes(level, y0);
        if (ShowcaseRoster.PROFILE_LEVITATE_LOAD.equals(profile)) levitateLoad(level, y0);
        AirStaging.apply(player, level, y0, take); // the rest of the final-review staging
    }

    /** An arrow with no gravity from {@code from} that is at {@code to} after {@code ticks} (speed solved for the 0.99 drag). */
    private static void flyingArrow(ServerLevel level, Vec3 from, Vec3 to, int ticks, @org.jetbrains.annotations.Nullable Entity owner) {
        Vec3 d = to.subtract(from);
        double v0 = d.length() * 0.01 / (1 - Math.pow(0.99, ticks));
        var arrow = new net.minecraft.world.entity.projectile.Arrow(level, from.x, from.y, from.z);
        arrow.setNoGravity(true);
        arrow.setDeltaMovement(d.normalize().scale(v0));
        arrow.setBaseDamage(0);
        arrow.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
        if (owner != null) arrow.setOwner(owner);
        level.addFreshEntity(arrow);
    }

    /**
     * Directed Funnel's Returning wind. The tap keeps the slow arrows of {@link #arrowsIncoming}; the full take is the
     * race (the hold), so six arrows are shot at the caster from its left, 12 ticks apart, beginning just before the
     * release, each arriving 22 ticks after it leaves, i.e. inside the cyclone that rises at the release.
     */
    private static void arrowsRace(ServerLevel level, int y0, int holdTicks) {
        if (holdTicks <= ShowcaseRoster.TAP_TICKS) {
            arrowsIncoming(level, y0);
            return;
        }
        int release = 31 + holdTicks;
        // From ahead and a little to the left, across the camera's view (the tap's arrows come in square to it).
        Vec3 from = new Vec3(CASTER_X + 0.5 + 1.6, y0 + 2.2, CASTER_Z + 0.5 + 10.0);
        Vec3 to = new Vec3(CASTER_X + 0.5, y0 + 2.2, CASTER_Z + 0.5);
        for (int i = 0; i < 6; i++) {
            EarthScheduler.schedule(level, release - 4 + 12 * i, () -> flyingArrow(level, from, to, 22, null));
        }
    }

    /** One rival air ball, from the caster's front-left, at {@code aim} {@code arrive} ticks after staging. */
    private static void rivalBall(ServerLevel level, Vec3 from, Vec3 aim, double speed, int arrive) {
        net.minecraft.world.entity.player.Player rival = net.minecraftforge.common.util.FakePlayerFactory.get(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("showcase-rival".getBytes()), "rival"));
        Vec3 dir = aim.subtract(from).normalize();
        double dist = from.distanceTo(aim);
        var id = new net.minecraft.resources.ResourceLocation(AvatarBending.MODID, "air_ball");
        var params = com.avatarbending.entity.air.AirProjectileConstruct.Params.builder(dir).speed(speed).range(dist + 6)
                .hitRadius(0.4f).size(0.45f, 0.45f).damage(0f).knockback(0f, 0f)
                .hit(com.avatarbending.core.air.bending.AirLinks.Hit.SPIRAL)
                .shape(com.avatarbending.entity.air.AirProjectileConstruct.Shape.BALL).power(0.6f).build();
        int leave = Math.max(1, arrive - (int) Math.ceil(dist / speed));
        EarthScheduler.schedule(level, leave, () -> {
            if (!(rival instanceof ServerPlayer fake)) return;
            fake.moveTo(from.x, from.y - fake.getEyeHeight(), from.z);
            com.avatarbending.entity.air.AirProjectileConstruct.launch(fake, id, from, params);
        });
    }

    /**
     * Air Swipe's redirect: a rival's air balls fly in from the caster's front-left and are 2.2 blocks ahead of its eye
     * (inside the 4-block reach) at ticks 38, 44 and 50, so every plausible strike (36-46) has one in the catch, and the
     * catch sends the ball back along the way it came.
     */
    private static void swipeIncoming(ServerLevel level, int y0) {
        Vec3 aim = new Vec3(CASTER_X + 0.5, y0 + 2.45, CASTER_Z + 0.5 + 2.2);
        Vec3 from = new Vec3(CASTER_X + 0.5 + 6.5, y0 + 2.45, CASTER_Z + 0.5 + 5.5);
        for (int arrive : new int[] {38, 44, 50}) rivalBall(level, from, aim, 0.5, arrive);
    }

    /**
     * Air Pull's augment: four tridents the caster has just thrown are in flight (0.5 blocks/tick, no gravity, down the
     * clear lane) from tick 30, one leaving every 3 ticks, so some are in the 24-block reach at the strike.
     */
    private static void augmentThrown(ServerPlayer player, ServerLevel level, int y0) {
        for (int k = 0; k < 4; k++) {
            int t = 30 + 3 * k;
            double fan = (k - 1.5) * 0.04;
            EarthScheduler.schedule(level, t, () -> {
                // thrown tridents: a big, bright shape in flight (arrows were specks), no gravity, no damage to the lane
                var trident = new net.minecraft.world.entity.projectile.ThrownTrident(level, player,
                        new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TRIDENT));
                trident.setPos(CASTER_X + 0.5 + 0.35, y0 + 2.0, CASTER_Z + 1.2);
                trident.setNoGravity(true);
                trident.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
                trident.shoot(fan, 0, 0.5, 0.5f, 0f);
                level.addFreshEntity(trident);
                EarthScheduler.schedule(level, 28, trident::discard); // gone before it sticks in the far wall: a short tail
            });
        }
    }

    /**
     * Directed Funnel's aim: a funnel the caster placed earlier hangs 4 blocks ahead and 1.2 to the left, its mouth
     * pointing back and away (135 degrees off the look); the aim tap swings it round to where the caster looks.
     */
    private static void funnelPlaced(ServerPlayer player, int y0) {
        Vec3 centre = new Vec3(CASTER_X + 0.5 + 1.2, y0 + 2.3, CASTER_Z + 0.5 + 4.0);
        com.avatarbending.entity.air.AirFunnelConstruct.place(player,
                new net.minecraft.resources.ResourceLocation(AvatarBending.MODID, "directed_funnel"),
                centre, new Vec3(0.7, 0.05, -0.7), 600);
    }

    /**
     * Breath of Wind's amplify: a gallows of dark-oak planks one block to the caster's left, from 2 to 6 blocks ahead, with
     * three wind chimes hanging under its beam (within the 12-block chime radius, in plain view of the camera).
     */
    private static void chimes(ServerLevel level, int y0) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int x = CASTER_X + 1;
        for (int z : new int[] {CASTER_Z + 2, CASTER_Z + 6}) {
            for (int y = 1; y <= 3; y++) set(level, p.set(x, y0 + y, z), Blocks.DARK_OAK_FENCE.defaultBlockState());
        }
        for (int z = CASTER_Z + 2; z <= CASTER_Z + 6; z++) set(level, p.set(x, y0 + 4, z), Blocks.DARK_OAK_PLANKS.defaultBlockState());
        for (int z = CASTER_Z + 3; z <= CASTER_Z + 5; z++) {
            set(level, p.set(x, y0 + 3, z), com.avatarbending.registry.AirBlocks.WIND_CHIMES.get().defaultBlockState());
        }
    }

    /**
     * Air Ball's levitation: a chicken (a small creature) on a one-block stone plinth four blocks ahead, in the look line,
     * so the sphere wraps it and holds it up (the zombie dummy is too big to lift).
     */
    private static void levitateLoad(ServerLevel level, int y0) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        set(level, p.set(CASTER_X, y0 + 1, CASTER_Z + 4), Blocks.SMOOTH_STONE.defaultBlockState());
        var chicken = EntityType.CHICKEN.create(level);
        if (chicken == null) return;
        chicken.moveTo(CASTER_X + 0.5, y0 + 2, CASTER_Z + 4.5, 180f, 0f);
        chicken.setNoAi(true);
        chicken.setPersistenceRequired();
        chicken.setSilent(true);
        level.addFreshEntity(chicken);
    }

    private static void pillar(ServerLevel level, BlockPos.MutableBlockPos p, int x, int z, int y0,
                               int height, Block block) {
        for (int y = 1; y <= height; y++) set(level, p.set(x, y0 + y, z), block.defaultBlockState());
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos) != state) level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }

    private static void spawnDummies(ServerLevel level, int y0, int[][] spots) {
        for (int i = 0; i < spots.length; i++) {
            Mob mob = (i == 0 ? EntityType.ZOMBIE : EntityType.HUSK).create(level);
            if (mob == null) continue;
            double x = CASTER_X + spots[i][0] + 0.5;
            double z = CASTER_Z + spots[i][1] + 0.5;
            mob.moveTo(x, y0 + 1, z, 180f, 0f);
            mob.setYHeadRot(180f);
            mob.setYBodyRot(180f);
            mob.setPersistenceRequired();
            mob.setSilent(true);
            mob.setCanPickUpLoot(false);
            mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
            mob.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(0.0);
            var reinforce = mob.getAttribute(Attributes.SPAWN_REINFORCEMENTS_CHANCE);
            if (reinforce != null) reinforce.setBaseValue(0.0);
            mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(i == 0 ? Items.IRON_HELMET : Items.CHAINMAIL_HELMET));
            mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(i == 0 ? Items.IRON_CHESTPLATE : Items.LEATHER_CHESTPLATE));
            for (EquipmentSlot slot : EquipmentSlot.values()) mob.setDropChance(slot, 0f);
            mob.setCustomName(net.minecraft.network.chat.Component.literal("dummy " + (i + 1)));
            mob.setCustomNameVisible(false);
            level.addFreshEntity(mob);
        }
    }

    /**
     * Slab Shackles (#6): the line-of-fire mark under the first dummy is concrete, which is not earth,
     * so it becomes smooth stone (earth sinking digs straight down under the target). For the R take
     * the first dummy steps up to {@link #SHACKLE_RANGE} ahead (close enough that the slabs read), the
     * ground on its two sides is dark deepslate (the slabs are torn from it, so they stand out against
     * the pale floor) and the dummy is rooted with real rock cuffs first - canon: the arm slabs only
     * land on a rooted, downed or slowed target; the roster cannot chain two casts in one take.
     */
    private static void slabShacklesStage(ServerPlayer player, ServerLevel level, int y0, ShowcaseRoster.Take take) {
        set(level, new BlockPos(CASTER_X + DUMMIES[0][0], y0, CASTER_Z + DUMMIES[0][1]),
                Blocks.SMOOTH_STONE.defaultBlockState());
        if (take.variant() == com.avatarbending.ability.AbilityVariant.PRIMARY && take.holdTicks() <= ShowcaseRoster.TAP_TICKS) {
            // Rock cuffs are drawn in the look of the ground under the target: brown earth, so they read against the pale floor.
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    set(level, new BlockPos(CASTER_X + DUMMIES[0][0] + dx, y0, CASTER_Z + DUMMIES[0][1] + dz),
                            Blocks.DIRT.defaultBlockState());
                }
            }
        }
        if (take.variant() != com.avatarbending.ability.AbilityVariant.MODIFIER) return;
        Mob target = null;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, arenaBox(y0))) {
            if (mob.getType() == EntityType.ZOMBIE) target = mob;
        }
        if (target == null) return;
        int tz = CASTER_Z + SHACKLE_RANGE;
        for (int dx = -1; dx <= 1; dx++) {
            set(level, new BlockPos(CASTER_X + dx, y0, tz),
                    dx == 0 ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.COBBLED_DEEPSLATE.defaultBlockState());
        }
        target.moveTo(CASTER_X + 0.5, y0 + 1, tz + 0.5, 180f, 0f);
        com.avatarbending.ability.earth.SlabShackles.cuff(level, player, target, 200, "slab_shackles");
    }

    /** Blocks ahead of the caster the shackled dummy stands in the slab shackles R take. */
    private static final int SHACKLE_RANGE = 4;

    /**
     * Earthquake Stomp staging (lane-earth-a): two husks on the caster's left, inside a plain stomp's radius,
     * clear of the fissure's line and of the front-right camera's view of the heel.
     */
    private static void spawnStompNeighbours(ServerLevel level, int y0) {
        int[][] spots = {{3, 3}, {4, 1}};
        for (int[] spot : spots) {
            Mob mob = EntityType.HUSK.create(level);
            if (mob == null) continue;
            mob.moveTo(CASTER_X + spot[0] + 0.5, y0 + 1, CASTER_Z + spot[1] + 0.5, 180f, 0f);
            mob.setYHeadRot(180f);
            mob.setYBodyRot(180f);
            mob.setPersistenceRequired();
            mob.setSilent(true);
            mob.setCanPickUpLoot(false);
            mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
            mob.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(0.0);
            var reinforce = mob.getAttribute(Attributes.SPAWN_REINFORCEMENTS_CHANCE);
            if (reinforce != null) reinforce.setBaseValue(0.0);
            for (EquipmentSlot slot : EquipmentSlot.values()) mob.setDropChance(slot, 0f);
            mob.setCustomName(net.minecraft.network.chat.Component.literal("near dummy"));
            level.addFreshEntity(mob);
        }
    }

    /**
     * Earth Gauntlet (#4): a melee art, so for L / hold the first dummy steps up to arm's length (2 blocks
     * ahead); the concrete distance marks are not earth, so the line of fire is plain smooth stone (etching
     * and writing work on the ground in front of a level look); for the R take the stone right ahead is
     * already carved (a claim sigil) so the take shows the second etch arming a trap glyph.
     */
    private static void earthGauntletStage(ServerLevel level, int y0, ShowcaseRoster.Take take) {
        for (int d = 1; d <= 12; d++) {
            set(level, new BlockPos(CASTER_X, y0, CASTER_Z + d), Blocks.SMOOTH_STONE.defaultBlockState());
        }
        if (take.variant() == com.avatarbending.ability.AbilityVariant.PRIMARY) {
            for (Mob mob : level.getEntitiesOfClass(Mob.class, arenaBox(y0))) {
                if (mob.getType() == EntityType.ZOMBIE) mob.moveTo(CASTER_X + 0.5, y0 + 1, CASTER_Z + 2.5, 180f, 0f);
            }
        } else if (take.variant() == com.avatarbending.ability.AbilityVariant.MODIFIER) {
            // Earth etching: a bare stone ahead and nothing carved anywhere on the stage, so the take shows the
            // sigil appear (the first etch carves the stone) instead of a leftover from an earlier take.
            clearEtching(level, y0);
            set(level, new BlockPos(CASTER_X, y0, CASTER_Z + 1), Blocks.SMOOTH_STONE.defaultBlockState());
        }
    }

    /**
     * Wipes every etched stone and armed glyph from the lane in front of the caster (the volume the etching
     * can reach) and forgets any armed glyph there, so no sigil survives from an earlier take.
     */
    private static void clearEtching(ServerLevel level, int y0) {
        com.avatarbending.world.earth.EarthGlyphs glyphs = com.avatarbending.world.earth.EarthGlyphs.get(level);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = CASTER_X - 4; x <= CASTER_X + 4; x++) {
            for (int z = CASTER_Z - 1; z <= CASTER_Z + 13; z++) {
                for (int y = y0 - 1; y <= y0 + 3; y++) {
                    p.set(x, y, z);
                    String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(p).getBlock()).toString();
                    if (!com.avatarbending.core.earth.EtchingStageRules.leftover(id)) continue;
                    glyphs.disarm(p.immutable());
                    set(level, p, y == y0 ? Blocks.SMOOTH_STONE.defaultBlockState() : y < y0 ? Blocks.STONE.defaultBlockState()
                            : Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    /**
     * Earth Smash: an earth rock thrown by a staged rival (a fake player, so it is another bender's) flies along
     * the caster-to-centre line, in front of the dummies, at the caster's chest from five blocks ahead, spawned 26
     * ticks after staging and slow enough to follow (0.25 blocks per tick). The tap lands about 36 ticks after
     * staging, so the rock is in the smash's range and cone and breaks in mid-air; it carries no damage.
     */
    private static void incomingRocks(ServerLevel level, int y0) {
        net.minecraft.world.entity.player.Player rival = net.minecraftforge.common.util.FakePlayerFactory.get(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("showcase-rival".getBytes()), "rival"));
        double[] from = {CASTER_X + 0.5, y0 + 1.5, CASTER_Z + 0.5 + 5.0};
        double[] to = {CASTER_X + 0.5, y0 + 1.5, CASTER_Z + 0.5};
        double[] v = com.avatarbending.core.earth.ShowcaseRockFlight.velocity(from, to, 0.25);
        BlockState rock = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        for (int t = 26; t <= 26; t += 8) {
            EarthScheduler.schedule(level, t, () -> {
                if (!(rival instanceof ServerPlayer fake)) {
                    com.avatarbending.AvatarBending.LOGGER.warn("[showcase] incoming rock: rival is not a server player");
                    return;
                }
                com.avatarbending.entity.earth.EarthBlockConstruct.create(level,
                                com.avatarbending.registry.EarthEntities.EARTH_BLOCK.get(), fake,
                                new Vec3(from[0], from[1] - 0.3, from[2]), rock, "avatarbending:earth_fists", 60)
                        .phantom().scaled(0.75f).damage(0f, 0.0).aim(new Vec3(v[0], v[1], v[2]))
                        .fly(new Vec3(v[0], v[1], v[2]));
            });
        }
    }

    /** Earth writing: a named note in the offhand, and the look pitched down at the floor {@link #WRITING_AIM} ahead. */
    private static Placement writingNote(ServerPlayer player, Placement placed) {
        ItemStack note = new ItemStack(Items.PAPER);
        note.setHoverName(net.minecraft.network.chat.Component.literal(WRITING_TEXT));
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, note);
        float pitch = (float) Math.toDegrees(Math.atan2(1.62, WRITING_AIM));
        player.teleportTo(player.serverLevel(), placed.x(), placed.y(), placed.z(), placed.yaw(), pitch);
        player.setYHeadRot(placed.yaw());
        return new Placement(placed.x(), placed.y(), placed.z(), placed.yaw(), pitch);
    }

    /** A plain pale floor under the writing, so the dark pieces are the only pattern on it. */
    private static void writingFloor(ServerLevel level, int y0) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = CASTER_X - 6; x <= CASTER_X + 6; x++) {
            for (int z = CASTER_Z + 3; z <= CASTER_Z + 8; z++) {
                set(level, p.set(x, y0, z), Blocks.SMOOTH_QUARTZ.defaultBlockState());
            }
        }
    }

    /** Trailer mode only: the caster wears the mod's own outfit for the element (no-op otherwise). */
    static void dressTrailerCaster(ServerPlayer player, Element element) {
        if (!trailer()) return;
        switch (element) {
            case FIRE -> dress(player, "imperial_firebender_helmet", "imperial_firebender_chestplate",
                    "imperial_firebender_leggings", "imperial_firebender_boots");
            case WATER -> dress(player, "water_tribe_parka_helmet", "water_tribe_parka_chestplate",
                    "water_tribe_parka_leggings", "water_tribe_parka_boots");
            case EARTH -> dress(player, "earth_army_bender_helmet", "earth_army_bender_chestplate",
                    "earth_army_bender_leggings", null); // the earth set has no boots by design
            case AIR -> dress(player, null, "young_airbender_shawl", "young_airbender_trousers", "young_airbender_boots");
            default -> { }
        }
    }

    /** Trailer Avatar-State scenes: the Air Nomad monk look (no head item, bald). */
    static void dressTrailerMonk(ServerPlayer player) {
        if (!trailer()) return;
        dressMonk(player);
    }

    /** The Air Nomad monk look on the recording player whatever the arena mode (the Avatar duel). */
    static void dressMonk(ServerPlayer player) {
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        dress(player, null, "monk_robe", "monk_trousers", null);
    }

    private static void dress(ServerPlayer player, String... ids) {
        for (String id : ids) {
            if (id == null) continue;
            var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("avatarbending", id));
            if (item == null || item == Items.AIR) {
                AvatarBending.LOGGER.warn("[showcase] trailer outfit: item avatarbending:{} is not registered, skipped", id);
                continue;
            }
            ItemStack stack = new ItemStack(item);
            player.setItemSlot(Mob.getEquipmentSlotForItem(stack), stack);
        }
    }

    private static Placement caster(ServerPlayer player, ShowcaseRoster.Take take, int y0) {
        player.setGameMode(GameType.CREATIVE);
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        player.removeAllEffects();
        player.clearFire();
        player.setHealth(player.getMaxHealth());
        player.getInventory().clearContent();
        dressTrailerCaster(player, take.element());
        player.stopRiding();
        double x = CASTER_X + 0.5, y = y0 + 1, z = CASTER_Z + 0.5;
        // The ledge lifts only the caster: the camera keeps framing the arena from the floor.
        double standY = ShowcaseRoster.PROFILE_LEDGE.equals(take.profile()) ? y + LEDGE_HEIGHT : y;
        player.teleportTo(player.serverLevel(), x, standY, z, 0f, CASTER_PITCH);
        player.setYHeadRot(0f);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0f;

        Element element = take.element();
        Ability root = Abilities.REGISTRY.get(take.family()).orElseThrow();
        BenderData.of(player).ifPresent(data -> {
            BenderState state = data.state();
            state.forceElement(element);
            state.setTier(MasteryTier.MASTER);
            // VFX engine work: AVATARBENDING_SHOWCASE_BLUE=1 records a fire Master's opt-in blue fire.
            state.setBlueFireEnabled("1".equals(System.getenv("AVATARBENDING_SHOWCASE_BLUE")));
            // Lavabending's third gate (ruling L-2): seismic sense and metalbending must be learned as well.
            state.restoreLearned(take.family().equals("avatarbending:lavabending")
                    ? Set.of(root.id(), "avatarbending:seismic_sense", "avatarbending:metalbending")
                    : Set.of(root.id()));
            state.equip(root.id());
            state.clearChargeStart();
            state.cooldowns().clear();
            state.chi().setFraction(1f);
        });
        BenderCapability.sync(player);
        AvatarBending.LOGGER.info("Showcase staged {} ({}) at {},{},{}", take.label(), take.abilityId(), x, y, z);
        return new Placement(x, y, z, 0f, CASTER_PITCH);
    }

    // ---- per-family staging (append-only, keyed by family id; see the earth-b brief) ----

    /**
     * Mire (#7) mires soil and sand only: a grass-and-dirt patch (two deep) from just behind the
     * caster to past the dummies, so quicksand, thick mud and the mud bolus have ground to work.
     */
    private static void soilPatch(ServerLevel level, int y0) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = CASTER_X - 4; x <= CASTER_X + 5; x++) {
            for (int z = CASTER_Z - 2; z <= CASTER_Z + 12; z++) {
                set(level, p.set(x, y0, z), Blocks.GRASS_BLOCK.defaultBlockState());
                set(level, p.set(x, y0 - 1, z), Blocks.DIRT.defaultBlockState());
            }
        }
    }

    /** The mud surge's pool: a 7 x 5 pool of thick mud (it has a floor, so the caster stands still in it) round the caster. */
    private static void mudPool(ServerLevel level, int y0) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = CASTER_X - 3; x <= CASTER_X + 3; x++) {
            for (int z = CASTER_Z - 2; z <= CASTER_Z + 2; z++) {
                set(level, p.set(x, y0 - 1, z), Blocks.MUD.defaultBlockState());
                set(level, p.set(x, y0, z), com.avatarbending.registry.EarthBlocks.THICK_MUD.get().defaultBlockState());
            }
        }
    }

    /**
     * Thick mud's "sticky and slowing" needs something to slow: the dummies are replaced by a
     * husk waiting off to the caster's left, out of the aim cone. The cast makes a 3 x 3 patch five
     * blocks ahead of the caster (a level look); the moment thick mud appears there the husk walks
     * across the patch to the far side at its full walking speed, so the crawl (and the strands
     * pulling at its feet) is on camera.
     */
    private static void thickMudWalker(ServerLevel level, int y0) {
        level.getEntities((Entity) null, arenaBox(y0), e -> e instanceof Mob m
                && m.hasCustomName() && m.getCustomName().getString().startsWith("dummy ")).forEach(Entity::discard);
        Mob walker = EntityType.HUSK.create(level);
        if (walker == null) return;
        double z = CASTER_Z + 5 + 0.5;
        double startX = CASTER_X + 3.2; // a step outside the patch: walks at full speed, then crawls across all 3 blocks
        double endX = CASTER_X - 3.5;
        walker.moveTo(startX, y0 + 1, z, 90f, 0f);
        walker.setYHeadRot(90f);
        walker.setYBodyRot(90f);
        walker.setPersistenceRequired();
        walker.setSilent(true);
        walker.setCanPickUpLoot(false);
        walker.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        walker.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(0.0); // it walks where the stage sends it, not at the caster
        for (EquipmentSlot slot : EquipmentSlot.values()) walker.setDropChance(slot, 0f);
        walker.setCustomName(net.minecraft.network.chat.Component.literal("walker"));
        walker.setCustomNameVisible(false);
        level.addFreshEntity(walker);
        BlockPos mud = new BlockPos(CASTER_X, y0, CASTER_Z + 5);
        // The recorder clears the scheduler after staging, so the walk is a goal on the husk itself: it
        // waits (speed 0) until the cast has made thick mud at {@code mud}, then walks to the far side.
        walker.goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.Goal() {
            private int walked;

            {
                setFlags(java.util.EnumSet.of(Flag.MOVE));
            }

            @Override
            public boolean canUse() {
                for (BlockPos q : BlockPos.betweenClosed(mud.offset(-2, 0, -2), mud.offset(2, 0, 2))) {
                    if (level.getBlockState(q).is(com.avatarbending.registry.EarthBlocks.THICK_MUD.get())) return true;
                }
                return false;
            }

            @Override
            public boolean canContinueToUse() {
                return walked < 200;
            }

            @Override
            public void start() {
                walker.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.3);
            }

            @Override
            public void tick() {
                walked++;
                // Pushed along by hand (the husk's own path-following does not run in the staged arena): a steady
                // stride toward the far side, cut to the mud's crawl (its speed factor) while on thick mud.
                if (walker.getX() > endX) {
                    boolean inMud = level.getBlockState(walker.blockPosition().below()).is(com.avatarbending.registry.EarthBlocks.THICK_MUD.get());
                    walker.setDeltaMovement(inMud ? -0.14 * 0.35 : -0.14, walker.getDeltaMovement().y, 0.0);
                    walker.hurtMarked = true;
                }
            }
        });
    }

    /**
     * Sand Spout (#11) bends sand only: a sand patch (two deep) from just behind the caster to
     * {@link #SAND_PATCH_END} blocks ahead of him, so the spout can rise under a dummy, the ridden
     * spout (4 blocks a second) is carried for three to four seconds along the look, and compaction
     * has sand to pull. Past it the arena floor (not sand) shows the ridden spout slumping.
     */
    private static void sandPatch(ServerLevel level, int y0) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = CASTER_X - 5; x <= CASTER_X + 5; x++) {
            for (int z = CASTER_Z - 3; z <= CASTER_Z + SAND_PATCH_END; z++) {
                set(level, p.set(x, y0, z), Blocks.SAND.defaultBlockState());
                set(level, p.set(x, y0 - 1, z), Blocks.SANDSTONE.defaultBlockState());
            }
        }
        // the 6-block landmark on the camera's side would stand between it and the ride's far end
        pillar(level, p, CASTER_X - 9, CASTER_Z + 14, y0, 6, Blocks.AIR);
    }

    /** Sand sailing: a long, wide strip of sand ahead of the caster, with the floor's own stone beyond it. */
    private static void sandRun(ServerLevel level, int y0) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = CASTER_X - 11; x <= CASTER_X + 4; x++) {
            for (int z = CASTER_Z - 4; z <= HALF - 3; z++) {
                set(level, p.set(x, y0, z), Blocks.SAND.defaultBlockState());
                set(level, p.set(x, y0 - 1, z), Blocks.SANDSTONE.defaultBlockState());
            }
        }
    }

    /** Sand all round the caster (the sand storm reaches 5.5 blocks): the arena floor under it becomes sand. */
    private static void sandArena(ServerLevel level, int y0) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = CASTER_X - 8; x <= CASTER_X + 8; x++) {
            for (int z = CASTER_Z - 8; z <= CASTER_Z + 8; z++) {
                set(level, p.set(x, y0, z), Blocks.SAND.defaultBlockState());
                set(level, p.set(x, y0 - 1, z), Blocks.SANDSTONE.defaultBlockState());
            }
        }
    }

    /** Gravel round the caster and ahead to the dummies: a loose floor for the particle-sheet crest. */
    private static void gravelFloor(ServerLevel level, int y0) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = CASTER_X - 8; x <= CASTER_X + 8; x++) {
            for (int z = CASTER_Z - 6; z <= CASTER_Z + 16; z++) {
                set(level, p.set(x, y0, z), Blocks.GRAVEL.defaultBlockState());
                set(level, p.set(x, y0 - 1, z), Blocks.STONE.defaultBlockState());
            }
        }
    }

    /** Blocks ahead of the caster (+Z) the sand patch of the sand spout stage runs to. */
    private static final int SAND_PATCH_END = 14;

    /** Height (blocks) the Mire soft-landing take starts at, on a glass block removed under the caster. */
    private static final int DROP_HEIGHT = 9;
    /** Meteor fall's perch: high enough that the plummet fills the take before the landing. */
    private static final int METEOR_PERCH_HEIGHT = 36;
    /** Without lockstep (wall-clock capture) the perch goes this many ticks after staging instead. */
    private static final int DROP_FALLBACK_TICKS = 30;

    /**
     * Mire's soft landing needs a FALLING caster (the roster has no such input): the L tap take
     * stands the caster on one glass block {@link #DROP_HEIGHT} up and removes it on the first
     * server tick of the capture (lockstep turns on at capture start), so the caster has fallen
     * about 4 blocks (fall distance over Mire's 3) when the director's tap lands 12 ticks later.
     */
    private static Placement dropFromHeight(ServerPlayer player, Placement at) {
        return dropFromHeight(player, at, DROP_FALLBACK_TICKS);
    }

    /** As above; {@code fallback} is how many ticks to wait for the capture before the perch goes anyway. */
    private static Placement dropFromHeight(ServerPlayer player, Placement at, int fallback) {
        return dropFromHeight(player, at, fallback, DROP_HEIGHT);
    }

    /** As above, from a perch {@code height} blocks up (meteor fall needs a long plummet on camera). */
    private static Placement dropFromHeight(ServerPlayer player, Placement at, int fallback, int height) {
        ServerLevel level = player.serverLevel();
        BlockPos perch = BlockPos.containing(at.x(), at.y() + height - 1, at.z());
        level.setBlock(perch, Blocks.GLASS.defaultBlockState(), Block.UPDATE_ALL);
        player.teleportTo(level, at.x(), perch.getY() + 1, at.z(), at.yaw(), at.pitch());
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0f;
        removePerchAtCapture(level, perch, 0, fallback);
        return new Placement(at.x(), perch.getY() + 1, at.z(), at.yaw(), at.pitch());
    }

    private static void removePerchAtCapture(ServerLevel level, BlockPos perch, int waited, int fallback) {
        com.avatarbending.world.earth.EarthScheduler.schedule(level, 1, () -> {
            if (!Lockstep.isActive() && waited < fallback) {
                removePerchAtCapture(level, perch, waited + 1, fallback);
                return;
            }
            if (level.getBlockState(perch).is(Blocks.GLASS)) level.setBlock(perch, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            AvatarBending.LOGGER.info("Showcase: soft-landing perch removed after {} ticks (lockstep {})", waited, Lockstep.isActive());
        });
    }

    /**
     * Rock shield staging (lane-earth-a): the client records after a 20-tick settle and presses the
     * key 10 ticks later, so the shield is lifted (by the ability's own code, no cast) ~23 ticks
     * after staging: the take shows the slab tearing out of the ground and being caught, then the
     * take's own press hurls it at the dummies.
     */
    private static void rockShieldRaised(ServerPlayer player, ServerLevel level) {
        EarthScheduler.schedule(level, ROCK_SHIELD_LIFT_DELAY, () -> {
            if (player.isRemoved() || player.serverLevel() != level) return;
            String id = "avatarbending:earth_wall_rock_shield";
            if (EarthWallRockShield.lift(player, level, id, 5.0) != null) {
                AnimationSync.broadcastPhase(player, id, AnimationPhase.RELEASE); // the scoop-and-catch clip
            }
        });
    }

    private static final int ROCK_SHIELD_LIFT_DELAY = 23;

    /**
     * Earth staging (lane-earth-a): earthbending takes real blocks from the ground, so the field
     * between the caster and the dummies is a patchwork of dirt, coarse dirt, gravel, stone and
     * packed mud two blocks deep (all in {@code avatarbending:bendable}), and the concrete distance
     * scale moves one column to the caster's right, flush with the floor, so the ground right in
     * front of the feet is bendable when the caster looks level.
     */
    private static void earthGround(ServerLevel level, int y0) {
        Block[] patch = {Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.STONE, Blocks.GRAVEL, Blocks.DIRT,
                Blocks.PACKED_MUD, Blocks.STONE, Blocks.COARSE_DIRT};
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = CASTER_X - 6; x <= CASTER_X + 6; x++) {
            for (int z = CASTER_Z - 3; z <= CASTER_Z + 13; z++) {
                int h = Math.floorMod(x * 7 + z * 13 + (x / 2) * 5 + (z / 3) * 3, patch.length);
                set(level, p.set(x, y0, z), patch[h].defaultBlockState());
                set(level, p.set(x, y0 - 1, z), (h % 3 == 0 ? Blocks.DIRT : Blocks.STONE).defaultBlockState());
            }
        }
        if (trailer()) return; // meadow: no distance scale
        for (int d = 1; d <= 12; d++) {
            Block mark = d % 5 == 0 ? Blocks.RED_CONCRETE : Blocks.YELLOW_CONCRETE;
            set(level, p.set(CASTER_X - 2, y0, CASTER_Z + d), mark.defaultBlockState());
        }
    }

    // --- earth staging (Plan 3B Task 13, appended) ---------------------------------------------

    /** Caster pitch for {@link ShowcaseRoster#PROFILE_WALL_AND_CEILING}: looking up the wall (climbs). */
    static final float LOOK_UP_PITCH = -35f;

    /**
     * Earth extras on top of the plain stage: every take starts with no earth status (a status from
     * the previous take, e.g. rock shoes, must not carry over), and the Rock Gloves profiles build
     * their stone (bendable stone bricks; a wall on the caster's left/ahead only, off the camera's
     * sightline). Returns the caster's placement (re-aimed for the look-up profile).
     */
    private static Placement earthStage(ServerPlayer player, ShowcaseRoster.Take take, int y0, Placement placed) {
        com.avatarbending.world.earth.EarthStatuses.clearAll(player);
        com.avatarbending.world.earth.EarthScheduler.cancelAll(); // no stamp or dust beat of an earlier take
        ServerLevel level = player.serverLevel();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        seismicStage(level, take, y0, p);
        metalStage(player, level, take, y0, p);
        if (take.profile().startsWith("lava_")) return lavaStage(player, level, take, y0, p, placed);
        if (ShowcaseRoster.PROFILE_SLIDE_TO_WALL.equals(take.profile())) {
            for (int x = 0; x <= 3; x++) pillar(level, p, CASTER_X + x, CASTER_Z + 5, y0, 6, Blocks.STONE_BRICKS);
            return placed;
        }
        if (ShowcaseRoster.PROFILE_STAIRCASE_AHEAD.equals(take.profile())) {
            staircaseAhead(level, y0);
            return placed;
        }
        if (ShowcaseRoster.PROFILE_WALL_AND_CEILING.equals(take.profile())) {
            for (int x = 0; x <= 2; x++) {
                pillar(level, p, CASTER_X + x, CASTER_Z + 1, y0, 4, Blocks.STONE_BRICKS);
                for (int z = CASTER_Z - 3; z <= CASTER_Z + 1; z++) {
                    set(level, p.set(CASTER_X + x, y0 + 5, z), Blocks.STONE_BRICKS.defaultBlockState());
                }
            }
            player.teleportTo(level, placed.x(), placed.y(), placed.z(), placed.yaw(), LOOK_UP_PITCH);
            return new Placement(placed.x(), placed.y(), placed.z(), placed.yaw(), LOOK_UP_PITCH);
        }
        if (ShowcaseRoster.PROFILE_NEAR_DUMMY.equals(take.profile())) {
            // Dust Cloud (Task 14): a still husk one block left of the caster's line, two ahead
            // (the camera stands on the caster's right): inside the cloud and the storm's reach.
            Mob husk = EntityType.HUSK.create(level);
            if (husk != null) {
                husk.moveTo(placed.x() + 1.0, y0 + 1, placed.z() + 2.0, 180f, 0f);
                husk.setYHeadRot(180f);
                husk.setYBodyRot(180f);
                husk.setNoAi(true);
                husk.setPersistenceRequired();
                husk.setSilent(true);
                for (EquipmentSlot slot : EquipmentSlot.values()) husk.setDropChance(slot, 0f);
                level.addFreshEntity(husk);
            }
        }
        return placed;
    }

    // --- seismic sense staging (Plan 3B Task 16, appended) --------------------------------------

    /** Hollow cells under the floor (the dirt layer below the arena's stone; bedrock under it). */
    private static final int[][] SEISMIC_HOLLOW_AHEAD = {{1, 1}, {2, 1}, {3, 1}, {1, 2}, {2, 2}, {3, 2}, {2, 3}};
    /**
     * The probe's hollow: a 2 x 3 pocket two layers deep on the caster's left (+x, toward the targets and
     * away from the camera, which stands 6.5 blocks to the caster's right and low: nearer cells fall out of the
     * bottom of the frame), inside the probe's 5 x 5 columns, so its cubes sit between the caster and the targets,
     * in view and not under the caster's body. {x, z, layer below the floor row}.
     */
    private static final int[][] SEISMIC_HOLLOW_BELOW = {{1, 0, 0}, {2, 0, 0}, {1, 1, 0}, {2, 1, 0}, {1, 2, 0}, {2, 2, 0},
            {1, 0, 1}, {2, 0, 1}, {1, 1, 1}, {2, 1, 1}, {1, 2, 1}, {2, 2, 1}};

    /**
     * Seismic Sense (earth #12) needs something to feel that the eye cannot see: a stone-brick wall
     * between the caster and the dummies (they are felt THROUGH it), a sheep behind the wall (a
     * passive creature), and a small hollow under the floor ahead (a cavity); the probe's profile
     * puts a wider hollow just ahead of the caster. Every take first refills those cells, so no
     * other take inherits a hole.
     */
    private static void seismicStage(ServerLevel level, ShowcaseRoster.Take take, int y0, BlockPos.MutableBlockPos p) {
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        for (int[] c : SEISMIC_HOLLOW_AHEAD) set(level, p.set(CASTER_X + c[0], y0 - 2, CASTER_Z + c[1]), dirt);
        for (int x = -2; x <= 2; x++) { // the probe's whole 5 x 5 columns, two layers: refilled whatever an earlier take dug
            for (int z = -2; z <= 2; z++) {
                for (int layer = 0; layer <= 1; layer++) set(level, p.set(CASTER_X + x, y0 - 2 - layer, CASTER_Z + z), dirt);
            }
        }
        BlockState air = Blocks.AIR.defaultBlockState();
        if (take.profile().startsWith("seismic_")) {
            // The caster's black floor mark is concrete, which no earthbender can feel through
            // (3A: seismic sense fails off bendable ground); a dark bendable stone keeps the mark.
            set(level, p.set(CASTER_X, y0, CASTER_Z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        }
        if (ShowcaseRoster.PROFILE_SEISMIC_WALL.equals(take.profile())) {
            for (int x = -6; x <= 8; x++) pillar(level, p, CASTER_X + x, CASTER_Z + 6, y0, 3, Blocks.STONE_BRICKS);
            for (int[] c : SEISMIC_HOLLOW_AHEAD) set(level, p.set(CASTER_X + c[0], y0 - 2, CASTER_Z + c[1]), air);
            Mob sheep = EntityType.SHEEP.create(level);
            if (sheep != null) {
                sheep.moveTo(CASTER_X - 2 + 0.5, y0 + 1, CASTER_Z + 7 + 0.5, 200f, 0f);
                sheep.setPersistenceRequired();
                sheep.setSilent(true);
                sheep.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
                level.addFreshEntity(sheep);
            }
        } else if (ShowcaseRoster.PROFILE_SEISMIC_HOLLOW.equals(take.profile())) {
            for (int[] c : SEISMIC_HOLLOW_BELOW) set(level, p.set(CASTER_X + c[0], y0 - 2 - c[2], CASTER_Z + c[1]), air);
        }
    }

    /**
     * Rock Column staging (lane-earth-a): a raise conserves material and keeps the column joined to
     * the ground, so a 3-block column needs 4 bendable blocks below the surface. The superflat
     * world has only two dirt layers and bedrock under the 2-deep earth field; this refills the
     * field's columns down to the world floor (stone, the bedrock layer included) every take, which
     * also restores the hidden voids a previous raise left underground.
     */
    private static void earthDeep(ServerLevel level, int y0) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int bottom = level.getMinBuildHeight();
        for (int x = CASTER_X - 6; x <= CASTER_X + 6; x++) {
            for (int z = CASTER_Z - 3; z <= CASTER_Z + 13; z++) {
                for (int y = Math.max(bottom, y0 - 5); y <= y0 - 2; y++) {
                    set(level, p.set(x, y, z), ((x + z + y) % 3 == 0 ? Blocks.DIRT : Blocks.STONE).defaultBlockState());
                }
            }
        }
    }

    /**
     * Earth Wave's stair folding (lane-earth-a): a three-wide stone-brick staircase climbing away
     * from the caster - four steps from two blocks ahead, solid underneath, a landing at the top - so
     * the caster's level look rests on it and the shift press folds the flight flat.
     */
    private static void staircaseAhead(ServerLevel level, int y0) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockState stair = Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                .setValue(net.minecraft.world.level.block.StairBlock.FACING, net.minecraft.core.Direction.SOUTH);
        for (int x = CASTER_X - 1; x <= CASTER_X + 1; x++) {
            for (int i = 0; i < 4; i++) {
                int z = CASTER_Z + 2 + i;
                for (int y = 1; y <= i; y++) set(level, p.set(x, y0 + y, z), Blocks.STONE_BRICKS.defaultBlockState());
                set(level, p.set(x, y0 + i + 1, z), stair);
            }
            pillar(level, p, x, CASTER_Z + 6, y0, 4, Blocks.STONE_BRICKS);
        }
    }

    // --- metalbending staging (Plan 3B Task 18, appended) --------------------------------------

    /**
     * Metalbending (earth #13) needs metal the plain stage lacks. The hurl profile puts iron blocks
     * on the caster's left (the camera's background) and iron in the pack; creeping metal inlays an
     * unbroken iron strip in the floor from under the caster to the first dummy; armor puts ingots
     * (iron and meteorite) in the pack; the grapple profile gives a cable spool and a wall of stone
     * brick ahead; the skate profile gives a spool, a long iron strip and no dummies in the way.
     * Every take rebuilds the arena first, so none inherits another's metal.
     */
    private static void metalStage(ServerPlayer player, ServerLevel level, ShowcaseRoster.Take take, int y0,
                                   BlockPos.MutableBlockPos p) {
        String profile = take.profile();
        if (!profile.startsWith("metal_")) return;
        BlockState iron = Blocks.IRON_BLOCK.defaultBlockState();
        if (ShowcaseRoster.PROFILE_METAL_HURL.equals(profile)) {
            for (int[] c : new int[][]{{1, 2}, {2, 3}, {-1, 3}, {3, 1}}) {
                set(level, p.set(CASTER_X + c[0], y0 + 1, CASTER_Z + c[1]), iron);
            }
            player.getInventory().add(new ItemStack(Items.IRON_INGOT, 3));
            player.getInventory().add(new ItemStack(Items.IRON_NUGGET, 12));
        } else if (ShowcaseRoster.PROFILE_METAL_RIPPLE.equals(profile)) {
            for (int z = 0; z <= 7; z++) set(level, p.set(CASTER_X, y0, CASTER_Z + z), iron);
        } else if (ShowcaseRoster.PROFILE_METAL_ARMOR.equals(profile)) {
            player.getInventory().add(new ItemStack(Items.IRON_INGOT, 2));
            player.getInventory().add(new ItemStack(com.avatarbending.registry.EarthItems.METEORITE_INGOT.get(), 1));
        } else if (ShowcaseRoster.PROFILE_METAL_GRAPPLE.equals(profile)) {
            player.getInventory().setItem(0, new ItemStack(com.avatarbending.registry.EarthItems.METAL_CABLE_SPOOL.get()));
            player.getInventory().selected = 0;
            for (int x = -3; x <= 3; x++) pillar(level, p, CASTER_X + x, CASTER_Z + 11, y0, 7, Blocks.STONE_BRICKS);
        } else if (ShowcaseRoster.PROFILE_METAL_SKATE.equals(profile)) {
            player.getInventory().setItem(0, new ItemStack(com.avatarbending.registry.EarthItems.METAL_CABLE_SPOOL.get()));
            player.getInventory().selected = 0;
            for (int z = 0; z <= 13; z++) set(level, p.set(CASTER_X, y0, CASTER_Z + z), iron);
            for (Entity e : level.getEntities((Entity) null, arenaBox(y0), e -> e instanceof Mob)) e.discard();
        }
    }

    // --- lavabending staging (earth #14) -------------------------------------------------------

    /** Pitch (degrees) at which the caster's eyes meet the ground {@code ahead} blocks away. */
    static float pitchToGround(double ahead) {
        return (float) Math.toDegrees(Math.atan2(1.62, ahead));
    }

    /**
     * Lavabending (earth #14). The disc tap: a two-plank wall (three wide, two high, two thick) three blocks
     * ahead that the disc burns through on its way to the first dummy. The column (the hold): the caster
     * looks down at the ground under the first dummy, which the eruption lifts. The moat: the first dummy
     * stands at the ring's radius straight ahead, so it is wading in it. Cool to stone: the roster cannot
     * chain two casts in one take, so the staging casts the moat itself first (kept alive for the take);
     * the take's own press then cools it. The third gate (seismic sense and metalbending) is granted in
     * {@link #caster}.
     */
    private static Placement lavaStage(ServerPlayer player, ServerLevel level, ShowcaseRoster.Take take, int y0,
                                       BlockPos.MutableBlockPos p, Placement placed) {
        String profile = take.profile();
        if (ShowcaseRoster.PROFILE_LAVA_DISC.equals(profile)) {
            // Three wide: the recorder camera stands at the caster's side, so a hole through the middle of a
            // wider wall is a tunnel it cannot see into. The disc's blade burns the middle column and the
            // bottom row across, which leaves a gap in the wall's near end.
            for (int x = -1; x <= 1; x++) {
                for (int dz = 3; dz <= 4; dz++) pillar(level, p, CASTER_X + x, CASTER_Z + dz, y0, 2, Blocks.OAK_PLANKS);
            }
        } else if (ShowcaseRoster.PROFILE_LAVA_COLUMN.equals(profile)) {
            float pitch = pitchToGround(DUMMIES[0][1]);
            player.teleportTo(level, placed.x(), placed.y(), placed.z(), placed.yaw(), pitch);
            return new Placement(placed.x(), placed.y(), placed.z(), placed.yaw(), pitch);
        } else if (ShowcaseRoster.PROFILE_LAVA_MOAT.equals(profile)) {
            for (Mob mob : level.getEntitiesOfClass(Mob.class, arenaBox(y0))) {
                if (mob.getType() != EntityType.ZOMBIE) continue;
                mob.moveTo(placed.x(), y0 + 1, placed.z() + 3.0, 180f, 0f);
            }
        } else if (ShowcaseRoster.PROFILE_LAVA_COOL.equals(profile)) {
            var ring = com.avatarbending.ability.earth.LavabendingLavaMoat.ringGround(level, player);
            var moat = com.avatarbending.entity.earth.LavaMoatConstruct.melt(level,
                    com.avatarbending.registry.EarthEntities.LAVA_MOAT.get(), player,
                    com.avatarbending.core.earth.LavabendingRules.MOAT_ID, player.position(), ring);
            if (moat != null) moat.extendLife(600);
        }
        return placed;
    }
}
