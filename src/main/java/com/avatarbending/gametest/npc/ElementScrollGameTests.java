package com.avatarbending.gametest.npc;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.item.ScrollItem;
import com.avatarbending.registry.ElementScrolls;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * NPC/Avatar spec 4 (ruling N-5): every water/earth/air scroll teaches its own family id; once that
 * family is registered it must be a family root of the same element and tier; the chest tables of a
 * tier roll only that tier's scrolls (and all of them), and never a Master scroll.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class ElementScrollGameTests {
    private static final int ROLLS = 400;

    @GameTest(template = "empty", batch = "elementscroll")
    public static void everyElementScrollTeachesItsFamilyAtItsTier(GameTestHelper helper) {
        Abilities.bootstrap();
        List<String> problems = new ArrayList<>();
        helper.assertTrue(ElementScrolls.entries().size() == 46, "expected 46 element scrolls");
        // Bloodbending is taught only by Hama's scroll (water spec 2.3, water-world C-3/P-7): no generic scroll.
        helper.assertTrue(ElementScrolls.entries().stream().noneMatch(e -> e.family().equals("bloodbending")),
                "a generic bloodbending scroll would bypass Hama's scroll gate");
        for (var e : ElementScrolls.entries()) {
            if (!(e.item().get() instanceof ScrollItem scroll)) { problems.add(e.family() + " is not a ScrollItem"); continue; }
            String id = AvatarBending.MODID + ":" + e.family();
            if (!scroll.abilityId().equals(id)) problems.add(e.family() + " teaches " + scroll.abilityId());
            var found = Abilities.REGISTRY.get(id);
            if (found.isEmpty()) continue; // inert until its element lane merges (spec 4)
            var a = found.get();
            if (a.element() != e.element() || a.variant() != AbilityVariant.PRIMARY || a.requiredTier() != e.tier())
                problems.add(id + " registered as " + a.element() + "/" + a.variant() + "/" + a.requiredTier()
                        + ", scroll filed as " + e.element() + "/" + e.tier());
        }
        helper.assertTrue(problems.isEmpty(), "element scroll mismatches: " + problems);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "elementscroll")
    public static void elementChestTablesRollOnlyTheirTierAndNeverMaster(GameTestHelper helper) {
        for (String element : List.of("water", "earth", "air")) {
            for (MasteryTier tier : List.of(MasteryTier.NOVICE, MasteryTier.ADEPT)) {
                var table = helper.getLevel().getServer().getLootData().getLootTable(new ResourceLocation(
                        AvatarBending.MODID, "chests/" + element + "_scrolls_" + tier.getSerializedName()));
                Set<String> seen = new HashSet<>();
                for (int i = 0; i < ROLLS; i++) {
                    for (ItemStack s : table.getRandomItems(new LootParams.Builder(helper.getLevel()).create(LootContextParamSets.EMPTY))) {
                        if (s.getItem() instanceof ScrollItem scroll) seen.add(scroll.abilityId());
                    }
                }
                Set<String> expected = new HashSet<>();
                for (var e : ElementScrolls.entries()) {
                    if (e.element().getSerializedName().equals(element) && e.tier() == tier)
                        expected.add(AvatarBending.MODID + ":" + e.family());
                }
                helper.assertTrue(seen.equals(expected), element + " " + tier + " table rolled " + seen + ", expected " + expected);
            }
        }
        helper.succeed();
    }
}
