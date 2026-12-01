package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootDataManager;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthLootGameTests {
    private EarthLootGameTests() {}

    /** A table with an unknown item id or bad JSON fails to load and resolves to LootTable.EMPTY. */
    @GameTest(template = "empty", batch = "earth_loot")
    public static void everyEarthChestTableLoads(GameTestHelper helper) {
        LootDataManager loot = helper.getLevel().getServer().getLootData();
        int count = 0;
        for (ResourceLocation id : loot.getKeys(LootDataType.TABLE)) {
            if (!id.getNamespace().equals(AvatarBending.MODID) || !id.getPath().startsWith("chests/earth_")) continue;
            count++;
            helper.assertTrue(loot.getLootTable(id) != LootTable.EMPTY, id + " failed to load");
        }
        helper.assertTrue(count >= 3, "town, Omashu and Earth Rumble tables (found " + count + ")");
        helper.succeed();
    }
}
