package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.air.AirData;
import com.avatarbending.core.air.GliderController;
import com.avatarbending.core.air.GliderPhysics;
import com.avatarbending.core.air.StaffFocus;
import com.avatarbending.core.air.StaffWear;
import com.avatarbending.item.air.AirFocus;
import com.avatarbending.item.air.AirbenderStaffItem;
import com.avatarbending.registry.AirItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Plan 4A Task 11: the glider staff and real gliding. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirGliderGameTests {
    private static final String BATCH = "air_glider";

    private AirGliderGameTests() {}

    private static ItemStack openStaff() {
        ItemStack s = new ItemStack(AirItems.AIRBENDER_STAFF.get());
        AirbenderStaffItem.setOpen(s, true);
        return s;
    }

    /** An airborne airbender gliding on an open staff, launch grace long over. */
    private static ServerPlayer glidingBender(GameTestHelper helper, int x, int y, int z) {
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, x, y, z, 0f, 0f);
        AirTestSupport.makeAirBender(bender);
        bender.setItemInHand(InteractionHand.MAIN_HAND, openStaff());
        AirData data = AirTestSupport.airData(bender);
        data.state().setGliding(true);
        data.setGlideStartGameTime(helper.getLevel().getGameTime() - 100);
        return bender;
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void sneakUseSnapsTheWingsOpenAndShut(GameTestHelper helper) {
        ServerPlayer player = AirTestSupport.networkedPlayer(helper);
        ItemStack staff = new ItemStack(AirItems.AIRBENDER_STAFF.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, staff);
        player.setShiftKeyDown(true);

        staff.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(AirbenderStaffItem.isOpen(staff), "one snap opens all four wings");
        staff.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertFalse(AirbenderStaffItem.isOpen(staff), "one snap folds them back");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void anAirbenderLaunchesForAChiBurst(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 3, 3, 3, 0f, 0f);
        BenderState state = AirTestSupport.makeAirBender(bender);
        bender.setItemInHand(InteractionHand.MAIN_HAND, openStaff());
        float chi = state.chi().get();

        helper.assertTrue(GliderController.tryLaunch(bender), "an airbender with chi launches");
        helper.assertTrue(AirTestSupport.airData(bender).state().isGliding(), "and is now gliding");
        helper.assertTrue(Math.abs(chi - GliderPhysics.LAUNCH_CHI - state.chi().get()) < 1e-4f, "launch costs the burst");
        helper.assertTrue(bender.getDeltaMovement().y > 0.5, "the burst lifts");
        helper.assertTrue(bender.hurtMarked, "the burst is an impulse the client must be sent");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aNonBenderCannotLaunchAtAll(GameTestHelper helper) {
        ServerPlayer plain = AirTestSupport.placedPlayer(helper, 3, 3, 3, 0f, 0f);
        BenderState state = AirTestSupport.makeNonBender(plain);
        plain.setItemInHand(InteractionHand.MAIN_HAND, openStaff());
        float chi = state.chi().get();

        helper.assertFalse(GliderController.tryLaunch(plain), "the reason a non-bender cannot use the staff");
        helper.assertFalse(AirTestSupport.airData(plain).state().isGliding(), "not gliding");
        helper.assertTrue(state.chi().get() == chi, "no chi touched");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aClosedStaffOrNoChiCannotLaunch(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 3, 3, 3, 0f, 0f);
        BenderState state = AirTestSupport.makeAirBender(bender);
        bender.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AirItems.AIRBENDER_STAFF.get()));
        helper.assertFalse(GliderController.tryLaunch(bender), "a closed staff is a quarterstaff, not a glider");

        bender.setItemInHand(InteractionHand.MAIN_HAND, openStaff());
        state.chi().spend(state.chi().get() - 1f);
        helper.assertFalse(GliderController.tryLaunch(bender), "not enough chi for the burst");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void glidingDrainsChiAndSinksGently(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 3, 4, 3, 0f, 0f); // open lane, no floor
        BenderState state = AirTestSupport.makeAirBender(bender);
        bender.setItemInHand(InteractionHand.MAIN_HAND, openStaff());
        AirData data = AirTestSupport.airData(bender);
        data.state().setGliding(true);
        bender.setDeltaMovement(Vec3.ZERO);
        float chi = state.chi().get();

        for (int i = 0; i < 20; i++) GliderController.tickGlider(bender, data);

        helper.assertTrue(data.state().isGliding(), "still gliding while airborne with chi");
        helper.assertTrue(state.chi().get() < chi - 20 * GliderPhysics.BASE_DRAIN_PER_TICK * 0.25f,
                "chi drains every tick (got " + (chi - state.chi().get()) + ")");
        double vy = bender.getDeltaMovement().y;
        helper.assertTrue(vy < 0 && vy > -0.5, "sinks gently, never climbs and never free-falls (vy " + vy + ")");
        helper.assertTrue(bender.getDeltaMovement().z > 0.2, "and glides forward where it looks (+Z)");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void glidingEndsWhenChiRunsOut(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 3, 4, 3, 0f, 0f);
        BenderState state = AirTestSupport.makeAirBender(bender);
        bender.setItemInHand(InteractionHand.MAIN_HAND, openStaff());
        AirData data = AirTestSupport.airData(bender);
        data.state().setGliding(true);
        state.chi().spend(state.chi().get());

        GliderController.tickGlider(bender, data);

        helper.assertFalse(data.state().isGliding(), "no strength left to maintain the currents");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aCliffFaceIsAnUpdraft(GameTestHelper helper) {
        for (int y = 0; y <= 5; y++) helper.setBlock(5, y, 3, Blocks.STONE); // the cliff
        helper.setBlock(11, 0, 8, Blocks.STONE); // ground 5 below the open-air player: no chasm either
        ServerPlayer nearCliff = AirTestSupport.placedPlayer(helper, 3, 4, 3, 0f, 0f);  // air below, cliff 2 east
        ServerPlayer openAir = AirTestSupport.placedPlayer(helper, 11, 5, 8, 0f, 0f);

        helper.assertTrue(GliderController.sampleUpdraft(nearCliff), "air rises along a cliff face");
        helper.assertFalse(GliderController.sampleUpdraft(openAir), "no cliff, no drop: no updraft");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void meleeWearsTheStaffAndBendingDoesNot(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 3, 1, 3, 0f, 0f);
        AirTestSupport.makeAirBender(bender);
        ItemStack staff = new ItemStack(AirItems.AIRBENDER_STAFF.get());
        bender.setItemInHand(InteractionHand.MAIN_HAND, staff);
        LivingEntity zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 5));

        staff.getItem().hurtEnemy(staff, zombie, bender);
        helper.assertTrue(staff.getDamageValue() == StaffWear.MELEE_WEAR, "a melee hit costs durability");

        for (int i = 0; i < 20; i++) GliderController.spinTick(bender);     // bending: spin
        AirbenderStaffItem.setOpen(staff, true);
        GliderController.tryLaunch(bender);                                // bending: launch
        helper.assertTrue(staff.getDamageValue() == StaffWear.MELEE_WEAR, "bending use costs none");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theTooltipSaysHittingPeopleIsTheWrongUse(GameTestHelper helper) {
        var lines = new java.util.ArrayList<net.minecraft.network.chat.Component>();
        ItemStack staff = new ItemStack(AirItems.AIRBENDER_STAFF.get());
        staff.getItem().appendHoverText(staff, helper.getLevel(), lines, net.minecraft.world.item.TooltipFlag.NORMAL);
        helper.assertTrue(lines.stream().anyMatch(c -> c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                        && t.getKey().equals("tooltip.avatarbending.glider_staff.wrong_use")),
                "the item says so");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aSpunStaffThrowsBackAnIncomingArrow(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 3, 1, 3, 0f, 0f); // facing +Z
        bender.setOnGround(true);
        AirTestSupport.makeAirBender(bender);
        bender.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AirItems.AIRBENDER_STAFF.get()));
        BlockPos a = helper.absolutePos(new BlockPos(3, 2, 5));
        Arrow arrow = new Arrow(helper.getLevel(), a.getX() + 0.5, a.getY(), a.getZ() + 0.5);
        arrow.setDeltaMovement(0, 0, -1.5); // flying at the bender's face
        helper.getLevel().addFreshEntity(arrow);

        int deflected = GliderController.spinTick(bender);

        helper.assertTrue(deflected == 1, "one arrow thrown back");
        helper.assertTrue(arrow.getDeltaMovement().z > 0, "it now flies away");
        helper.assertTrue(arrow.getOwner() == bender, "and it is the airbender's now");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aStaffSpunOverheadHoversBriefly(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 3, 4, 3, 0f, 0f); // airborne
        AirTestSupport.makeAirBender(bender);
        bender.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AirItems.AIRBENDER_STAFF.get()));
        bender.setDeltaMovement(0, -0.6, 0);

        helper.assertTrue(GliderController.spinTick(bender) == -1, "airborne spin hovers");
        helper.assertTrue(bender.getDeltaMovement().y == 0.0, "hover holds altitude");
        AirTestSupport.airData(bender).setHoverTicks(GliderPhysics.HOVER_MAX_TICKS);
        bender.setDeltaMovement(0, -0.6, 0);
        GliderController.spinTick(bender);
        helper.assertTrue(bender.getDeltaMovement().y < 0, "only briefly: after the budget, you fall");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theMechanistsGliderIsToughAndDispensesASnack(GameTestHelper helper) {
        ServerPlayer player = AirTestSupport.networkedPlayer(helper);
        ItemStack mech = new ItemStack(AirItems.MECHANIST_GLIDER.get());
        ItemStack staff = new ItemStack(AirItems.AIRBENDER_STAFF.get());
        helper.assertTrue(mech.getMaxDamage() > staff.getMaxDamage(), "tougher");
        helper.assertTrue(StaffFocus.multiplier(AirFocus.of(mech), StaffFocus.Stat.DAMAGE)
                < StaffFocus.multiplier(AirFocus.of(staff), StaffFocus.Stat.DAMAGE), "worse at bending augmentation");

        player.setItemInHand(InteractionHand.OFF_HAND, mech);
        mech.getItem().use(helper.getLevel(), player, InteractionHand.OFF_HAND);
        helper.assertTrue(player.getInventory().contains(new ItemStack(Items.COOKIE)), "twisting the handle dispenses a snack");
        helper.assertTrue(player.getCooldowns().isOnCooldown(mech.getItem()), "and it has to refill");
        helper.succeed();
    }

    // ------------------------------------------------------------------ real gliding (owner brief)

    @GameTest(template = "empty", batch = BATCH)
    public static void snappingTheWingsOpenInMidAirCatchesTheWind(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 3, 4, 3, 0f, 0f); // airborne
        BenderState state = AirTestSupport.makeAirBender(bender);
        ItemStack staff = new ItemStack(AirItems.AIRBENDER_STAFF.get());
        bender.setItemInHand(InteractionHand.MAIN_HAND, staff);
        bender.setShiftKeyDown(true);
        float chi = state.chi().get();

        staff.getItem().use(helper.getLevel(), bender, InteractionHand.MAIN_HAND);
        helper.assertTrue(AirTestSupport.airData(bender).state().isGliding(), "open in the air: it glides at once");
        helper.assertTrue(state.chi().get() == chi, "no launch burst needed when already falling");

        staff.getItem().use(helper.getLevel(), bender, InteractionHand.MAIN_HAND);
        helper.assertFalse(AirTestSupport.airData(bender).state().isGliding(), "folding mid-air drops you");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void fallingWithTheWingsOpenCatchesTheAir(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.placedPlayer(helper, 3, 4, 3, 0f, 0f);
        AirTestSupport.makeAirBender(bender);
        bender.setItemInHand(InteractionHand.MAIN_HAND, openStaff());
        bender.fallDistance = GliderController.CATCH_FALL_DISTANCE + 0.5f;

        GliderController.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, bender));

        helper.assertTrue(AirTestSupport.airData(bender).state().isGliding(), "the open wings catch the fall");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void glidingSwitchesOffVanillaGravityAndDragUntilItEnds(GameTestHelper helper) {
        ServerPlayer bender = glidingBender(helper, 3, 4, 3);
        AirData data = AirTestSupport.airData(bender);

        GliderController.tickGlider(bender, data);
        helper.assertTrue(GliderController.flightPhysicsOn(bender), "the glide owns the curve");
        helper.assertTrue(bender.getAttributeValue(ForgeMod.ENTITY_GRAVITY.get()) == 0.0, "no vanilla gravity");
        helper.assertTrue(bender.shouldDiscardFriction(), "no vanilla air drag");
        helper.assertFalse(bender.hurtMarked, "no per-tick motion packet: the client predicts the same step");

        GliderController.stopGliding(bender, data);
        helper.assertFalse(GliderController.flightPhysicsOn(bender), "gravity back");
        helper.assertTrue(bender.getAttributeValue(ForgeMod.ENTITY_GRAVITY.get()) > 0.07, "vanilla gravity value");
        helper.assertFalse(bender.shouldDiscardFriction(), "drag back");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aLongGlideIsNeverKickedForFlying(GameTestHelper helper) {
        ServerPlayer bender = glidingBender(helper, 3, 4, 3);
        helper.assertTrue(GliderController.floatingTicks(bender) >= 0, "the vanilla floating counter is reachable");
        GliderController.setFloatingTicks(bender, 79); // one tick short of "Flying is not enabled"

        GliderController.tickGlider(bender, AirTestSupport.airData(bender));

        helper.assertTrue(GliderController.floatingTicks(bender) == 0, "every glide tick resets it");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void landingEndsTheGlideAndFoldsTheWings(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer bender = glidingBender(helper, 3, 1, 3);
        bender.setOnGround(true);
        AirData data = AirTestSupport.airData(bender);

        GliderController.tickGlider(bender, data);

        helper.assertFalse(data.state().isGliding(), "touched down");
        helper.assertFalse(AirbenderStaffItem.isOpen(bender.getMainHandItem()), "the wings fold back into a staff");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aGliderAndItsLandingTickTakeNoFallDamage(GameTestHelper helper) {
        // A non-bender with the flag set, so the airbender's own air cushion passive cannot be what saves it.
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 3, 4, 3, 0f, 0f);
        AirTestSupport.makeNonBender(player);
        ObfuscationReflectionHelper.setPrivateValue(ServerPlayer.class, player, 0, "f_8921_"); // spawnInvulnerableTime
        AirData data = AirTestSupport.airData(player);
        long now = helper.getLevel().getGameTime();
        float health = player.getHealth();

        data.state().setGliding(true);
        player.causeFallDamage(12f, 1f, player.damageSources().fall());
        helper.assertTrue(player.getHealth() == health, "no fall damage while gliding");

        data.state().setGliding(false);
        data.setLastGlideGameTime(now);
        player.causeFallDamage(12f, 1f, player.damageSources().fall());
        helper.assertTrue(player.getHealth() == health, "none on the landing tick either");

        data.setLastGlideGameTime(now - 100);
        player.causeFallDamage(12f, 1f, player.damageSources().fall());
        helper.assertTrue(player.getHealth() < health, "control: a real fall still hurts");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void loggingInClearsAStaleGlide(GameTestHelper helper) {
        ServerPlayer bender = glidingBender(helper, 3, 4, 3);
        AirData data = AirTestSupport.airData(bender);
        data.setHoverTicks(12);
        GliderController.applyFlightPhysics(bender, true);

        // Drive our listener directly: posting the real LoggedIn event also runs Forge's own
        // network login handlers, which need a Netty channel the test connection does not have.
        GliderController.onLoggedIn(new PlayerEvent.PlayerLoggedInEvent(bender));

        helper.assertFalse(data.state().isGliding(), "a player who logged out mid-glide does not log back in gliding");
        helper.assertTrue(data.hoverTicks() == 0, "hover budget reset");
        helper.assertFalse(GliderController.flightPhysicsOn(bender), "vanilla gravity");
        helper.assertFalse(bender.shouldDiscardFriction(), "vanilla drag");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void respawnAndDimensionChangeClearTheGlideToo(GameTestHelper helper) {
        ServerPlayer bender = glidingBender(helper, 3, 4, 3);
        AirData data = AirTestSupport.airData(bender);

        MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerRespawnEvent(bender, false));
        helper.assertFalse(data.state().isGliding(), "respawn clears it");

        data.state().setGliding(true);
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerChangedDimensionEvent(bender, Level.OVERWORLD, Level.NETHER));
        helper.assertFalse(data.state().isGliding(), "a dimension change clears it");
        helper.succeed();
    }
}
