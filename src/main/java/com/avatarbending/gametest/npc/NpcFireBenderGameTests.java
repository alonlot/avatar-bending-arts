package com.avatarbending.gametest.npc;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.CastResult;
import com.avatarbending.ability.CastRules;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.npc.NpcCastLog;
import com.avatarbending.npc.NpcCaster;
import com.avatarbending.registry.NpcEntities;
import com.avatarbending.npc.NpcRank;
import com.avatarbending.npc.NpcRole;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Set;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;

/**
 * Milestone A (spec 1, 5): an NPC firebender fights through the real cast path and only casts what
 * its tier allows; damage is attributed to it; it never hurts itself; its chi and cooldowns are
 * its own; its bending survives a save/load round trip.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class NpcFireBenderGameTests {
    private static final String BATCH = "npc";
    private static final String P = "avatarbending:";

    private static NpcBenderEntity spawnNpc(GameTestHelper helper, NpcRank rank, int x, int z) {
        NpcBenderEntity npc = NpcEntities.FIRE_NATION_BENDER.get().create(helper.getLevel());
        npc.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(x + 0.5, 1, z + 0.5)));
        npc.configure(rank, NpcRole.WARRIOR);
        helper.getLevel().addFreshEntity(npc);
        return npc;
    }

    private static Pig spawnTarget(GameTestHelper helper, int x, int z) {
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, x, 1, z);
        pig.setInvulnerable(false);
        return pig;
    }

    /** The headline test: a novice NPC whose learned set even lists a MASTER family fights a target. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void noviceNpcFightsATargetAndCastsOnlyNoviceAbilities(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        NpcBenderEntity npc = spawnNpc(helper, NpcRank.SOLDIER, 2, 2);
        npc.state().restoreLearned(Set.of(P + "fire_fists", P + "fire_stream", P + "lightning"));
        Pig pig = spawnTarget(helper, 2, 9);
        npc.setTarget(pig);
        float startHealth = pig.getHealth();
        helper.onEachTick(() -> {
            if (npc.getTarget() != pig && pig.isAlive()) npc.setTarget(pig);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(pig.getHealth() < startHealth || !pig.isAlive(), "target not hurt yet");
            var fired = npc.castLog().entries().stream().filter(NpcCastLog.Entry::fired).toList();
            helper.assertTrue(!fired.isEmpty(), "no cast fired");
            for (NpcCastLog.Entry e : npc.castLog().entries()) {
                MasteryTier tier = Abilities.REGISTRY.get(e.abilityId()).orElseThrow().requiredTier();
                helper.assertTrue(tier == MasteryTier.NOVICE, "a novice NPC attempted " + e.abilityId());
            }
            helper.assertTrue(pig.isAlive() ? pig.getLastHurtByMob() == npc : true,
                    "damage was not attributed to the NPC: " + pig.getLastHurtByMob());
            helper.assertTrue(npc.getHealth() == npc.getMaxHealth(), "the NPC hurt itself");
        });
    }

    /** The cast path itself refuses a tier the NPC lacks, with nothing spent. */
    @GameTest(template = "empty", batch = BATCH)
    public static void castPathRefusesAMasterFamilyToANoviceNpc(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        NpcBenderEntity npc = spawnNpc(helper, NpcRank.SOLDIER, 2, 2);
        npc.state().restoreLearned(Set.of(P + "lightning"));
        float chi = npc.state().chi().get();
        CastResult result = NpcCaster.cast(npc, P + "lightning", 1f);
        helper.assertTrue(result.refusal() == CastRules.Refusal.TIER_TOO_LOW, "expected TIER_TOO_LOW, got " + result.refusal());
        helper.assertTrue(npc.state().chi().get() == chi, "chi was spent on a refused cast");
        helper.assertTrue(npc.state().cooldowns().isReady(P + "lightning"), "cooldown started on a refused cast");
        helper.succeed();
    }

    /** A fired cast bills the NPC's own chi and starts the NPC's own cooldown. */
    @GameTest(template = "empty", batch = BATCH)
    public static void npcCastSpendsItsOwnChiAndCooldown(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        NpcBenderEntity npc = spawnNpc(helper, NpcRank.SOLDIER, 2, 2);
        npc.state().restoreLearned(Set.of(P + "fire_fists"));
        var ability = Abilities.REGISTRY.get(P + "fire_fists").orElseThrow();
        float chi = npc.state().chi().get();
        CastResult result = NpcCaster.cast(npc, P + "fire_fists", 0f);
        helper.assertTrue(result.fired(), "cast refused: " + result.refusal());
        helper.assertTrue(Math.abs(chi - npc.state().chi().get() - ability.chiCost()) < 1e-3, "chi not billed exactly");
        helper.assertTrue(npc.state().cooldowns().remaining(P + "fire_fists") == ability.cooldownTicks(), "cooldown not started");
        helper.assertTrue(!npc.state().cooldowns().isReady(P + "fire_fists"), "cooldown ready right after the cast");
        helper.succeed();
    }

    /** The roster never holds a family above the rank's tier. */
    @GameTest(template = "empty", batch = BATCH)
    public static void rosterRespectsRankTier(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        for (NpcRank rank : NpcRank.values()) {
            NpcBenderEntity npc = spawnNpc(helper, rank, 1 + rank.ordinal(), 2);
            helper.assertTrue(!npc.state().getLearned().isEmpty(), rank + " learned nothing");
            for (String family : npc.state().getLearned()) {
                MasteryTier tier = Abilities.REGISTRY.get(family).orElseThrow().requiredTier();
                helper.assertTrue(rank.tier().allows(tier), rank + " learned " + family);
            }
        }
        helper.succeed();
    }

    /** Bending state survives a save/load round trip. */
    @GameTest(template = "empty", batch = BATCH)
    public static void npcBendingSurvivesSaveAndLoad(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        NpcBenderEntity npc = spawnNpc(helper, NpcRank.VETERAN, 2, 2);
        npc.state().cooldowns().set(P + "fire_fists", 77);
        CompoundTag tag = new CompoundTag();
        npc.saveWithoutId(tag);
        NpcBenderEntity copy = NpcEntities.FIRE_NATION_BENDER.get().create(helper.getLevel());
        copy.load(tag);
        helper.assertTrue(copy.getRank() == NpcRank.VETERAN, "rank lost");
        helper.assertTrue(copy.state().getTier() == MasteryTier.ADEPT, "tier lost");
        helper.assertTrue(copy.state().getLearned().equals(npc.state().getLearned()), "learned set lost");
        helper.assertTrue(copy.state().cooldowns().remaining(P + "fire_fists") == 77, "cooldown lost");
        helper.succeed();
    }

    /**
     * Movement families move the NPC itself (ruling N-2, revised by the coordinator): the velocity
     * the ability gives the caster proxy is pushed into the body, which then really travels.
     */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void aMovementCastMovesTheNpcBody(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        NpcBenderEntity charger = spawnNpc(helper, NpcRank.VETERAN, 2, 1);
        charger.goalSelector.removeAllGoals(g -> true); // only the cast moves it (NoAI would freeze its physics)
        charger.state().restoreLearned(Set.of(P + "flame_charge"));
        charger.setYRot(0f);
        charger.setYHeadRot(0f);
        charger.setXRot(0f);
        NpcBenderEntity jetter = spawnNpc(helper, NpcRank.MASTER, 10, 1);
        jetter.goalSelector.removeAllGoals(g -> true);
        jetter.state().restoreLearned(Set.of(P + "jet_propulsion"));
        jetter.setYRot(0f);
        jetter.setXRot(-60f); // thrust up and forward
        var chargerStart = charger.position();
        var jetterStart = jetter.position();
        CastResult charge = NpcCaster.cast(charger, P + "flame_charge", 1f);
        CastResult jet = NpcCaster.cast(jetter, P + "jet_propulsion", 1f);
        helper.assertTrue(charge.fired(), "flame charge refused: " + charge.refusal());
        helper.assertTrue(jet.fired(), "jet propulsion refused: " + jet.refusal());
        helper.succeedWhen(() -> {
            helper.assertTrue(charger.position().distanceTo(chargerStart) > 2.0,
                    "flame charge did not move the NPC: " + charger.position().distanceTo(chargerStart));
            helper.assertTrue(jetter.getY() - jetterStart.y > 1.0 || jetter.position().distanceTo(jetterStart) > 2.0,
                    "jet propulsion did not move the NPC");
        });
    }

    /** Milestone E: an Earth Kingdom NPC fights through the real cast path with the earth abilities on dev. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void earthNpcFightsATargetWithEarthFists(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        NpcBenderEntity npc = com.avatarbending.registry.NpcEntities.EARTH_KINGDOM_BENDER.get().create(helper.getLevel());
        npc.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 2.5)));
        npc.configure(NpcRank.SOLDIER, NpcRole.WARRIOR);
        helper.getLevel().addFreshEntity(npc);
        helper.assertTrue(npc.state().hasLearned(P + "earth_fists"), "earth soldier did not learn Earth Fists");
        Pig pig = spawnTarget(helper, 2, 9);
        npc.setTarget(pig);
        float startHealth = pig.getHealth();
        helper.onEachTick(() -> { if (npc.getTarget() != pig && pig.isAlive()) npc.setTarget(pig); });
        helper.succeedWhen(() -> {
            helper.assertTrue(npc.castLog().entries().stream().anyMatch(NpcCastLog.Entry::fired),
                    "no earth cast fired: " + npc.castLog().entries());
            helper.assertTrue(pig.getHealth() < startHealth || !pig.isAlive(), "target not hurt yet");
        });
    }
}
