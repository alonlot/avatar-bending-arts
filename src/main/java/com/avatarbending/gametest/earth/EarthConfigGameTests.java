package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.world.earth.EarthConfig;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthConfigGameTests {
    private EarthConfigGameTests() {}

    /** Without the AvatarBending hook the spec is never loaded and every getter silently returns
     *  its default — this is the only way to tell the difference. */
    @GameTest(template = "empty", batch = "earth_config")
    public static void earthServerConfigIsRegisteredAndLoaded(GameTestHelper helper) {
        helper.assertTrue(EarthConfig.SPEC.isLoaded(),
                EarthConfig.FILE_NAME + " was not loaded: is EarthConfig.register() called from AvatarBending?");
        helper.assertTrue(EarthConfig.journalCapPerPlayer() >= 16, "journal cap below its range");
        helper.assertTrue(EarthConfig.capFor("not_an_earth_ability_3a", 7) == 7,
                "capFor must fall back to the ability default for an unlisted ability");
        helper.succeed();
    }
}
