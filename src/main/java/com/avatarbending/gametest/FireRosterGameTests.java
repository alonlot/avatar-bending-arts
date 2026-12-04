package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.cast;
import static com.avatarbending.gametest.AbilityGameTestSupport.freshFireState;
import static com.avatarbending.gametest.AbilityGameTestSupport.newNetworkedServerPlayer;

/**
 * Plan 1D Task 17 roster smoke: EVERY registered Fire ability id (the 13 family roots and all 17
 * variants) is cast once through the real server cast path ({@code AbilityCaster.tryCast}, via
 * {@link AbilityGameTestSupport#cast}) by a fresh MASTER-tier caster who has learned every Fire
 * family and has a full chi pool, with the cast's own family equipped first (the server only casts the
 * equipped family). One GameTest per family keeps each test small; the last tests prove the gaps
 * cannot open silently (every registered id is in a family list below; the tier gate refuses a
 * caster one tier too low for every ability that has a tier to fall below).
 *
 * <p>What each cast asserts: the cast is ACCEPTED, exactly the ability's {@code chiCost()} was spent
 * (charge 0, so no multiplier, and no refund), and the cooldown started at exactly the ability's
 * {@code cooldownTicks()} (a no-op movement cast would have refunded and left a 5-tick floor). A thrown
 * exception anywhere in {@code execute} fails the test. NO ability refuses in this arena: it is a flat
 * stone floor with open space ahead, a stone backstop at the far wall, and every caster faces +Z with
 * pitch 0; the three casts that WOULD refund in the wrong arena are set up so they do not: Flame
 * Charge needs a horizontal aim (it has one), Jet Propulsion's Wall Run needs a wall within 1.2 blocks
 * ahead (the jet test places one), and Jet's tank is full for a fresh caster.
 *
 * <p>Casters are NETWORKED ({@code newNetworkedServerPlayer}, a channel-less connection that queues and
 * drops packets): the movement abilities add Slow Falling, and {@code ServerPlayer.onEffectAdded} writes
 * to {@code connection} unguarded, so a detached caster would NPE there. They are never added to the
 * level and never tick, so what is observed is what {@code execute} WRITES. Projectiles that miss are
 * confined to the test footprint by the harness (every caster registers with
 * {@code containProjectilesOf}) and stop on the backstop wall.
 *
 * <p>WRITTEN, NOT RUN by the task implementer (the controller runs GameTests once per batch merge);
 * each test's comment names what turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FireRosterGameTests {

    private static final String P = "avatarbending:";
    private static final String BATCH = "fireroster";

    /** The 13 canon family roots, in spec order: every caster learns all of them. */
    private static final String[] ROOTS = {
            P + "fire_fists", P + "fire_stream", P + "fireball_barrage", P + "flame_knives",
            P + "blazing_ring", P + "fire_whip", P + "fire_blade", P + "flame_shield", P + "leg_forms",
            P + "flame_charge", P + "fire_breathing", P + "jet_propulsion", P + "lightning", P + "combustion"};

    // One list per family (root first, then its variants): every id cast by the family's test below.
    private static final String[] FIRE_FISTS = {P + "fire_fists"};
    private static final String[] FIRE_STREAM = {P + "fire_stream", P + "fire_stream_track",
            P + "fire_stream_pillar"};
    private static final String[] FIREBALL_BARRAGE = {P + "fireball_barrage", P + "fireball_barrage_scatter"};
    private static final String[] FLAME_KNIVES = {P + "flame_knives", P + "flame_knives_blowtorch",
            P + "flame_knives_heat_touch"};
    private static final String[] BLAZING_RING = {P + "blazing_ring", P + "blazing_ring_sun_warrior"};
    private static final String[] FIRE_WHIP = {P + "fire_whip", P + "fire_whip_barrage"};
    private static final String[] FIRE_BLADE = {P + "fire_blade", P + "fire_blade_disc"};
    private static final String[] FLAME_SHIELD = {P + "flame_shield", P + "flame_shield_wall",
            P + "flame_shield_sphere"};
    private static final String[] LEG_FORMS = {P + "leg_forms", P + "leg_forms_dropkick",
            P + "leg_forms_fire_bomb"};
    private static final String[] FLAME_CHARGE = {P + "flame_charge", P + "flame_charge_recoil"};
    private static final String[] FIRE_BREATHING = {P + "fire_breathing", P + "fire_breathing_wall",
            P + "fire_breathing_smoke"};
    private static final String[] JET_PROPULSION = {P + "jet_propulsion", P + "jet_propulsion_air_walk",
            P + "jet_propulsion_wall_run"};
    private static final String[] LIGHTNING = {P + "lightning", P + "lightning_redirect"};

    private static final String[] COMBUSTION = {P + "combustion", P + "combustion_spark"};

    private static final String[][] FAMILIES = {FIRE_FISTS, FIRE_STREAM, FIREBALL_BARRAGE, FLAME_KNIVES,
            BLAZING_RING, FIRE_WHIP, FIRE_BLADE, FLAME_SHIELD, LEG_FORMS, FLAME_CHARGE, FIRE_BREATHING,
            JET_PROPULSION, LIGHTNING, COMBUSTION};

    private FireRosterGameTests() {}

    // ------------------------------------------------------------------ harness

    /** A fresh MASTER state that has learned every Fire family, full chi, with {@code family} equipped. */
    private static BenderState masterWhoKnowsEverything(String family) {
        BenderState state = freshFireState(MasteryTier.MASTER, ROOTS);
        if (!state.equip(family)) throw new IllegalStateException("setup: cannot equip " + family);
        return state;
    }

    /** Clears the slot and builds the stone floor plus a stone backstop across the far (+Z) wall. */
    private static void arena(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        int z = AbilityGameTestSupport.DEPTH - 1;
        for (int x = 0; x < AbilityGameTestSupport.WIDTH; x++) {
            for (int y = 1; y <= 4; y++) helper.setBlock(x, y, z, Blocks.STONE);
        }
    }

    /** A networked caster at relative (x, 1, 2) facing +Z (yaw 0), level (pitch 0). */
    private static ServerPlayer caster(GameTestHelper helper, int x, boolean onGround) {
        Abilities.bootstrap();
        ServerPlayer player = newNetworkedServerPlayer(helper);
        BlockPos abs = helper.absolutePos(new BlockPos(x, 1, 2));
        player.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0f, 0f);
        player.setOnGround(onGround);
        return player;
    }

    /**
     * Casts {@code id} once from a fresh caster at relative x and asserts the cast was accepted, spent
     * exactly its chi cost and started its full cooldown (so nothing refunded).
     */
    private static void castOnce(GameTestHelper helper, String family, String id, int x, boolean onGround) {
        Ability ability = Abilities.REGISTRY.get(id).orElseThrow(
                () -> new IllegalStateException("not a registered ability: " + id));
        ServerPlayer player = caster(helper, x, onGround);
        BenderState state = masterWhoKnowsEverything(family);
        float chiBefore = state.chi().get();
        helper.assertTrue(chiBefore >= ability.chiCost(), "setup: a full pool must afford " + id);

        helper.assertTrue(cast(player, state, id, 0f), id + ": the cast must be accepted by a Master who knows the family");

        float spent = chiBefore - state.chi().get();
        helper.assertTrue(Math.abs(spent - ability.chiCost()) < 0.001f,
                id + ": must spend exactly " + ability.chiCost() + " chi (a refund would mean the cast was a no-op), spent " + spent);
        helper.assertTrue(state.cooldowns().remaining(id) == ability.cooldownTicks(),
                id + ": the cooldown must be its full " + ability.cooldownTicks() + " ticks, was "
                        + state.cooldowns().remaining(id));
    }

    /** Casts every id of {@code ids} (root first) from its own caster, spaced 4 blocks apart, then succeeds. */
    private static void castFamily(GameTestHelper helper, String[] ids) {
        arena(helper);
        String family = ids[0];
        for (int i = 0; i < ids.length; i++) {
            castOnce(helper, family, ids[i], 2 + 4 * i, false);
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------ one test per family
    //
    // Each of the following is red if the family's root or any variant (a) is no longer registered
    // (Abilities.REGISTRY.get throws), (b) throws from execute, (c) is refused by a Master who knows
    // the family (a changed id, family, tier above Master, or a family-model regression in CastRules),
    // (d) stops spending exactly chiCost() (e.g. a refund path now triggers in this plain arena), or
    // (e) stops starting its cooldown. Specific extra reds are noted per test.

    @GameTest(template = "empty", batch = BATCH)
    public static void fireFistsCastsAtMaster(GameTestHelper helper) {
        castFamily(helper, FIRE_FISTS);
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void fireStreamAndTrackingCastAtMaster(GameTestHelper helper) {
        castFamily(helper, FIRE_STREAM);
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void fireballBarrageAndScatterCastAtMaster(GameTestHelper helper) {
        castFamily(helper, FIREBALL_BARRAGE);
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void flameKnivesBlowtorchAndHeatTouchCastAtMaster(GameTestHelper helper) {
        castFamily(helper, FLAME_KNIVES);
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void blazingRingAndSunWarriorCastAtMaster(GameTestHelper helper) {
        castFamily(helper, BLAZING_RING);
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void fireWhipAndBarrageCastAtMaster(GameTestHelper helper) {
        castFamily(helper, FIRE_WHIP);
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void fireBladeAndDiscCastAtMaster(GameTestHelper helper) {
        castFamily(helper, FIRE_BLADE);
    }

    // Red additionally if the Master-only sphere is refused to a Master (its tier moved above Master).
    @GameTest(template = "empty", batch = BATCH)
    public static void flameShieldWallAndSphereCastAtMaster(GameTestHelper helper) {
        castFamily(helper, FLAME_SHIELD);
    }

    // Leg Forms' root has two branches chosen by onGround (somersault on the ground, spiral flare in the
    // air): both are cast, so the root id is cast twice (fresh caster and state each time), then the
    // dropkick and the fire bomb. Red additionally if either branch of LegForms.execute throws.
    @GameTest(template = "empty", batch = BATCH)
    public static void legFormsSomersaultSpiralDropkickAndBombCastAtMaster(GameTestHelper helper) {
        arena(helper);
        castOnce(helper, LEG_FORMS[0], LEG_FORMS[0], 2, true);   // grounded: the somersault kick
        castOnce(helper, LEG_FORMS[0], LEG_FORMS[0], 6, false);  // airborne: the spiral flare kick
        castOnce(helper, LEG_FORMS[0], LEG_FORMS[1], 10, false); // dropkick
        castOnce(helper, LEG_FORMS[0], LEG_FORMS[2], 14, false); // fire bomb
        helper.succeed();
    }

    // Red additionally if the dash refunds in this arena (a horizontal aim, a movable caster): the cast
    // would then leave the 5-tick refund cooldown and the full chi.
    @GameTest(template = "empty", batch = BATCH)
    public static void flameChargeAndRecoilCastAtMaster(GameTestHelper helper) {
        castFamily(helper, FLAME_CHARGE);
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void fireBreathingWallAndSmokeCastAtMaster(GameTestHelper helper) {
        castFamily(helper, FIRE_BREATHING);
    }

    // Wall Run needs a wall within JetPropulsionMath.WALL_START_REACH (1.2) of the chest straight ahead, or
    // it refunds (fizzles): a stone column stands directly in front of every caster here (relative z = 3,
    // the casters stand at z = 2.5). Red additionally if the wall run, air walk or flight fizzle (refund).
    @GameTest(template = "empty", batch = BATCH)
    public static void jetPropulsionAirWalkAndWallRunCastAtMaster(GameTestHelper helper) {
        arena(helper);
        for (int i = 0; i < JET_PROPULSION.length; i++) {
            int x = 2 + 4 * i;
            helper.setBlock(x, 1, 3, Blocks.STONE);
            helper.setBlock(x, 2, 3, Blocks.STONE);
        }
        for (int i = 0; i < JET_PROPULSION.length; i++) {
            castOnce(helper, JET_PROPULSION[0], JET_PROPULSION[i], 2 + 4 * i, false);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void lightningAndRedirectionCastAtMaster(GameTestHelper helper) {
        castFamily(helper, LIGHTNING);
    }

    // A tap fizzles (no blast), so this only pins registration, chi, cooldown and tier; the blast has CombustionGameTests.
    @GameTest(template = "empty", batch = BATCH)
    public static void combustionAndSparkCastAtMaster(GameTestHelper helper) {
        castFamily(helper, COMBUSTION);
    }

    // ------------------------------------------------------------------ the guards

    // Every registered Fire ability id is in a family list above (and so is cast by the tests above); the
    // lists contain nothing unregistered or twice. Red if a new Fire ability is registered without being
    // added here, or an id in a list above is renamed or dropped.
    @GameTest(template = "empty", batch = BATCH)
    public static void everyRegisteredFireAbilityIsCastByAFamilyTest(GameTestHelper helper) {
        Abilities.bootstrap();
        Set<String> covered = new HashSet<>();
        for (String[] family : FAMILIES) {
            for (String id : family) {
                helper.assertTrue(covered.add(id), "listed twice: " + id);
                helper.assertTrue(Abilities.REGISTRY.get(id).isPresent(), "listed but not registered: " + id);
            }
        }
        helper.assertTrue(FAMILIES.length == ROOTS.length, "one list per family root");
        for (int i = 0; i < FAMILIES.length; i++) {
            helper.assertTrue(FAMILIES[i][0].equals(ROOTS[i]), "list " + i + " must start with its root " + ROOTS[i]);
        }
        List<String> uncovered = new ArrayList<>();
        for (Ability a : Abilities.REGISTRY.forElement(Element.FIRE)) {
            if (!covered.contains(a.id())) uncovered.add(a.id());
        }
        helper.assertTrue(uncovered.isEmpty(), "registered Fire abilities no roster test casts: " + uncovered);
        helper.assertTrue(covered.size() == Abilities.REGISTRY.forElement(Element.FIRE).size(),
                "the lists must hold exactly the registered Fire ids, " + covered.size() + " vs "
                        + Abilities.REGISTRY.forElement(Element.FIRE).size());
        helper.succeed();
    }

    // A caster one tier BELOW an ability's requirement is refused with nothing spent and no cooldown set,
    // for every Fire ability that has a lower tier to fall to (Adept and Master ones): the in-game
    // counterpart of FireRosterTest's pinned tiers, through the real cast path with the family learned
    // and equipped. A Master caster with the same setup was accepted by the family tests above.
    // Red if CastRules.check stops comparing the VARIANT's tier (e.g. the Master sphere would then cast at
    // Adept), or any ability's requiredTier() is lowered.
    @GameTest(template = "empty", batch = BATCH)
    public static void aCasterOneTierBelowTheRequirementIsRefusedCleanly(GameTestHelper helper) {
        arena(helper);
        int checked = 0;
        for (String[] family : FAMILIES) {
            for (String id : family) {
                Ability ability = Abilities.REGISTRY.get(id).orElseThrow();
                if (ability.requiredTier() == MasteryTier.NOVICE) continue; // nothing lower to test
                MasteryTier below = MasteryTier.values()[ability.requiredTier().ordinal() - 1];
                BenderState state = freshFireState(below, ROOTS);
                helper.assertTrue(state.equip(family[0]), "setup: equip " + family[0]);
                float chiBefore = state.chi().get();
                ServerPlayer player = caster(helper, 8, false);

                helper.assertFalse(cast(player, state, id, 0f), id + ": a " + below + " must be refused");
                helper.assertTrue(state.chi().get() == chiBefore, id + ": a refused cast spends no chi");
                helper.assertTrue(state.cooldowns().isReady(id), id + ": a refused cast starts no cooldown");
                checked++;
            }
        }
        // Adept + Master abilities of the roster: 13 roots - 5 Novice roots = 8 roots, plus their variants
        // that are not Novice: whip barrage, blade disc, shield wall + sphere, dropkick, fire bomb, recoil,
        // breathing wall + smoke, air walk, wall run, redirect = 12.
        helper.assertTrue(checked == 22, "expected 22 non-Novice Fire abilities to be tier-checked, got " + checked);
        helper.succeed();
    }
}
