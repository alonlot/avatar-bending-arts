package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.AirState;
import com.avatarbending.core.air.HeadStyle;
import com.avatarbending.core.air.AirCapability;
import com.avatarbending.gametest.AbilityGameTestSupport;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirDataGameTests {

    private AirDataGameTests() {}

    private static AirState populated(AirState s) {
        s.setAttachment(33f);
        s.setKillScore(12f);
        s.setSecondsSinceLastKill(77);
        s.clearTier(0);
        s.clearTier(20);
        s.setTattooed(true);
        s.setHeadStyle(HeadStyle.FOREHEAD);
        s.setStrictVow(true);
        s.setTempleBarred(true);
        s.setGliding(true);
        return s;
    }

    @GameTest(template = "empty")
    public static void airStateSurvivesRealNbtRoundTrip(GameTestHelper helper) {
        ServerPlayer source = AirTestSupport.networkedPlayer(helper);
        ServerPlayer sink = AirTestSupport.networkedPlayer(helper);
        populated(AirTestSupport.airData(source).state());

        CompoundTag tag = AirTestSupport.airData(source).serializeNBT();
        AirTestSupport.airData(sink).deserializeNBT(tag);
        AirState r = AirTestSupport.airData(sink).state();

        helper.assertTrue(Math.abs(r.getAttachment() - 33f) < 1e-4f, "attachment must survive NBT");
        helper.assertTrue(Math.abs(r.getKillScore() - 12f) < 1e-4f, "kill score must survive NBT");
        helper.assertTrue(r.getSecondsSinceLastKill() == 77, "kill window must survive NBT");
        helper.assertTrue(r.isTierCleared(20) && r.clearedTierCount() == 2, "tiers must survive NBT");
        helper.assertTrue(r.isTattooed(), "tattoos must survive NBT");
        helper.assertTrue(r.getHeadStyle() == HeadStyle.FOREHEAD, "head style must survive NBT");
        helper.assertTrue(r.isStrictVow() && r.isTempleBarred() && r.isGliding(), "flags must survive NBT");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void airStateSurvivesDeathCloneButStopsGliding(GameTestHelper helper) {
        ServerPlayer original = AirTestSupport.networkedPlayer(helper);
        ServerPlayer respawned = AirTestSupport.networkedPlayer(helper);
        populated(AirTestSupport.airData(original).state());

        // Real play: Entity.remove() has already invalidated the original's capabilities before
        // the Clone event fires. Without this, a missing reviveCaps() in AirCapability.clone
        // would be hidden because the caps are still live.
        original.invalidateCaps();
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone(respawned, original, true));

        AirState r = AirTestSupport.airData(respawned).state();
        helper.assertTrue(r.isTattooed() && r.clearedTierCount() == 2,
                "tattoos and tiers must survive death (they are the player's, not the body's)");
        helper.assertTrue(Math.abs(r.getAttachment() - 33f) < 1e-4f, "attachment must survive death");
        helper.assertFalse(r.isGliding(), "a dead airbender is not still gliding after respawn");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dimensionCloneKeepsGlidingFlag(GameTestHelper helper) {
        ServerPlayer original = AirTestSupport.networkedPlayer(helper);
        ServerPlayer moved = AirTestSupport.networkedPlayer(helper);
        populated(AirTestSupport.airData(original).state());

        original.invalidateCaps(); // as in real play (Entity.remove), see the death-clone test
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone(moved, original, false));

        helper.assertTrue(AirTestSupport.airData(moved).state().isGliding(),
                "a non-death clone (end portal return) copies gliding unchanged");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void syncOnNetworkedPlayerDoesNotThrow(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer player = AirTestSupport.networkedPlayer(helper);
        populated(AirTestSupport.airData(player).state());
        AirCapability.sync(player); // must queue silently, not NPE
        helper.succeed();
    }

    /** Guards the {@code connection == null} early return in {@link AirCapability#sync}. */
    @GameTest(template = "empty")
    public static void syncOnDetachedPlayerWithoutConnectionDoesNotThrow(GameTestHelper helper) {
        ServerPlayer detached = AbilityGameTestSupport.newDetachedServerPlayer(helper);
        helper.assertTrue(detached.connection == null, "precondition: this player has no connection");
        AirCapability.sync(detached); // would NPE inside Net.sendToClient without the null check
        helper.succeed();
    }
}
