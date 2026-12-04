package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.item.ScrollItem;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * Plan 1E Task 8: the 13 fire scrolls and which loot tables may hand them out. Runs against the
 * real item registry and the server's real loaded loot tables. Looks scrolls up by registry id
 * (not by FireItems fields) so the tests describe the contract, not the Java field names.
 * Master scrolls must appear in NO loot table (Fire spec section 2; master spec 8.5).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FireScrollGameTests {
    private static final String NOVICE_TABLE = "avatarbending:chests/caldera_town_novice";
    private static final String ADEPT_TABLE = "avatarbending:chests/sun_warrior_adept";
    private static final int ROLLS = 300;

    /** scroll name -> tier. All ability ids are avatarbending:<name> (Fire spec / Plan 1D ids). */
    private static final Map<String, String> SCROLLS = new LinkedHashMap<>();
    static {
        for (String n : new String[]{"fire_fists", "fire_stream", "fireball_barrage", "flame_knives", "blazing_ring"})
            SCROLLS.put(n, "novice");
        for (String n : new String[]{"fire_whip", "fire_blade", "flame_shield", "leg_forms", "flame_charge"})
            SCROLLS.put(n, "adept");
        for (String n : new String[]{"fire_breathing", "jet_propulsion", "lightning", "combustion"})
            SCROLLS.put(n, "master");
    }

    private static Set<String> idsOfTier(String tier) {
        Set<String> out = new TreeSet<>();
        SCROLLS.forEach((n, t) -> { if (t.equals(tier)) out.add("avatarbending:scroll_" + n); });
        return out;
    }

    private static List<ItemStack> roll(ServerLevel level, LootTable table, long seed) {
        return table.getRandomItems(
                new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                        .create(LootContextParamSets.CHEST), seed);
    }

    /** Rolls a chest table many times; returns the set of item ids seen. */
    private static Set<String> rollManyTimes(GameTestHelper helper, ResourceLocation id) {
        ServerLevel level = helper.getLevel();
        LootTable table = level.getServer().getLootData().getLootTable(id);
        Set<String> seen = new TreeSet<>();
        for (int i = 0; i < ROLLS; i++) {
            for (ItemStack stack : roll(level, table, 1000L + i)) {
                seen.add(String.valueOf(ForgeRegistries.ITEMS.getKey(stack.getItem())));
            }
        }
        return seen;
    }

    // (a) all 14 scrolls exist under avatarbending:scroll_<name> and teach avatarbending:<name>
    @GameTest(template = "empty", batch = "firescroll")
    public static void allThirteenFireScrollsAreRegisteredWithTheirAbilityIds(GameTestHelper helper) {
        helper.assertTrue(SCROLLS.size() == 14, "expected 14 scrolls in the table, found " + SCROLLS.size());
        for (String name : SCROLLS.keySet()) {
            ResourceLocation id = new ResourceLocation(AvatarBending.MODID, "scroll_" + name);
            helper.assertTrue(ForgeRegistries.ITEMS.containsKey(id), "item " + id + " is not registered");
            Item item = ForgeRegistries.ITEMS.getValue(id);
            helper.assertTrue(item instanceof ScrollItem, id + " must be a ScrollItem, was " + item);
            String ability = ((ScrollItem) item).abilityId();
            helper.assertTrue(("avatarbending:" + name).equals(ability),
                    id + " must teach avatarbending:" + name + ", teaches " + ability);
            helper.assertTrue(new ItemStack(item).getMaxStackSize() == 1, id + " must stack to 1");
        }
        helper.succeed();
    }

    // (a2) since the Plan 1D merge every scroll's ability is REAL: every registered ScrollItem's
    // ability id resolves in Abilities.REGISTRY to a fire family root, and the tier this class (and
    // the chest tables) file the scroll under is that ability's real required tier.
    @GameTest(template = "empty", batch = "firescroll")
    public static void everyScrollTeachesARegisteredFamilyRootOfTheTierItIsFiledUnder(GameTestHelper helper) {
        Abilities.bootstrap();
        List<String> problems = new ArrayList<>();
        int scrolls = 0;
        for (Item item : ForgeRegistries.ITEMS.getValues()) {
            if (!(item instanceof ScrollItem scroll)) continue;
            // Water/earth/air scrolls (NPC/Avatar lane, ruling N-5) have their own test:
            // gametest.npc.ElementScrollGameTests. This test covers the fire scrolls.
            if (com.avatarbending.registry.ElementScrolls.isElementScroll(item)) continue;
            scrolls++;
            String abilityId = scroll.abilityId();
            Optional<Ability> found = Abilities.REGISTRY.get(abilityId);
            if (found.isEmpty()) { problems.add(ForgeRegistries.ITEMS.getKey(item) + " teaches unregistered " + abilityId); continue; }
            Ability a = found.get();
            if (a.element() != Element.FIRE || a.variant() != AbilityVariant.PRIMARY || !a.family().equals(abilityId))
                problems.add(abilityId + " is not a fire family root");
            String name = abilityId.substring(abilityId.indexOf(':') + 1);
            String filed = SCROLLS.get(name);
            String real = a.requiredTier().name().toLowerCase(Locale.ROOT);
            if (!real.equals(filed)) problems.add("scroll_" + name + " filed as " + filed + ", ability tier is " + real);
        }
        helper.assertTrue(scrolls == SCROLLS.size(), "expected " + SCROLLS.size() + " ScrollItems, found " + scrolls);
        helper.assertTrue(problems.isEmpty(), "scroll/registry mismatches: " + problems);
        helper.succeed();
    }

    // (b) each tier's chest table yields only that tier's scrolls, and every one of them shows up
    @GameTest(template = "empty", batch = "firescroll")
    public static void noviceTableRollsOnlyNoviceScrollsAndAllFiveAppear(GameTestHelper helper) {
        // The chest also holds the Fire Nation equipment pool; this test checks only its scrolls.
        Set<String> seen = new java.util.TreeSet<>(rollManyTimes(helper, new ResourceLocation(NOVICE_TABLE)));
        seen.removeIf(id -> !id.startsWith("avatarbending:scroll_"));
        helper.assertTrue(idsOfTier("novice").containsAll(seen),
                NOVICE_TABLE + " rolled something outside the Novice set: " + seen);
        helper.assertTrue(seen.containsAll(idsOfTier("novice")),
                NOVICE_TABLE + " never rolled some Novice scroll in " + ROLLS + " rolls, saw " + seen);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "firescroll")
    public static void adeptTableRollsOnlyAdeptScrollsAndAllFiveAppear(GameTestHelper helper) {
        // The chest also holds the Fire Nation equipment pool; this test checks only its scrolls.
        Set<String> seen = new java.util.TreeSet<>(rollManyTimes(helper, new ResourceLocation(ADEPT_TABLE)));
        seen.removeIf(id -> !id.startsWith("avatarbending:scroll_"));
        helper.assertTrue(idsOfTier("adept").containsAll(seen),
                ADEPT_TABLE + " rolled something outside the Adept set: " + seen);
        helper.assertTrue(seen.containsAll(idsOfTier("adept")),
                ADEPT_TABLE + " never rolled some Adept scroll in " + ROLLS + " rolls, saw " + seen);
        helper.succeed();
    }

    // (c) spec 8.5 guard: NO avatarbending loot table, rolled many times, ever yields a Master scroll
    @GameTest(template = "empty", batch = "firescroll")
    public static void noLootTableEverRollsAMasterScroll(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // The hand-written Master set PLUS every scroll whose ability the real registry calls Master.
        Set<String> master = new TreeSet<>(idsOfTier("master"));
        Abilities.bootstrap();
        for (Ability a : Abilities.REGISTRY.familyRoots(Element.FIRE)) {
            if (a.requiredTier() == MasteryTier.MASTER) {
                master.add("avatarbending:scroll_" + a.id().substring(a.id().indexOf(':') + 1));
            }
        }
        List<String> rolledIds = new ArrayList<>();
        for (ResourceLocation id : level.getServer().getLootData().getKeys(LootDataType.TABLE)) {
            if (!AvatarBending.MODID.equals(id.getNamespace())) continue;
            LootTable table = level.getServer().getLootData().getLootTable(id);
            if (table.getParamSet() != LootContextParamSets.CHEST) continue; // block/entity tables need extra params
            rolledIds.add(id.toString());
            for (int i = 0; i < ROLLS; i++) {
                for (ItemStack stack : roll(level, table, 5000L + i)) {
                    String item = String.valueOf(ForgeRegistries.ITEMS.getKey(stack.getItem()));
                    helper.assertFalse(master.contains(item), id + " rolled Master scroll " + item);
                }
            }
        }
        helper.assertTrue(rolledIds.size() >= 3, "expected to roll at least the three avatarbending chest tables "
                + "(flame chamber, Novice, Adept), rolled " + rolledIds);
        helper.assertTrue(rolledIds.contains(NOVICE_TABLE) && rolledIds.contains(ADEPT_TABLE),
                "the Novice and Adept tables must be among those rolled: " + rolledIds);
        helper.succeed();
    }
}
