package com.avatarbending.network;

import com.avatarbending.ability.VfxSpec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * R29 / m1 / m8: which emitter may send {@code castStart = true}. The production emitters build
 * their packets through these two package-private factories, so this pins the packets without a
 * server: an ENTITY (construct) emitter never marks a cast start, and the PLAYER emitter marks it
 * only while the player is inside their cast.
 */
class VfxPacketOriginTest {

    private static final ResourceLocation ID = new ResourceLocation("avatarbending", "fire_fists");
    private static final VfxSpec SPEC = VfxSpec.builder()
            .emitter(VfxSpec.Emitter.point(Vec3.ZERO).sprite(VfxSpec.FLAME_EMBER).count(1))
            .build();

    @Test
    void anEntityEmitterNeverSendsCastStart() {
        SPlayVfxPacket p = SPlayVfxPacket.fromEntity(9, ID, SPEC);
        assertFalse(p.castStart(), "a fireball's impact must not restart the caster's release clip");
        assertEquals(9, p.casterId());
        assertEquals(ID, p.abilityId());
        assertSame(SPEC, p.spec());
    }

    @Test
    void thePlayerEmitterSendsCastStartDuringTheCast() {
        SPlayVfxPacket p = SPlayVfxPacket.fromPlayer(4, ID, SPEC, true);
        assertTrue(p.castStart(), "the cast moment is what starts the release clip");
        assertEquals(4, p.casterId());
        assertEquals(ID, p.abilityId());
        assertSame(SPEC, p.spec());
    }

    @Test
    void thePlayerEmitterDoesNotSendCastStartOutsideTheCast() {
        assertFalse(SPlayVfxPacket.fromPlayer(4, ID, SPEC, false).castStart(),
                "a channelled ability's later pulse must not restart the release clip");
    }
}
