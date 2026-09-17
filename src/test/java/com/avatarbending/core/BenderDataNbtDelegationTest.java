package com.avatarbending.core;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * BenderData must delegate to BenderCodec rather than re-implement the persistence format:
 * these tests exercise the CompoundTag-facing path (the one actually used for on-disk
 * persistence and network sync) and guard against it drifting away from BenderCodec's format.
 */
class BenderDataNbtDelegationTest {

    @Test
    void serializedKeySetMatchesBenderCodecWriteExactly() {
        BenderData data = new BenderData();
        BenderState state = data.state();
        state.awaken(Element.AIR);
        state.learn("avatarbending:air_scooter", Element.AIR, MasteryTier.NOVICE);

        Set<String> codecKeys = BenderCodec.write(state).keySet();
        CompoundTag tag = data.serializeNBT();

        assertEquals(codecKeys, tag.getAllKeys(),
                "BenderData.serializeNBT() must write exactly the keys BenderCodec.write() defines");
    }

    @Test
    void stateSurvivesAWriteReadCycleThroughCompoundTag() {
        BenderData data = new BenderData();
        BenderState state = data.state();
        state.awaken(Element.FIRE);
        state.setTier(MasteryTier.ADEPT);
        state.learn("avatarbending:fire_fists", Element.FIRE, MasteryTier.NOVICE);
        state.learn("avatarbending:fire_whip", Element.FIRE, MasteryTier.ADEPT);
        state.equip("avatarbending:fire_whip");
        state.chi().spend(35f);
        state.cooldowns().set("avatarbending:fire_whip", 42);

        CompoundTag tag = data.serializeNBT();

        BenderData restoredHolder = new BenderData();
        restoredHolder.deserializeNBT(tag);
        BenderState restored = restoredHolder.state();

        assertEquals(Element.FIRE, restored.getElement());
        assertEquals(MasteryTier.ADEPT, restored.getTier());
        assertEquals(state.getLearned(), restored.getLearned());
        assertEquals("avatarbending:fire_whip", restored.getEquipped());
        assertEquals(65f, restored.chi().get(), 0.001f);
        assertEquals(42, restored.cooldowns().remaining("avatarbending:fire_whip"));
    }

    @Test
    void partialLegacyTagWithOnlyElementRestoresWithoutThrowing() {
        CompoundTag tag = new CompoundTag();
        tag.putString(BenderCodec.ELEMENT, "earth");

        BenderData data = new BenderData();
        assertDoesNotThrow(() -> data.deserializeNBT(tag));

        assertEquals(Element.EARTH, data.state().getElement());
        assertEquals(MasteryTier.NOVICE, data.state().getTier());
        assertTrue(data.state().getLearned().isEmpty());
        assertEquals(BenderState.DEFAULT_MAX_CHI, data.state().chi().get(), 0.001f);
    }

    @Test
    void chiMaxSurvivesARoundTripThroughCompoundTag() {
        BenderData data = new BenderData();
        data.state().chi().setMax(250f);
        data.state().chi().setAbsolute(250f);

        CompoundTag tag = data.serializeNBT();

        BenderData restored = new BenderData();
        restored.deserializeNBT(tag);

        assertEquals(250f, restored.state().chi().getMax(), 0.001f);
        assertEquals(250f, restored.state().chi().get(), 0.001f);
    }
}
