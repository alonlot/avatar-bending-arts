package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.config.WaterConfig;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.core.water.WaterScrollCatalog;
import com.avatarbending.item.water.WaterScrollItem;
import com.avatarbending.registry.WaterWorldItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/**
 * Plan C Task 7: Hama's scroll and its consequences, the config gate, and the
 * six water loot tables. AM-2: the class runs in batch {@value #BATCH}; tests that flip
 * {@code bloodbending.enabled} run alone in their own batches (the config is server-wide and tests
 * in one batch run side by side) and restore the previous value in {@code finally}. Nothing here
 * moves the clock or the weather.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterScrollLootGameTests {

    public static final String BATCH = "water_world_scrolls";
    public static final String BATCH_OFF_TEACH = "water_world_scrolls_off_teach";
    public static final String BATCH_OFF_LOOT = "water_world_scrolls_off_loot";

    static final List<String> TABLES = List.of("agna_qela_novice", "agna_qela_palace", "agna_qela_armory",
            "southern_village", "foggy_swamp", "fire_nation_prison");

    private WaterScrollLootGameTests() {}

    static ResourceLocation table(String name) {
        return new ResourceLocation(AvatarBending.MODID, "chests/water/" + name);
    }

    static List<ItemStack> roll(GameTestHelper helper, String name) {
        LootTable table = helper.getLevel().getServer().getLootData().getLootTable(table(name));
        return table.getRandomItems(new LootParams.Builder(helper.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST));
    }

    private static boolean use(GameTestHelper helper, ServerPlayer player, ItemStack scroll) {
        player.setItemInHand(InteractionHand.MAIN_HAND, scroll);
        ((WaterScrollItem) scroll.getItem()).use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        return scroll.isEmpty();
    }

    // Coordinator ruling N-5: the scroll_<family> items (and their teach/refuse tests) belong to
    // lane-npc-avatar's ElementScrolls; Plan C tests Hama's scroll and the loot tables.

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void hamaScrollRefusesAFirebender(GameTestHelper helper) {
        ServerPlayer firebender = WaterWorldTestSupport.player(helper);
        WaterWorldTestSupport.state(firebender).forceElement(com.avatarbending.core.Element.FIRE);
        WaterWorldTestSupport.state(firebender).setTier(MasteryTier.MASTER);
        boolean consumed = use(helper, firebender, new ItemStack(WaterWorldItems.HAMA_SCROLL.get()));
        helper.assertFalse(WaterWorldTestSupport.state(firebender).hasLearned("avatarbending:bloodbending"),
                "a water scroll is not for another element");
        helper.assertFalse(WaterProfiles.get(firebender).isBloodbender(), "no consequence without learning");
        helper.assertFalse(consumed, "a refused scroll is kept");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void hamaScrollTeachesBloodbendingAndMarksTheBender(GameTestHelper helper) {
        ServerPlayer master = WaterWorldTestSupport.waterBender(helper, MasteryTier.MASTER);
        boolean consumed = use(helper, master, new ItemStack(WaterWorldItems.HAMA_SCROLL.get()));
        helper.assertTrue(WaterWorldTestSupport.state(master).hasLearned("avatarbending:bloodbending"),
                "Hama's scroll teaches bloodbending");
        helper.assertTrue(WaterProfiles.get(master).isBloodbender(), "learning it is permanent: the profile is marked");
        helper.assertTrue(consumed, "the scroll is consumed");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void hamaScrollRefusesBelowMaster(GameTestHelper helper) {
        ServerPlayer adept = WaterWorldTestSupport.waterBender(helper, MasteryTier.ADEPT);
        boolean consumed = use(helper, adept, new ItemStack(WaterWorldItems.HAMA_SCROLL.get()));
        helper.assertFalse(WaterWorldTestSupport.state(adept).hasLearned("avatarbending:bloodbending"), "MASTER only (P-7)");
        helper.assertFalse(WaterProfiles.get(adept).isBloodbender(), "no consequence without learning");
        helper.assertFalse(consumed, "a refused scroll is kept");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH_OFF_TEACH)
    public static void hamaScrollRefusesWhenBloodbendingIsDisabled(GameTestHelper helper) {
        // In-memory override only: .set() writes the toml and Forge's file watcher reload races other tests.
        Boolean was = WaterConfig.overrideBloodbendingEnabled(false);
        try {
            ServerPlayer master = WaterWorldTestSupport.waterBender(helper, MasteryTier.MASTER);
            boolean consumed = use(helper, master, new ItemStack(WaterWorldItems.HAMA_SCROLL.get()));
            helper.assertFalse(WaterWorldTestSupport.state(master).hasLearned("avatarbending:bloodbending"),
                    "with bloodbending.enabled=false the scroll refuses (P-7)");
            helper.assertFalse(WaterProfiles.get(master).isBloodbender(), "and marks no one");
            helper.assertFalse(consumed, "and is kept");
        } finally {
            WaterConfig.overrideBloodbendingEnabled(was);
        }
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void everyWaterLootTableParses(GameTestHelper helper) {
        var keys = helper.getLevel().getServer().getLootData().getKeys(LootDataType.TABLE);
        for (String name : TABLES) {
            helper.assertTrue(keys.contains(table(name)), "loot table " + table(name)
                    + " failed to load -- an unknown item id (e.g. a Plan B rename) drops the whole table");
        }
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void prisonChestYieldsHamasScrollWhileEnabled(GameTestHelper helper) {
        for (int i = 0; i < 20; i++) {
            boolean found = roll(helper, "fire_nation_prison").stream().anyMatch(s -> s.is(WaterWorldItems.HAMA_SCROLL.get()));
            helper.assertTrue(found, "Hama's cell always holds her scroll while bloodbending is enabled");
        }
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH_OFF_LOOT)
    public static void prisonChestNeverYieldsHamasScrollWhenDisabled(GameTestHelper helper) {
        // In-memory override only: .set() writes the toml and Forge's file watcher reload races other tests.
        Boolean was = WaterConfig.overrideBloodbendingEnabled(false);
        try {
            for (int i = 0; i < 50; i++) {
                boolean found = roll(helper, "fire_nation_prison").stream().anyMatch(s -> s.is(WaterWorldItems.HAMA_SCROLL.get()));
                helper.assertFalse(found, "with bloodbending.enabled=false the scroll never generates (P-7)");
            }
        } finally {
            WaterConfig.overrideBloodbendingEnabled(was);
        }
        helper.succeed();
    }

    /**
     * Novice scrolls in the city and the villages, Adept scrolls only in the palace and the armory,
     * Hama's scroll only in the prison, and never a scroll_bloodbending (C-3). Checked by item id,
     * because the scroll_<root> items are lane-npc-avatar's (N-5): until they are registered on
     * this branch the generator leaves them out and only Hama's rule has something to check.
     */
    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void scrollsAppearOnlyAtTheirSites(GameTestHelper helper) {
        for (String name : TABLES) {
            for (int i = 0; i < 100; i++) {
                for (ItemStack stack : roll(helper, name)) {
                    if (stack.is(WaterWorldItems.HAMA_SCROLL.get())) {
                        helper.assertTrue(name.equals("fire_nation_prison"), "Hama's scroll only in the prison, found in " + name);
                    }
                    ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
                    if (id == null || !id.getNamespace().equals(AvatarBending.MODID) || !id.getPath().startsWith("scroll_")) {
                        continue;
                    }
                    String root = id.getPath().substring("scroll_".length());
                    helper.assertFalse(root.equals(WaterScrollCatalog.BLOODBENDING),
                            "scroll_bloodbending must never generate; Hama's scroll is the only source (C-3), found in " + name);
                    helper.assertTrue(WaterScrollCatalog.all().containsKey(root), "not a water scroll: " + id + " in " + name);
                    MasteryTier tier = WaterScrollCatalog.tierOf(root);
                    boolean adeptSite = name.equals("agna_qela_palace") || name.equals("agna_qela_armory");
                    helper.assertTrue(adeptSite == (tier == MasteryTier.ADEPT),
                            "Novice scrolls in the city and villages, Adept only in the palace and armory: "
                                    + root + " found in " + name);
                }
            }
        }
        helper.succeed();
    }
}
