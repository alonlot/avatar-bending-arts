package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.HeldWaterTracker;
import com.avatarbending.core.water.LunarCalendar;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.core.water.HeldMassOrbit;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/**
 * The shared water-construct contract (Plan D Task 7): D1 set time, held-water tracking, eclipse
 * and koi-strip collapse, owner binding on 1D's {@code BendingConstruct}, persistence, and the
 * liquid mass falling where it hangs. Spawns through the real {@link WaterConstruct#spawnFor}.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterConstructGameTests {
    private static final ResourceLocation ABILITY = new ResourceLocation(AvatarBending.MODID, "stream_the_water");

    private WaterConstructGameTests() {}

    private static WaterMassConstruct spawnMass(GameTestHelper h, ServerPlayer owner, int life) {
        return WaterConstruct.spawnFor(h.getLevel(), WaterEntities.WATER_MASS.get(), owner, ABILITY,
                owner.getEyePosition().add(0, 0, 1.6), life, WaterPhase.LIQUID, 1f);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void noviceFreezeSetsSlowlyAndTracksHeldIce(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        water(caster, MasteryTier.NOVICE);
        WaterMassConstruct mass = spawnMass(h, caster, 400);
        h.assertTrue(HeldWaterTracker.holdsLiquid(caster.getUUID()), "a held liquid mass must be tracked");

        mass.requestPhase(WaterPhase.ICE, 20);
        h.runAfterDelay(5, () -> h.assertTrue(mass.phase() == WaterPhase.LIQUID && mass.isSetting(),
                "D1: a Novice freeze is still setting at 5 ticks"));
        h.runAfterDelay(25, () -> {
            h.assertTrue(mass.phase() == WaterPhase.ICE, "the freeze must have set by 25 ticks");
            h.assertTrue(HeldWaterTracker.phaseOf(caster.getUUID()) == WaterPhase.ICE, "tracker must follow the phase");
            h.assertFalse(HeldWaterTracker.holdsLiquid(caster.getUUID()), "frozen water no longer conducts (spec 2.1)");
            mass.discard();
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_ECLIPSE)
    public static void constructsCollapseDuringALunarEclipse(GameTestHelper h) {
        eclipseNight(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        water(caster, MasteryTier.MASTER);
        spawnMass(h, caster, 400);
        h.runAfterDelay(3, () -> {
            h.assertTrue(inTest(h, WaterMassConstruct.class).isEmpty(), "every water construct must collapse in an eclipse");
            h.assertFalse(HeldWaterTracker.holdsLiquid(caster.getUUID()), "and the bender no longer holds water");
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void aKoiStrippedOwnersConstructsCollapse(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        water(caster, MasteryTier.MASTER);
        WaterMassConstruct mass = spawnMass(h, caster, 400);
        h.runAfterDelay(2, () -> h.assertTrue(mass.isAlive(), "setup: an unstripped owner's mass must survive"));
        h.runAfterDelay(3, () -> {
            WaterProfile profile = WaterProfiles.get(caster);
            profile.setEclipseStrippedUntilDay(LunarCalendar.dayIndex(h.getLevel().getDayTime()) + 10);
            WaterProfiles.save(caster, profile);
        });
        h.runAfterDelay(8, () -> {
            h.assertFalse(mass.isAlive(), "a stripped (koi-harming) owner's construct must collapse");
            h.assertFalse(HeldWaterTracker.holdsLiquid(caster.getUUID()), "and the tracker is cleared");
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void phaseSizeAndOwnerSurviveSaveAndLoad(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        water(caster, MasteryTier.NOVICE);
        WaterMassConstruct mass = spawnMass(h, caster, 400);
        mass.setPhaseNow(WaterPhase.ICE);
        mass.setVolume(3);
        CompoundTag tag = mass.saveWithoutId(new CompoundTag());
        WaterMassConstruct copy = WaterEntities.WATER_MASS.get().create(h.getLevel());
        h.assertTrue(copy != null, "setup: entity type must create");
        copy.load(tag);
        h.assertTrue(copy.phase() == WaterPhase.ICE, "phase must persist");
        h.assertTrue(Math.abs(copy.size() - mass.size()) < 1e-6f, "size must persist");
        h.assertTrue(copy.volume() == 3, "volume must persist");
        h.assertTrue(copy.isOwnedBy(caster), "owner must persist");
        h.assertTrue(ABILITY.equals(copy.abilityId()), "the ability id (the base's Ability tag) must persist");
        mass.discard();
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void aPendingFreezeSurvivesSaveAndLoad(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        water(caster, MasteryTier.NOVICE);
        WaterMassConstruct mass = spawnMass(h, caster, 400);
        mass.requestPhase(WaterPhase.ICE, 40);
        CompoundTag tag = mass.saveWithoutId(new CompoundTag());
        WaterMassConstruct copy = WaterEntities.WATER_MASS.get().create(h.getLevel());
        h.assertTrue(copy != null, "setup: entity type must create");
        copy.load(tag);
        h.assertTrue(copy.phase() == WaterPhase.LIQUID && copy.isSetting(), "a half-set freeze must reload as still setting");
        mass.discard();
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void aDetachedOwnerResolvesThroughTheEnginesOwner(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        ServerPlayer other = caster(h, 6, 1, 2, 0f, 0f);
        water(caster, MasteryTier.NOVICE);
        WaterMassConstruct mass = spawnMass(h, caster, 400);
        h.assertTrue(mass.waterOwner() == caster,
                "a GameTest player is not in the player list: owner() must hand back the live reference");
        h.assertTrue(caster.getUUID().equals(mass.ownerId()), "ownerId() is the engine's, and is the caster's");
        h.assertTrue(mass.abilityId() != null && mass.abilityId().equals(ABILITY), "spawnFor stamps the ability id");
        h.assertTrue(mass.isOwnedBy(caster) && !mass.isOwnedBy(other), "isOwnedBy is by UUID");
        h.assertTrue(WaterConstructs.heldMass(caster) == mass, "the owner lookup must find the held mass");
        h.assertTrue(WaterConstructs.heldMass(other) == null, "and not another player's");
        mass.discard();
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void spawningAsIceJoinsFrozenAndTracksIce(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        water(caster, MasteryTier.NOVICE);
        WaterMassConstruct mass = WaterConstruct.spawnFor(h.getLevel(), WaterEntities.WATER_MASS.get(), caster, ABILITY,
                caster.getEyePosition().add(0, 0, 1.6), 400, WaterPhase.ICE, 2f);
        h.assertTrue(mass.phase() == WaterPhase.ICE, "the construct must already be ICE when it joins the level");
        h.assertTrue(Math.abs(mass.size() - 2f) < 1e-6f, "and already have its size");
        h.assertTrue(HeldWaterTracker.phaseOf(caster.getUUID()) == WaterPhase.ICE, "tracker records the spawn phase");
        mass.discard();
        h.assertFalse(HeldWaterTracker.phaseOf(caster.getUUID()) != null, "removal clears the tracker");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void transferToHandsTheHeldWaterToTheNewOwner(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer first = caster(h, 2, 1, 2, 0f, 0f);
        ServerPlayer second = caster(h, 8, 1, 2, 0f, 0f);
        water(first, MasteryTier.MASTER);
        water(second, MasteryTier.MASTER);
        WaterMassConstruct mass = spawnMass(h, first, 400);
        h.assertTrue(HeldWaterTracker.holdsLiquid(first.getUUID()), "setup: the first owner holds the mass");

        mass.transferTo(second);
        h.assertTrue(mass.isOwnedBy(second) && !mass.isOwnedBy(first), "ownership must move");
        h.assertTrue(mass.waterOwner() == second, "and the live owner too");
        h.assertFalse(HeldWaterTracker.holdsLiquid(first.getUUID()), "the previous owner no longer holds water");
        h.assertTrue(HeldWaterTracker.holdsLiquid(second.getUUID()), "the new owner now holds it");
        h.assertTrue(mass.lifeTicks() >= 39, "a transferred construct keeps at least 40 ticks of life");
        mass.discard();
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void aHeldMassOrbitsItsOwnersHand(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        water(caster, MasteryTier.NOVICE);
        WaterMassConstruct mass = spawnMass(h, caster, 400);
        mass.setPos(mass.getX() + 5, mass.getY(), mass.getZ());
        h.runAfterDelay(3, () -> {
            // Beside the lead hand at chest height (HeldMassOrbit), not parked ahead of the eyes.
            Vec3 centre = mass.position().add(0, mass.size() * 0.5, 0);
            Vec3 hover = WaterMassConstruct.hoverPosition(caster, caster.position(), caster.getYRot(),
                    mass.tickCount, mass.size()).add(0, mass.size() * 0.5, 0);
            double d = centre.distanceTo(hover);
            h.assertTrue(d < 0.3, "the mass must have come back to the lead hand, off by " + d);
            double[] s = HeldMassOrbit.leadShoulder(caster.getYRot(), true);
            double fromShoulder = centre.distanceTo(caster.position().add(s[0], s[1], s[2]));
            h.assertTrue(fromShoulder < 1.1, "it hangs right beside the lead hand, " + fromShoulder + " from the shoulder");
            mass.discard();
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void aLiquidMassThatTimesOutWetsTheFarmlandBelow(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.FARMLAND);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        water(caster, MasteryTier.NOVICE);
        WaterMassConstruct mass = spawnMass(h, caster, 3);
        h.runAfterDelay(8, () -> {
            h.assertFalse(mass.isAlive(), "setup: the short-lived mass must have expired");
            h.assertTrue(wetFarmland(h) == 1, "exactly the block below the hanging mass is hydrated, wet blocks: " + wetFarmland(h));
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void aFrozenMassThatTimesOutWetsNothing(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.FARMLAND);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        water(caster, MasteryTier.NOVICE);
        WaterMassConstruct mass = spawnMass(h, caster, 3);
        mass.setPhaseNow(WaterPhase.ICE);
        h.runAfterDelay(8, () -> {
            h.assertFalse(mass.isAlive(), "setup: the short-lived mass must have expired");
            h.assertTrue(wetFarmland(h) == 0, "ice does not wet the ground, wet blocks: " + wetFarmland(h));
            h.succeed();
        });
    }

    private static int wetFarmland(GameTestHelper h) {
        int n = 0;
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                var state = h.getBlockState(new BlockPos(x, 0, z));
                if (state.is(Blocks.FARMLAND) && state.getValue(FarmBlock.MOISTURE) == FarmBlock.MAX_MOISTURE) n++;
            }
        }
        return n;
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void iceDamageIsSoftenedByTheOwnersBrittleness(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer novice = caster(h, 2, 1, 2, 0f, 0f);
        water(novice, MasteryTier.NOVICE);
        ServerPlayer master = caster(h, 8, 1, 2, 0f, 0f);
        water(master, MasteryTier.MASTER);
        WaterMassConstruct soft = spawnMass(h, novice, 400);
        WaterMassConstruct firm = spawnMass(h, master, 400);
        float novicePerHit = soft.iceDamage(10f);
        float masterPerHit = firm.iceDamage(10f);
        h.assertTrue(masterPerHit > novicePerHit, "D1: Novice (brittleness 1.0) ice hits softer than Master ice, "
                + novicePerHit + " vs " + masterPerHit);
        h.assertTrue(Math.abs(novicePerHit - 10f * (1f - WaterCast.freezeOf(novice).brittleness() * 0.5f)) < 1e-4f,
                "the scale is 1 - brittleness / 2");
        soft.discard();
        firm.discard();
        h.succeed();
    }
}
