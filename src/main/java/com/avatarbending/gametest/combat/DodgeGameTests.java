package com.avatarbending.gametest.combat;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.air.AirData;
import com.avatarbending.core.combat.dodge.DodgeKind;
import com.avatarbending.core.combat.dodge.DodgeRules;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.gametest.air.AirTestSupport;
import com.avatarbending.network.combat.CDodgePacket;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.registry.NpcEntities;
import com.avatarbending.npc.NpcRank;
import com.avatarbending.npc.NpcRole;
import com.avatarbending.server.combat.Dodges;
import com.avatarbending.server.combat.HitReactions;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static com.avatarbending.gametest.AbilityGameTestSupport.FIRE_FISTS_ID;
import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;
import static com.avatarbending.gametest.ProjectileGameTestSupport.projectilesOf;

/**
 * Visible dodges (SPEC 1.6): the rules and the motion through {@link Dodges}, the request packet, the
 * automatic sidestep of the air passive, and a real travelling fireball that misses a body that sidestepped
 * three ticks before contact. Test players are not in the level and have no client, so the server moves them
 * step by step; mobs and NPCs are in the world and get a velocity, so both motion paths are covered.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class DodgeGameTests {
    private static final String BATCH = "DodgeGameTests";
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String REPEAT_PROPERTY = "avatarbending.gametest.repeatDodge";
    private static final int REPEAT_COUNT = 30;

    private DodgeGameTests() {}

    @AfterBatch(batch = BATCH)
    public static void restore(ServerLevel level) {
        Dodges.clearAll();
        HitReactions.clearAll();
    }

    private static ServerPlayer bender(GameTestHelper helper, Element element, double relX, double relZ, float yaw) {
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 0, 1, 0, yaw, 0f);
        BlockPos abs = helper.absolutePos(new BlockPos((int) relX, 1, (int) relZ));
        player.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, yaw, 0f);
        BenderState state = BenderData.of(player).resolve().orElseThrow().state();
        state.forceElement(element);
        player.setOnGround(true);
        return player;
    }

    private static double flat(Vec3 a, Vec3 b) { return Math.hypot(a.x - b.x, a.z - b.z); }

    /** Air above the floor up to 14 blocks, so a leap has room (buildFloor clears 8). */
    private static void clearHeadroom(GameTestHelper helper) {
        for (int x = 0; x < 16; x++) {
            for (int y = 8; y < 15; y++) {
                for (int z = 0; z < 12; z++) {
                    BlockPos p = helper.absolutePos(new BlockPos(x, y, z));
                    if (!helper.getLevel().getBlockState(p).isAir()) {
                        helper.getLevel().setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16 | 32);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------

    @GameTest(template = "empty", batch = BATCH)
    public static void aSidestepMovesAPlayerAboutAMeterInSixTicks(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer player = bender(helper, Element.FIRE, 8, 6, 0f);
        Vec3 start = player.position();
        helper.assertTrue(Dodges.perform(player, DodgeKind.SIDESTEP_LEFT), "the sidestep starts");
        helper.runAfterDelay(6, () -> {
            double d = flat(start, player.position());
            helper.assertTrue(d >= 0.8 && d <= 1.0, "moved " + d + " blocks, wanted 0.8-1.0");
            helper.assertTrue(player.getX() - start.x > 0.75, "left of a player facing +Z is +X");
            helper.assertTrue(Math.abs(player.getZ() - start.z) < 0.05, "no forward drift");
            helper.assertFalse(Dodges.isDodging(player), "the dodge is over after six ticks");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aRightSidestepAndABackStepGoTheOtherWays(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer right = bender(helper, Element.EARTH, 4, 6, 0f);
        ServerPlayer back = bender(helper, Element.WATER, 10, 6, 0f);
        Vec3 r0 = right.position(), b0 = back.position();
        helper.assertTrue(Dodges.perform(right, DodgeKind.SIDESTEP_RIGHT), "right sidestep");
        helper.assertTrue(Dodges.perform(back, DodgeKind.BACKSTEP), "back-step");
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(r0.x - right.getX() > 0.75, "right of a player facing +Z is -X");
            helper.assertTrue(b0.z - back.getZ() > 0.9, "back is -Z for a player facing +Z");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theCooldownRefusesASecondDodge(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer player = bender(helper, Element.FIRE, 8, 6, 0f);
        long t0 = helper.getLevel().getGameTime();
        helper.assertTrue(Dodges.perform(player, DodgeKind.SIDESTEP_LEFT), "first dodge");
        helper.assertFalse(Dodges.perform(player, DodgeKind.SIDESTEP_RIGHT), "immediately again: refused");
        helper.assertTrue(Dodges.readyAt(player) == t0 + DodgeRules.SIDESTEP_COOLDOWN, "cooldown stamped");
        helper.runAfterDelay(8, () -> {
            helper.assertFalse(Dodges.isDodging(player), "the move itself is over");
            helper.assertFalse(Dodges.perform(player, DodgeKind.SIDESTEP_RIGHT), "still on cooldown after 8 ticks");
            helper.runAfterDelay(6, () -> {
                helper.assertTrue(Dodges.perform(player, DodgeKind.SIDESTEP_RIGHT), "ready after the cooldown");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aNonBenderAndADownedPlayerCannotDodge(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer plain = bender(helper, Element.NONE, 4, 6, 0f);
        helper.assertFalse(Dodges.perform(plain, DodgeKind.SIDESTEP_LEFT), "a non-bender has no dodge");

        ServerPlayer down = bender(helper, Element.FIRE, 10, 6, 0f);
        Vec3 start = down.position();
        try {
            helper.assertTrue(HitReactions.trap(down, 60), "setup: trapped");
            helper.assertTrue(HitReactions.isIncapacitated(down), "setup: incapacitated");
            helper.assertFalse(Dodges.perform(down, DodgeKind.SIDESTEP_LEFT), "a trapped player cannot dodge");
            helper.assertFalse(CDodgePacket.request(down, DodgeKind.BACKSTEP), "nor through the request packet");
            helper.runAfterDelay(6, () -> {
                helper.assertTrue(flat(start, down.position()) < 0.05, "and does not move");
                HitReactions.clearAll();
                helper.succeed();
            });
        } catch (RuntimeException e) {
            HitReactions.clearAll();
            throw e;
        }
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theAirMovesBelongToAirbendersOnly(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer fire = bender(helper, Element.FIRE, 4, 6, 0f);
        helper.assertFalse(Dodges.perform(fire, DodgeKind.AIR_BACKFLIP), "a firebender has no back-flip");
        helper.assertFalse(Dodges.perform(fire, DodgeKind.AIR_LEAP), "nor an air leap");
        ServerPlayer air = bender(helper, Element.AIR, 10, 6, 0f);
        Vec3 start = air.position();
        helper.assertTrue(Dodges.perform(air, DodgeKind.AIR_BACKFLIP), "an airbender back-flips");
        helper.runAfterDelay(9, () -> {
            double back = start.z - air.getZ();
            helper.assertTrue(back >= 1.5 && back <= 2.0, "back-flip went " + back + " blocks back, wanted 1.5-2.0");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void anAirLeapReachesThreeBlocksUp(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        clearHeadroom(helper);
        ServerPlayer air = bender(helper, Element.AIR, 8, 6, 0f);
        double y0 = air.getY();
        double[] peak = {0};
        int[] airborne = {0};
        helper.assertTrue(Dodges.perform(air, DodgeKind.AIR_LEAP), "the leap starts");
        helper.onEachTick(() -> {
            peak[0] = Math.max(peak[0], air.getY() - y0);
            if (air.getY() - y0 > 0.05) airborne[0]++;
        });
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(peak[0] >= 3.0 && peak[0] <= 5.0, "rose " + peak[0] + " blocks, wanted 3-5");
            helper.assertTrue(airborne[0] >= 18 && airborne[0] <= 32, "airborne " + airborne[0] + " ticks");
            helper.assertTrue(Math.abs(air.getY() - y0) < 0.5, "back on the ground");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void anNpcBenderDodgesThroughTheSameCall(GameTestHelper helper) {
        npcBenderDodgeScenario(helper, null);
    }

    /** The scenario of {@link #anNpcBenderDodgesThroughTheSameCall}; a non-null {@code logTag} also logs the distance. */
    private static void npcBenderDodgeScenario(GameTestHelper helper, String logTag) {
        buildFloor(helper, Blocks.STONE);
        NpcBenderEntity npc = NpcEntities.AIR_NOMAD_BENDER.get().create(helper.getLevel());
        npc.moveTo(helper.absoluteVec(new Vec3(8.5, 1, 6.5)));
        npc.configure(NpcRank.SOLDIER, NpcRole.MONK);
        npc.setYRot(0f);
        helper.getLevel().addFreshEntity(npc);
        helper.runAfterDelay(3, () -> {
            Vec3 start = npc.position();
            helper.assertTrue(Dodges.perform(npc, DodgeKind.SIDESTEP_LEFT), "the NPC sidesteps");
            helper.assertFalse(Dodges.perform(npc, DodgeKind.SIDESTEP_RIGHT), "and has its cooldown");
            helper.runAfterDelay(9, () -> {
                double d = flat(start, npc.position());
                if (logTag != null) LOGGER.info("[dodgerepeat] {} moved {}", logTag, d);
                helper.assertTrue(d >= 0.7 && d <= 1.1, "the NPC moved " + d + " blocks");
                helper.succeed();
            });
        });
    }

    /**
     * Dev only: {@value #REPEAT_COUNT} copies of the NPC dodge scenario, registered when the system property
     * {@value #REPEAT_PROPERTY} is set (gradle {@code -PgameTestRepeatDodge=1}); an ordinary run has none.
     */
    @GameTestGenerator
    public static Collection<TestFunction> npcDodgeRepeats() {
        List<TestFunction> copies = new ArrayList<>();
        if (System.getProperty(REPEAT_PROPERTY) == null) return copies;
        for (int i = 0; i < REPEAT_COUNT; i++) {
            String n = String.format("%02d", i);
            copies.add(new TestFunction(BATCH, "npcdodgerepeat_" + n, AvatarBending.MODID + ":empty", 100, 0L, true,
                    helper -> npcBenderDodgeScenario(helper, n)));
        }
        return copies;
    }

    // ------------------------------------------------------------------------------------------
    // A fireball flies at a husk. Lane 1: the husk sidesteps when the ball is three ticks from it.
    // Lane 2 (control): nobody dodges, the same shot hits.
    // ------------------------------------------------------------------------------------------

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void aFireballMissesABodyThatSidestepsThreeTicksBeforeContact(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 1, 1, 2, -90f, 0f);
        ServerPlayer controlCaster = spawnCaster(helper, 1, 1, 8, -90f, 0f);
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(13, 1, 2));
        LivingEntity control = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(13, 1, 8));
        target.setYRot(90f);      // faces the shooter (-X), so its left is +Z: across the line of fire
        float health = target.getHealth();
        float controlHealth = control.getHealth();

        helper.assertTrue(cast(caster, freshFireState(), FIRE_FISTS_ID, 0f), "setup: the shot is accepted");
        helper.assertTrue(cast(controlCaster, freshFireState(), FIRE_FISTS_ID, 0f), "setup: the control shot is accepted");

        double[] lastX = {Double.NaN}, lastBallZ = {0}, lastHuskZ = {0};
        boolean[] dodged = {false};
        double[] gap = {Double.NaN};
        helper.onEachTick(() -> {
            List<FireProjectileConstruct> balls = projectilesOf(helper, caster);
            if (balls.isEmpty()) return;
            FireProjectileConstruct ball = balls.get(0);
            double x = ball.getX(), z = ball.getZ();
            if (!dodged[0] && !Double.isNaN(lastX[0]) && x > lastX[0]) {
                double speed = x - lastX[0];
                double toContact = (target.getX() - 0.3 - x) / speed;
                if (toContact <= 3.0) {
                    helper.assertTrue(Dodges.perform(target, DodgeKind.SIDESTEP_LEFT), "the husk starts its sidestep");
                    dodged[0] = true;
                }
            }
            if (Double.isNaN(gap[0]) && !Double.isNaN(lastX[0]) && lastX[0] < target.getX() && x >= target.getX()) {
                double f = (target.getX() - lastX[0]) / (x - lastX[0]);
                double ballZ = lastBallZ[0] + (z - lastBallZ[0]) * f;
                double huskZ = lastHuskZ[0] + (target.getZ() - lastHuskZ[0]) * f;
                gap[0] = Math.abs(huskZ - ballZ) - 0.3; // from the line of fire to the husk's side (half width 0.3)
            }
            lastX[0] = x;
            lastBallZ[0] = z;
            lastHuskZ[0] = target.getZ();
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(control.getHealth() < controlHealth, "control: the same shot hits a husk that stands still");
            helper.assertTrue(dodged[0], "the husk dodged");
            helper.assertFalse(Double.isNaN(gap[0]), "the fireball has passed the husk");
            helper.assertTrue(target.getHealth() == health, "the dodging husk took no damage");
            helper.assertTrue(gap[0] >= 0.5, "the fireball missed by " + gap[0] + " blocks, wanted >= 0.5");
        });
    }

    // ------------------------------------------------------------------------------------------
    // The air passive.
    // ------------------------------------------------------------------------------------------

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void theAirPassiveDodgeMovesTheBenderAndStartsItsCooldown(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = bender(helper, Element.AIR, 8, 6, 0f);
        AirData data = AirTestSupport.airData(bender);
        Zombie attacker = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, 1, 10));
        // ServerPlayer.spawnInvulnerableTime (SRG f_8921_) counts down only while the player ticks.
        ObfuscationReflectionHelper.setPrivateValue(ServerPlayer.class, bender, 0, "f_8921_");
        Vec3 start = bender.position();
        long now = helper.getLevel().getGameTime();
        // blows that can only be dodged (not melee, so Reed in the Wind does not whiff them)
        int tries = 0;
        boolean dodged = false;
        while (tries++ < 600 && !dodged) {
            bender.setHealth(bender.getMaxHealth());
            bender.invulnerableTime = 0;
            boolean hurt = bender.hurt(bender.damageSources().indirectMagic(attacker, attacker), 2f);
            if (Dodges.autoReadyAt(bender) > now) {
                dodged = true;
                helper.assertFalse(hurt, "the blow that was dodged did no harm");
                helper.assertTrue(bender.getHealth() == bender.getMaxHealth(), "and left no wound");
            }
        }
        helper.assertTrue(dodged, "within " + tries + " blows the passive dodged at least once");
        helper.assertTrue(Dodges.autoReadyAt(bender) >= now + DodgeRules.AUTO_COOLDOWN, "its cooldown is stamped");
        helper.assertTrue(Dodges.isDodging(bender), "a visible sidestep is running");

        // while that cooldown runs the passive cannot dodge again: every following blow lands
        int landed = 0;
        for (int i = 0; i < 40; i++) {
            bender.setHealth(bender.getMaxHealth());
            bender.invulnerableTime = 0;
            if (bender.hurt(bender.damageSources().indirectMagic(attacker, attacker), 2f)) landed++;
        }
        helper.assertTrue(landed == 40, "only " + landed + " of 40 blows landed during the cooldown");

        helper.runAfterDelay(7, () -> {
            double d = flat(start, bender.position());
            helper.assertTrue(d >= 0.8 && d <= 1.0, "the bender moved " + d + " blocks");
            Vec3 away = start.subtract(attacker.position());
            double along = (bender.getX() - start.x) * away.x + (bender.getZ() - start.z) * away.z;
            helper.assertTrue(Math.abs(along) < 0.2 * d * Math.hypot(away.x, away.z) + 0.05,
                    "the sidestep is across the line to the attacker, not along it");
            helper.succeed();
        });
    }
}
