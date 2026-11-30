package com.avatarbending.entity.air;

import com.avatarbending.core.air.bending.AirLinks;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plan 4B Task 5: the travelling current's configuration is validated once, at launch. */
class AirProjectileParamsTest {

    @Test
    void theBuilderDefaultsToASmallKnockbackPacket() {
        AirProjectileConstruct.Params p = AirProjectileConstruct.Params.builder(new Vec3(0, 0, 3)).build();
        assertEquals(1.0, p.direction().length(), 1e-9, "the direction is normalised");
        assertEquals(1.5, p.speed(), 1e-9);
        assertEquals(16, p.range(), 1e-9);
        assertEquals(0f, p.damage());
        assertFalse(p.pierce() || p.cuts() || p.shears() || p.gusts() || p.deflects());
        assertSame(AirLinks.Hit.GUST, p.hit());
        assertSame(AirProjectileConstruct.Shape.PACKET, p.shape());
    }

    @Test
    void nonsenseIsRefusedAtLaunchNotMidFlight() {
        Vec3 z = new Vec3(0, 0, 1);
        assertThrows(IllegalArgumentException.class, () -> AirProjectileConstruct.Params.builder(Vec3.ZERO).build());
        assertThrows(IllegalArgumentException.class,
                () -> AirProjectileConstruct.Params.builder(new Vec3(Double.NaN, 0, 1)).build());
        assertThrows(IllegalArgumentException.class, () -> AirProjectileConstruct.Params.builder(z).speed(0).build());
        assertThrows(IllegalArgumentException.class,
                () -> AirProjectileConstruct.Params.builder(z).speed(AirProjectileConstruct.Params.MAX_SPEED + 1).build());
        assertThrows(IllegalArgumentException.class,
                () -> AirProjectileConstruct.Params.builder(z).range(AirProjectileConstruct.Params.MAX_RANGE + 1).build());
        assertThrows(IllegalArgumentException.class, () -> AirProjectileConstruct.Params.builder(z).damage(-1).build());
        assertThrows(IllegalArgumentException.class, () -> AirProjectileConstruct.Params.builder(z).editBudget(65).build());
        assertThrows(IllegalArgumentException.class, () -> AirProjectileConstruct.Params.builder(z).size(5f, 0.2f).build());
    }

    @Test
    void powerIsClampedAndARedirectKeepsEverythingButTheHeading() {
        AirProjectileConstruct.Params p = AirProjectileConstruct.Params.builder(new Vec3(0, 0, 1))
                .power(3f).damage(2f).pierce(true).shape(AirProjectileConstruct.Shape.CRESCENT).build();
        assertEquals(1f, p.power());
        AirProjectileConstruct.Params turned = p.withDirection(new Vec3(-2, 0, 0));
        assertEquals(-1.0, turned.direction().x, 1e-9);
        assertEquals(p.damage(), turned.damage());
        assertTrue(turned.pierce());
        assertSame(AirProjectileConstruct.Shape.CRESCENT, turned.shape());
    }
}
