package com.avatarbending.gametest.npc;

import com.avatarbending.AvatarBending;
import com.avatarbending.item.water.WaterSkinItem;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.npc.NpcCastLog;
import com.avatarbending.npc.NpcRank;
import com.avatarbending.npc.NpcRole;
import com.avatarbending.npc.NpcTactics;
import com.avatarbending.registry.NpcEntities;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Set;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;

/**
 * Water NPCs (Tai Chi): they bend from the water skin in their offhand through the real water cast
 * gate, never cast bloodbending, and healers heal hurt allies through the real cast path.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class NpcWaterBenderGameTests {
    private static final String BATCH = "npcwater";
    private static final String P = "avatarbending:";

    private static NpcBenderEntity spawnWater(GameTestHelper helper, NpcRank rank, NpcRole role, int x, int z) {
        NpcBenderEntity npc = NpcEntities.WATER_TRIBE_BENDER.get().create(helper.getLevel());
        npc.moveTo(helper.absoluteVec(new Vec3(x + 0.5, 1, z + 0.5)));
        npc.configure(rank, role);
        helper.getLevel().addFreshEntity(npc);
        return npc;
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void waterWarriorFightsAPigFromItsSkin(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        NpcBenderEntity npc = spawnWater(helper, NpcRank.SOLDIER, NpcRole.WARRIOR, 2, 2);
        helper.assertTrue(WaterSkinItem.charges(npc.getOffhandItem()) == WaterSkinItem.MAX_CHARGES,
                "the water NPC has no filled skin in its offhand");
        helper.assertTrue(!npc.state().getLearned().isEmpty(), "water soldier learned nothing");
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, 2, 1, 8);
        pig.setInvulnerable(false);
        npc.setTarget(pig);
        float start = pig.getHealth();
        helper.onEachTick(() -> { if (npc.getTarget() != pig && pig.isAlive()) npc.setTarget(pig); });
        helper.succeedWhen(() -> {
            helper.assertTrue(npc.castLog().entries().stream().anyMatch(NpcCastLog.Entry::fired),
                    "no water cast fired: " + npc.castLog().entries());
            helper.assertTrue(pig.getHealth() < start || !pig.isAlive(), "target not hurt yet");
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void waterNpcNeverCastsBloodbending(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.assertTrue(NpcTactics.get(P + "bloodbending").isEmpty(), "tactics has a bloodbending row");
        helper.assertTrue(NpcTactics.get(P + "bloodbending_marionette").isEmpty(), "tactics has a marionette row");
        NpcBenderEntity npc = spawnWater(helper, NpcRank.MASTER, NpcRole.WARRIOR, 2, 2);
        npc.state().restoreLearned(Set.of(P + "bloodbending", P + "water_bullet", P + "water_whip"));
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, 2, 1, 8);
        pig.setInvulnerable(false);
        npc.setTarget(pig);
        helper.onEachTick(() -> {
            if (npc.getTarget() != pig && pig.isAlive()) npc.setTarget(pig);
            if (pig.getHealth() < 5f) pig.setHealth(pig.getMaxHealth()); // keep the fight going
            for (NpcCastLog.Entry e : npc.castLog().entries()) {
                helper.assertTrue(!e.abilityId().contains("bloodbending"), "the NPC cast " + e.abilityId());
            }
        });
        helper.runAtTickTime(300, () -> {
            helper.assertTrue(npc.castLog().entries().stream().anyMatch(NpcCastLog.Entry::fired),
                    "the NPC never fought: " + npc.castLog().entries());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void healerHealsAHurtAllyThroughTheCastPath(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        NpcBenderEntity healer = spawnWater(helper, NpcRank.VETERAN, NpcRole.HEALER, 2, 2);
        NpcBenderEntity ally = spawnWater(helper, NpcRank.SOLDIER, NpcRole.WARRIOR, 2, 5);
        ally.goalSelector.removeAllGoals(g -> true);
        ally.setHealth(4f);
        float start = ally.getHealth();
        helper.succeedWhen(() -> {
            helper.assertTrue(healer.castLog().entries().stream()
                    .anyMatch(e -> e.fired() && e.abilityId().equals(P + "healing_ally")),
                    "healer never cast healing_ally: " + healer.castLog().entries());
            helper.assertTrue(ally.getHealth() > start, "ally not healed yet: " + ally.getHealth());
        });
    }
}
