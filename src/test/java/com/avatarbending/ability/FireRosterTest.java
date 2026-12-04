package com.avatarbending.ability;

import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The whole Fire roster in one place (Plan 1D task 17): the 13 canon families of the Fire spec
 * (docs/superpowers/specs/2026-09-17-fire-nation-design.md section 2) and every variant built for
 * them, with each member's family, variant kind, required tier and charge use PINNED, so an accidental
 * change to any of them (or a forgotten / extra {@code registry.register}) fails here.
 *
 * <p>The plan's draft of this test said "30 abilities" too, but its id list did not match what was
 * built; this table is derived from the code (each ability class's {@code ID}, {@code family()},
 * {@code variant()}, {@code requiredTier()}) and cross-checked against the spec's tier headings:
 * Novice = Fire Fists, Fire Stream, Fireball Barrage, Flame Knives, Blazing Ring; Adept = Fire Whip,
 * Fire Blade, Flame Shield, Leg Forms, Flame Charge; Master = Fire Breathing, Jet Propulsion,
 * Lightning, plus the Flame Shield sphere variant ("shift (master)"). Every other variant takes its
 * family's tier (the spec states no other variant gate).
 */
class FireRosterTest {

    private static final String P = "avatarbending:";

    /** One expected roster row. {@code family} equals {@code id} for a root. */
    private record Row(String id, String family, AbilityVariant variant, MasteryTier tier, boolean usesCharge) {}

    private static final MasteryTier N = MasteryTier.NOVICE;
    private static final MasteryTier A = MasteryTier.ADEPT;
    private static final MasteryTier M = MasteryTier.MASTER;
    private static final AbilityVariant ROOT = AbilityVariant.PRIMARY;
    private static final AbilityVariant MOD = AbilityVariant.MODIFIER;
    private static final AbilityVariant SHIFT = AbilityVariant.SHIFT;

    private static Row root(String name, MasteryTier tier, boolean usesCharge) {
        return new Row(P + name, P + name, ROOT, tier, usesCharge);
    }

    private static Row variant(String name, String family, AbilityVariant kind, MasteryTier tier) {
        return new Row(P + name, P + family, kind, tier, false);
    }

    /** Roots in the spec's ability order (#1-#13), each followed by its variants. */
    private static final List<Row> ROSTER = List.of(
            // Novice
            root("fire_fists", N, true),
            root("fire_stream", N, true),
            variant("fire_stream_track", "fire_stream", MOD, N),
            variant("fire_stream_pillar", "fire_stream", SHIFT, N),
            root("fireball_barrage", N, false),
            variant("fireball_barrage_scatter", "fireball_barrage", MOD, N),
            root("flame_knives", N, false),
            variant("flame_knives_blowtorch", "flame_knives", MOD, N),
            variant("flame_knives_heat_touch", "flame_knives", SHIFT, N),
            root("blazing_ring", N, true),
            variant("blazing_ring_sun_warrior", "blazing_ring", MOD, N),
            // Adept
            root("fire_whip", A, true),
            variant("fire_whip_barrage", "fire_whip", MOD, A),
            root("fire_blade", A, false),
            variant("fire_blade_disc", "fire_blade", MOD, A),
            root("flame_shield", A, true),
            variant("flame_shield_wall", "flame_shield", MOD, A),
            variant("flame_shield_sphere", "flame_shield", SHIFT, M), // spec: "shift (master)"
            root("leg_forms", A, false),
            variant("leg_forms_dropkick", "leg_forms", MOD, A),
            variant("leg_forms_fire_bomb", "leg_forms", SHIFT, A),
            root("flame_charge", A, false),
            variant("flame_charge_recoil", "flame_charge", MOD, A),
            // Master
            root("fire_breathing", M, true),
            variant("fire_breathing_wall", "fire_breathing", MOD, M),
            variant("fire_breathing_smoke", "fire_breathing", SHIFT, M),
            root("jet_propulsion", M, true),
            variant("jet_propulsion_air_walk", "jet_propulsion", MOD, M),
            variant("jet_propulsion_wall_run", "jet_propulsion", SHIFT, M),
            root("lightning", M, true),
            variant("lightning_redirect", "lightning", MOD, M),
            root("combustion", M, true),
            new Row(P + "combustion_spark", P + "combustion", MOD, M, true)); // the spark enforces its own short windup

    private static final List<String> ROOT_IDS = List.of(
            P + "fire_fists", P + "fire_stream", P + "fireball_barrage", P + "flame_knives",
            P + "blazing_ring", P + "fire_whip", P + "fire_blade", P + "flame_shield", P + "leg_forms",
            P + "flame_charge", P + "fire_breathing", P + "jet_propulsion", P + "lightning", P + "combustion");

    private static Set<String> roster(java.util.function.Predicate<Row> filter) {
        Set<String> out = new TreeSet<>();
        for (Row r : ROSTER) if (filter.test(r)) out.add(r.id());
        return out;
    }

    private static Set<String> registeredFireIds() {
        Abilities.bootstrap();
        Set<String> out = new TreeSet<>();
        for (Ability a : Abilities.REGISTRY.forElement(Element.FIRE)) out.add(a.id());
        return out;
    }

    // ------------------------------------------------------------------ the roster itself

    @Test
    void theFourteenFireFamiliesAreRegisteredAsFireFamilyRoots() {
        Abilities.bootstrap();
        assertEquals(14, ROOT_IDS.size(), "the Fire spec lists 13 abilities, plus combustion");
        for (String id : ROOT_IDS) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow(() -> new AssertionError("missing family: " + id));
            assertEquals(Element.FIRE, a.element(), id);
            assertEquals(AbilityVariant.PRIMARY, a.variant(), id + " must be a primary");
            assertEquals(id, a.family(), id + " must be its own family root");
            assertTrue(Abilities.REGISTRY.isFamilyRoot(id), id);
        }
        Set<String> registeredRoots = new TreeSet<>();
        for (Ability a : Abilities.REGISTRY.familyRoots(Element.FIRE)) registeredRoots.add(a.id());
        assertEquals(new TreeSet<>(ROOT_IDS), registeredRoots,
                "the Fire family roots are exactly the 13 canon abilities plus combustion (an extra or missing root fails)");
    }

    @Test
    void theFireRosterIsExactlyTheThirtyThreePinnedIds() {
        assertEquals(33, ROSTER.size(), "14 roots + 19 variants");
        assertEquals(19, ROSTER.stream().filter(r -> r.variant() != ROOT).count(), "19 variants");
        assertEquals(roster(r -> true), registeredFireIds(),
                "the registered Fire ids must equal the pinned roster (a forgotten or extra register fails)");
        assertEquals(33, registeredFireIds().size());
    }

    @Test
    void everyMemberHasItsPinnedFamilyVariantKindTierAndChargeUse() {
        Abilities.bootstrap();
        for (Row row : ROSTER) {
            Ability a = Abilities.REGISTRY.get(row.id()).orElseThrow(() -> new AssertionError("missing " + row.id()));
            assertEquals(Element.FIRE, a.element(), row.id());
            assertEquals(row.family(), a.family(), row.id() + " family");
            assertEquals(row.variant(), a.variant(), row.id() + " variant kind");
            assertEquals(row.tier(), a.requiredTier(), row.id() + " required tier");
            assertEquals(row.usesCharge(), a.usesCharge(), row.id() + " usesCharge (see ChargeUsageTest)");
        }
    }

    @Test
    void chargeUseIsExactlyTheChargeUsageTestSet() {
        // The same ids ChargeUsageTest pins: Fire Fists, Fire Stream, Blazing Ring (the full hold), Fire Whip, Flame Shield,
        // Fire Breathing, Jet Propulsion, Lightning, Combustion and its spark (the only variant that declares charge).
        assertEquals(Set.of(P + "fire_fists", P + "fire_stream", P + "fire_whip", P + "flame_shield",
                        P + "fire_breathing", P + "jet_propulsion", P + "lightning", P + "blazing_ring",
                        P + "combustion", P + "combustion_spark"),
                roster(Row::usesCharge));
        Abilities.bootstrap();
        Set<String> declared = new TreeSet<>();
        for (Ability a : Abilities.REGISTRY.forElement(Element.FIRE)) if (a.usesCharge()) declared.add(a.id());
        assertEquals(roster(Row::usesCharge), declared);
    }

    @Test
    void everyVariantResolvesFromItsFamilyAndKind() {
        Abilities.bootstrap();
        for (Row row : ROSTER) {
            assertEquals(row.id(), Abilities.REGISTRY.resolve(row.family(), row.variant()),
                    "resolve(" + row.family() + ", " + row.variant() + ")");
        }
        // Fire Fists has no variant: a modifier / shift request falls back to the root.
        assertEquals(P + "fire_fists", Abilities.REGISTRY.resolve(P + "fire_fists", AbilityVariant.MODIFIER));
        assertEquals(P + "fire_fists", Abilities.REGISTRY.resolve(P + "fire_fists", AbilityVariant.SHIFT));
    }

    @Test
    void everyFamilyIsLearnedAsARootAtItsSpecTier() {
        Abilities.bootstrap();
        for (Row row : ROSTER) {
            if (row.variant() != ROOT) continue;
            BenderState below = new BenderState();
            below.forceElement(Element.FIRE);
            below.setTier(MasteryTier.NOVICE);
            var learned = Abilities.REGISTRY.learn(below, row.id()).orElseThrow();
            if (row.tier() == N) {
                assertEquals(BenderState.LearnResult.LEARNED, learned.result(), row.id());
            } else {
                assertEquals(BenderState.LearnResult.TIER_TOO_LOW, learned.result(),
                        row.id() + " must not be learnable by a Novice");
            }
        }
    }

    // ------------------------------------------------------------------ numbers and invariants

    @Test
    void everyFireAbilityHasAPositiveChiCostAndNonNegativeCooldown() {
        Abilities.bootstrap();
        for (Ability a : Abilities.REGISTRY.forElement(Element.FIRE)) {
            assertTrue(a.chiCost() > 0f, a.id() + " must cost chi");
            assertTrue(a.cooldownTicks() >= 0, a.id() + " must not have a negative cooldown");
        }
    }

    @Test
    void everyFireAbilityIsAffordableFromAFullPoolEvenAtFullCharge() {
        Abilities.bootstrap();
        for (Ability a : Abilities.REGISTRY.forElement(Element.FIRE)) {
            float worstBill = a.chiCost() * (a.usesCharge() ? 2f : 1f); // CastRules.chiCost at charge 1
            assertTrue(worstBill <= BenderState.DEFAULT_MAX_CHI,
                    a.id() + " could never be cast at full charge: " + worstBill);
        }
    }

    @Test
    void aVariantNeverRequiresLessThanItsFamilyRootAndOnlyTheSphereRequiresMore() {
        Abilities.bootstrap();
        List<String> raised = new ArrayList<>();
        for (Ability a : Abilities.REGISTRY.forElement(Element.FIRE)) {
            if (a.variant() == AbilityVariant.PRIMARY) continue;
            Ability root = Abilities.REGISTRY.get(a.family()).orElseThrow();
            assertTrue(a.requiredTier().ordinal() >= root.requiredTier().ordinal(),
                    a.id() + " is easier to cast than its own family root");
            if (a.requiredTier() != root.requiredTier()) raised.add(a.id());
        }
        assertEquals(List.of(P + "flame_shield_sphere"), raised,
                "the Fire spec gates exactly one variant above its family: the Flame Shield sphere (Master)");
    }

    @Test
    void theSpecTierGroupingHolds() {
        Map<MasteryTier, Set<String>> rootsByTier = new LinkedHashMap<>();
        for (Row r : ROSTER) {
            if (r.variant() == ROOT) rootsByTier.computeIfAbsent(r.tier(), t -> new TreeSet<>()).add(r.id());
        }
        assertEquals(Set.of(P + "fire_fists", P + "fire_stream", P + "fireball_barrage", P + "flame_knives",
                P + "blazing_ring"), rootsByTier.get(N), "spec: Novice");
        assertEquals(Set.of(P + "fire_whip", P + "fire_blade", P + "flame_shield", P + "leg_forms",
                P + "flame_charge"), rootsByTier.get(A), "spec: Adept");
        assertEquals(Set.of(P + "fire_breathing", P + "jet_propulsion", P + "lightning", P + "combustion"),
                rootsByTier.get(M), "spec: Master (plus the rare combustion)");
    }

    @Test
    void everyFireAbilityCanActuallyRunOnTheServerAndEveryRootHasAnimationClips() {
        Abilities.bootstrap();
        for (Ability a : Abilities.REGISTRY.forElement(Element.FIRE)) {
            assertTrue(a instanceof ServerAbility, a.id() + " must be a ServerAbility to be castable");
            assertEquals(a.id().substring(a.id().indexOf(':') + 1), a.translationKey(), a.id());
            assertTrue(a.id().startsWith(P), a.id() + " must be namespaced");
        }
        for (String id : ROOT_IDS) {
            assertTrue(Abilities.ANIMATIONS.get(id).isPresent(), id + " must have a registered clip set");
        }
    }
}
