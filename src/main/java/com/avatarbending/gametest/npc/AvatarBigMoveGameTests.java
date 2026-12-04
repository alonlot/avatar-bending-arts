package com.avatarbending.gametest.npc;

import com.avatarbending.AvatarBending;
import com.avatarbending.avatar.AvatarBigMoveControl;
import com.avatarbending.avatar.AvatarBigMoves;
import com.avatarbending.avatar.AvatarBigMoves.Refusal;
import com.avatarbending.avatar.AvatarRules;
import com.avatarbending.avatar.CAvatarActionPacket;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.fakeContext;
import static com.avatarbending.gametest.AbilityGameTestSupport.newNetworkedServerPlayer;

/**
 * Fight feel 2.5: the Avatar State's big moves control the target for their full time and always give it back. The
 * session is driven by the real server tick; every test waits the real ticks (windup 25 / 30 / 40, control 58 / 50 / 34).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AvatarBigMoveGameTests {
    private static final String BATCH = "avatar_bigmove";

    private static BenderState state(ServerPlayer p) { return BenderData.of(p).orElseThrow(IllegalStateException::new).state(); }

    /** An Avatar of {@code element} who also bends the other three, in the Avatar State, at (4, 1, 1) facing +z. */
    private static ServerPlayer avatar(GameTestHelper helper, Element bar) {
        ServerPlayer p = newNetworkedServerPlayer(helper);
        p.moveTo(helper.absoluteVec(new Vec3(4, 1, 1)));
        BenderState s = state(p);
        s.awaken(Element.AIR);
        s.setTier(MasteryTier.MASTER);
        s.avatar().setAvatar(true);
        for (Element e : new Element[]{Element.WATER, Element.EARTH, Element.FIRE}) s.avatar().openElement(e);
        s.avatar().setStateTicks(AvatarRules.AVATAR_STATE_TICKS);
        s.loadout().setBarElement(bar);
        p.setYRot(0f);
        return p;
    }

    /** A cow (full AI) three blocks ahead of the caster. */
    private static Cow cow(GameTestHelper helper) {
        Cow cow = EntityType.COW.create(helper.getLevel());
        cow.moveTo(helper.absoluteVec(new Vec3(4, 1, 4)));
        helper.getLevel().addFreshEntity(cow);
        return cow;
    }

    private static double horizontal(Vec3 a, Vec3 b) { return Math.hypot(a.x - b.x, a.z - b.z); }

    private static void freed(GameTestHelper helper, Cow cow, String when) {
        helper.assertTrue(!AvatarBigMoveControl.isControlled(cow), "target still held " + when);
        helper.assertTrue(!cow.isNoGravity(), "gravity not restored " + when);
        helper.assertTrue(!cow.isNoAi(), "AI not restored " + when);
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void waterCarryMovesTheTargetFiveBlocksAndSetsItDown(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = avatar(helper, Element.WATER);
        Cow cow = cow(helper);
        helper.assertTrue(AvatarBigMoveControl.start(caster, cow, Element.WATER) == Refusal.OK, "the move did not start");
        int windup = AvatarBigMoves.Move.WATER_CARRY.windupTicks();
        Vec3[] taken = new Vec3[1];
        helper.runAfterDelay(windup - 2, () -> {
            taken[0] = cow.position();
            helper.assertTrue(!cow.isNoGravity(), "gravity locked during the windup");
        });
        helper.runAfterDelay(windup + 30, () -> {
            helper.assertTrue(AvatarBigMoveControl.isControlled(cow), "not held mid carry");
            helper.assertTrue(cow.isNoGravity() && cow.isNoAi(), "no movement lock mid carry");
            helper.assertTrue(horizontal(taken[0], cow.position()) > 1.5, "carry has not moved the target at mid carry");
        });
        helper.runAfterDelay(windup + AvatarBigMoves.Move.WATER_CARRY.controlTicks() + 3, () -> {
            freed(helper, cow, "after the carry");
            double moved = horizontal(taken[0], cow.position());
            helper.assertTrue(moved >= 4.0 && moved <= 7.0, "carried " + moved + " blocks, wanted 4-7");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void stonePinHoldsTheTargetStillFor50TicksThenFreesIt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = avatar(helper, Element.EARTH);
        Cow cow = cow(helper);
        helper.assertTrue(AvatarBigMoveControl.start(caster, cow, Element.EARTH) == Refusal.OK, "the move did not start");
        int windup = AvatarBigMoves.Move.EARTH_PIN.windupTicks();
        int control = AvatarBigMoves.Move.EARTH_PIN.controlTicks();
        Vec3[] pinned = new Vec3[1];
        helper.runAfterDelay(windup + 2, () -> pinned[0] = cow.position());
        for (int d = windup + 3; d < windup + control - 1; d++) {
            final int at = d;
            helper.runAfterDelay(d, () -> {
                helper.assertTrue(AvatarBigMoveControl.isControlled(cow), "released early at tick " + at);
                double drift = cow.position().distanceTo(pinned[0]);
                helper.assertTrue(drift <= AvatarBigMoves.HOLD_TOLERANCE, "target moved " + drift + " at tick " + at);
            });
        }
        helper.runAfterDelay(windup + control + 3, () -> {
            freed(helper, cow, "after the pin");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void airDomeHoldsTheTargetFor34Ticks(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = avatar(helper, Element.AIR);
        Cow cow = cow(helper);
        helper.assertTrue(AvatarBigMoveControl.start(caster, cow, Element.AIR) == Refusal.OK, "the move did not start");
        int windup = AvatarBigMoves.Move.AIR_DOME.windupTicks();
        int control = AvatarBigMoves.Move.AIR_DOME.controlTicks();
        Vec3[] held = new Vec3[1];
        helper.runAfterDelay(windup + 2, () -> held[0] = cow.position());
        for (int d = windup + 3; d < windup + control - 1; d++) {
            final int at = d;
            helper.runAfterDelay(d, () -> {
                helper.assertTrue(AvatarBigMoveControl.isControlled(cow), "released early at tick " + at);
                helper.assertTrue(cow.position().distanceTo(held[0]) <= AvatarBigMoves.HOLD_TOLERANCE, "target moved at tick " + at);
            });
        }
        helper.runAfterDelay(windup + control + 3, () -> {
            freed(helper, cow, "after the dome");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void theAvatarStateEndingFreesTheTargetAtOnce(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = avatar(helper, Element.WATER);
        Cow cow = cow(helper);
        helper.assertTrue(AvatarBigMoveControl.start(caster, cow, Element.WATER) == Refusal.OK, "the move did not start");
        helper.runAfterDelay(AvatarBigMoves.Move.WATER_CARRY.windupTicks() + 20, () -> {
            helper.assertTrue(cow.isNoGravity() && AvatarBigMoveControl.isControlled(cow), "carry not running");
            state(caster).avatar().setStateTicks(0);
        });
        helper.runAfterDelay(AvatarBigMoves.Move.WATER_CARRY.windupTicks() + 23, () -> {
            freed(helper, cow, "after the Avatar State ended");
            helper.assertTrue(!AvatarBigMoveControl.isActive(caster), "session left behind");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void theTargetDyingOrTheCasterLeavingLeavesNothingStuck(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = avatar(helper, Element.EARTH);
        Cow cow = cow(helper);
        helper.assertTrue(AvatarBigMoveControl.start(caster, cow, Element.EARTH) == Refusal.OK, "the move did not start");
        helper.runAfterDelay(AvatarBigMoves.Move.EARTH_PIN.windupTicks() + 10, () -> {
            helper.assertTrue(cow.isNoAi(), "pin not running");
            AvatarBigMoveControl.cancel(caster); // the logout / death path
            freed(helper, cow, "after cancel");
            helper.assertTrue(!AvatarBigMoveControl.isActive(caster), "session left behind");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void aKilledTargetEndsTheMove(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = avatar(helper, Element.AIR);
        Cow cow = cow(helper);
        helper.assertTrue(AvatarBigMoveControl.start(caster, cow, Element.AIR) == Refusal.OK, "the move did not start");
        helper.runAfterDelay(AvatarBigMoves.Move.AIR_DOME.windupTicks() + 5, () -> cow.kill());
        helper.runAfterDelay(AvatarBigMoves.Move.AIR_DOME.windupTicks() + 8, () -> {
            helper.assertTrue(!AvatarBigMoveControl.isActive(caster), "the move outlived its target");
            helper.assertTrue(!AvatarBigMoveControl.isControlled(cow), "dead target still on the books");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void refusalsAndCooldown(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = avatar(helper, Element.FIRE);
        Cow cow = cow(helper);
        helper.assertTrue(AvatarBigMoveControl.start(caster, cow, Element.FIRE) == Refusal.NO_FIRE_MOVE, "fire has a big move");
        helper.assertTrue(!AvatarBigMoveControl.isActive(caster), "a fire move started");
        state(caster).avatar().setStateTicks(0);
        helper.assertTrue(AvatarBigMoveControl.start(caster, cow, Element.WATER) == Refusal.NOT_IN_STATE, "started outside the state");
        state(caster).avatar().setStateTicks(AvatarRules.AVATAR_STATE_TICKS);
        helper.assertTrue(AvatarBigMoveControl.start(caster, cow, Element.WATER) == Refusal.OK, "did not start");
        helper.assertTrue(AvatarBigMoveControl.start(caster, cow, Element.AIR) == Refusal.BUSY, "two moves at once");
        AvatarBigMoveControl.cancel(caster);
        helper.assertTrue(AvatarBigMoveControl.start(caster, cow, Element.WATER) == Refusal.COOLDOWN, "no cooldown after a move");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void theKeyCastsTheBarElementsMoveOnTheLookTarget(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer caster = avatar(helper, Element.EARTH);
        Cow cow = cow(helper);
        Vec3 eye = caster.getEyePosition();
        Vec3 chest = cow.position().add(0, 0.7, 0);
        caster.setXRot((float) Math.toDegrees(Math.atan2(eye.y - chest.y, chest.z - eye.z)));
        CAvatarActionPacket.handle(new CAvatarActionPacket(2), fakeContext(caster));
        helper.assertTrue(AvatarBigMoveControl.isActive(caster), "the key did not start the move");
        helper.assertTrue(AvatarBigMoveControl.isControlled(cow), "the look target is not the one held");
        AvatarBigMoveControl.cancel(caster);
        helper.succeed();
    }
}
