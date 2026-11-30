package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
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
    private static final int MARGIN = 6;
    private static final int CLEAR_HEIGHT = 34;

    /** Caster block (x, z) relative to the origin; the caster faces +Z (yaw 0). */
    public static final int CASTER_X = 0;
    public static final int CASTER_Z = -6;
    public static final float CASTER_PITCH = 3f;

    /** Dummies, relative to the caster block: (lateral x, forward z). +x is the caster's left. */
    private static final int[][] DUMMIES = {{0, 7}, {3, 9}, {-1, 10}};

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
        environment(level);
        clearEntities(level, y0);
        buildArena(level, y0);
        // Creature takes (creatures lane): no dummies, the creature is the subject.
        if (CreatureTakes.isCreatureTake(take)) return CreatureStage.stage(player, take, y0);
        if (ShowcaseRoster.PROFILE_WALL_AHEAD.equals(take.profile())) wallAhead(level, y0);
        spawnDummies(level, y0);
        Placement placement = earthStage(player, take, y0, caster(player, take, y0));
        if (take.profile().startsWith(NpcScenes.PREFIX)) NpcScenes.apply(player, take, placement); // NPC/Avatar lane
        return placement;
    }

    /** Clears the arena (blocks and entities) after the last take, leaving the plain platform. */
    public static void finish(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        int y0 = floorY(level);
        clearEntities(level, y0);
        buildArena(level, y0);
    }

    private static void environment(ServerLevel level) {
        GameRules rules = level.getGameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, level.getServer());
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
        // A killed dummy drops nothing: loot on the floor is clutter, and it would read as activity.
        rules.getRule(GameRules.RULE_DOMOBLOOT).set(false, level.getServer());
        level.setDayTime(6000L);
        level.setWeatherParameters(1_000_000, 0, false, false);
    }

    private static AABB arenaBox(int y0) {
        int r = HALF + MARGIN;
        return new AABB(-r, y0 - 2, -r, r, y0 + CLEAR_HEIGHT, r);
    }

    private static void clearEntities(ServerLevel level, int y0) {
        List<Entity> doomed = level.getEntities((Entity) null, arenaBox(y0), e -> !(e instanceof Player));
        for (Entity e : doomed) e.discard();
    }

    private static void buildArena(ServerLevel level, int y0) {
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

    private static void wallAhead(ServerLevel level, int y0) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        // Straight ahead and to the caster's left only: a wall on its right would stand between the
        // camera and the caster.
        for (int x = 0; x <= 2; x++) {
            pillar(level, p, CASTER_X + x, CASTER_Z + 1, y0, 5, Blocks.STONE_BRICKS);
        }
    }

    private static void pillar(ServerLevel level, BlockPos.MutableBlockPos p, int x, int z, int y0,
                               int height, Block block) {
        for (int y = 1; y <= height; y++) set(level, p.set(x, y0 + y, z), block.defaultBlockState());
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos) != state) level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }

    private static void spawnDummies(ServerLevel level, int y0) {
        for (int i = 0; i < DUMMIES.length; i++) {
            Mob mob = (i == 0 ? EntityType.ZOMBIE : EntityType.HUSK).create(level);
            if (mob == null) continue;
            double x = CASTER_X + DUMMIES[i][0] + 0.5;
            double z = CASTER_Z + DUMMIES[i][1] + 0.5;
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

    private static Placement caster(ServerPlayer player, ShowcaseRoster.Take take, int y0) {
        player.setGameMode(GameType.CREATIVE);
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        player.removeAllEffects();
        player.clearFire();
        player.setHealth(player.getMaxHealth());
        player.getInventory().clearContent();
        player.stopRiding();
        double x = CASTER_X + 0.5, y = y0 + 1, z = CASTER_Z + 0.5;
        player.teleportTo(player.serverLevel(), x, y, z, 0f, CASTER_PITCH);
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
            state.restoreLearned(Set.of(root.id()));
            state.equip(root.id());
            state.clearChargeStart();
            state.cooldowns().clear();
            state.chi().setFraction(1f);
        });
        BenderCapability.sync(player);
        AvatarBending.LOGGER.info("Showcase staged {} ({}) at {},{},{}", take.label(), take.abilityId(), x, y, z);
        return new Placement(x, y, z, 0f, CASTER_PITCH);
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
        ServerLevel level = player.serverLevel();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        seismicStage(level, take, y0, p);
        metalStage(player, level, take, y0, p);
        if (ShowcaseRoster.PROFILE_SLIDE_TO_WALL.equals(take.profile())) {
            for (int x = 0; x <= 3; x++) pillar(level, p, CASTER_X + x, CASTER_Z + 5, y0, 6, Blocks.STONE_BRICKS);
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
        return placed;
    }

    // --- seismic sense staging (Plan 3B Task 16, appended) --------------------------------------

    /** Hollow cells under the floor (the dirt layer below the arena's stone; bedrock under it). */
    private static final int[][] SEISMIC_HOLLOW_AHEAD = {{1, 1}, {2, 1}, {3, 1}, {1, 2}, {2, 2}, {3, 2}, {2, 3}};
    private static final int[][] SEISMIC_HOLLOW_BELOW = {{-1, -1}, {0, -1}, {1, -1}, {-1, 0}, {0, 0}, {1, 0},
            {-1, 1}, {0, 1}, {1, 1}};

    /**
     * Seismic Sense (earth #12) needs something to feel that the eye cannot see: a stone-brick wall
     * between the caster and the dummies (they are felt THROUGH it), a sheep behind the wall (a
     * passive creature), and a small hollow under the floor ahead (a cavity); the probe's profile
     * puts the hollow right under the caster's feet. Every take first refills those cells, so no
     * other take inherits a hole.
     */
    private static void seismicStage(ServerLevel level, ShowcaseRoster.Take take, int y0, BlockPos.MutableBlockPos p) {
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        for (int[] c : SEISMIC_HOLLOW_AHEAD) set(level, p.set(CASTER_X + c[0], y0 - 2, CASTER_Z + c[1]), dirt);
        for (int[] c : SEISMIC_HOLLOW_BELOW) set(level, p.set(CASTER_X + c[0], y0 - 2, CASTER_Z + c[1]), dirt);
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
            for (int[] c : SEISMIC_HOLLOW_BELOW) set(level, p.set(CASTER_X + c[0], y0 - 2, CASTER_Z + c[1]), air);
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
}
