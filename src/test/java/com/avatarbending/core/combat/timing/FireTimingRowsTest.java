package com.avatarbending.core.combat.timing;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.fire.*;
import com.avatarbending.core.fire.CombustionRules;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** The fire rows of the timing table are FireTimings, which the abilities read too: no second set of numbers. */
class FireTimingRowsTest {

    @Test
    void everyFireRowWindupAndRecoveryAreFireTimingsAndTheAbilitysOwnCooldown() {
        Abilities.bootstrap();
        for (Map.Entry<String, FireTimings.Row> e : FireTimings.rows().entrySet()) {
            String id = e.getKey();
            AttackTiming t = AttackTimingTable.get(id).orElseThrow(() -> new AssertionError(id));
            Ability a = Abilities.REGISTRY.all().stream().filter(x -> x.id().equals(id)).findFirst()
                    .orElseThrow(() -> new AssertionError(id));
            assertEquals(FireTimings.cooldown(id), a.cooldownTicks(), id + " ability cooldown");
            if (t.attackClass() == AttackClass.ULTIMATE) {
                assertEquals(Math.min(a.cooldownTicks(), AttackTimingTable.ULTIMATE_RECOVERY_CAP), t.recovery(), id);
            } else {
                assertEquals(a.cooldownTicks(), t.recovery(), id + " recovery");
            }
            if (FireTimings.strikeTicks(id) > 0) {
                assertEquals(FireTimings.strikeTicks(id), t.windup(), id + " windup");
                assertFalse(t.estimated(), id);
            } else {
                assertTrue(t.estimated(), id + " has no strike delay, so its windup is a class default");
            }
        }
    }

    @Test
    void everyFireTableEntryHasARowAndTheRowsAreExactlyTheFireIds() {
        int fire = 0;
        for (String id : AttackTimingTable.all().keySet()) {
            String path = id.substring(AttackTimingTable.NAMESPACE.length());
            if (path.startsWith("fire_") || path.startsWith("flame_") || path.startsWith("blazing_ring")
                    || path.startsWith("leg_forms") || path.startsWith("jet_propulsion") || path.startsWith("lightning")
                    || path.startsWith("combustion") || path.startsWith("fireball_barrage")) {
                assertTrue(FireTimings.rows().containsKey(id), id);
                fire++;
            }
        }
        assertEquals(FireTimings.rows().size(), fire);
        assertEquals(33, fire);
    }

    @Test
    void abilityStrikeConstantsAreFireTimings() {
        assertEquals(FireTimings.strikeTicks("avatarbending:fire_fists"), FireFists.LAUNCH_DELAY_TICKS);
        assertEquals(FireTimings.strikeTicks("avatarbending:fire_stream"), FireStream.STRIKE_TICKS);
        assertEquals(FireTimings.strikeTicks("avatarbending:fire_stream_track"), FireStream.STRIKE_TICKS);
        assertEquals(FireTimings.strikeTicks("avatarbending:fire_stream_pillar"), FireStreamPillar.STRIKE_TICKS);
        assertEquals(FireTimings.strikeTicks("avatarbending:flame_knives"), Math.round(FlameKnives.STRIKE_SECONDS * 20));
        assertEquals(FireTimings.strikeTicks("avatarbending:fire_blade"), FireBlade.STRIKE_DELAY_TICKS);
        assertEquals(FireTimings.strikeTicks("avatarbending:fire_blade_disc"), FireBladeDisc.THROW_DELAY_TICKS);
        assertEquals(FireTimings.strikeTicks("avatarbending:blazing_ring"), BlazingRing.STRIKE_TICKS);
        assertEquals(FireTimings.strikeTicks("avatarbending:blazing_ring_sun_warrior"), BlazingRing.SUN_STRIKE_TICKS);
        assertEquals(FireTimings.strikeTicks("avatarbending:fireball_barrage_scatter"), FireballBarrageCurve.SCATTER_STRIKE_TICKS);
        assertEquals(FireTimings.strikeTicks("avatarbending:fire_whip"), FireWhip.STRIKE_TICKS);
        assertEquals(FireTimings.strikeTicks("avatarbending:fire_whip_barrage"), FireWhipBarrage.STRIKE_TICKS);
        assertEquals(FireTimings.strikeTicks("avatarbending:flame_shield_wall"), FlameShieldWall.STRIKE_TICKS);
        assertEquals(FireTimings.strikeTicks("avatarbending:leg_forms"), Math.round(LegForms.STRIKE_SECONDS * 20));
        assertEquals(FireTimings.strikeTicks("avatarbending:leg_forms_dropkick"), Math.round(LegFormsDropkick.STRIKE_SECONDS * 20));
        assertEquals(FireTimings.strikeTicks("avatarbending:leg_forms_fire_bomb"), Math.round(LegFormsFireBomb.STRIKE_SECONDS * 20));
        assertEquals(FireTimings.strikeTicks("avatarbending:lightning"), Lightning.STRIKE_TICKS);
        assertEquals(FireTimings.strikeTicks("avatarbending:combustion"), CombustionRules.STRIKE_TICKS);
        assertEquals(FireTimings.strikeTicks("avatarbending:combustion_spark"), CombustionRules.STRIKE_TICKS);
        assertEquals(FireTimings.cooldown("avatarbending:lightning"), LightningCurve.COOLDOWN_TICKS);
        assertEquals(FireTimings.cooldown("avatarbending:lightning_redirect"), LightningCurve.REDIRECT_COOLDOWN_TICKS);
        assertEquals(FireTimings.cooldown("avatarbending:combustion"), CombustionRules.COOLDOWN_TICKS);
        assertEquals(FireTimings.cooldown("avatarbending:combustion_spark"), CombustionRules.SPARK_COOLDOWN_TICKS);
        assertEquals(FireTimings.LEG_KICK_COOLDOWN_TICKS, FireTimings.cooldown("avatarbending:leg_forms"));
    }

    @Test
    void knownFireStrikesMatchTheFightFeelSpec() {
        assertEquals(3, FireTimings.strikeTicks("avatarbending:fire_fists"));
        assertEquals(4, FireTimings.strikeTicks("avatarbending:fire_stream"));
        assertEquals(4, FireTimings.strikeTicks("avatarbending:lightning"));
        assertEquals(14, FireTimings.cooldown("avatarbending:leg_forms"));
    }

    @Test
    void measuredStrikesOfTheFormerlyEstimatedRowsMatchTheirReleaseClipsAndTheBindings() {
        Abilities.bootstrap();
        Object[][] pins = {
                {"flame_knives_blowtorch", 2}, {"flame_knives_heat_touch", 3}, {"flame_charge", 2},
                {"flame_charge_recoil", 2}, {"jet_propulsion", 3}, {"jet_propulsion_air_walk", 2},
                {"jet_propulsion_wall_run", 2}, {"fire_breathing", 2}, {"fire_breathing_wall", 2},
                {"fire_breathing_smoke", 2}};
        for (Object[] pin : pins) {
            String id = "avatarbending:" + pin[0];
            assertEquals((int) pin[1], FireTimings.strikeTicks(id), id + " strike tick");
            assertFalse(FireTimings.estimated(id), id);
            assertEquals((int) pin[1], Abilities.ANIMATIONS.strikeTicks(id), id + " the binding delays the effect to the strike");
        }
        for (String path : new String[] {"fireball_barrage", "flame_shield", "flame_shield_sphere", "lightning_redirect"}) {
            assertTrue(FireTimings.estimated("avatarbending:" + path), path + " has no strike beat: stays estimated");
        }
    }
}
