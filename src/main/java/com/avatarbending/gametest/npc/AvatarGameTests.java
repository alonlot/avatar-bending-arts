package com.avatarbending.gametest.npc;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.CastResult;
import com.avatarbending.avatar.AvatarInteractions;
import com.avatarbending.registry.AvatarItems;
import com.avatarbending.avatar.AvatarRules;
import com.avatarbending.avatar.AvatarState;
import com.avatarbending.avatar.AvatarWorldData;
import com.avatarbending.avatar.Energybending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.registry.NpcEntities;
import com.avatarbending.npc.NpcNation;
import com.avatarbending.npc.NpcRank;
import com.avatarbending.npc.NpcRole;
import com.avatarbending.npc.NpcTeaching;
import com.avatarbending.npc.SettlementPopulator;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Set;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.castResult;
import static com.avatarbending.gametest.AbilityGameTestSupport.newNetworkedServerPlayer;

/** Milestones B-D (spec 2.1, 3, 4): settlement roster, the Avatar path, the Avatar State, energybending, teaching. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AvatarGameTests {
    private static final String BATCH = "avatar";
    private static final String P = "avatarbending:";

    private static ServerPlayer player(GameTestHelper helper, Element e, MasteryTier tier, double x, double z) {
        ServerPlayer p = newNetworkedServerPlayer(helper);
        p.moveTo(helper.absoluteVec(new Vec3(x, 1, z)));
        BenderState s = state(p);
        s.awaken(e);
        s.setTier(tier);
        return p;
    }

    private static BenderState state(ServerPlayer p) { return BenderData.of(p).orElseThrow(IllegalStateException::new).state(); }

    private static NpcBenderEntity npc(GameTestHelper helper, NpcNation nation, NpcRank rank, NpcRole role, double x, double z) {
        NpcBenderEntity npc = NpcEntities.TYPES.get(nation).get().create(helper.getLevel());
        npc.moveTo(helper.absoluteVec(new Vec3(x, 1, z)));
        npc.configure(rank, role);
        helper.getLevel().addFreshEntity(npc);
        return npc;
    }

    private static void allFourMastered(BenderState s) {
        s.avatar().setAvatar(true);
        for (Element e : new Element[]{Element.AIR, Element.WATER, Element.EARTH}) {
            if (e == s.getElement()) continue;
            s.avatar().openElement(e);
            s.avatar().setExtraTier(e, MasteryTier.MASTER);
        }
        s.avatar().openElement(Element.FIRE);
        s.avatar().setExtraTier(Element.FIRE, MasteryTier.MASTER);
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void sageRecognisesOneAvatarPerWorld(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        AvatarWorldData data = AvatarWorldData.get(helper.getLevel().getServer());
        var saved = data.avatar();
        data.setAvatar(null);
        try {
            NpcBenderEntity sage = npc(helper, NpcNation.FIRE_NATION, NpcRank.MASTER, NpcRole.SAGE, 4, 4);
            ServerPlayer first = player(helper, Element.FIRE, MasteryTier.ADEPT, 3, 3);
            first.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AvatarItems.AVATAR_RELIC.get()));
            AvatarInteractions.handle(sage, first);
            helper.assertTrue(!state(first).avatar().isAvatar(), "an ADEPT was proclaimed");
            state(first).setTier(MasteryTier.MASTER);
            AvatarInteractions.handle(sage, first);
            helper.assertTrue(state(first).avatar().isAvatar(), "a MASTER with the relic was not proclaimed");
            helper.assertTrue(first.getMainHandItem().isEmpty(), "the relic was not consumed");
            helper.assertTrue(first.getUUID().equals(data.avatar()), "world data does not name the Avatar");

            ServerPlayer second = player(helper, Element.WATER, MasteryTier.MASTER, 5, 3);
            second.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AvatarItems.AVATAR_RELIC.get()));
            AvatarInteractions.handle(sage, second);
            helper.assertTrue(!state(second).avatar().isAvatar(), "a second Avatar was proclaimed");
            helper.assertTrue(!second.getMainHandItem().isEmpty(), "the refused relic was consumed");
        } finally {
            data.setAvatar(saved);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void namedMasterOpensOnlyTheNextElementInTheCycle(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = player(helper, Element.FIRE, MasteryTier.MASTER, 2, 2);
        state(p).avatar().setAvatar(true);
        NpcBenderEntity water = npc(helper, NpcNation.WATER_TRIBE, NpcRank.NAMED_MASTER, NpcRole.WARRIOR, 4, 4);
        NpcBenderEntity air = npc(helper, NpcNation.AIR_NOMADS, NpcRank.NAMED_MASTER, NpcRole.MONK, 6, 4);
        AvatarInteractions.handle(water, p);
        helper.assertTrue(!state(p).bends(Element.WATER), "water opened before air (cycle Fire -> Air -> Water)");
        AvatarInteractions.handle(air, p);
        helper.assertTrue(state(p).bends(Element.AIR), "air not opened for a fire master Avatar");
        helper.assertTrue(state(p).tierFor(Element.AIR) == MasteryTier.NOVICE, "a new element must start at NOVICE");
        AvatarInteractions.handle(water, p);
        helper.assertTrue(!state(p).bends(Element.WATER), "water opened before air was mastered");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void avatarStateTriggersNearDeathFreesChiQuartersCooldownsAndCostsOnExit(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = player(helper, Element.FIRE, MasteryTier.MASTER, 2, 2);
        BenderState s = state(p);
        s.avatar().setAvatar(true);
        s.avatar().openElement(Element.AIR);
        s.learn(P + "fire_fists", Element.FIRE, MasteryTier.NOVICE);
        s.equip(P + "fire_fists");
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 6, 1, 6);
        float lethalish = p.getHealth() - p.getMaxHealth() * 0.1f;
        AvatarState.hurt(new LivingHurtEvent(p, p.damageSources().mobAttack(zombie), lethalish));
        helper.assertTrue(s.avatar().inAvatarState(), "near-death hit did not trigger the Avatar State");

        float chi = s.chi().get();
        CastResult r = castResult(p, s, P + "fire_fists", 0f);
        helper.assertTrue(r.fired(), "cast refused in the Avatar State: " + r.refusal());
        helper.assertTrue(s.chi().get() >= chi, "chi was spent in the Avatar State");
        int cd = Abilities.REGISTRY.get(P + "fire_fists").orElseThrow().cooldownTicks();
        helper.assertTrue(s.cooldowns().remaining(P + "fire_fists") == Math.max(1, cd / 4), "cooldown not quartered");

        s.avatar().setStateTicks(1);
        AvatarState.tickPlayer(p);
        helper.assertTrue(!s.avatar().inAvatarState(), "the Avatar State did not end");
        helper.assertTrue(s.chi().get() == 0f, "exit did not drain chi");
        helper.assertTrue(p.hasEffect(MobEffects.WEAKNESS) && p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "no exhaustion");
        helper.assertTrue(AvatarRules.canEnterState(s, p.level().getGameTime(), false) == AvatarRules.StateTrigger.ON_COOLDOWN,
                "no one-day cooldown after the Avatar State");
        zombie.discard();
        helper.succeed();
    }

    /** Runs the Avatar State tick plus a crude gravity/move step so a detached player shows the hover. */
    private static double hoverHeightAfter(ServerPlayer p, int ticks) {
        double y0 = p.getY();
        for (int i = 0; i < ticks; i++) {
            AvatarState.tickPlayer(p);
            p.move(net.minecraft.world.entity.MoverType.SELF, p.getDeltaMovement());
            Vec3 v = p.getDeltaMovement();
            p.setDeltaMovement(0, (v.y - 0.08) * 0.98, 0);
        }
        return p.getY() - y0;
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void anAirAvatarInTheStateHoversAboutOneBlockAndANonAirAvatarDoesNot(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer air = player(helper, Element.AIR, MasteryTier.MASTER, 2, 2);
        state(air).avatar().setAvatar(true);
        state(air).avatar().setStateTicks(400);
        double rose = hoverHeightAfter(air, 60);
        helper.assertTrue(rose > 0.85 && rose < 1.2, "air Avatar should hover about 1 block up, rose " + rose);
        air.setPos(air.getX(), air.getY(), air.getZ());
        helper.assertTrue(air.fallDistance == 0f, "hover must not build fall damage");

        ServerPlayer fire = player(helper, Element.FIRE, MasteryTier.MASTER, 5, 5);
        state(fire).avatar().setAvatar(true);
        state(fire).avatar().setStateTicks(400);
        double fireRise = hoverHeightAfter(fire, 60);
        helper.assertTrue(fireRise < 0.2, "a fire Avatar with no air must not hover, rose " + fireRise);

        ServerPlayer opened = player(helper, Element.FIRE, MasteryTier.MASTER, 8, 2);
        state(opened).avatar().setAvatar(true);
        state(opened).avatar().openElement(Element.AIR);
        state(opened).avatar().setStateTicks(400);
        double openedRise = hoverHeightAfter(opened, 60);
        helper.assertTrue(openedRise > 0.85 && openedRise < 1.2, "an Avatar who opened air hovers, rose " + openedRise);
        helper.succeed();
    }

    private static void inState(ServerPlayer p) {
        state(p).avatar().setAvatar(true);
        state(p).avatar().setStateTicks(400);
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void anAirAvatarFliesInTheStateAndItEndsOnExitAndAFireAvatarDoesNotFly(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer air = player(helper, Element.AIR, MasteryTier.MASTER, 2, 2);
        float before = air.getAbilities().getFlyingSpeed();
        helper.assertTrue(!air.getAbilities().mayfly, "an ordinary player starts without mayfly");
        inState(air);
        AvatarState.tickPlayer(air);
        helper.assertTrue(air.getAbilities().mayfly && AvatarState.flightGranted(air), "the air Avatar was not granted flight");
        helper.assertTrue(air.getAbilities().getFlyingSpeed() == AvatarRules.FLY_SPEED, "flying speed " + air.getAbilities().getFlyingSpeed());
        state(air).avatar().setStateTicks(1);
        AvatarState.tickPlayer(air);
        helper.assertTrue(!state(air).avatar().inAvatarState(), "the state should have ended");
        helper.assertTrue(!air.getAbilities().mayfly && !air.getAbilities().flying && !AvatarState.flightGranted(air), "flight leaked past the exit");
        helper.assertTrue(air.getAbilities().getFlyingSpeed() == before, "flying speed not restored exactly: " + air.getAbilities().getFlyingSpeed());

        ServerPlayer fire = player(helper, Element.FIRE, MasteryTier.MASTER, 5, 5);
        inState(fire);
        AvatarState.tickPlayer(fire);
        helper.assertTrue(!fire.getAbilities().mayfly && !AvatarState.flightGranted(fire), "a fire Avatar must not fly");

        ServerPlayer opened = player(helper, Element.FIRE, MasteryTier.MASTER, 8, 2);
        inState(opened);
        state(opened).avatar().openElement(Element.AIR);
        AvatarState.tickPlayer(opened);
        helper.assertTrue(opened.getAbilities().mayfly, "an Avatar who opened air flies");
        AvatarState.onDeath(opened);
        helper.assertTrue(!opened.getAbilities().mayfly && !AvatarState.flightGranted(opened), "flight leaked past death");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theStatesFlightNeverTouchesCreativeFlightAndLogoutAndDimensionRemoveIt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer creative = player(helper, Element.AIR, MasteryTier.MASTER, 2, 2);
        creative.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        creative.getAbilities().setFlyingSpeed(0.1f);
        creative.getAbilities().flying = true;
        inState(creative);
        AvatarState.tickPlayer(creative);
        helper.assertTrue(!AvatarState.flightGranted(creative), "creative flight must not be granted over");
        helper.assertTrue(creative.getAbilities().getFlyingSpeed() == 0.1f, "creative flying speed was changed");
        state(creative).avatar().setStateTicks(1);
        AvatarState.tickPlayer(creative);
        helper.assertTrue(creative.getAbilities().mayfly && creative.getAbilities().flying, "creative flight must survive the exit");
        helper.assertTrue(creative.getAbilities().getFlyingSpeed() == 0.1f, "creative flying speed changed on exit");

        ServerPlayer p = player(helper, Element.AIR, MasteryTier.MASTER, 6, 2);
        inState(p);
        AvatarState.tickPlayer(p);
        helper.assertTrue(AvatarState.flightGranted(p), "no flight");
        AvatarState.endFlight(p); // what logout and a dimension change call
        helper.assertTrue(!p.getAbilities().mayfly && p.getAbilities().getFlyingSpeed() == 0.05f, "end of flight left a grant or a speed");
        AvatarState.tickPlayer(p); // still in the state: the next tick grants again
        helper.assertTrue(AvatarState.flightGranted(p), "flight did not come back while still in the state");
        AvatarState.endFlight(p);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void dyingInTheAvatarStateEndsTheCycleButKeepsTheBirthElement(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = player(helper, Element.EARTH, MasteryTier.MASTER, 2, 2);
        BenderState s = state(p);
        s.avatar().setAvatar(true);
        s.avatar().openElement(Element.FIRE);
        s.avatar().setStateTicks(100);
        AvatarState.onDeath(p);
        helper.assertTrue(!s.avatar().isAvatar(), "still the Avatar after dying in the Avatar State");
        helper.assertTrue(!s.bends(Element.FIRE), "kept an opened element");
        helper.assertTrue(s.getElement() == Element.EARTH && s.getTier() == MasteryTier.MASTER, "lost the birth element");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void energybendingTakesAndRestoresASubduedNpcsBendingWithinItsLimits(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = player(helper, Element.AIR, MasteryTier.MASTER, 2.5, 2.5);
        BenderState s = state(p);
        NpcBenderEntity target = npc(helper, NpcNation.FIRE_NATION, NpcRank.SOLDIER, NpcRole.WARRIOR, 4, 2.5);
        helper.assertTrue(Energybending.start(p, target, true) == AvatarRules.Energy.NOT_AVATAR, "a non-Avatar energybent");
        allFourMastered(s);
        helper.assertTrue(Energybending.start(p, target, true) == AvatarRules.Energy.NOT_BLESSED, "energybent without the Lion Turtle");
        s.avatar().setLionTurtleBlessed(true);
        helper.assertTrue(Energybending.start(p, target, true) == AvatarRules.Energy.TARGET_NOT_SUBDUED, "took from a healthy target");
        target.setHealth(target.getMaxHealth() * 0.2f);
        helper.assertTrue(Energybending.start(p, target, true) == AvatarRules.Energy.OK, "refused a valid energybend");
        Energybending.complete(p, target, true);
        helper.assertTrue(target.state().getElement() == Element.NONE, "bending not taken");
        helper.assertTrue(target.state().avatar().taken() == Element.FIRE, "taken element not recorded");
        helper.assertTrue(Energybending.start(p, target, false) == AvatarRules.Energy.ON_COOLDOWN, "no three-day cooldown");
        s.avatar().setEnergyReadyAt(0);
        helper.assertTrue(Energybending.start(p, target, false) == AvatarRules.Energy.OK, "refused a valid restore");
        Energybending.complete(p, target, false);
        helper.assertTrue(target.state().getElement() == Element.FIRE, "bending not restored");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void energybendingDrawsTheSubduedTargetToArmsLengthAndTakesAboutThreeSeconds(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = player(helper, Element.AIR, MasteryTier.MASTER, 2.5, 2.5);
        BenderState s = state(p);
        allFourMastered(s);
        s.avatar().setLionTurtleBlessed(true);
        NpcBenderEntity target = npc(helper, NpcNation.FIRE_NATION, NpcRank.SOLDIER, NpcRole.WARRIOR, 2.5, 4.0);
        target.setHealth(target.getMaxHealth() * 0.2f);
        helper.assertTrue(Energybending.start(p, target, true) == AvatarRules.Energy.OK, "refused a valid energybend");
        helper.assertTrue(p.distanceTo(target) < 1.6, "the target was not drawn to arm's length: " + p.distanceTo(target));
        helper.assertTrue(Energybending.CHANNEL_TICKS >= 50 && Energybending.CHANNEL_TICKS <= 60, "the channel is not about 2.5-3 seconds");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void masterTeachesTheNextAllowedFamilyForEmeralds(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        NpcBenderEntity master = npc(helper, NpcNation.FIRE_NATION, NpcRank.NAMED_MASTER, NpcRole.WARRIOR, 6, 6);
        ServerPlayer p = player(helper, Element.FIRE, MasteryTier.NOVICE, 2, 2);
        BenderState s = state(p);
        var lesson = NpcTeaching.nextLesson(master, s);
        helper.assertTrue(lesson != null && lesson.requiredTier() == MasteryTier.NOVICE, "first lesson is not NOVICE: " + lesson);
        NpcTeaching.handle(master, p);
        helper.assertTrue(!s.hasLearned(lesson.id()), "taught without the fee");
        p.getInventory().add(new ItemStack(Items.EMERALD, 4));
        NpcTeaching.handle(master, p);
        helper.assertTrue(s.hasLearned(lesson.id()), "not taught after paying");
        helper.assertTrue(p.getInventory().countItem(Items.EMERALD) == 0, "fee not taken");
        // A NOVICE is never offered an ADEPT or MASTER family, however many lessons it buys.
        for (int i = 0; i < 12; i++) {
            p.getInventory().add(new ItemStack(Items.EMERALD, 12));
            NpcTeaching.handle(master, p);
        }
        for (String id : s.getLearned()) {
            helper.assertTrue(Abilities.REGISTRY.get(id).orElseThrow().requiredTier() == MasteryTier.NOVICE,
                    "a NOVICE was taught " + id);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void calderaTownRosterSpawnsPersistentFireNationNpcs(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        var roster = SettlementPopulator.ROSTERS.get(new net.minecraft.resources.ResourceLocation(AvatarBending.MODID, "caldera_town"));
        var a = helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1));
        var b = helper.absolutePos(new net.minecraft.core.BlockPos(14, 4, 10));
        var spawned = SettlementPopulator.populate(helper.getLevel(), BoundingBox.fromCorners(a, b), roster);
        helper.assertTrue(spawned.size() == 12, "expected 12 NPCs, got " + spawned.size());
        long named = spawned.stream().filter(n -> n.getRank() == NpcRank.NAMED_MASTER).count();
        long sages = spawned.stream().filter(n -> n.getRole() == NpcRole.SAGE).count();
        helper.assertTrue(named == 2 && sages == 1, "named masters (Hoshin and the combustion master) " + named + ", sages " + sages);
        for (NpcBenderEntity n : spawned) {
            helper.assertTrue(n.isPersistenceRequired(), "settlement NPC would despawn");
            helper.assertTrue(n.nation() == NpcNation.FIRE_NATION, "wrong nation");
            n.discard();
        }
        helper.succeed();
    }

    /** Spec 2.1: world-lane markers are placed with the piece's origin and rotation (the same transform as its blocks). */
    @GameTest(template = "empty", batch = BATCH)
    public static void settlementMarkersArePlacedWithThePiecesRotation(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        var t = new com.avatarbending.npc.SettlementMarkers.Template("avatarbending:test/marker_probe", NpcNation.EARTH_KINGDOM,
                java.util.List.of(new com.avatarbending.npc.SettlementMarkers.Point("guard", 2, 0, 0, "north",
                        NpcRank.SOLDIER, NpcRole.WARRIOR, "")));
        var origin = helper.absolutePos(new net.minecraft.core.BlockPos(6, 1, 4));
        var placed = SettlementPopulator.placeMarkers(helper.getLevel(), origin,
                net.minecraft.world.level.block.Rotation.CLOCKWISE_90, t);
        helper.assertTrue(placed.size() == 1, "expected one NPC");
        NpcBenderEntity npc = placed.get(0);
        // Clockwise 90: template (x, y, z) -> (-z, y, x); facing north -> east.
        var expected = origin.offset(0, 0, 2);
        helper.assertTrue(npc.blockPosition().equals(expected), "placed at " + npc.blockPosition() + ", expected " + expected);
        helper.assertTrue(net.minecraft.core.Direction.fromYRot(npc.getYRot()) == net.minecraft.core.Direction.EAST,
                "facing " + net.minecraft.core.Direction.fromYRot(npc.getYRot()));
        helper.assertTrue(npc.isPersistenceRequired() && npc.hasRestriction(), "a settlement NPC must stay at its post");
        // The real marker files from the world lanes are loaded.
        for (String template : java.util.List.of("avatarbending:earth/walled_town", "avatarbending:water/agna_qela",
                "avatarbending:air/summit_temple", "avatarbending:air/hanging_temple")) {
            var m = com.avatarbending.npc.SettlementMarkers.forTemplate(template);
            helper.assertTrue(m.isPresent() && !m.get().points().isEmpty(), "no markers loaded for " + template);
        }
        npc.discard();
        helper.succeed();
    }
}
