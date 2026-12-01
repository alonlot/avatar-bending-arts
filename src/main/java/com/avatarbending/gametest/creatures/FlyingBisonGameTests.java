package com.avatarbending.gametest.creatures;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.creatures.FlightModel;
import com.avatarbending.entity.creatures.BisonBond;
import com.avatarbending.entity.creatures.BisonCall;
import com.avatarbending.entity.creatures.FlyingBisonEntity;
import com.avatarbending.gametest.AbilityGameTestSupport;
import com.avatarbending.gametest.air.AirTestSupport;
import com.avatarbending.item.air.BisonWhistleItem;
import com.avatarbending.registry.AirItems;
import com.avatarbending.registry.CreatureEntities;
import com.avatarbending.registry.CreatureItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Optional;
import java.util.UUID;

/** Behaviour of the flying bison (creatures spec 3.1): bonding, the keyed whistle, riding, flight, defence. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FlyingBisonGameTests {
    private static final String BATCH = "creatures_bison";

    private FlyingBisonGameTests() {}

    private static FlyingBisonEntity bison(GameTestHelper helper, int x, int y, int z, boolean calf) {
        FlyingBisonEntity b = helper.spawnWithNoFreeWill(CreatureEntities.FLYING_BISON.get(), new BlockPos(x, y, z));
        if (calf) b.setAge(FlyingBisonEntity.CALF_AGE);
        return b;
    }

    /**
     * Leaves nothing behind: discards item entities this test dropped and the given entities (some
     * stand outside the plot, where the framework's cleanup does not reach). Other lanes' GameTests
     * assert that no items lie near their plots.
     */
    static void tidy(GameTestHelper helper, net.minecraft.world.entity.Entity... extra) {
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(helper.absolutePos(BlockPos.ZERO),
                helper.absolutePos(new BlockPos(16, 8, 12))).inflate(2, 200, 2);
        for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, box)) item.discard();
        for (net.minecraft.world.entity.Entity e : extra) if (e != null) e.discard();
    }

    private static void feed(FlyingBisonEntity b, ServerPlayer p, int times) {
        for (int i = 0; i < times; i++) b.feedTrust(p, new ItemStack(Items.APPLE, 1));
    }

    private static boolean hasWhistleKeyedTo(ServerPlayer p, UUID bison) {
        for (ItemStack s : p.getInventory().items) {
            if (s.is(AirItems.BISON_WHISTLE.get()) && BisonWhistleItem.bondedBison(s).equals(Optional.of(bison))) return true;
        }
        return false;
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aCalfBondsAfterThreeFruitsAndTheFeederGetsAKeyedWhistle(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        FlyingBisonEntity calf = bison(helper, 8, 1, 6, true);
        feed(calf, player, FlyingBisonEntity.CALF_TRUST - 1);
        helper.assertFalse(calf.isTame(), "two fruits are not enough for a calf");
        feed(calf, player, 1);
        helper.assertTrue(calf.isTame() && calf.isOwnedBy(player), "the third fruit bonds the calf to the feeder");
        helper.assertTrue(hasWhistleKeyedTo(player, calf.getUUID()), "a whistle keyed to the calf is given");
        BisonBond bonds = BisonBond.get(helper.getLevel().getServer());
        helper.assertTrue(bonds.forOwner(player.getUUID()).map(e -> e.bison().equals(calf.getUUID())).orElse(false),
                "the bond is recorded");
        bonds.release(calf.getUUID());
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void bondingKeysTheWhistleTheFeederAlreadyCarries(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        player.getInventory().add(new ItemStack(AirItems.BISON_WHISTLE.get()));
        ItemStack whistle = player.getInventory().items.stream()
                .filter(s -> s.is(AirItems.BISON_WHISTLE.get())).findFirst().orElseThrow();
        FlyingBisonEntity adult = bison(helper, 8, 1, 6, false);
        feed(adult, player, FlyingBisonEntity.ADULT_TRUST - 1);
        helper.assertFalse(adult.isTame(), "a wild adult needs ten fruits");
        feed(adult, player, 1);
        helper.assertTrue(adult.isTame(), "the tenth fruit bonds the adult");
        helper.assertTrue(BisonWhistleItem.bondedBison(whistle).equals(Optional.of(adult.getUUID())),
                "the carried whistle itself is keyed");
        int whistles = 0;
        for (ItemStack s : player.getInventory().items) if (s.is(AirItems.BISON_WHISTLE.get())) whistles++;
        helper.assertTrue(whistles == 1, "no second whistle is handed out (got " + whistles + ")");
        BisonBond.get(helper.getLevel().getServer()).release(adult.getUUID());
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aSecondBondIsRefusedUntilTheFirstBisonDies(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        FlyingBisonEntity first = bison(helper, 5, 1, 5, true);
        FlyingBisonEntity second = bison(helper, 11, 1, 7, true);
        feed(first, player, FlyingBisonEntity.CALF_TRUST);
        feed(second, player, FlyingBisonEntity.CALF_TRUST);
        helper.assertTrue(first.isTame(), "the first calf bonds");
        helper.assertFalse(second.isTame(), "a second living bond is refused (one-time choice)");
        first.kill();
        helper.assertTrue(BisonBond.get(helper.getLevel().getServer()).forOwner(player.getUUID()).isEmpty(),
                "death releases the bond");
        helper.assertTrue(second.tryBond(player), "after the first bison dies, a new bond is possible");
        BisonBond.get(helper.getLevel().getServer()).release(second.getUUID());
        tidy(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theKeyedWhistleCallsOnlyItsBison(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        FlyingBisonEntity mine = bison(helper, 12, 1, 9, false);
        FlyingBisonEntity wild = bison(helper, 6, 1, 9, false);
        mine.tryBond(player);
        ItemStack whistle = player.getInventory().items.stream()
                .filter(s -> s.is(AirItems.BISON_WHISTLE.get())).findFirst().orElseThrow();
        player.setItemInHand(InteractionHand.MAIN_HAND, whistle);
        whistle.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getUUID().equals(mine.callTarget()), "the keyed bison answers the whistle");
        helper.assertTrue(wild.callTarget() == null, "another bison does not");
        BisonBond.get(helper.getLevel().getServer()).release(mine.getUUID());
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void anUnkeyedWhistleCallsNoBison(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        FlyingBisonEntity wild = bison(helper, 8, 1, 6, false);
        ItemStack whistle = new ItemStack(AirItems.BISON_WHISTLE.get());
        helper.assertTrue(BisonCall.answer(player, whistle) == BisonCall.Result.NOT_KEYED, "nothing is keyed");
        helper.assertTrue(wild.callTarget() == null, "no bison answers");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aFarBisonIsBroughtNearBeforeItFliesIn(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        // far above the plot, in the same chunk column, so it is loaded but beyond FAR_CALL_DISTANCE
        FlyingBisonEntity far = bison(helper, 8, 130, 6, false);
        far.setNoGravity(true);
        far.tryBond(player);
        helper.assertTrue(far.distanceTo(player) > FlyingBisonEntity.FAR_CALL_DISTANCE, "staged far away");
        far.answerCall(player);
        double horizontal = Math.sqrt(Math.pow(far.getX() - player.getX(), 2) + Math.pow(far.getZ() - player.getZ(), 2));
        helper.assertTrue(Math.abs(horizontal - FlyingBisonEntity.ARRIVAL_DISTANCE) < 1.0,
                "brought to the arrival ring (horizontal " + horizontal + ")");
        helper.assertTrue(far.isFlying(), "it arrives flying");
        BisonBond.get(helper.getLevel().getServer()).release(far.getUUID());
        tidy(helper, far);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = BisonCall.LOAD_TIMEOUT + 60)
    public static void aBondWhoseBisonNeverAppearsIsReleased(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        UUID ghost = UUID.randomUUID();
        BisonBond bonds = BisonBond.get(helper.getLevel().getServer());
        bonds.bond(player.getUUID(), ghost, helper.getLevel().dimension(), helper.absolutePos(new BlockPos(8, 1, 6)));
        ItemStack whistle = new ItemStack(AirItems.BISON_WHISTLE.get());
        whistle.getOrCreateTag().putUUID(BisonWhistleItem.BONDED_BISON_TAG, ghost);
        helper.assertTrue(BisonCall.answer(player, whistle) == BisonCall.Result.LOADING,
                "an unloaded bonded bison is looked for in its last chunk");
        helper.assertTrue(BisonCall.isPending(ghost), "the call waits");
        helper.runAfterDelay(BisonCall.LOAD_TIMEOUT + 10, () -> {
            helper.assertFalse(BisonCall.isPending(ghost), "the wait ends");
            helper.assertTrue(bonds.forOwner(player.getUUID()).isEmpty(), "a stale bond is released");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aSaddleOpensThreePassengerSeatsAndOnlyTheOwnerDrives(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer owner = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer friend = AirTestSupport.placedPlayer(helper, 3, 1, 2, 0f, 0f);
        FlyingBisonEntity b = bison(helper, 8, 1, 6, false);
        b.tryBond(owner);
        helper.assertFalse(friend.startRiding(b), "unsaddled, the bison only carries its owner");
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SADDLE));
        b.mobInteract(owner, InteractionHand.MAIN_HAND);
        helper.assertTrue(b.isSaddled(), "the owner saddles it");
        helper.assertTrue(friend.startRiding(b), "a friend climbs into the saddle");
        helper.assertTrue(b.getControllingPassenger() == null, "a passenger alone does not drive");
        helper.assertTrue(owner.startRiding(b), "the owner mounts too");
        helper.assertTrue(b.getControllingPassenger() == owner, "the owner drives, whoever mounted first");
        for (int i = 0; i < 2; i++) {
            ServerPlayer extra = AirTestSupport.placedPlayer(helper, 4 + i, 1, 2, 0f, 0f);
            extra.startRiding(b);
        }
        helper.assertTrue(b.getPassengers().size() == FlyingBisonEntity.MAX_RIDERS_SADDLED, "four riders fit");
        ServerPlayer fifth = AirTestSupport.placedPlayer(helper, 6, 1, 2, 0f, 0f);
        helper.assertFalse(fifth.startRiding(b), "a fifth does not");
        b.ejectPassengers();
        BisonBond.get(helper.getLevel().getServer()).release(b.getUUID());
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void aDrivenBisonTakesOffClimbsThenSinksAndLands(GameTestHelper helper) {
        int y = AbilityGameTestSupport.relYAboveSurface(helper, 8, 6, 1);
        for (int x = 3; x <= 13; x++) for (int z = 1; z <= 11; z++) helper.setBlock(new BlockPos(x, y - 1, z), Blocks.STONE);
        // The surface is sampled at one column; a tree or overhang beside it (which plot lands where
        // depends on how many tests run before this batch) would cap the climb. Clear the flight volume.
        for (int x = 3; x <= 13; x++) for (int z = 1; z <= 11; z++) for (int dy = 0; dy <= 12; dy++)
            helper.setBlock(new BlockPos(x, y + dy, z), Blocks.AIR);
        ServerPlayer owner = AirTestSupport.placedPlayer(helper, 8, y, 4, 0f, 0f);
        FlyingBisonEntity b = bison(helper, 8, y, 6, false);
        b.tryBond(owner);
        owner.startRiding(b, true);
        double ground = b.getY();
        b.setTestDriven(true, new FlightModel.Input(0f, 0f, true, false));
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(b.steeringAirborne(), "jump took off");
            helper.assertTrue(b.getY() > ground + 3, "jump climbs (rose " + (b.getY() - ground) + ")");
            helper.assertTrue(b.isFlying(), "the server marks it flying");
            b.setTestDriven(true, new FlightModel.Input(0f, 0f, false, true));
        });
        helper.runAfterDelay(140, () -> {
            helper.assertFalse(b.steeringAirborne(), "descend lands it (y " + (b.getY() - ground) + ")");
            helper.assertTrue(Math.abs(b.getY() - ground) < 0.6, "back on the ground");
            helper.assertTrue(b.fallDistance == 0f && b.getHealth() == b.getMaxHealth(), "no fall damage");
            b.setTestDriven(false, null);
            b.ejectPassengers();
            BisonBond.get(helper.getLevel().getServer()).release(b.getUUID());
            tidy(helper, b);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 260)
    public static void aCalledBisonFliesToItsCaller(GameTestHelper helper) {
        int y = AbilityGameTestSupport.relYAboveSurface(helper, 8, 6, 1);
        for (int x = 0; x <= 15; x++) for (int z = 0; z <= 11; z++) helper.setBlock(new BlockPos(x, y - 1, z), Blocks.STONE);
        // The bison flies the whole plot: clear the air volume so terrain above a moved plot cannot block it.
        for (int x = 0; x <= 15; x++) for (int z = 0; z <= 11; z++) for (int dy = 0; dy <= 16; dy++)
            helper.setBlock(new BlockPos(x, y + dy, z), Blocks.AIR);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 1, y, 1, 0f, 0f);
        FlyingBisonEntity b = helper.spawn(CreatureEntities.FLYING_BISON.get(), new BlockPos(14, y + 10, 10));
        b.tryBond(player);
        double before = b.distanceTo(player);
        b.answerCall(player);
        helper.runAfterDelay(200, () -> {
            double after = b.distanceTo(player);
            helper.assertTrue(after < before - 5 && after < 9, "the bison came to its caller (" + before + " -> " + after + ")");
            BisonBond.get(helper.getLevel().getServer()).release(b.getUUID());
            tidy(helper, b);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theTailSlamThrowsBackHostilesButNotTheOwner(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer owner = AirTestSupport.placedPlayer(helper, 6, 1, 6, 0f, 0f);
        FlyingBisonEntity b = bison(helper, 8, 1, 6, false);
        b.tryBond(owner);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(12, 1, 6));
        Vec3 ownerBefore = owner.getDeltaMovement();
        int hit = b.tailSlam(zombie);
        helper.assertTrue(hit >= 1, "the attacker is hit");
        helper.assertTrue(zombie.getDeltaMovement().x > 0.3, "pushed away from the bison (" + zombie.getDeltaMovement() + ")");
        helper.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "the attacker is hurt");
        helper.assertTrue(owner.getDeltaMovement().equals(ownerBefore), "the owner is not thrown");
        helper.assertTrue(b.tailSlamCooldown() == FlyingBisonEntity.TAIL_SLAM_COOLDOWN, "it cools down");
        BisonBond.get(helper.getLevel().getServer()).release(b.getUUID());
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void anAdultShedsFurButACalfDoesNot(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        FlyingBisonEntity adult = bison(helper, 4, 1, 6, false);
        FlyingBisonEntity calf = bison(helper, 12, 1, 6, true);
        adult.setFurTime(2);
        calf.setFurTime(2);
        helper.runAfterDelay(5, () -> {
            long nearAdult = helper.getLevel().getEntitiesOfClass(ItemEntity.class, adult.getBoundingBox().inflate(2),
                    i -> i.getItem().is(CreatureItems.BISON_FUR.get())).size();
            long nearCalf = helper.getLevel().getEntitiesOfClass(ItemEntity.class, calf.getBoundingBox().inflate(2),
                    i -> i.getItem().is(CreatureItems.BISON_FUR.get())).size();
            helper.assertTrue(nearAdult == 1, "the adult sheds one tuft (" + nearAdult + ")");
            helper.assertTrue(nearCalf == 0, "the calf sheds none");
            tidy(helper, adult, calf);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void calvesAreBornForTwoDaysAndBisonNeverTakeFallDamage(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        FlyingBisonEntity a = bison(helper, 4, 1, 6, false);
        FlyingBisonEntity calf = (FlyingBisonEntity) a.getBreedOffspring(helper.getLevel(), a);
        helper.assertTrue(calf != null && calf.getAge() == FlyingBisonEntity.CALF_AGE, "a calf grows for two days");
        helper.assertFalse(a.causeFallDamage(40f, 1f, helper.getLevel().damageSources().fall()), "no fall damage");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void wildBisonSpawnOnlyHighOnOpenGround(GameTestHelper helper) {
        BlockPos low = helper.absolutePos(new BlockPos(8, 1, 6));
        helper.assertFalse(FlyingBisonEntity.checkSpawnRules(CreatureEntities.FLYING_BISON.get(), helper.getLevel(),
                MobSpawnType.NATURAL, low, helper.getLevel().getRandom()), "not deep underground");
        helper.assertTrue(FlyingBisonEntity.checkSpawnRules(CreatureEntities.FLYING_BISON.get(), helper.getLevel(),
                MobSpawnType.SPAWN_EGG, low, helper.getLevel().getRandom()), "eggs always work");
        helper.succeed();
    }
}
