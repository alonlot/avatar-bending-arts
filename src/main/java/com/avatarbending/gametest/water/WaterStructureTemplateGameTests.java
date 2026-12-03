package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.water.ChiPathNodeBlock;
import com.avatarbending.block.water.TrainingTargetBlock;
import com.avatarbending.block.water.WaterBendingTarget;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.CanalLockGeometry;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.entity.water.SpiritKoi;
import com.avatarbending.registry.WaterWorldBlocks;
import com.avatarbending.registry.WaterWorldEntities;
import com.avatarbending.worldgen.water.AwakeningDrill;
import com.avatarbending.worldgen.water.HealingHutTrial;
import com.avatarbending.worldgen.water.SpiritOasisRite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;

/**
 * Plan C structure checks: every water template loads at the size the structure contracts
 * declare (docs/superpowers/sdd/water-world/structure-contracts.md), carries its mechanism and
 * chest counts, and the mechanism pieces work when placed from their real templates -- which is
 * what proves the Python builds and the Java blocks agree (geometry, properties, lighting).
 *
 * <p>Big templates are scanned through their public API ({@code filterBlocks}) and, for ids that
 * are not registered yet (Plan B's markers, skiffs and spring, AM-11/AM-12), through the raw NBT
 * file on the data pack path: an unknown block id reads as air once loaded, so only the file
 * still names it. Only the mechanism pieces are placed as GameTest plots (AM-3: under terrain
 * near y -60, so freeze and snow checks rest on block light alone, as ruling C-5 intends).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterStructureTemplateGameTests {

    /** AM-2: Plan C tests never run in the default batch. This batch does not move the clock. */
    public static final String BATCH = "water_world_templates";
    /** The real-template mechanism runs, each in its own batch (their searches reach 20 blocks). */
    public static final String BATCH_LOCK = "water_world_templates_lock";
    public static final String BATCH_SCHOOL = "water_world_templates_school";
    public static final String BATCH_HUT = "water_world_templates_hut";
    public static final String BATCH_OASIS = "water_world_templates_oasis";
    /** Sets a full-moon night; {@link WaterWorldBatchHygiene} restores the day afterwards. */
    public static final String BATCH_OASIS_MOON = "water_world_templates_oasis_moon";

    static final String NOVICE_LOOT = "avatarbending:chests/water/agna_qela_novice";
    static final String PALACE_LOOT = "avatarbending:chests/water/agna_qela_palace";
    static final String ARMORY_LOOT = "avatarbending:chests/water/agna_qela_armory";
    static final String SOUTHERN_LOOT = "avatarbending:chests/water/southern_village";
    static final String SWAMP_LOOT = "avatarbending:chests/water/foggy_swamp";
    static final String PRISON_LOOT = "avatarbending:chests/water/fire_nation_prison";

    /** Every template under data/avatarbending/structures/water/ (pieces are GameTest-only, AM-7). */
    static final List<String> WATER_TEMPLATES = List.of("water/agna_qela", "water/southern_village_raided",
            "water/southern_village_rebuilt", "water/foggy_swamp_village", "water/banyan_grove_tree",
            "water/fire_nation_prison", "water/pieces/arena", "water/pieces/canal_lock",
            "water/pieces/agna_qela_palace", "water/pieces/agna_qela_armory", "water/pieces/pakku_school",
            "water/pieces/healing_hut", "water/pieces/spirit_oasis");

    private WaterStructureTemplateGameTests() {}

    // ------------------------------------------------------------------ shared

    static StructureTemplate template(GameTestHelper helper, String path, int x, int y, int z) {
        ResourceLocation id = new ResourceLocation(AvatarBending.MODID, path);
        StructureTemplate template = helper.getLevel().getStructureManager().get(id).orElse(null);
        helper.assertTrue(template != null, "template " + id + " must load from data/avatarbending/structures/");
        Vec3i size = template.getSize();
        helper.assertTrue(size.getX() == x && size.getY() == y && size.getZ() == z,
                id + " must be " + x + "x" + y + "x" + z + " as the structure contracts declare, got " + size);
        return template;
    }

    static int count(StructureTemplate template, Block block) {
        return template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), block).size();
    }

    static List<StructureTemplate.StructureBlockInfo> blocks(StructureTemplate template, Block block) {
        return template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), block);
    }

    /** The loot table each chest of the template names (block-entity NBT {@code LootTable}), by table. */
    static Map<String, Integer> chestLoot(StructureTemplate template) {
        Map<String, Integer> tables = new HashMap<>();
        for (StructureTemplate.StructureBlockInfo chest : blocks(template, Blocks.CHEST)) {
            String table = chest.nbt() == null ? "" : chest.nbt().getString("LootTable");
            tables.merge(table, 1, Integer::sum);
        }
        return tables;
    }

    /** The template file as written by its build script (unknown ids intact). */
    static CompoundTag raw(GameTestHelper helper, String path) {
        ResourceLocation file = new ResourceLocation(AvatarBending.MODID, "structures/" + path + ".nbt");
        try (InputStream in = helper.getLevel().getServer().getResourceManager().open(file)) {
            return NbtIo.readCompressed(in);
        } catch (IOException e) {
            throw new GameTestAssertException("cannot read " + file + ": " + e);
        }
    }

    /** Block count by palette id string (AM-12: works for ids that are not registered yet). */
    static int countById(CompoundTag raw, Predicate<String> id) {
        ListTag palette = raw.getList("palette", Tag.TAG_COMPOUND);
        boolean[] match = new boolean[palette.size()];
        for (int i = 0; i < palette.size(); i++) match[i] = id.test(palette.getCompound(i).getString("Name"));
        int n = 0;
        ListTag blocks = raw.getList("blocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < blocks.size(); i++) {
            if (match[blocks.getCompound(i).getInt("state")]) n++;
        }
        return n;
    }

    static int countById(CompoundTag raw, String id) {
        return countById(raw, id::equals);
    }

    /** Every palette id the template places (with at least one block). */
    static Set<String> paletteIds(CompoundTag raw) {
        ListTag palette = raw.getList("palette", Tag.TAG_COMPOUND);
        Set<Integer> used = new HashSet<>();
        ListTag blocks = raw.getList("blocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < blocks.size(); i++) used.add(blocks.getCompound(i).getInt("state"));
        Set<String> ids = new TreeSet<>();
        for (int i : used) ids.add(palette.getCompound(i).getString("Name"));
        return ids;
    }

    static int countEntities(CompoundTag raw, String id) {
        ListTag entities = raw.getList("entities", Tag.TAG_COMPOUND);
        int n = 0;
        for (int i = 0; i < entities.size(); i++) {
            if (id.equals(entities.getCompound(i).getCompound("nbt").getString("id"))) n++;
        }
        return n;
    }

    /** The snowy-plains biome's own freeze/snow rules, applied at a real position in the test. */
    static Biome snowyPlains(GameTestHelper helper) {
        return helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME)
                .getHolderOrThrow(Biomes.SNOWY_PLAINS).value();
    }

    private static boolean frozenId(String id) {
        String path = id.substring(id.indexOf(':') + 1);
        return path.contains("ice") || path.contains("snow");
    }

    // ------------------------------------------------------------------ Task 1

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void waterArenaTemplateLoads(GameTestHelper helper) {
        template(helper, "water/pieces/arena", 24, 12, 24);
        helper.succeed();
    }

    /**
     * Phase-2 rule: a GameTest loads every template by id. {@code FireWorldGameTests
     * .everyAvatarbendingTemplateLoadsAndEveryPoolElementResolves} loads every avatarbending .nbt
     * generically; this pins the water folder's exact contents, so a misfiled or missing water
     * template cannot pass vacuously.
     */
    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void everyWaterTemplateLoadsById(GameTestHelper helper) {
        var files = helper.getLevel().getServer().getResourceManager().listResources("structures/water",
                id -> id.getNamespace().equals(AvatarBending.MODID) && id.getPath().endsWith(".nbt"));
        Set<String> found = new TreeSet<>();
        for (ResourceLocation file : files.keySet()) {
            String path = file.getPath();
            found.add(path.substring("structures/".length(), path.length() - ".nbt".length()));
        }
        helper.assertTrue(found.equals(new TreeSet<>(WATER_TEMPLATES)),
                "structures/water must hold exactly " + new TreeSet<>(WATER_TEMPLATES) + ", found " + found);
        for (String path : found) {
            helper.assertTrue(helper.getLevel().getStructureManager().get(new ResourceLocation(AvatarBending.MODID, path))
                    .map(t -> !t.getSize().equals(Vec3i.ZERO)).orElse(false), "template " + path + " must load by id");
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------ Task 8: Agna Qel'a + canal lock

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void agnaQelaTemplateLoads(GameTestHelper helper) {
        StructureTemplate city = template(helper, "water/agna_qela", 112, 92, 112);
        helper.assertTrue(count(city, WaterWorldBlocks.CANAL_LOCK_STONE.get()) == 1, "the city has its canal lock");
        helper.assertTrue(count(city, WaterWorldBlocks.CANAL_LOCK_GATE.get()) == 9, "the lock's upper gate starts shut (3x3)");
        helper.assertTrue(count(city, WaterWorldBlocks.TRAINING_TARGET.get()) == 8, "Pakku's school: eight targets");
        helper.assertTrue(count(city, WaterWorldBlocks.MASTERS_LECTERN.get()) == 1, "Pakku's school: one lectern");
        helper.assertTrue(count(city, WaterWorldBlocks.CHI_PATH_MANNEQUIN.get()) == 2, "two healing huts, one mannequin each");
        helper.assertTrue(count(city, WaterWorldBlocks.CHI_PATH_NODE.get()) == 20, "two figures of 6 route + 4 branch nodes");
        helper.assertTrue(count(city, WaterWorldBlocks.MOON_GATE_THRESHOLD.get()) == 1, "the oasis offering stone");
        helper.assertTrue(count(city, WaterWorldBlocks.MOON_GATE_ARC.get()) == 4, "the moon gate's four arcs");
        helper.assertTrue(count(city, WaterWorldBlocks.TOTEM_POLE.get()) >= 12, "the palace stair is flanked by totem poles");
        helper.assertTrue(count(city, Blocks.BONE_BLOCK) >= 300, "whale-bone ribs in every large span");
        helper.assertTrue(count(city, Blocks.BLUE_ICE) >= 200, "the ice gate and the offshore spike field are blue ice");
        Map<String, Integer> loot = chestLoot(city);
        helper.assertTrue(loot.equals(Map.of(NOVICE_LOOT, 5, PALACE_LOOT, 2, ARMORY_LOOT, 1)),
                "city chests: 5 novice (houses), 2 palace, 1 armory; got " + loot);
        CompoundTag raw = raw(helper, "water/agna_qela");
        helper.assertTrue(countEntities(raw, "avatarbending:spirit_koi") == 2, "Tui and La swim in the city's oasis");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void canalLockPieceTemplateLoads(GameTestHelper helper) {
        StructureTemplate lock = template(helper, "water/pieces/canal_lock", 15, 9, 6);
        helper.assertTrue(count(lock, WaterWorldBlocks.CANAL_LOCK_STONE.get()) == 1, "one lock stone");
        helper.assertTrue(count(lock, WaterWorldBlocks.CANAL_LOCK_GATE.get()) == 9, "the upper gate starts shut (3x3)");
        helper.succeed();
    }

    /** The real lock piece rises, and its risen surface stays liquid under snowy-plains rules. */
    @GameTest(template = "water/pieces/canal_lock", timeoutTicks = 200, batch = BATCH_LOCK)
    public static void canalLockRisesInTheRealTemplate(GameTestHelper helper) {
        WaterWorldTestSupport.seal(helper, false);
        BlockPos stone = WaterWorldTestSupport.findOne(helper, s -> s.is(WaterWorldBlocks.CANAL_LOCK_STONE.get()), "lock stone");
        Direction facing = helper.getBlockState(stone).getValue(HorizontalDirectionalBlock.FACING);
        ServerPlayer bender = WaterWorldTestSupport.waterBender(helper, MasteryTier.NOVICE);
        ((WaterBendingTarget) helper.getBlockState(stone).getBlock())
                .onWaterBending(helper.getLevel(), helper.absolutePos(stone), bender, WaterPhase.LIQUID);
        Biome snowy = snowyPlains(helper);
        helper.succeedWhen(() -> {
            CanalLockGameTests.assertHigh(helper, stone, facing);
            for (CanalLockGeometry.Cell c : CanalLockGeometry.layer(CanalLockGeometry.LAYERS - 1)) {
                BlockPos abs = helper.absolutePos(CanalLockGameTests.rel(stone, facing, c.along(), c.inward(), c.up()));
                helper.assertFalse(snowy.shouldFreeze(helper.getLevel(), abs),
                        "the risen surface must never freeze in the snow (block light "
                                + helper.getLevel().getBrightness(LightLayer.BLOCK, abs) + " at " + abs + ")");
            }
        });
    }

    // ------------------------------------------------------------------ Task 9: palace + armory

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void palaceAndArmoryTemplatesLoad(GameTestHelper helper) {
        StructureTemplate palace = template(helper, "water/pieces/agna_qela_palace", 57, 60, 44);
        helper.assertTrue(count(palace, WaterWorldBlocks.TOTEM_POLE.get()) >= 12, "the grand staircase is flanked by totem poles");
        helper.assertTrue(count(palace, Blocks.BONE_BLOCK) >= 30, "the hall's arch on four pillars is whale bone");
        helper.assertTrue(chestLoot(palace).equals(Map.of(PALACE_LOOT, 2)), "two palace chests, got " + chestLoot(palace));
        StructureTemplate armory = template(helper, "water/pieces/agna_qela_armory", 20, 16, 30);
        helper.assertTrue(count(armory, Blocks.BONE_BLOCK) >= 40, "whale-bone roof beams span the armory");
        helper.assertTrue(chestLoot(armory).equals(Map.of(ARMORY_LOOT, 1)), "one armory chest, got " + chestLoot(armory));
        helper.succeed();
    }

    // ------------------------------------------------------------------ Task 10: school + healing hut

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void schoolAndHutTemplatesLoad(GameTestHelper helper) {
        StructureTemplate school = template(helper, "water/pieces/pakku_school", 19, 13, 28);
        List<StructureTemplate.StructureBlockInfo> targets = blocks(school, WaterWorldBlocks.TRAINING_TARGET.get());
        Set<Integer> postures = new HashSet<>();
        for (StructureTemplate.StructureBlockInfo t : targets) postures.add(t.state().getValue(TrainingTargetBlock.POSTURE));
        helper.assertTrue(targets.size() == 8 && postures.size() == 8, "one target per scroll posture, got " + postures);
        helper.assertTrue(count(school, WaterWorldBlocks.MASTERS_LECTERN.get()) == 1, "one master's lectern");
        helper.assertTrue(chestLoot(school).equals(Map.of(NOVICE_LOOT, 1)), "one novice chest, got " + chestLoot(school));
        StructureTemplate hut = template(helper, "water/pieces/healing_hut", 9, 15, 10);
        helper.assertTrue(count(hut, WaterWorldBlocks.CHI_PATH_MANNEQUIN.get()) == 1, "one mannequin per hut");
        List<StructureTemplate.StructureBlockInfo> nodes = blocks(hut, WaterWorldBlocks.CHI_PATH_NODE.get());
        long branches = nodes.stream().filter(n -> n.state().getValue(ChiPathNodeBlock.BRANCH)).count();
        helper.assertTrue(nodes.size() == 10 && branches == 4, "six route nodes and four branches, got "
                + (nodes.size() - branches) + " + " + branches);
        helper.assertTrue(chestLoot(hut).equals(Map.of(NOVICE_LOOT, 1)), "one novice chest, got " + chestLoot(hut));
        helper.succeed();
    }

    @GameTest(template = "water/pieces/pakku_school", timeoutTicks = AwakeningTrialGameTests.DRILL_TIMEOUT,
            batch = BATCH_SCHOOL)
    public static void awakeningDrillPassesInThePakkuSchoolTemplate(GameTestHelper helper) {
        WaterWorldTestSupport.seal(helper, false);
        BlockPos lectern = WaterWorldTestSupport.findOne(helper, s -> s.is(WaterWorldBlocks.MASTERS_LECTERN.get()), "lectern");
        List<BlockPos> targets = WaterWorldTestSupport.findAll(helper, s -> s.getBlock() instanceof TrainingTargetBlock);
        ServerPlayer student = WaterWorldTestSupport.player(helper);
        helper.useBlock(lectern, student);
        helper.assertTrue(AwakeningDrill.isActive(helper.getLevel(), helper.absolutePos(lectern)),
                "the school's lectern must find all eight of the courtyard's targets");
        AwakeningTrialGameTests.strikeEveryLitTarget(helper, student, targets);
        helper.succeedWhen(() -> helper.assertTrue(WaterWorldTestSupport.state(student).getElement() == Element.WATER,
                "the drill in the real courtyard awakens water"));
    }

    @GameTest(template = "water/pieces/healing_hut", batch = BATCH_HUT)
    public static void healingTrialPassesInTheHutTemplate(GameTestHelper helper) {
        WaterWorldTestSupport.seal(helper, false);
        BlockPos head = WaterWorldTestSupport.findOne(helper, s -> s.is(WaterWorldBlocks.CHI_PATH_MANNEQUIN.get()), "mannequin");
        ServerPlayer adept = WaterWorldTestSupport.waterBender(helper, MasteryTier.ADEPT);
        helper.useBlock(head, adept);
        helper.assertTrue(HealingHutTrial.isActive(adept), "the hut's mannequin must accept its carved figure");
        for (BlockPos node : HealingHutTrialGameTests.route(helper)) helper.useBlock(node, adept);
        BenderState state = WaterWorldTestSupport.state(adept);
        helper.assertTrue(state.hasLearned(HealingHutTrial.HEALING_ID) && state.getTier() == MasteryTier.MASTER,
                "the hut's carved figure is a well-formed route that teaches Healing");
        helper.succeed();
    }

    // ------------------------------------------------------------------ Task 11: the Spirit Oasis

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void spiritOasisTemplateLoads(GameTestHelper helper) {
        StructureTemplate oasis = template(helper, "water/pieces/spirit_oasis", 49, 40, 17);
        helper.assertTrue(count(oasis, WaterWorldBlocks.MOON_GATE_THRESHOLD.get()) == 1, "the offering stone beneath the gate");
        helper.assertTrue(count(oasis, WaterWorldBlocks.MOON_GATE_ARC.get()) == 4, "the moon gate's four rounded corners");
        CompoundTag raw = raw(helper, "water/pieces/spirit_oasis");
        for (String frozen : List.of("minecraft:ice", "minecraft:snow", "minecraft:snow_block", "minecraft:powder_snow")) {
            helper.assertTrue(countById(raw, frozen) == 0, "no ice, no snow inside the oasis: found " + frozen);
        }
        helper.assertTrue(countById(raw, "avatarbending:spirit_oasis_spring") == 1,
                "Plan B's spring sits at the pond's edge (by id, AM-11)");
        helper.assertTrue(countEntities(raw, "avatarbending:spirit_koi") == 2, "Tui and La are in the template");
        helper.succeed();
    }

    /** Snowy-plains rules at every surface of the real oasis: no freezing water, no settling snow. */
    @GameTest(template = "water/pieces/spirit_oasis", timeoutTicks = 200, batch = BATCH_OASIS)
    public static void spiritOasisNeverFreezesOrSnows(GameTestHelper helper) {
        WaterWorldTestSupport.seal(helper, false);
        Biome snowy = snowyPlains(helper);
        ServerLevel level = helper.getLevel();
        Map<Long, BlockPos> tops = new HashMap<>();
        helper.forEveryBlockInStructure(pos -> {
            BlockState s = helper.getBlockState(pos);
            if (s.isAir() || s.is(Blocks.LIGHT)) return;
            long key = (((long) pos.getX()) << 32) ^ (pos.getZ() & 0xffffffffL);
            BlockPos top = tops.get(key);
            if (top == null || pos.getY() > top.getY()) tops.put(key, pos.immutable());
        });
        helper.succeedWhen(() -> {
            int checked = 0;
            for (BlockPos top : tops.values()) {
                BlockState s = helper.getBlockState(top);
                if (s.is(Blocks.PACKED_ICE) || s.is(Blocks.QUARTZ_BLOCK) || s.is(WaterWorldBlocks.MOON_GATE_ARC.get())) continue;
                BlockPos abs = helper.absolutePos(top);
                if (s.is(Blocks.WATER)) {
                    helper.assertFalse(snowy.shouldFreeze(level, abs), "the pond must never freeze: " + abs
                            + " block light " + level.getBrightness(LightLayer.BLOCK, abs));
                } else {
                    helper.assertFalse(snowy.shouldSnow(level, abs.above()), "no snow may settle in the oasis: "
                            + abs.above() + " on " + s + ", block light " + level.getBrightness(LightLayer.BLOCK, abs.above()));
                }
                checked++;
            }
            helper.assertTrue(checked > 400, "the interior surfaces were all examined (" + checked + ")");
        });
    }

    @GameTest(template = "water/pieces/spirit_oasis", batch = BATCH_OASIS)
    public static void spiritOasisTemplateSpawnsTuiAndLa(GameTestHelper helper) {
        WaterWorldTestSupport.seal(helper, false);
        BlockPos threshold = WaterWorldTestSupport.findOne(helper,
                s -> s.is(WaterWorldBlocks.MOON_GATE_THRESHOLD.get()), "threshold");
        // Only this plot's own koi: a radius search from the threshold would reach a neighbouring plot's pond.
        List<SpiritKoi> koi = helper.getLevel().getEntitiesOfClass(SpiritKoi.class, WaterWorldTestSupport.bounds(helper));
        helper.assertTrue(koi.size() == 2, "Tui and La both swim in the pond, found " + koi.size());
        helper.assertTrue(koi.stream().anyMatch(k -> k.getVariant() == SpiritKoi.TUI)
                && koi.stream().anyMatch(k -> k.getVariant() == SpiritKoi.LA), "one white Tui, one black La");
        helper.succeed();
    }

    /** The real threshold, under the real gate, takes a healer's full-moon offering and arms the rite. */
    @GameTest(template = "water/pieces/spirit_oasis", batch = BATCH_OASIS_MOON)
    public static void spiritOasisThresholdAcceptsAFullMoonOffering(GameTestHelper helper) {
        helper.setDayTime(SpiritOasisGameTests.FULL_MOON_NIGHT);
        WaterWorldTestSupport.seal(helper, false);
        BlockPos threshold = WaterWorldTestSupport.findOne(helper,
                s -> s.is(WaterWorldBlocks.MOON_GATE_THRESHOLD.get()), "threshold");
        helper.assertTrue(helper.getBlockState(threshold.above()).isAir() || helper.getBlockState(threshold.above()).is(Blocks.LIGHT),
                "the offering stone is open to the gate (AM-18)");
        ServerPlayer healer = WaterWorldTestSupport.waterBender(helper, MasteryTier.MASTER, HealingHutTrial.HEALING_ID);
        ItemStack offering = new ItemStack(Items.COOKED_COD);
        healer.setItemInHand(InteractionHand.MAIN_HAND, offering);
        helper.useBlock(threshold, healer);
        helper.assertTrue(offering.isEmpty(), "the offering is placed beneath the gate (consumed)");
        helper.assertTrue(WaterProfiles.get(healer).hasOasisBlessing(helper.getLevel().getGameTime()),
                "a full-moon offering at the real gate grants the lunar blessing");
        helper.assertTrue(SpiritOasisRite.isRiteArmed(helper.getLevel(), healer), "and arms the rite");
        helper.assertTrue(WaterWorldTestSupport.state(healer).hasLearned(SpiritOasisRite.PHASE_CHANGE_ID),
                "an armed offering teaches Phase Change (AM-14)");
        helper.succeed();
    }

    // ------------------------------------------------------------------ Task 12: the Southern village

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void southernVillageTemplatesLoad(GameTestHelper helper) {
        for (String variant : List.of("southern_village_raided", "southern_village_rebuilt")) {
            boolean raided = variant.endsWith("raided");
            StructureTemplate village = template(helper, "water/" + variant, raided ? 104 : 80, raided ? 34 : 28,
                    raided ? 64 : 80);
            CompoundTag raw = raw(helper, "water/" + variant);
            // AM-12: Plan B's markers by id string (they read as air until Plan B registers them).
            int starts = countById(raw, "avatarbending:ice_dodging_start");
            int finishes = countById(raw, "avatarbending:ice_dodging_finish");
            helper.assertTrue(starts == 3 && finishes == 3, variant
                    + ": the ice-dodging lane has start and finish markers across its width, got " + starts + "/" + finishes);
            helper.assertTrue(chestLoot(village).equals(Map.of(SOUTHERN_LOOT, 2)),
                    variant + ": two Southern chests, got " + chestLoot(village));
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------ Task 13: the Foggy Swamp village

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void foggySwampVillageTemplateLoads(GameTestHelper helper) {
        StructureTemplate village = template(helper, "water/foggy_swamp_village", 72, 30, 72);
        CompoundTag raw = raw(helper, "water/foggy_swamp_village");
        helper.assertTrue(countById(raw, WaterStructureTemplateGameTests::frozenId) == 0,
                "no ice or snow anywhere in the swamp, found " + paletteIds(raw).stream().filter(
                        WaterStructureTemplateGameTests::frozenId).toList());
        helper.assertTrue(countById(raw, "minecraft:water") == 0, "the swamp provides its own water; the template writes none");
        Map<String, Integer> loot = chestLoot(village);
        helper.assertTrue(!loot.isEmpty() && loot.keySet().equals(Set.of(SWAMP_LOOT)), "swamp chests roll the swamp table, got " + loot);
        helper.assertTrue(countEntities(raw, "avatarbending:swamp_skiff") == 4, "four skiffs moored beneath the huts");
        helper.succeed();
    }

    // ------------------------------------------------------------------ Task 14: the banyan-grove tree

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void banyanGroveTreeTemplateLoads(GameTestHelper helper) {
        StructureTemplate tree = template(helper, "water/banyan_grove_tree", 96, 52, 96);
        List<StructureTemplate.StructureBlockInfo> seats = blocks(tree, WaterWorldBlocks.SWAMP_ELDER_SEAT.get());
        helper.assertTrue(seats.size() == 1, "the elder sits in the root chamber, found " + seats.size() + " seats");
        helper.assertTrue(seats.get(0).state().getValue(HorizontalDirectionalBlock.FACING) == Direction.SOUTH,
                "the elder faces the chamber's south entrance");
        helper.assertTrue(count(tree, Blocks.CHEST) == 0, "the tree holds no chest");
        CompoundTag raw = raw(helper, "water/banyan_grove_tree");
        helper.assertTrue(countById(raw, WaterStructureTemplateGameTests::frozenId) == 0, "no ice or snow in the swamp");
        helper.succeed();
    }

    // ------------------------------------------------------------------ Task 15: the prison ruin

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void fireNationPrisonTemplateLoads(GameTestHelper helper) {
        StructureTemplate prison = template(helper, "water/fire_nation_prison", 27, 14, 21);
        CompoundTag raw = raw(helper, "water/fire_nation_prison");
        List<String> wet = paletteIds(raw).stream().filter(id -> frozenId(id) || id.contains("water")
                || id.contains("cauldron") || id.contains("kelp") || id.contains("seagrass")).toList();
        helper.assertTrue(wet.isEmpty(), "the prison was built to keep water away from its inmates, found " + wet);
        List<StructureTemplate.StructureBlockInfo> chests = blocks(prison, Blocks.CHEST);
        helper.assertTrue(chests.size() == 1 && chests.get(0).nbt() != null
                        && PRISON_LOOT.equals(chests.get(0).nbt().getString("LootTable")),
                "exactly one chest, Hama's, with the prison loot table; got " + chestLoot(prison));
        helper.succeed();
    }

    /** All the templates' chests, for {@code WaterWorldgenGameTests}. */
    static List<String> chestTables(StructureTemplate template) {
        List<String> tables = new ArrayList<>();
        for (StructureTemplate.StructureBlockInfo chest : blocks(template, Blocks.CHEST)) {
            tables.add(chest.nbt() == null ? "" : chest.nbt().getString("LootTable"));
        }
        return tables;
    }
}
