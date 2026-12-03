package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.CastRules.Refusal;
import com.avatarbending.ability.CastResult;
import com.avatarbending.ability.earth.EarthArmorEarthTunneling;
import com.avatarbending.ability.earth.EarthArmorMeteorFall;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthArmorRule;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.entity.creatures.BadgermoleLessonEvent;
import com.avatarbending.server.AbilityCaster;
import com.avatarbending.world.earth.EarthArmorBehaviour;
import com.avatarbending.world.earth.EarthArmorLessonListener;
import com.avatarbending.world.earth.EarthCastGate;
import com.avatarbending.world.earth.EarthPersistentFlags;
import com.avatarbending.world.earth.EarthStatuses;
import com.avatarbending.world.earth.EarthTunnelingBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.Set;

/**
 * Plan 3B Task 19: Earth Armor (#15) - the armor (L), earth tunneling (R) and meteor fall (shift)
 * through the real AbilityCaster. Test players are never ticked, so the status ticks are driven
 * directly (and, for the tunnel, the swim is stepped by hand). Every test builds and clears its own
 * volume: stone ground up to y=1 (a player stands at y=2) and air above it.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthArmorAbilityGameTests {
    private static final String BATCH = "earth_armor_ability";

    private EarthArmorAbilityGameTests() {}

    /** Stone ground to y=1 and clean air above it, so nothing falls into the cell and nothing leaks out. */
    private static void stage(GameTestHelper h, Block ground, int topY) {
        for (int x = 0; x < EarthTestSupport.SIZE_X; x++) {
            for (int z = 0; z < EarthTestSupport.SIZE_Z; z++) {
                for (int y = topY + 1; y < EarthTestSupport.SIZE_Y; y++) h.setBlock(x, y, z, Blocks.AIR);
            }
        }
        EarthTestSupport.ground(h, ground, topY);
    }

    private static ServerPlayer master(GameTestHelper h, double y, String... families) {
        ServerPlayer p = EarthTestSupport.caster(h, 8.5, y, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(p, MasteryTier.MASTER, families);
        return p;
    }

    private static boolean near(double a, double b) { return Math.abs(a - b) < 1e-6; }

    // ---- the armor ------------------------------------------------------------------------------

    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 40)
    public static void armorFormsOnGroundAndSecondPressShedsEvenDuringCooldown(GameTestHelper h) {
        stage(h, Blocks.STONE, 1);
        ServerPlayer p = master(h, 2, "earth_armor");
        double armor = p.getAttributeValue(Attributes.ARMOR);
        double speed = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        BenderState s = EarthTestSupport.state(p);

        h.assertTrue(EarthTestSupport.cast(p, "earth_armor", 0f), "a master casts earth armor on stone ground");
        h.assertTrue(EarthStatuses.has(p, EarthStatus.EARTH_ARMOR), "the armor status is on");
        int plates = EarthArmorBehaviour.plates(p);
        h.assertTrue(plates >= 1 && plates <= EarthArmorRule.MAX_BLOCKS, "one to four plates are taken from the ground, got " + plates);
        h.assertTrue(near(p.getAttributeValue(Attributes.ARMOR), armor + EarthArmorRule.ARMOR_BONUS), "armor points added");
        h.assertTrue(p.getAttributeValue(Attributes.MOVEMENT_SPEED) < speed, "the plates slow the wearer");
        h.assertFalse(s.cooldowns().isReady("avatarbending:earth_armor"), "the cast started the cooldown");

        float chi = s.chi().get();
        int cooldown = s.cooldowns().remaining("avatarbending:earth_armor");
        h.assertTrue(EarthTestSupport.cast(p, "earth_armor", 0f), "a second press sheds the armor even during the cooldown");
        h.assertFalse(EarthStatuses.has(p, EarthStatus.EARTH_ARMOR), "the armor is off");
        h.assertTrue(near(p.getAttributeValue(Attributes.ARMOR), armor), "and the armor points are gone");
        h.assertTrue(near(p.getAttributeValue(Attributes.MOVEMENT_SPEED), speed), "and the pace is back");
        h.assertTrue(EarthArmorBehaviour.plates(p) == 0, "no plates are left on the body");
        h.assertTrue(s.chi().get() >= chi, "shedding costs no chi");
        h.assertTrue(s.cooldowns().remaining("avatarbending:earth_armor") <= cooldown, "and does not restart the cooldown");
        h.assertFalse(EarthTestSupport.cast(p, "earth_armor", 0f), "with the armor off the cooldown holds again");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 40)
    public static void armorWithNoEarthShowsTheMessageAndSpendsNothing(GameTestHelper h) {
        stage(h, Blocks.OBSIDIAN, 1);
        ServerPlayer p = master(h, 2, "earth_armor");
        BenderState s = EarthTestSupport.state(p);
        s.equip("avatarbending:earth_armor");
        float chi = s.chi().get();

        CastResult r = AbilityCaster.cast(p, s, "avatarbending:earth_armor", 0f);
        h.assertTrue(r.refusal() == Refusal.GATE_DENIED && EarthCastGate.NO_EARTH_KEY.equals(r.gateKey()),
                "the cast is refused with the no-earth message, got " + r);
        h.assertFalse(EarthStatuses.has(p, EarthStatus.EARTH_ARMOR), "no armor");
        h.assertTrue(near(s.chi().get(), chi), "no chi is spent");
        h.assertTrue(s.cooldowns().isReady("avatarbending:earth_armor"), "and no cooldown starts");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 40)
    public static void armorAbsorbsFireAndCracksOffWhenSpent(GameTestHelper h) {
        stage(h, Blocks.STONE, 1);
        ServerPlayer p = master(h, 2, "earth_armor");
        double armor = p.getAttributeValue(Attributes.ARMOR);
        EarthTestSupport.cast(p, "earth_armor", 0f);
        float integrity = EarthArmorBehaviour.integrity(p);
        h.assertTrue(integrity > 0f, "the armor starts with integrity");

        LivingHurtEvent burn = new LivingHurtEvent(p, p.level().damageSources().inFire(), 8f);
        MinecraftForge.EVENT_BUS.post(burn);
        h.assertTrue(near(burn.getAmount(), 8f * EarthArmorRule.FIRE_FACTOR), "fire damage is cut to a quarter, got " + burn.getAmount());
        h.assertTrue(near(EarthArmorBehaviour.integrity(p), integrity - 6f), "six points absorbed cost six integrity, got " + EarthArmorBehaviour.integrity(p));
        h.assertTrue(EarthStatuses.has(p, EarthStatus.EARTH_ARMOR), "still worn");

        LivingHurtEvent blow = new LivingHurtEvent(p, p.level().damageSources().generic(), 8f);
        MinecraftForge.EVENT_BUS.post(blow);
        h.assertTrue(near(blow.getAmount(), 8f), "only fire is absorbed");

        LivingHurtEvent inferno = new LivingHurtEvent(p, p.level().damageSources().inFire(), 1000f);
        MinecraftForge.EVENT_BUS.post(inferno);
        h.assertFalse(EarthStatuses.has(p, EarthStatus.EARTH_ARMOR), "at zero integrity the armor cracks off");
        h.assertTrue(near(p.getAttributeValue(Attributes.ARMOR), armor), "and its modifiers are removed");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 40)
    public static void armorIsRemovedByClearAllAndByDeath(GameTestHelper h) {
        stage(h, Blocks.STONE, 1);
        ServerPlayer p = master(h, 2, "earth_armor");
        double armor = p.getAttributeValue(Attributes.ARMOR);
        EarthTestSupport.cast(p, "earth_armor", 0f);
        h.assertTrue(EarthStatuses.has(p, EarthStatus.EARTH_ARMOR), "worn");
        EarthStatuses.clearAll(p);
        h.assertFalse(EarthStatuses.has(p, EarthStatus.EARTH_ARMOR), "clearAll takes the armor off");
        h.assertTrue(near(p.getAttributeValue(Attributes.ARMOR), armor) && EarthArmorBehaviour.plates(p) == 0
                && EarthArmorBehaviour.integrity(p) == 0f, "modifiers, plates and integrity are gone");

        ServerPlayer q = master(h, 2, "earth_armor");
        double qArmor = q.getAttributeValue(Attributes.ARMOR);
        EarthTestSupport.cast(q, "earth_armor", 0f);
        h.assertTrue(EarthStatuses.has(q, EarthStatus.EARTH_ARMOR), "worn");
        MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(q, q.level().damageSources().generic()));
        h.assertFalse(EarthStatuses.has(q, EarthStatus.EARTH_ARMOR), "death takes the armor off");
        h.assertTrue(near(q.getAttributeValue(Attributes.ARMOR), qArmor), "and its modifiers");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 40)
    public static void nonMastersAreRefusedEveryVariant(GameTestHelper h) {
        stage(h, Blocks.STONE, 1);
        ServerPlayer p = EarthTestSupport.caster(h, 8.5, 9, 8.5, 0f, 0f);
        EarthTestSupport.learnRaw(p, MasteryTier.ADEPT, "avatarbending:earth_armor");
        BenderState s = EarthTestSupport.state(p);
        s.equip("avatarbending:earth_armor");
        for (String id : new String[]{"earth_armor", "earth_armor_earth_tunneling", "earth_armor_meteor_fall"}) {
            CastResult r = AbilityCaster.cast(p, s, "avatarbending:" + id, 0f);
            h.assertTrue(r.refusal() == Refusal.TIER_TOO_LOW, id + " is refused below master, got " + r.refusal());
        }
        h.assertTrue(EarthStatuses.mask(p) == 0, "no status started");
        h.succeed();
    }

    // ---- earth tunneling -------------------------------------------------------------------------

    /** One server tick of the swim for a never-ticked player: the status ticks, then the drift moves the body. */
    private static void swimStep(ServerPlayer p) {
        EarthStatuses.tick(p);
        p.setPos(p.position().add(p.getDeltaMovement()));
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 60)
    public static void tunnelingDigsAStayingTunnelWithoutTheArmor(GameTestHelper h) {
        stage(h, Blocks.STONE, 8);
        ServerPlayer p = EarthTestSupport.caster(h, 8.5, 9, 3.5, 0f, 0f);
        EarthTestSupport.earthbender(p, MasteryTier.MASTER, "earth_armor");
        int before = EarthTestSupport.count(h, Blocks.STONE, 8) + EarthTestSupport.count(h, Blocks.STONE, 7)
                + EarthTestSupport.count(h, Blocks.STONE, 6) + EarthTestSupport.count(h, Blocks.STONE, 5);
        h.assertFalse(EarthStatuses.has(p, EarthStatus.EARTH_ARMOR), "no armor is worn");
        h.assertTrue(EarthTestSupport.cast(p, "earth_armor_earth_tunneling", 0f), "tunneling casts without the armor");
        h.assertTrue(EarthStatuses.has(p, EarthStatus.EARTH_TUNNELING), "the swim status is on");
        for (int i = 0; i < 30 && EarthStatuses.has(p, EarthStatus.EARTH_TUNNELING); i++) swimStep(p);
        h.assertTrue(EarthTunnelingBehaviour.dug(p) > 0 || !EarthStatuses.has(p, EarthStatus.EARTH_TUNNELING), "the swim dug");
        int after = EarthTestSupport.count(h, Blocks.STONE, 8) + EarthTestSupport.count(h, Blocks.STONE, 7)
                + EarthTestSupport.count(h, Blocks.STONE, 6) + EarthTestSupport.count(h, Blocks.STONE, 5);
        h.assertTrue(after < before - 3, "a tunnel was dug through the stone and stays dug: " + before + " -> " + after);
        h.succeed();
    }

    /** Looking up surfaces the bender with a burst, standing on the ground beside the hole, not back in the tunnel. */
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 100)
    public static void tunnelingSurfacesOntoSolidGround(GameTestHelper h) {
        stage(h, Blocks.STONE, 8);
        ServerPlayer p = EarthTestSupport.caster(h, 8.5, 9, 3.5, 0f, 0f);
        EarthTestSupport.earthbender(p, MasteryTier.MASTER, "earth_armor");
        double startY = p.getY();
        h.assertTrue(EarthTestSupport.cast(p, "earth_armor_earth_tunneling", 0f), "tunneling casts");
        for (int i = 0; i < 30 && p.getY() > startY - 2.8 && EarthStatuses.has(p, EarthStatus.EARTH_TUNNELING); i++) swimStep(p);
        for (int i = 0; i < 4 && EarthStatuses.has(p, EarthStatus.EARTH_TUNNELING); i++) swimStep(p);
        h.assertTrue(EarthStatuses.has(p, EarthStatus.EARTH_TUNNELING) && p.getY() <= startY - 2.5, "swimming under the ground");
        p.setXRot(-55f);
        for (int i = 0; i < 30 && EarthStatuses.has(p, EarthStatus.EARTH_TUNNELING); i++) swimStep(p);
        h.assertFalse(EarthStatuses.has(p, EarthStatus.EARTH_TUNNELING), "the swim ended by surfacing");
        h.assertTrue(p.getY() >= startY - 0.01, "out of the ground, feet at or above the surface: " + (p.getY() - startY));
        net.minecraft.core.BlockPos under = net.minecraft.core.BlockPos.containing(p.getX(), p.getY() - 0.6, p.getZ()); // the burst has lifted them 0.45 off the surface
        h.assertTrue(!p.level().getBlockState(under).isAir(),
                "standing on solid ground, not over their own tunnel: " + p.level().getBlockState(under));
        h.assertTrue(p.getDeltaMovement().y > 0.3, "with a burst up: " + p.getDeltaMovement());
        h.succeed();
    }

    /** A low lump at the feet ahead (the stage's source blocks) must not turn the dive into a surface scrape. */
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 60)
    public static void tunnelingGoesFullyUnderTheSurfaceEvenWithALumpAhead(GameTestHelper h) {
        stage(h, Blocks.STONE, 8);
        h.setBlock(8, 9, 4, Blocks.DIRT);
        ServerPlayer p = EarthTestSupport.caster(h, 8.5, 9, 3.5, 0f, 0f);
        EarthTestSupport.earthbender(p, MasteryTier.MASTER, "earth_armor");
        double startY = p.getY();
        h.assertTrue(EarthTestSupport.cast(p, "earth_armor_earth_tunneling", 0f), "tunneling casts");
        StringBuilder trace = new StringBuilder();
        int steps = 0;
        for (; steps < 20 && EarthStatuses.has(p, EarthStatus.EARTH_TUNNELING); steps++) {
            swimStep(p);
            trace.append(String.format(" %.2f", startY - p.getY()));
        }
        h.assertTrue(EarthStatuses.has(p, EarthStatus.EARTH_TUNNELING),
                "still swimming after twenty ticks; ended at step " + steps + ", dug " + EarthTunnelingBehaviour.dug(p) + ", depths" + trace);
        h.assertTrue(p.getY() <= startY - 2.8, "the feet are nearly three blocks down, was " + (startY - p.getY()));
        h.assertTrue(p.getBoundingBox().maxY <= startY, "and the head is under the surface, top at " + (p.getBoundingBox().maxY - startY));
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 60)
    public static void tunnelingRefusesObsidian(GameTestHelper h) {
        stage(h, Blocks.OBSIDIAN, 8);
        ServerPlayer p = EarthTestSupport.caster(h, 8.5, 9, 3.5, 0f, 0f);
        EarthTestSupport.earthbender(p, MasteryTier.MASTER, "earth_armor");
        int before = EarthTestSupport.count(h, Blocks.OBSIDIAN, 8) + EarthTestSupport.count(h, Blocks.OBSIDIAN, 7)
                + EarthTestSupport.count(h, Blocks.OBSIDIAN, 6);
        EarthTestSupport.cast(p, "earth_armor_earth_tunneling", 0f);
        for (int i = 0; i < 6 && EarthStatuses.has(p, EarthStatus.EARTH_TUNNELING); i++) swimStep(p);
        h.assertFalse(EarthStatuses.has(p, EarthStatus.EARTH_TUNNELING), "obsidian cannot be swum through: the swim ends");
        int after = EarthTestSupport.count(h, Blocks.OBSIDIAN, 8) + EarthTestSupport.count(h, Blocks.OBSIDIAN, 7)
                + EarthTestSupport.count(h, Blocks.OBSIDIAN, 6);
        h.assertTrue(after == before, "and not one obsidian block was dug");
        h.assertTrue(EarthTestSupport.at(h, 8, 8, 4).is(Blocks.OBSIDIAN) && EarthTestSupport.at(h, 8, 7, 4).is(Blocks.OBSIDIAN),
                "the wall in front stands");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 60)
    public static void sneakingStopsTheSwim(GameTestHelper h) {
        stage(h, Blocks.STONE, 8);
        ServerPlayer p = EarthTestSupport.caster(h, 8.5, 9, 3.5, 0f, 0f);
        EarthTestSupport.earthbender(p, MasteryTier.MASTER, "earth_armor");
        EarthTestSupport.cast(p, "earth_armor_earth_tunneling", 0f);
        for (int i = 0; i < 3; i++) swimStep(p);
        h.assertTrue(EarthStatuses.has(p, EarthStatus.EARTH_TUNNELING), "swimming");
        p.setShiftKeyDown(true);
        swimStep(p);
        h.assertFalse(EarthStatuses.has(p, EarthStatus.EARTH_TUNNELING), "sneaking ends the swim on the spot");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 40)
    public static void tunnelingInOpenAirSpendsNothing(GameTestHelper h) {
        stage(h, Blocks.GLASS, 0);
        ServerPlayer p = EarthTestSupport.caster(h, 8.5, 10, 8.5, 0f, 0f);
        p.setOnGround(false);
        EarthTestSupport.earthbender(p, MasteryTier.MASTER, "earth_armor");
        BenderState s = EarthTestSupport.state(p);
        s.equip("avatarbending:earth_armor");
        float chi = s.chi().get();
        CastResult r = AbilityCaster.cast(p, s, "avatarbending:earth_armor_earth_tunneling", 0f);
        h.assertTrue(r.refusal() == Refusal.GATE_DENIED && EarthArmorEarthTunneling.NO_EARTH_KEY.equals(r.gateKey()),
                "nothing to swim through: refused with the message, got " + r);
        h.assertTrue(near(s.chi().get(), chi) && s.cooldowns().isReady("avatarbending:earth_armor_earth_tunneling"),
                "and nothing is spent");
        h.succeed();
    }

    // ---- meteor fall -----------------------------------------------------------------------------

    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 60)
    public static void meteorFallLandsWithoutFallDamageStrikesNearbyAndDigsACrater(GameTestHelper h) {
        stage(h, Blocks.STONE, 1);
        ServerPlayer p = EarthTestSupport.caster(h, 8.5, 9, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(p, MasteryTier.MASTER, "earth_armor");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 2, 11));
        h.assertFalse(EarthStatuses.has(p, EarthStatus.EARTH_ARMOR), "no armor is worn");
        h.assertTrue(EarthTestSupport.cast(p, "earth_armor_meteor_fall", 0f), "meteor fall casts from height without the armor");
        h.assertTrue(EarthStatuses.has(p, EarthStatus.METEOR_FALL), "the dive status is on");

        Vec3 ground = h.absoluteVec(new Vec3(8.5, 2, 8.5));
        p.setPos(ground.x, ground.y, ground.z);
        LivingFallEvent fall = new LivingFallEvent(p, 7f, 1f);
        MinecraftForge.EVENT_BUS.post(fall);
        h.assertTrue(near(fall.getDamageMultiplier(), 0f), "no fall damage");
        h.assertFalse(EarthStatuses.has(p, EarthStatus.METEOR_FALL), "the status ends on landing");
        h.assertTrue(husk.getHealth() < husk.getMaxHealth(), "the impact hurts an entity within four blocks");
        h.assertTrue(EarthTestSupport.at(h, 8, 1, 8).isAir() && EarthTestSupport.at(h, 7, 1, 7).isAir()
                && EarthTestSupport.at(h, 9, 1, 9).isAir(), "a crater is punched under the landing");
        h.assertTrue(EarthTestSupport.at(h, 8, 0, 8).is(Blocks.STONE), "one block deep");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 60)
    public static void meteorFallLandsForABenderWhoNeverGetsTheFallEvent(GameTestHelper h) {
        stage(h, Blocks.STONE, 1);
        ServerPlayer p = EarthTestSupport.caster(h, 8.5, 9, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(p, MasteryTier.MASTER, "earth_armor");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 2, 11));
        EarthTestSupport.cast(p, "earth_armor_meteor_fall", 0f);
        h.assertTrue(EarthStatuses.has(p, EarthStatus.METEOR_FALL), "diving");
        p.setOnGround(false);
        EarthStatuses.tick(p);
        h.assertTrue(EarthStatuses.has(p, EarthStatus.METEOR_FALL), "still diving in the air");
        // Creative benders get no fall event: the landing is found by the status tick.
        Vec3 ground = h.absoluteVec(new Vec3(8.5, 2, 8.5));
        p.setPos(ground.x, ground.y, ground.z);
        p.setOnGround(true);
        EarthStatuses.tick(p);
        h.assertFalse(EarthStatuses.has(p, EarthStatus.METEOR_FALL), "the dive ends on touching the ground");
        h.assertTrue(husk.getHealth() < husk.getMaxHealth(), "and the impact hurts the neighbour");
        h.assertTrue(EarthTestSupport.at(h, 8, 1, 8).isAir(), "and digs the crater");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 60)
    public static void meteorFallDoesNotReachDistantEntities(GameTestHelper h) {
        stage(h, Blocks.STONE, 1);
        ServerPlayer p = EarthTestSupport.caster(h, 8.5, 9, 3.5, 0f, 0f);
        EarthTestSupport.earthbender(p, MasteryTier.MASTER, "earth_armor");
        LivingEntity far = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 2, 13));
        EarthTestSupport.cast(p, "earth_armor_meteor_fall", 0f);
        Vec3 ground = h.absoluteVec(new Vec3(8.5, 2, 3.5));
        p.setPos(ground.x, ground.y, ground.z);
        MinecraftForge.EVENT_BUS.post(new LivingFallEvent(p, 7f, 1f));
        h.assertTrue(far.getHealth() == far.getMaxHealth(), "an entity ten blocks away is untouched");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 40)
    public static void meteorFallTooLowSaysSoAndSpendsNothing(GameTestHelper h) {
        stage(h, Blocks.STONE, 1);
        ServerPlayer p = master(h, 3, "earth_armor");
        BenderState s = EarthTestSupport.state(p);
        s.equip("avatarbending:earth_armor");
        float chi = s.chi().get();
        CastResult r = AbilityCaster.cast(p, s, "avatarbending:earth_armor_meteor_fall", 0f);
        h.assertTrue(r.refusal() == Refusal.GATE_DENIED && EarthArmorMeteorFall.TOO_LOW_KEY.equals(r.gateKey()),
                "under three blocks of air the fall is refused with the too-low message, got " + r);
        h.assertFalse(EarthStatuses.has(p, EarthStatus.METEOR_FALL), "no dive");
        h.assertTrue(near(s.chi().get(), chi) && s.cooldowns().isReady("avatarbending:earth_armor_meteor_fall"),
                "and no chi or cooldown is spent");
        h.succeed();
    }

    // ---- the badgermole lesson -------------------------------------------------------------------

    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH, timeoutTicks = 40)
    public static void theLessonMakesAMasterWhoKnowsSeismicSenseAndArmorAndIsIdempotent(GameTestHelper h) {
        ServerPlayer p = EarthTestSupport.caster(h, 8.5, 2, 8.5, 0f, 0f);
        BenderState s = EarthTestSupport.state(p);
        s.forceElement(Element.EARTH);
        s.setTier(MasteryTier.ADEPT);
        h.assertFalse(EarthPersistentFlags.blindBandit(p), "not yet a Blind Bandit");

        MinecraftForge.EVENT_BUS.post(new BadgermoleLessonEvent(p));
        h.assertTrue(s.getTier() == MasteryTier.MASTER, "the lesson raises the earth tier to master");
        h.assertTrue(s.hasLearned(EarthArmorLessonListener.SEISMIC_SENSE) && s.hasLearned(EarthArmorLessonListener.EARTH_ARMOR),
                "seismic sense and earth armor are learned");
        h.assertTrue(EarthPersistentFlags.blindBandit(p), "the Blind Bandit flag is set");

        Set<String> learned = new HashSet<>(s.getLearned());
        String equipped = s.getEquipped();
        MinecraftForge.EVENT_BUS.post(new BadgermoleLessonEvent(p, BlockPos.ZERO));
        h.assertTrue(s.getTier() == MasteryTier.MASTER && learned.equals(new HashSet<>(s.getLearned()))
                && equipped.equals(s.getEquipped()) && EarthPersistentFlags.blindBandit(p), "a second lesson changes nothing");
        h.succeed();
    }
}
