package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.air.AirBall;
import com.avatarbending.ability.air.AirBlades;
import com.avatarbending.ability.air.AirBlast;
import com.avatarbending.ability.air.AirSwipe;
import com.avatarbending.avatar.AvatarBigMoveControl;
import com.avatarbending.avatar.AvatarBigMoves;
import com.avatarbending.avatar.AvatarRules;
import com.avatarbending.avatar.CAvatarActionPacket;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.network.CSetBarElementPacket;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.AirItems;
import com.avatarbending.server.combat.clash.ClashRegistry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.fakeContext;
import static com.avatarbending.gametest.AbilityGameTestSupport.newNetworkedServerPlayer;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.cast;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.constructsOf;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.freshAirState;

/**
 * Air meets the shared fight rules: the swipe fan is a clash body (it used to be skipped by the auto-registration
 * because it deflects), every air shot registers a body, and the Avatar's bar element switch is fast enough for the
 * big move key to use it at once. Casters are detached (yaw 0 faces +Z, yaw 180 faces -Z).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirCombatHookupGameTests {
    private static final String BATCH = "AirCombatHookup";
    private static final ResourceLocation FIRE_FISTS = new ResourceLocation("avatarbending:fire_fists");

    private AirCombatHookupGameTests() {}

    private static int strike(String id) {
        Abilities.bootstrap();
        return Abilities.ANIMATIONS.strikeTicks(id);
    }

    // Red if AirClash.register stops being called for a deflecting current (the swipe never clashes again), or
    // AirProjectileConstruct.canTouch lets the fan absorb a moving fire shot before the registry sees the meeting.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 80)
    public static void anAirSwipeMeetingAFireShotIsAClash(GameTestHelper h) {
        buildFloor(h, Blocks.STONE);
        ServerPlayer air = caster(h, 7, 1, 1, 0f, 0f);
        ServerPlayer fire = spawnCaster(h, 7, 1, 12, 180f, 0f);
        FireProjectileConstruct ball = FireProjectileConstruct.launch(fire, FIRE_FISTS,
                new FireProjectileConstruct.Params(new Vec3(0, 0, -1), 0.8, 30.0, 0.5f, 0f, 0, 0, 0, VfxRamp.FIRE, 0.5f), 40);
        h.assertTrue(cast(air, freshAirState(MasteryTier.NOVICE, AirSwipe.ID), AirSwipe.ID, 0f), "the swipe is accepted");
        double[] swipeLastZ = {-1};
        double[] ballLastZ = {-1};
        h.onEachTick(() -> {
            for (AirProjectileConstruct c : constructsOf(h, air, AirProjectileConstruct.class)) swipeLastZ[0] = c.getZ();
            if (!ball.isRemoved()) ballLastZ[0] = ball.getZ();
        });
        h.runAfterDelay(strike(AirSwipe.ID) + 14, () -> {
            double base = h.absolutePos(net.minecraft.core.BlockPos.ZERO).getZ();
            h.assertTrue(ball.isRemoved(), "the fire shot is gone");
            h.assertTrue(constructsOf(h, air, AirProjectileConstruct.class).isEmpty(),
                    "the fan is gone too (equal-ish strengths destroy both), so it was a clash and not a pierce");
            h.assertTrue(swipeLastZ[0] - base < 11.0, "they met in the middle, the fan was last seen at z " + (swipeLastZ[0] - base));
            h.assertTrue(ballLastZ[0] - base > 2.0, "the shot did not reach the swiper, last z " + (ballLastZ[0] - base));
            h.succeed();
        });
    }

    // Red if any air shot stops registering a clash body (deflecting fan, blast, kick, blades, staff, ball).
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void everyAirShotRegistersAClashBody(GameTestHelper h) {
        buildFloor(h, Blocks.STONE);
        ServerPlayer p = caster(h, 7, 1, 1, 0f, 0f);
        String[][] rows = {
                {AirBlast.ID, AirBlast.ID}, {AirBlast.KICK, AirBlast.ID}, {AirBall.ID, AirBall.ID},
                {AirBlades.ID, AirBlades.ID}, {AirBlades.STAFF, AirBlades.ID}, {AirSwipe.ID, AirSwipe.ID}};
        int slot = 28;
        boolean[] seen = new boolean[rows.length];
        long[] from = new long[rows.length];
        int[] before = new int[rows.length];
        java.util.Arrays.fill(from, Long.MAX_VALUE);
        // Watch this caster's own bodies every tick of each shot's window (registered up front: a test must not
        // schedule ticker callbacks from inside one). A level-wide count is polluted by the other test plots
        // registering and expiring bodies in parallel.
        h.onEachTick(() -> {
            int owned = ClashRegistry.liveCountOwnedBy(h.getLevel(), p.getUUID());
            for (int k = 0; k < rows.length; k++) {
                if (h.getTick() >= from[k] && h.getTick() <= from[k] + strike(rows[k][0]) + 6 && owned > before[k]) seen[k] = true;
            }
        });
        for (int i = 0; i < rows.length; i++) {
            final int idx = i;
            String id = rows[i][0], family = rows[i][1];
            h.runAfterDelay((long) i * slot, () -> {
                before[idx] = ClashRegistry.liveCountOwnedBy(h.getLevel(), p.getUUID());
                from[idx] = h.getTick();
                if (id.equals(AirBlades.STAFF)) p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AirItems.AIRBENDER_STAFF.get()));
                h.assertTrue(cast(p, freshAirState(MasteryTier.ADEPT, family), id, 0f), id + " accepted");
            });
            h.runAfterDelay((long) i * slot + strike(id) + 1, () -> { // the blades live only a few ticks
                List<AirProjectileConstruct> out = constructsOf(h, p, AirProjectileConstruct.class);
                h.assertTrue(!out.isEmpty(), id + " launched a current");
            });
            h.runAfterDelay((long) i * slot + strike(id) + 8, () ->
                    h.assertTrue(seen[idx], id + " registered a clash body"));
        }
        h.runAfterDelay((long) rows.length * slot, h::succeed);
    }

    private static BenderState state(ServerPlayer p) { return BenderData.of(p).orElseThrow(IllegalStateException::new).state(); }

    // Fight feel 2.5: the Avatar steps the bar element (lane-ability-ui owns the input); the switch must take 4 ticks
    // or less and the big move key must then use the new element. Red if the bar switch stops landing at once or
    // AvatarBigMoveControl stops reading the bar element.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void switchingTheBarElementInTheAvatarStateIsFastAndTheBigMoveUsesIt(GameTestHelper h) {
        buildFloor(h, Blocks.STONE);
        ServerPlayer p = newNetworkedServerPlayer(h);
        p.moveTo(h.absoluteVec(new Vec3(4, 1, 1)));
        BenderState s = state(p);
        s.awaken(Element.AIR);
        s.setTier(MasteryTier.MASTER);
        s.avatar().setAvatar(true);
        for (Element e : new Element[]{Element.WATER, Element.EARTH, Element.FIRE}) s.avatar().openElement(e);
        s.avatar().setStateTicks(AvatarRules.AVATAR_STATE_TICKS);
        s.loadout().setBarElement(Element.AIR);
        p.setYRot(0f);
        Cow cow = EntityType.COW.create(h.getLevel());
        cow.moveTo(h.absoluteVec(new Vec3(4, 1, 4)));
        h.getLevel().addFreshEntity(cow);
        h.assertTrue(s.effectiveBarElement() == Element.AIR, "setup: the bar starts on air");
        long start = h.getTick();
        h.assertTrue(CSetBarElementPacket.setBar(p, "water", 1), "the switch is accepted");
        h.assertTrue(state(p).effectiveBarElement() == Element.WATER, "the bar shows water in the same tick");
        long ticks = h.getTick() - start;
        h.assertTrue(ticks <= 4, "the switch took " + ticks + " ticks");
        Vec3 eye = p.getEyePosition();
        Vec3 chest = cow.position().add(0, 0.7, 0);
        p.setXRot((float) Math.toDegrees(Math.atan2(eye.y - chest.y, chest.z - eye.z)));
        Vec3 before = cow.position();
        CAvatarActionPacket.handle(new CAvatarActionPacket(2), fakeContext(p));
        h.assertTrue(AvatarBigMoveControl.isActive(p), "the big move key started a move");
        int windup = AvatarBigMoves.Move.WATER_CARRY.windupTicks();
        h.runAfterDelay(windup + 30, () -> {
            double moved = Math.hypot(cow.getX() - before.x, cow.getZ() - before.z);
            h.assertTrue(AvatarBigMoveControl.isControlled(cow), "the target is held");
            h.assertTrue(moved > 1.5, "the water carry moved the target (the air dome holds it still), moved " + moved);
            AvatarBigMoveControl.cancel(p);
            h.succeed();
        });
    }
}
