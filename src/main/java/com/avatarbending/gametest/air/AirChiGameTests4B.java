package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.air.AirData;
import com.avatarbending.core.air.bending.AirChiRegen;
import com.avatarbending.gametest.AbilityGameTestSupport;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Plan 4B Task 7 (R-CHIWIRE): BenderCapability's chi tick routes airbenders through AirChiRegen. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirChiGameTests4B {
    static final String BATCH = "air_chi_4b";

    private AirChiGameTests4B() {}

    private static BenderState attachedAirbender(ServerPlayer p, float attachment) {
        BenderState s = BenderData.of(p).resolve().orElseThrow().state();
        s.forceElement(Element.AIR);
        s.chi().setAbsolute(10f);
        AirData.of(p).resolve().orElseThrow().state().setAttachment(attachment);
        return s;
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void anAttachedAirbenderRegeneratesThroughTheAirBranch(GameTestHelper helper) {
        AbilityGameTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer p = AbilityGameTestSupport.newDetachedServerPlayer(helper);
        BenderState s = attachedAirbender(p, 100f);                       // worst band: 0.3..0.7
        p.tickCount = AirChiRegen.SAMPLE_EVERY;                            // a sampling tick
        BenderCapability.tickPlayer(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
        float gained = s.chi().get() - 10f;
        float plain = 0.25f * AirChiRegen.SAMPLE_EVERY;                    // what the un-wired line would give (2.5)
        helper.assertTrue(gained > 0f, "air regen is never zero (spec 1)");
        helper.assertTrue(gained < plain - 0.1f,
                "attachment 100 must cut regen below the plain 0.25/tick x 10 (got " + gained + ")");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void airRegenIsPaidOnlyOnSamplingTicks(GameTestHelper helper) {
        AbilityGameTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer p = AbilityGameTestSupport.newDetachedServerPlayer(helper);
        BenderState s = attachedAirbender(p, 0f);
        p.tickCount = AirChiRegen.SAMPLE_EVERY + 1;                        // between samples
        BenderCapability.tickPlayer(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
        helper.assertTrue(s.chi().get() == 10f, "no flat 0.25 on a non-sampling tick (got " + s.chi().get() + ")");
        helper.succeed();
    }
}
