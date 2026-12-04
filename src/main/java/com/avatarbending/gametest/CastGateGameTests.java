package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.network.CUseAbilityPacket;
import com.avatarbending.server.combat.timing.CastGate;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/**
 * The player cast lock and input buffer (fight-feel spec 1.1) through {@link CUseAbilityPacket#release}, the
 * player input path. Fire Fists is a LIGHT, gated ability: 5 ticks of lock, a press in the last 4 ticks is queued.
 *
 * <p>The players are detached (never added to the level), so nothing ticks their cooldowns or chi: the test
 * clears the cooldown by hand and counts casts by the chi spent (6 per uncharged Fire Fists). It makes no
 * assumption about where the plot is.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class CastGateGameTests {
    private static final String FIRE_FISTS_ID = "avatarbending:fire_fists";
    private static final float BASE_CHI = 6f;

    private CastGateGameTests() {}

    @GameTest(template = "empty", batch = "castgate")
    public static void aLightCastPressedTwiceWithinThreeTicksFiresOnce(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        helper.assertTrue(CUseAbilityPacket.release(player, FIRE_FISTS_ID, 0f).fired(), "the first press fires");
        clearCooldown(player);
        helper.assertFalse(CUseAbilityPacket.release(player, FIRE_FISTS_ID, 0f).fired(),
                "a second press on the same tick is dropped by the cast lock");
        helper.assertTrue(CastGate.locked(player), "the caster is committed after a gated cast");
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(casts(player) == 1, "within 3 ticks Fire Fists fired once, casts=" + casts(player));
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "castgate")
    public static void aPressInTheBufferWindowFiresAtTheCancelTick(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        helper.assertTrue(CUseAbilityPacket.release(player, FIRE_FISTS_ID, 0f).fired(), "the first press fires");
        clearCooldown(player);
        helper.runAfterDelay(3, () -> {
            helper.assertFalse(CUseAbilityPacket.release(player, FIRE_FISTS_ID, 0f).fired(),
                    "a press 3 ticks into the lock is queued, not fired");
            helper.assertTrue(casts(player) == 1, "still one cast right after the buffered press");
        });
        helper.runAfterDelay(4, () -> helper.assertTrue(casts(player) == 1,
                "the buffered cast waits for the cancel point (cast + 5), casts=" + casts(player)));
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(casts(player) == 2, "the buffered cast fired once, casts=" + casts(player));
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "castgate")
    public static void clearingTheGateDropsTheQueuedCast(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        helper.assertTrue(CUseAbilityPacket.release(player, FIRE_FISTS_ID, 0f).fired(), "the first press fires");
        clearCooldown(player);
        helper.runAfterDelay(2, () -> {
            CUseAbilityPacket.release(player, FIRE_FISTS_ID, 0f); // queued
            CastGate.clear(player.getUUID()); // death / logout / dimension change
        });
        helper.runAfterDelay(9, () -> {
            helper.assertTrue(casts(player) == 1, "a cleared queue never fires, casts=" + casts(player));
            helper.assertFalse(CastGate.locked(player), "a cleared lock is released");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------

    private static int casts(ServerPlayer player) {
        return Math.round((BenderState.DEFAULT_MAX_CHI - state(player).chi().get()) / BASE_CHI);
    }

    private static BenderState state(ServerPlayer player) {
        return BenderData.of(player).resolve()
                .orElseThrow(() -> new IllegalStateException("BenderData not attached")).state();
    }

    private static void clearCooldown(ServerPlayer player) {
        var cooldowns = state(player).cooldowns();
        for (int i = 0; i < 10_000 && !cooldowns.isReady(FIRE_FISTS_ID); i++) cooldowns.tick();
    }

    private static ServerPlayer caster(GameTestHelper helper) {
        Abilities.bootstrap();
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) helper.setBlock(x, 0, z, Blocks.STONE);
        }
        var level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "avatarbending-test"));
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        BlockPos abs = helper.absolutePos(new BlockPos(2, 1, 2));
        player.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0f, 0f);
        AbilityGameTestSupport.containProjectilesOf(helper, player);
        BenderState state = state(player);
        state.forceElement(Element.FIRE);
        state.setTier(MasteryTier.NOVICE);
        state.learn(FIRE_FISTS_ID, Element.FIRE, MasteryTier.NOVICE);
        return player;
    }
}
