package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.air.AirChannel;
import com.avatarbending.ability.air.AirChannels;
import com.avatarbending.ability.air.AirGuard;
import com.avatarbending.ability.air.AirShield;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.ability.air.AirForce;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.cast;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.constructsOf;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.freshAirState;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.tickChannels;

/**
 * Plan 4B Task 11: Air Shield through the real AbilityCaster and the channel runtime - the shield
 * turns an arrow and another bender's current aside and cushions melee (not arrows), only from its
 * strike keyframe on; stunning stance halves the next blow, keeps the bender's footing and returns
 * the blast; the master's cocoon negates everything but the void for 1.5 s, then flings open; a
 * non-master cannot cocoon. Casters are detached (yaw 0 faces +Z, feet y = 1), so the tests drive the
 * channel ticks themselves; every test names the production line that turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirShieldGameTests {
    private static final String BATCH = "AirShieldGameTests";

    private AirShieldGameTests() {}

    private static int strike(String id) {
        Abilities.bootstrap();
        return Abilities.ANIMATIONS.strikeTicks(id);
    }

    // Red if: ShieldChannel.hold's deflectIncoming(p, radius, held) call is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theShieldTurnsAnArrowAside(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.NOVICE, AirShield.ID);
        helper.assertTrue(cast(p, s, AirShield.ID, 0f), "the shield is raised");
        tickChannels(p, s, strike(AirShield.ID));
        Arrow arrow = new Arrow(helper.getLevel(), p.getX(), p.getY() + 1.0, p.getZ() + 2.0);
        arrow.setDeltaMovement(0, 0, -1.2); // flying straight at the bender
        helper.getLevel().addFreshEntity(arrow);
        tickChannels(p, s, 1);
        helper.assertTrue(arrow.getDeltaMovement().z > 0, "the approaching arrow is turned back out, vz " + arrow.getDeltaMovement().z);
        helper.succeed();
    }

    /** A short-lived ticket type: the plot's chunks are held entity-ticking for a few ticks, then released by themselves. */
    private static final net.minecraft.server.level.TicketType<BlockPos> PLOT_LOADED =
            net.minecraft.server.level.TicketType.create("avatarbending_air_test_plot", java.util.Comparator.comparingLong(BlockPos::asLong), 40);

    /** Plots straddle chunk borders wherever they land; a chunk that is not entity-accessible hides what is spawned in it from every entity query. */
    private static void holdPlotChunksLoaded(GameTestHelper helper) {
        BlockPos a = helper.absolutePos(BlockPos.ZERO);
        BlockPos b = helper.absolutePos(new BlockPos(15, 5, 11));
        for (int cx = Math.min(a.getX(), b.getX()) >> 4; cx <= Math.max(a.getX(), b.getX()) >> 4; cx++) {
            for (int cz = Math.min(a.getZ(), b.getZ()) >> 4; cz <= Math.max(a.getZ(), b.getZ()) >> 4; cz++) {
                net.minecraft.world.level.ChunkPos pos = new net.minecraft.world.level.ChunkPos(cx, cz);
                helper.getLevel().getChunkSource().addRegionTicket(PLOT_LOADED, pos, 3, a);
            }
        }
    }

    // Red if: AirForce.deflect's AirProjectileConstruct branch (air.redirect(...)) is deleted.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void theShieldSendsAnotherBendersCurrentAway(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        holdPlotChunksLoaded(helper);
        helper.runAfterDelay(5, () -> { // let the tickets promote the chunks before anything is spawned into them
            ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
            ServerPlayer other = caster(helper, 3, 1, 9, 180f, 0f);
            BenderState s = freshAirState(MasteryTier.NOVICE, AirShield.ID);
            cast(p, s, AirShield.ID, 0f);
            tickChannels(p, s, strike(AirShield.ID));
            AirProjectileConstruct packet = AirProjectileConstruct.launch(other, new ResourceLocation("avatarbending:air_blast"),
                    p.position().add(0, 1.2, 2.0),
                    AirProjectileConstruct.Params.builder(new Vec3(0, 0, -1)).speed(0.5).range(10).damage(1f)
                            .hit(AirLinks.Hit.GUST).build());
            tickChannels(p, s, 1);
            helper.assertTrue(packet.params().direction().z > 0.5, "the current is sent back out, dir " + packet.params().direction()
                    + " added=" + packet.isAddedToWorld() + " pos=" + packet.position() + " p=" + p.position()
                    + " incoming=" + AirForce.incomingNear(helper.getLevel(), p.getBoundingBox().getCenter(), 2.5, p));
            helper.assertTrue(p.getUUID().equals(packet.ownerId()), "it is the shielding bender's now");
            helper.succeed();
        });
    }

    // Red if: in AirGuard.adjust, `isMelee(source) &&` is dropped (arrows would be cushioned too).
    @GameTest(template = "empty", batch = BATCH)
    public static void theShieldCushionsMeleeButNotArrows(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 5));
        BenderState s = freshAirState(MasteryTier.NOVICE, AirShield.ID);
        cast(p, s, AirShield.ID, 0f);
        tickChannels(p, s, strike(AirShield.ID));
        float melee = AirGuard.adjust(p, helper.getLevel().damageSources().mobAttack(husk), 10f);
        Arrow arrow = new Arrow(helper.getLevel(), husk);
        float shot = AirGuard.adjust(p, helper.getLevel().damageSources().arrow(arrow, husk), 10f);
        helper.assertTrue(melee == 5f, "cushion the forceful fist: half, got " + melee);
        helper.assertTrue(shot == 10f, "arrows are deflected, not cushioned, got " + shot);
        helper.succeed();
    }

    // Red if: Guard.tick's `if (age < strikeAge) return true;` is deleted (the guard is up at the key-up).
    @GameTest(template = "empty", batch = BATCH)
    public static void theShieldComesUpOnTheStrikeKeyframe(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 5));
        BenderState s = freshAirState(MasteryTier.NOVICE, AirShield.ID);
        int strike = strike(AirShield.ID);
        helper.assertTrue(strike > 1, "the shield's release clip has a strike keyframe, " + strike);
        cast(p, s, AirShield.ID, 0f);
        tickChannels(p, s, 1);
        helper.assertTrue(AirGuard.adjust(p, helper.getLevel().damageSources().mobAttack(husk), 10f) == 10f,
                "the forearm is still sweeping across: no cushion yet");
        tickChannels(p, s, strike - 1);
        helper.assertTrue(AirGuard.adjust(p, helper.getLevel().damageSources().mobAttack(husk), 10f) == 5f,
                "on the strike the shield is up");
        helper.succeed();
    }

    // Red if: StanceChannel.counter's AirProjectileConstruct.launch(...) statement is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void stunningStanceReturnsTheBlastAtTheAttacker(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 7));
        BenderState s = freshAirState(MasteryTier.NOVICE, AirShield.ID);
        helper.assertTrue(cast(p, s, AirShield.STANCE, 0f), "the stance is taken");
        tickChannels(p, s, strike(AirShield.STANCE));
        float taken = AirGuard.adjust(p, helper.getLevel().damageSources().mobAttack(husk), 8f);
        helper.assertTrue(taken == 4f, "the blow is halved, got " + taken);
        var returned = constructsOf(helper, p, AirProjectileConstruct.class);
        helper.assertTrue(returned.size() == 1 && returned.get(0).params().direction().z > 0.5,
                "the air goes back at the husk: " + returned.size());
        helper.assertFalse(AirChannels.isRunning(p, AirChannel.Slot.GUARD), "the stance is spent");
        helper.assertTrue(AirGuard.adjust(p, helper.getLevel().damageSources().mobAttack(husk), 8f) == 8f, "only the next blow");
        helper.succeed();
    }

    // Red if: AirGuard.onKnockBack's event.setCanceled(true) is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void stunningStanceKeepsStanceAndMomentum(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        ServerPlayer plain = caster(helper, 8, 1, 3, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 7));
        BenderState s = freshAirState(MasteryTier.NOVICE, AirShield.ID);
        cast(p, s, AirShield.STANCE, 0f);
        tickChannels(p, s, strike(AirShield.STANCE));
        AirGuard.adjust(p, helper.getLevel().damageSources().mobAttack(husk), 8f);
        Vec3 before = p.getDeltaMovement();
        p.knockback(1.0, 0, -1); // the blow's knockback, as LivingEntity.hurt applies it after the damage
        plain.knockback(1.0, 0, -1);
        helper.assertTrue(p.getDeltaMovement().distanceTo(before) < 1e-6, "the stance keeps its footing, v " + p.getDeltaMovement());
        helper.assertTrue(plain.getDeltaMovement().z > 0.3, "a bender without the stance is knocked back, v " + plain.getDeltaMovement());
        helper.succeed();
    }

    // Red if: in AirGuard.blocks, `&& !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)` is dropped.
    @GameTest(template = "empty", batch = BATCH)
    public static void theCocoonNegatesAllButTheVoidAndOnlyBriefly(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 6));
        BenderState s = freshAirState(MasteryTier.MASTER, AirShield.ID);
        helper.assertTrue(cast(p, s, AirShield.COCOON, 0f), "a master may cocoon");
        int strike = strike(AirShield.COCOON);
        tickChannels(p, s, strike);
        helper.assertTrue(AirGuard.blocks(p, helper.getLevel().damageSources().mobAttack(husk)), "full negation");
        helper.assertTrue(AirGuard.blocks(p, helper.getLevel().damageSources().fall()), "even a fall");
        helper.assertFalse(AirGuard.blocks(p, helper.getLevel().damageSources().fellOutOfWorld()), "never the void");
        tickChannels(p, s, AirShield.COCOON_TICKS - 1);
        helper.assertTrue(AirGuard.blocks(p, helper.getLevel().damageSources().mobAttack(husk)), "still wrapped on its last tick");
        tickChannels(p, s, 1);
        helper.assertFalse(AirGuard.blocks(p, helper.getLevel().damageSources().mobAttack(husk)), "brief (spec): 1.5 s");
        helper.succeed();
    }

    // Red if: CocoonChannel.end's Targeting.sphere(...) AirForce.push loop is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theCocoonFlingsOpenAndThrowsBackWhatStandsClose(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 5));
        BenderState s = freshAirState(MasteryTier.MASTER, AirShield.ID);
        cast(p, s, AirShield.COCOON, 0f);
        tickChannels(p, s, strike(AirShield.COCOON) + AirShield.COCOON_TICKS - 1);
        helper.assertTrue(husk.getDeltaMovement().z < 0.1, "nothing flung while the cocoon is wrapped");
        tickChannels(p, s, 1);
        helper.assertFalse(AirChannels.isRunning(p, AirChannel.Slot.GUARD), "the cocoon has opened");
        helper.assertTrue(husk.getDeltaMovement().z > 0.3, "flung outward, vz " + husk.getDeltaMovement().z);
        helper.succeed();
    }

    // Red if: air_shield_cocoon's tier in AirTuning becomes NOVICE (also turns AirTuningTest red).
    @GameTest(template = "empty", batch = BATCH)
    public static void theCocoonIsMasterOnly(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, AirShield.ID);
        helper.assertFalse(cast(p, s, AirShield.COCOON, 0f), "spec marks the cocoon (master): CastRules checks the variant's tier");
        helper.assertTrue(cast(p, s, AirShield.STANCE, 0f), "the stance is a novice's");
        helper.succeed();
    }
}
