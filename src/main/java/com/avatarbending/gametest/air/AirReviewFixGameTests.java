package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.air.AirChannel;
import com.avatarbending.ability.air.AirChannels;
import com.avatarbending.ability.air.AirForce;
import com.avatarbending.ability.air.AirGuard;
import com.avatarbending.ability.air.AirMotion;
import com.avatarbending.ability.air.AirPull;
import com.avatarbending.ability.air.AirStrikes;
import com.avatarbending.ability.air.Aircupressure;
import com.avatarbending.ability.air.YangchenSuffocation;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.FloatGrants;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.entity.fire.LightningBoltConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.cast;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.freshAirState;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.tickChannels;

/**
 * The 4B review findings (M1-M6, m1-m7), one GameTest each, every one naming the production line that
 * turns it red. Casters are detached players (yaw 0 faces +Z, feet y = 1); detached players are not in
 * the level, so the seams that take the player directly are driven here.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirReviewFixGameTests {
    private static final String BATCH = "AirReviewFixGameTests";
    private static final ResourceLocation ACU = new ResourceLocation(AvatarBending.MODID, "aircupressure");
    private static final String FAMILY = "avatarbending:test_review_family";

    private AirReviewFixGameTests() {}

    private static int strike(String id) {
        com.avatarbending.ability.Abilities.bootstrap();
        return com.avatarbending.ability.Abilities.ANIMATIONS.strikeTicks(id);
    }

    private static PlayerTeam peaceTeam(GameTestHelper helper, String name, ServerPlayer... members) {
        Scoreboard sb = helper.getLevel().getScoreboard();
        PlayerTeam old = sb.getPlayerTeam(name);
        if (old != null) sb.removePlayerTeam(old);
        PlayerTeam team = sb.addPlayerTeam(name);
        team.setAllowFriendlyFire(false);
        for (ServerPlayer m : members) sb.addPlayerToTeam(m.getScoreboardName(), team);
        return team;
    }

    private static void dropTeam(GameTestHelper helper, PlayerTeam team) {
        helper.getLevel().getScoreboard().removePlayerTeam(team);
    }

    // ---------------------------------------------------------------- M1 / m3

    // M1. Red if: in AirForce.push the line `if (!mayAffect(bender, target)) return false;` is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void aPushRefusesTeammatesCreativeAndSpectatorsButMovesAFoe(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.namedPlayer(helper, "airfix_bender", 3, 1, 3, 0f, 0f);
        ServerPlayer mate = AirTestSupport.namedPlayer(helper, "airfix_mate", 5, 1, 3, 0f, 0f);
        ServerPlayer creative = AirTestSupport.namedPlayer(helper, "airfix_creative", 7, 1, 3, 0f, 0f);
        ServerPlayer foe = AirTestSupport.namedPlayer(helper, "airfix_foe", 9, 1, 3, 0f, 0f);
        creative.setGameMode(GameType.CREATIVE);
        PlayerTeam team = peaceTeam(helper, "airfix_m1", bender, mate);
        Vec3 shove = new Vec3(0, 0, 1);
        var server = helper.getLevel().getServer();
        boolean pvpBefore = server.isPvpAllowed();
        server.setPvpAllowed(true); // canHarmPlayer is false for everyone while pvp is off
        boolean mateMoved, creativeMoved, foeMoved;
        try {
            mateMoved = AirForce.push(bender, mate, shove, AirLinks.Hit.GUST);
            creativeMoved = AirForce.push(bender, creative, shove, AirLinks.Hit.GUST);
            foeMoved = AirForce.push(bender, foe, shove, AirLinks.Hit.GUST);
        } finally {
            server.setPvpAllowed(pvpBefore);
        }
        dropTeam(helper, team);
        helper.assertFalse(mateMoved, "a teammate (friendly fire off) is not pushed");
        helper.assertTrue(mate.getDeltaMovement().lengthSqr() < 1e-9, "and its motion is untouched");
        helper.assertFalse(creativeMoved, "a creative player is not pushed");
        helper.assertTrue(foeMoved, "control: an ordinary player is");
        helper.assertTrue(foe.getDeltaMovement().z > 0.5, "and flies");
        helper.succeed();
    }

    // M1 (Yangchen). Red if: YangchenSuffocation.mayDaze stops delegating to AirForce.mayAffect, or HoldChannel.tick
    // drops `|| !mayDaze(p, seized)` (the seize then takes a teammate or a creative player).
    @GameTest(template = "empty", batch = BATCH)
    public static void yangchenWillNotSeizeATeammateOrACreativePlayer(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.namedPlayer(helper, "airfix_bender", 3, 1, 3, 0f, 0f);
        ServerPlayer mate = AirTestSupport.namedPlayer(helper, "airfix_mate", 5, 1, 3, 0f, 0f);
        ServerPlayer creative = AirTestSupport.namedPlayer(helper, "airfix_creative", 7, 1, 3, 0f, 0f);
        ServerPlayer foe = AirTestSupport.namedPlayer(helper, "airfix_foe", 9, 1, 3, 0f, 0f);
        creative.setGameMode(GameType.CREATIVE);
        PlayerTeam team = peaceTeam(helper, "airfix_m1y", bender, mate);
        var server = helper.getLevel().getServer();
        boolean pvpBefore = server.isPvpAllowed();
        server.setPvpAllowed(true); // canHarmPlayer is false for everyone while pvp is off
        boolean mateOk, creativeOk, foeOk;
        try {
            mateOk = YangchenSuffocation.mayDaze(bender, mate);
            creativeOk = YangchenSuffocation.mayDaze(bender, creative);
            foeOk = YangchenSuffocation.mayDaze(bender, foe);
        } finally {
            server.setPvpAllowed(pvpBefore);
        }
        dropTeam(helper, team);
        helper.assertFalse(mateOk, "teammate");
        helper.assertFalse(creativeOk, "creative");
        helper.assertTrue(foeOk, "a foe can be dazed");
        helper.succeed();
    }

    // m3. Red if: in AirForce.mayAffect the `target == bender.getRootVehicle() || bender.isPassengerOfSameVehicle(target)` clause is dropped.
    @GameTest(template = "empty", batch = BATCH)
    public static void aShieldPushNeverShovesTheBendersOwnMount(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 3, 1, 3, 0f, 0f);
        LivingEntity pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(3, 1, 3));
        LivingEntity other = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(6, 1, 3));
        bender.startRiding(pig, true);
        boolean mount = AirForce.push(bender, pig, new Vec3(1, 0, 0), AirLinks.Hit.SPIRAL);
        boolean stranger = AirForce.push(bender, other, new Vec3(1, 0, 0), AirLinks.Hit.SPIRAL);
        bender.stopRiding();
        helper.assertFalse(mount, "the mount is left alone");
        helper.assertTrue(stranger, "control: another creature is pushed");
        helper.succeed();
    }

    // ---------------------------------------------------------------- M2

    // M2. Red if: AirProjectileConstruct.strike uses AirDamage.source for a BULLET (no bypass_cooldown: the hurt
    // after a fresh hit is only the partial 0.5), or reintroduces `target.invulnerableTime = 0` (second test).
    @GameTest(template = "empty", batch = BATCH)
    public static void aBulletLandsFullyDuringTheHurtCooldown(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        LivingEntity pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(7, 1, 5));
        pig.setHealth(pig.getMaxHealth());
        pig.hurt(helper.getLevel().damageSources().generic(), 1f); // lastHurt 1, cooldown 20
        float after = pig.getHealth();
        AirProjectileConstruct b = AirProjectileConstruct.launch(p, ACU, p.getEyePosition().add(0, 0, 1),
                AirProjectileConstruct.Params.builder(new Vec3(0, -0.2, 1)).speed(1.0).range(8).damage(1.5f)
                        .shape(AirProjectileConstruct.Shape.BULLET).build());
        helper.succeedWhen(() -> {
            helper.assertFalse(b.isAlive(), "the bullet has struck");
            helper.assertTrue(after - pig.getHealth() >= 1.4f, "the whole 1.5 landed through the cooldown: " + (after - pig.getHealth()));
        });
    }

    // M2. Red if: `target.invulnerableTime = 0;` is put back in AirProjectileConstruct.strike (a refused hit then
    // wipes the target's i-frames).
    @GameTest(template = "empty", batch = BATCH)
    public static void aRefusedBulletLeavesTheHurtCooldownAlone(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        LivingEntity pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(7, 1, 4));
        pig.setInvulnerable(true); // every hit is refused
        pig.invulnerableTime = 15;
        AirProjectileConstruct b = AirProjectileConstruct.launch(p, ACU, p.getEyePosition().add(0, 0, 1),
                AirProjectileConstruct.Params.builder(new Vec3(0, -0.2, 1)).speed(1.0).range(8).damage(1.5f)
                        .shape(AirProjectileConstruct.Shape.BULLET).build());
        helper.succeedWhen(() -> {
            helper.assertFalse(b.isAlive(), "the bullet has struck");
            helper.assertTrue(pig.invulnerableTime > 5, "the cooldown survived the refused hit: " + pig.invulnerableTime);
        });
    }

    // ---------------------------------------------------------------- M3

    private static AirProjectileConstruct rivalBullet(ServerPlayer rival, ServerPlayer target, double z) {
        return AirProjectileConstruct.launch(rival, ACU, target.getEyePosition().add(0, 0, z),
                AirProjectileConstruct.Params.builder(new Vec3(0, 0, -1)).speed(0.02).range(8)
                        .shape(AirProjectileConstruct.Shape.BULLET).build());
    }

    // M3. Red if: Aircupressure.catchBullets pays `CATCH_REFUND * caught` again (drops the `refundFor` cap): 3 bullets
    // would give back 12 against a cost of 3.
    @GameTest(template = "empty", batch = BATCH)
    public static void aCatchNeverMakesChiFromNothing(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        ServerPlayer rival = caster(helper, 7, 1, 12, 180f, 0f);
        List<AirProjectileConstruct> bullets = List.of(rivalBullet(rival, p, 2.0), rivalBullet(rival, p, 2.5), rivalBullet(rival, p, 3.0));
        BenderState s = freshAirState(MasteryTier.ADEPT, Aircupressure.ID);
        s.chi().setAbsolute(20f);
        helper.assertTrue(cast(p, s, Aircupressure.CATCH, 0f), "the catch is cast");
        helper.runAfterDelay(strike(Aircupressure.CATCH) + 8, () -> {
            helper.assertTrue(bullets.stream().noneMatch(Entity::isAlive), "all three were caught");
            helper.assertTrue(s.chi().get() <= 20.001f, "net chi never rises: " + s.chi().get());
            helper.succeed();
        });
    }

    // M3. Red if: Aircupressure.catchNow counts a bullet without `bullet.paidChi()` (a creative thrower's bullets pay out).
    @GameTest(template = "empty", batch = BATCH)
    public static void aCreativeBulletPaysNoRefund(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = AirTestSupport.placedPlayer(helper, 7, 1, 1, 0f, 0f);
        ServerPlayer rival = AirTestSupport.placedPlayer(helper, 7, 1, 12, 180f, 0f);
        rival.setGameMode(GameType.CREATIVE);
        AirProjectileConstruct bullet = rivalBullet(rival, p, 2.0);
        helper.assertFalse(bullet.paidChi(), "a creative thrower's bullet carries no chi");
        BenderState s = freshAirState(MasteryTier.ADEPT, Aircupressure.ID);
        s.chi().setAbsolute(20f);
        cast(p, s, Aircupressure.CATCH, 0f);
        helper.runAfterDelay(strike(Aircupressure.CATCH) + 8, () -> {
            helper.assertFalse(bullet.isAlive(), "caught");
            helper.assertTrue(s.chi().get() <= 17.001f, "only the catch's cost came off: " + s.chi().get());
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- M4

    // M4. Red if: AirForce.absorbable() accepts a LightningBoltConstruct (back to `instanceof FireProjectileConstruct`).
    @GameTest(template = "empty", batch = BATCH)
    public static void anAirShieldNeverSwallowsLightning(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer air = caster(helper, 3, 1, 1, 0f, 0f);
        ServerPlayer fire = caster(helper, 3, 1, 8, 180f, 0f);
        com.avatarbending.entity.fire.FireProjectileConstruct.Params params =
                new com.avatarbending.entity.fire.FireProjectileConstruct.Params(new Vec3(0, 0, -1), 0.05, 30.0,
                        0.5f, 4f, 2, 0, 0, VfxRamp.LIGHTNING, 0.5f);
        LightningBoltConstruct bolt = LightningBoltConstruct.strike(fire, new ResourceLocation("avatarbending:lightning"), params, 30);
        boolean taken = AirForce.deflect(air, bolt, air.position());
        boolean redirected = AirForce.redirectAlong(air, bolt, new Vec3(1, 0, 0));
        boolean returned = AirForce.returnToSender(air, bolt);
        helper.assertFalse(taken || redirected || returned, "no air move takes a lightning bolt");
        helper.assertTrue(bolt.isAlive(), "the bolt flies on");
        bolt.discard();
        helper.succeed();
    }

    // ---------------------------------------------------------------- M5

    // M5. Red if: AirTechnique.execute goes back to `AirCastGate.cooldownTicks(cooldownTicks(), ...)` (the full base in the Avatar State).
    @GameTest(template = "empty", batch = BATCH)
    public static void theAvatarStateKeepsTheQuarterCooldownOnAirTechniques(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, Aircupressure.ID);
        s.avatar().setStateTicks(400);
        int base = com.avatarbending.ability.air.AirTuning.of(Aircupressure.ID).cooldown();
        helper.assertTrue(cast(p, s, Aircupressure.ID, 0f), "cast in the Avatar State");
        int left = s.cooldowns().remaining(Aircupressure.ID);
        helper.assertTrue(left <= Math.max(1, base / 4), "the quarter cooldown stays: " + left + " of base " + base);
        s.avatar().setStateTicks(0);
        helper.succeed();
    }

    // M5. Red if: AirChannels.tickPlayer's drain goes back to the two-argument ChannelRules.drainFor (the Avatar State pays).
    @GameTest(template = "empty", batch = BATCH)
    public static void theAvatarStateDrainsNoChannelChi(GameTestHelper helper) {
        ServerPlayer p = caster(helper, 2, 1, 2, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.MASTER);
        s.avatar().setStateTicks(400);
        s.chi().setAbsolute(10f);
        AirChannelGameTests.Probe probe = new AirChannelGameTests.Probe(AirChannel.Slot.STREAM);
        AirChannels.start(p, s, FAMILY, probe, 10, 2f);
        tickChannels(p, s, 5);
        float chi = s.chi().get();
        AirChannels.stopAll(p, s, com.avatarbending.core.air.bending.ChannelRules.EndReason.LOGOUT);
        s.avatar().setStateTicks(0);
        helper.assertTrue(probe.ticks == 5 && Math.abs(chi - 10f) < 1e-3f, "no chi drained in the Avatar State: " + chi);
        helper.succeed();
    }

    // ---------------------------------------------------------------- M6

    // M6. Red if: AirProjectileConstruct.tryCarry loses `|| entity.getPersistentData().contains(CARRY_KEY)` (the second
    // sphere then records the first one's no-gravity).
    @GameTest(template = "empty", batch = BATCH)
    public static void aThingIsCarriedByOneSphereOnly(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        LivingEntity pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(3, 3, 5));
        AirProjectileConstruct a = AirProjectileConstruct.launch(p, ACU, p.getEyePosition(), sphere());
        AirProjectileConstruct b = AirProjectileConstruct.launch(p, ACU, p.getEyePosition(), sphere());
        helper.assertTrue(a.tryCarry(pig), "the first sphere takes it");
        helper.assertFalse(b.tryCarry(pig), "the second finds it taken");
        a.discard();
        b.discard();
        helper.assertFalse(pig.isNoGravity(), "gravity is back once the first lets go");
        helper.succeed();
    }

    // M6. Red if: the `remove(RemovalReason)` override in AirProjectileConstruct is deleted (a killed sphere leaves it floating).
    @GameTest(template = "empty", batch = BATCH)
    public static void aKilledSphereLetsGoOfItsLoad(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        LivingEntity pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(3, 3, 5));
        LivingEntity floater = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(5, 3, 5));
        floater.setNoGravity(true); // it floated before the sphere: it must still float after
        AirProjectileConstruct a = AirProjectileConstruct.launch(p, ACU, p.getEyePosition(), sphere());
        AirProjectileConstruct b = AirProjectileConstruct.launch(p, ACU, p.getEyePosition(), sphere());
        a.carry(pig);
        b.carry(floater);
        helper.assertTrue(pig.isNoGravity(), "setup: carried");
        a.kill();
        b.kill();
        helper.assertFalse(pig.isNoGravity(), "/kill on the sphere frees the pig's gravity");
        helper.assertTrue(floater.isNoGravity(), "a thing that floated before keeps floating");
        helper.assertFalse(pig.getPersistentData().contains(AirProjectileConstruct.CARRY_KEY), "the marker is gone");
        helper.succeed();
    }

    private static AirProjectileConstruct.Params sphere() {
        return AirProjectileConstruct.Params.builder(new Vec3(0, 0, 1)).speed(0.05).range(8)
                .shape(AirProjectileConstruct.Shape.BALL).build();
    }

    // ---------------------------------------------------------------- m1

    // m1. Red if: AirPull.gatherable loses `&& AirForce.liftable(e)`.
    @GameTest(template = "empty", batch = BATCH)
    public static void gatherAndLevitateSkipVehiclesAndPassengers(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        LivingEntity mount = helper.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(5, 1, 3));
        LivingEntity rider = helper.spawnWithNoFreeWill(EntityType.SILVERFISH, new BlockPos(5, 1, 3));
        LivingEntity loner = helper.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(3, 1, 6));
        rider.startRiding(mount, true);
        List<Entity> got = AirPull.gatherable(p, p.position(), 8f);
        helper.assertFalse(got.contains(mount), "a chicken with a rider is not gathered");
        helper.assertFalse(got.contains(rider), "nor its rider");
        helper.assertTrue(got.contains(loner), "control: a lone chicken is");
        helper.assertTrue(com.avatarbending.ability.air.AirBall.pickLoad(p, p.getEyePosition()) != mount, "levitate does not pick it either");
        helper.succeed();
    }

    // ---------------------------------------------------------------- m2

    // m2. Red if: AirStrikes.schedule loses its `pendingFor(bender) >= MAX_PER_BENDER` drop, or AirCastGuard.check loses
    // `AirStrikes.crowded(player)` (a full queue still charges the cast).
    @GameTest(template = "empty", batch = BATCH)
    public static void oneBenderCannotFillTheStrikeQueueAndIsRefusedBeforePaying(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        ServerPlayer other = caster(helper, 3, 1, 1, 0f, 0f);
        for (int i = 0; i < AirStrikes.MAX_PER_BENDER + 10; i++) AirStrikes.schedule(p, 30, () -> {});
        helper.assertTrue(AirStrikes.pendingFor(p) == AirStrikes.MAX_PER_BENDER, "capped per bender: " + AirStrikes.pendingFor(p));
        AirStrikes.schedule(other, 30, () -> {});
        helper.assertTrue(AirStrikes.pendingFor(other) == 1, "another bender is unaffected");
        BenderState s = freshAirState(MasteryTier.ADEPT, Aircupressure.ID);
        float chi = s.chi().get();
        helper.assertFalse(cast(p, s, Aircupressure.ID, 0f), "a crowded bender's cast is refused");
        helper.assertTrue(s.chi().get() == chi, "and nothing was charged");
        helper.succeed();
    }

    // ---------------------------------------------------------------- m4

    // m4. Red if: AirForce.redirectAlong's `!(p instanceof ThrownTrident)` guard is dropped (the Loyalty trident changes owner).
    @GameTest(template = "empty", batch = BATCH)
    public static void aSwipeDoesNotStealALoyaltyTrident(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        ServerPlayer thrower = caster(helper, 3, 1, 9, 180f, 0f);
        ThrownTrident trident = new ThrownTrident(helper.getLevel(), thrower, new ItemStack(Items.TRIDENT));
        trident.setDeltaMovement(0, 0, -0.5);
        AirForce.redirectAlong(p, trident, new Vec3(0, 0, 1));
        AirForce.returnToSender(p, trident);
        helper.assertTrue(trident.getOwner() == thrower, "the trident is still its thrower's");
        helper.succeed();
    }

    // ---------------------------------------------------------------- m5

    // m5. Red if: AirForce.push stops calling creditPush (setLastHurtByMob / setLastHurtByPlayer).
    @GameTest(template = "empty", batch = BATCH)
    public static void aPushIsCreditedToTheBender(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        LivingEntity pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(5, 1, 3));
        helper.assertTrue(AirForce.push(p, pig, new Vec3(0.5, 0.3, 0), AirLinks.Hit.GUST), "pushed");
        helper.assertTrue(pig.getLastHurtByMob() == p, "the bender is the last attacker");
        helper.assertTrue(pig.getKillCredit() == p, "and gets the kill credit (loot, XP) if it falls");
        helper.succeed();
    }

    // ---------------------------------------------------------------- m6

    // m6. Red if: AirChannels.shutdownPlayer (called for every online player by shutdown) stops ending channels / forgetting motion.
    @GameTest(template = "empty", batch = BATCH)
    public static void aStoppingServerEndsChannelsAndFloatGrants(GameTestHelper helper) {
        ServerPlayer p = caster(helper, 2, 1, 2, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.MASTER);
        AirChannelGameTests.Probe probe = new AirChannelGameTests.Probe(AirChannel.Slot.MOVEMENT);
        AirChannels.start(p, s, FAMILY, probe, 100, 0f);
        AirMotion.grantFloat(p, FloatGrants.Reason.SPOUT);
        helper.assertTrue(AirMotion.hasAnyFloat(p), "setup: floating");
        AirChannels.shutdownPlayer(p, s);
        helper.assertTrue(probe.ends.size() == 1, "the channel's end() ran: " + probe.ends);
        helper.assertFalse(AirMotion.hasAnyFloat(p), "the float grant is gone");
        AirMotion.grantFloat(p, FloatGrants.Reason.FLIGHT);
        AirMotion.forgetAll();
        helper.assertFalse(AirMotion.hasAnyFloat(p), "forgetAll clears the grants of everyone, online or not");
        AirMotion.forget(p);
        helper.succeed();
    }

    // ---------------------------------------------------------------- m7

    // m7. Red if: AirGuard.onLogout / onDeath stop calling forget(uuid).
    @GameTest(template = "empty", batch = BATCH)
    public static void aLeavingOrDyingBenderLeavesNoSteadiedEntry(GameTestHelper helper) {
        ServerPlayer a = caster(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer b = caster(helper, 4, 1, 2, 0f, 0f);
        int base = AirGuard.steadiedCount();
        AirGuard.steady(a);
        AirGuard.steady(b);
        helper.assertTrue(AirGuard.steadiedCount() == base + 2, "setup");
        AirGuard.onLogout(new PlayerEvent.PlayerLoggedOutEvent(a));
        helper.assertTrue(AirGuard.steadiedCount() == base + 1, "logout removes its entry");
        AirGuard.onDeath(new LivingDeathEvent(b, helper.getLevel().damageSources().generic()));
        helper.assertTrue(AirGuard.steadiedCount() == base, "death removes its entry");
        helper.succeed();
    }

    // ---------------------------------------------------------------- T28 review (I1, I2, m1, m2)

    private static BenderState waterAvatarWithAir(String... families) {
        BenderState s = freshAirState(MasteryTier.ADEPT, families);
        s.forceElement(com.avatarbending.core.Element.WATER); // born water, learned air as an Avatar
        s.avatar().setAvatar(true);
        s.avatar().openElement(com.avatarbending.core.Element.AIR);
        s.avatar().setExtraTier(com.avatarbending.core.Element.AIR, MasteryTier.ADEPT);
        return s;
    }

    // I1. Red if: AirChannels.tickPlayer's `!state.bends(Element.AIR)` goes back to `state.getElement() != Element.AIR`.
    @GameTest(template = "empty", batch = BATCH)
    public static void anAvatarWithAirAsAnExtraElementKeepsItsSpoutPastFiveTicks(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = AirTestSupport.placedPlayer(helper, 3, 1, 3, 0f, 0f);
        BenderState s = waterAvatarWithAir(com.avatarbending.ability.air.AirSpout.ID);
        helper.assertTrue(cast(p, s, com.avatarbending.ability.air.AirSpout.ID, 0f), "the column rises");
        tickChannels(p, s, 6);
        helper.assertTrue(AirChannels.isRunning(p, AirChannel.Slot.MOVEMENT), "still running after 6 ticks");
        AirChannels.shutdownPlayer(p, s);
        AirMotion.forget(p);
        helper.succeed();
    }

    // I1 (shield). Red if: the same `bends(Element.AIR)` guard in AirChannels.onPlayerTick is reverted (the listener then never ticks it).
    @GameTest(template = "empty", batch = BATCH)
    public static void anAvatarWithAirAsAnExtraElementKeepsItsShield(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = AirTestSupport.placedPlayer(helper, 3, 1, 3, 0f, 0f);
        BenderState s = waterAvatarWithAir(com.avatarbending.ability.air.AirShield.ID);
        helper.assertTrue(cast(p, s, com.avatarbending.ability.air.AirShield.ID, 0f), "the shield rises");
        tickChannels(p, s, 6);
        helper.assertTrue(AirChannels.isRunning(p, AirChannel.Slot.GUARD), "the shield channel is alive after 6 ticks");
        AirChannels.shutdownPlayer(p, s);
        helper.succeed();
    }

    // I2. Red if: AirScooter.mayCarry's player branch is dropped (any living thing is then mounted).
    @GameTest(template = "empty", batch = BATCH)
    public static void theScooterRefusesCreativePvpOffPlayersAndBossesButCarriesAFoeAndAPig(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.namedPlayer(helper, "airfix_bender", 3, 1, 3, 0f, 0f);
        ServerPlayer creative = AirTestSupport.namedPlayer(helper, "airfix_creative", 5, 1, 3, 0f, 0f);
        ServerPlayer foe = AirTestSupport.namedPlayer(helper, "airfix_foe", 7, 1, 3, 0f, 0f);
        ServerPlayer mate = AirTestSupport.namedPlayer(helper, "airfix_mate", 9, 1, 3, 0f, 0f);
        creative.setGameMode(GameType.CREATIVE);
        LivingEntity pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(11, 1, 3));
        LivingEntity wither = helper.spawnWithNoFreeWill(EntityType.WITHER, new BlockPos(13, 1, 3));
        PlayerTeam team = peaceTeam(helper, "airfix_i2", bender, mate);
        var server = helper.getLevel().getServer();
        boolean pvpBefore = server.isPvpAllowed();
        server.setPvpAllowed(true);
        boolean creativeOk, foeOk, mateOk;
        try {
            creativeOk = com.avatarbending.ability.air.AirScooter.mayCarry(bender, creative);
            foeOk = com.avatarbending.ability.air.AirScooter.mayCarry(bender, foe);
            mateOk = com.avatarbending.ability.air.AirScooter.mayCarry(bender, mate);
        } finally {
            server.setPvpAllowed(pvpBefore);
        }
        dropTeam(helper, team);
        helper.assertFalse(creativeOk, "a creative player is never carried");
        helper.assertTrue(foeOk, "control: a pvp-on foe may be");
        helper.assertTrue(mateOk, "an allied teammate may be carried");
        helper.assertTrue(com.avatarbending.ability.air.AirScooter.mayCarry(bender, pig), "control: a pig");
        helper.assertFalse(com.avatarbending.ability.air.AirScooter.mayCarry(bender, wither), "a Wither is a boss: refused");
        helper.succeed();
    }

    // m1. Red if: the `bender == null && target instanceof Player` line of AirForce.mayAffect is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void anOwnerlessConstructNeverAffectsAPlayerButMovesAPig(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer victim = AirTestSupport.namedPlayer(helper, "airfix_victim", 3, 1, 3, 0f, 0f);
        LivingEntity pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(6, 1, 3));
        var server = helper.getLevel().getServer();
        boolean pvpBefore = server.isPvpAllowed();
        server.setPvpAllowed(true);
        boolean player, mob;
        try {
            player = AirForce.mayAffect(null, victim);
            mob = AirForce.mayAffect(null, pig);
        } finally {
            server.setPvpAllowed(pvpBefore);
        }
        helper.assertFalse(player, "no owner: a player is never affected");
        helper.assertTrue(mob, "control: a mob is");
        helper.succeed();
    }

    // m2. Red if: the `AirFlight.forget(player)` call in AirChannels.tickPlayer's not-air branch is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void aFlightPoseEndsWhenTheElementCheckFails(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = AirTestSupport.placedPlayer(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT);
        AirMotion.grantFloat(p, FloatGrants.Reason.FLIGHT);
        p.getAbilities().flying = true;
        com.avatarbending.ability.air.AirFlight.poses(p);
        helper.assertTrue(com.avatarbending.ability.air.AirFlight.isShowing(p, com.avatarbending.ability.air.AirClips.FLIGHT_POSE), "setup: pose showing");
        s.forceElement(com.avatarbending.core.Element.FIRE);
        AirChannels.tickPlayer(p, s);
        helper.assertFalse(com.avatarbending.ability.air.AirFlight.isShowing(p, com.avatarbending.ability.air.AirClips.FLIGHT_POSE), "the pose is cleared");
        AirMotion.forget(p);
        helper.succeed();
    }
}
