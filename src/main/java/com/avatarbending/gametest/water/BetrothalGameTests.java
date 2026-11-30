package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.culture.water.Betrothal;
import com.avatarbending.culture.water.BetrothalData;
import com.avatarbending.item.water.BetrothalItem;
import com.avatarbending.registry.WaterItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** Water spec 6: betrothal pendants link two players, share a little chi and mark a fallen partner. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class BetrothalGameTests {
    private BetrothalGameTests() {}

    private static ItemStack carvedBy(GameTestHelper helper, Item item, ServerPlayer carver) {
        ItemStack stack = new ItemStack(item);
        item.onCraftedBy(stack, helper.getLevel(), carver);
        carver.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return stack;
    }

    private static void give(ItemStack pendant, ServerPlayer giver, ServerPlayer recipient) {
        pendant.getItem().interactLivingEntity(pendant, giver, recipient, InteractionHand.MAIN_HAND);
    }

    private static int count(ServerPlayer p, Item item) {
        return p.getInventory().countItem(item);
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR_2)
    public static void givingANecklaceBindsBothPartners(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        ServerPlayer giver = named(helper, "wt-giver", 2, 1, 2, 0f, 0f);
        ServerPlayer recipient = named(helper, "wt-recip", 2, 1, 3, 180f, 0f);
        ItemStack necklace = carvedBy(helper, WaterItems.BETROTHAL_NECKLACE.get(), giver);

        give(necklace, giver, recipient);

        helper.assertTrue(recipient.getUUID().equals(WaterProfiles.get(giver).getBetrothedTo()), "the giver is betrothed to the recipient");
        helper.assertTrue(giver.getUUID().equals(WaterProfiles.get(recipient).getBetrothedTo()), "and the recipient to the giver");
        helper.assertTrue(necklace.isEmpty(), "the necklace leaves the giver's hand");
        helper.assertTrue(count(recipient, WaterItems.BETROTHAL_NECKLACE.get()) == 1, "the recipient wears it");
        ItemStack worn = recipient.getInventory().items.stream()
                .filter(s -> s.is(WaterItems.BETROTHAL_NECKLACE.get())).findFirst().orElseThrow();
        helper.assertTrue("wt-giver".equals(BetrothalItem.carver(worn)), "a hand-carved necklace carries its carver's name");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR_2)
    public static void armbandBindsTooAndASecondBondIsRefused(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        ServerPlayer a = named(helper, "wt-a", 2, 1, 2, 0f, 0f);
        ServerPlayer b = named(helper, "wt-b", 2, 1, 3, 180f, 0f);
        ServerPlayer c = named(helper, "wt-c", 3, 1, 3, 180f, 0f);
        give(carvedBy(helper, WaterItems.BETROTHAL_ARMBAND.get(), a), a, b);
        helper.assertTrue(b.getUUID().equals(WaterProfiles.get(a).getBetrothedTo()), "the armband binds like the necklace");

        ItemStack rival = carvedBy(helper, WaterItems.BETROTHAL_NECKLACE.get(), c);
        give(rival, c, b);

        helper.assertTrue(rival.getCount() == 1, "a refused pendant stays with its carver");
        helper.assertTrue(a.getUUID().equals(WaterProfiles.get(b).getBetrothedTo()), "an existing bond is not replaced");
        helper.assertTrue(WaterProfiles.get(c).getBetrothedTo() == null, "the refused giver stays unbound");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR_2)
    public static void aFallenPartnerLeavesADeathMarker(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        ServerPlayer fallen = named(helper, "wt-fallen", 6, 1, 7, 0f, 0f);
        ServerPlayer partner = named(helper, "wt-mourn", 2, 1, 2, 0f, 0f);
        give(carvedBy(helper, WaterItems.BETROTHAL_NECKLACE.get(), fallen), fallen, partner);

        boolean cancelled = ForgeHooks.onLivingDeath(fallen, fallen.damageSources().generic());

        helper.assertFalse(cancelled, "setup: nothing saves the fallen partner");
        BetrothalData.Marker marker = BetrothalData.get(helper.getLevel().getServer())
                .markerFor(partner.getUUID()).orElse(null);
        helper.assertTrue(marker != null, "the partner must receive a death marker");
        helper.assertTrue(marker.x() == fallen.getBlockX() && marker.y() == fallen.getBlockY() && marker.z() == fallen.getBlockZ(),
                "the marker records where the partner fell");
        helper.assertTrue("wt-fallen".equals(marker.fallenName()), "and who fell");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR_2)
    public static void unbetrothedDeathLeavesNoMarker(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        ServerPlayer loner = named(helper, "wt-loner", 2, 1, 2, 0f, 0f);
        WaterProfile profile = WaterProfiles.get(loner);
        helper.assertTrue(profile.getBetrothedTo() == null, "setup: not betrothed");
        ForgeHooks.onLivingDeath(loner, loner.damageSources().generic());
        helper.assertTrue(BetrothalData.get(helper.getLevel().getServer()).markerFor(loner.getUUID()).isEmpty(),
                "no marker is invented for an unbetrothed player");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR_2)
    public static void sneakUseCyclesTheCarvedMotifUntilItIsGiven(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        ServerPlayer carver = named(helper, "wt-carver", 2, 1, 2, 0f, 0f);
        ServerPlayer other = named(helper, "wt-other", 2, 1, 3, 180f, 0f);
        ItemStack pendant = carvedBy(helper, WaterItems.BETROTHAL_NECKLACE.get(), carver);
        helper.assertTrue("tribe_insignia".equals(BetrothalItem.motif(pendant)), "a new pendant is carved with the insignia");
        carver.setShiftKeyDown(true);
        pendant.getItem().use(helper.getLevel(), carver, InteractionHand.MAIN_HAND);
        helper.assertTrue("full_moon".equals(BetrothalItem.motif(pendant)), "sneak-use carves the next motif");
        pendant.getItem().use(helper.getLevel(), carver, InteractionHand.MAIN_HAND);
        helper.assertTrue("ocean_wave".equals(BetrothalItem.motif(pendant)), "and the next");
        carver.setShiftKeyDown(false);

        give(pendant, carver, other);
        ItemStack gift = other.getInventory().items.stream()
                .filter(s -> s.is(WaterItems.BETROTHAL_NECKLACE.get())).findFirst().orElseThrow();
        helper.assertTrue("ocean_wave".equals(BetrothalItem.motif(gift)), "the gift keeps the carved motif");
        other.setShiftKeyDown(true);
        gift.getItem().use(helper.getLevel(), other, InteractionHand.MAIN_HAND);
        helper.assertTrue("ocean_wave".equals(BetrothalItem.motif(gift)), "a given pendant is no longer re-carved");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR_2)
    public static void nearbyPartnersShareAChiTrickleAndFarOnesDoNot(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        ServerPlayer a = named(helper, "wt-chi-a", 2, 1, 2, 0f, 0f);
        ServerPlayer b = named(helper, "wt-chi-b", 3, 1, 2, 0f, 0f);
        water(a, MasteryTier.NOVICE);
        water(b, MasteryTier.NOVICE);
        give(carvedBy(helper, WaterItems.BETROTHAL_NECKLACE.get(), a), a, b);
        var chi = BenderData.of(a).resolve().orElseThrow().state().chi();
        chi.setAbsolute(10f);

        // The test players are not in the server's player list, so the partner is handed in directly.
        helper.assertTrue(Betrothal.shareChi(a, b), "a bender with a partner in range shares chi");
        helper.assertTrue(Math.abs(chi.get() - 11f) < 0.01f, "the trickle is +1 chi, got " + chi.get());

        b.moveTo(a.getX() + 40, a.getY(), a.getZ());
        helper.assertFalse(Betrothal.shareChi(a, b), "a partner 40 blocks away shares nothing");
        helper.assertTrue(Math.abs(chi.get() - 11f) < 0.01f, "chi unchanged when the partner is far, got " + chi.get());
        helper.succeed();
    }
}
