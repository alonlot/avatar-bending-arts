package com.avatarbending.ability.fire;

import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The numbers of Fire Blade: sane against the projectile construct's own limits. */
class FireBladeCurveTest {

    @Test
    void theDiscParametersAreAcceptedByTheProjectileConstruct() {
        // Params validates speed/range/radius/damage: a bad constant here would throw at CAST time.
        assertDoesNotThrow(() -> new FireProjectileConstruct.Params(
                new Vec3(0, 0, 1), FireBladeCurve.DISC_SPEED,
                FireBladeCurve.DISC_RANGE, FireBladeCurve.DISC_HIT_RADIUS, FireBladeCurve.DISC_DAMAGE,
                0, 0, 0, VfxRamp.FIRE, 1f));
    }

    @Test
    void theDiscLivesLongEnoughToFlyItsWholeRangeAndNoLonger() {
        int life = FireBladeCurve.discLifeTicks();
        assertTrue((life - FireBladeCurve.DISC_LIFE_MARGIN_TICKS) * FireBladeCurve.DISC_SPEED
                        >= FireBladeCurve.DISC_RANGE,
                "life " + life + " ticks at " + FireBladeCurve.DISC_SPEED + " b/t must cover "
                        + FireBladeCurve.DISC_RANGE + " blocks");
        assertTrue((life - 1 - FireBladeCurve.DISC_LIFE_MARGIN_TICKS) * FireBladeCurve.DISC_SPEED
                        < FireBladeCurve.DISC_RANGE,
                "...but no more than one tick longer than needed");
    }

    @Test
    void theDiscOutrangesTheArcAndHitsHarder() {
        assertTrue(FireBladeCurve.DISC_RANGE > FireBladeCurve.ARC_RANGE * 3, "long-range disc vs melee arc");
        assertTrue(FireBladeCurve.DISC_DAMAGE > FireBladeCurve.ARC_DAMAGE);
    }

    @Test
    void theArcIsWiderThanItIsTall() {
        assertTrue(FireBladeCurve.ARC_YAW_HALF_DEGREES > FireBladeCurve.ARC_PITCH_HALF_DEGREES,
                "a crescent slash sweeps sideways");
        assertTrue(FireBladeCurve.ARC_YAW_HALF_DEGREES < 90.0, "never reaches behind the caster");
    }
}
