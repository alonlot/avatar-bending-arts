package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SeismicDuckingTest {

    @Test
    void nothingIsDuckedWhileTheSenseIsOff() {
        assertFalse(SeismicDucking.ducks(false, "ambient", false, "minecraft:ambient.cave"));
    }

    @Test
    void ambientWorldSoundIsDuckedWhileTheSenseIsOn() {
        assertTrue(SeismicDucking.ducks(true, "ambient", false, "minecraft:ambient.cave"));
        assertTrue(SeismicDucking.ducks(true, "weather", false, "minecraft:weather.rain"));
        assertTrue(SeismicDucking.ducks(true, "hostile", false, "minecraft:entity.zombie.ambient"));
        assertTrue(SeismicDucking.ducks(true, "blocks", false, "minecraft:block.stone.break"));
        assertTrue(SeismicDucking.ducks(true, "neutral", false, "minecraft:entity.sheep.ambient"));
    }

    @Test
    void bendingUiAndVoiceAreNeverDucked() {
        assertFalse(SeismicDucking.ducks(true, "players", false, "avatarbending:earth.earth_fists.release"));
        assertFalse(SeismicDucking.ducks(true, "master", false, "minecraft:ui.button.click"));
        assertFalse(SeismicDucking.ducks(true, "voice", false, "minecraft:ambient.cave"));
    }

    @Test
    void musicAndRecordsAreLeftAloneBecauseTheGameStopsThemByInstance() {
        assertFalse(SeismicDucking.ducks(true, "music", false, "minecraft:music.game"));
        assertFalse(SeismicDucking.ducks(true, "record", false, "minecraft:music_disc.cat"));
    }

    @Test
    void theSensesOwnSoundsAreNeverDucked() {
        assertFalse(SeismicDucking.ducks(true, "blocks", false, "avatarbending:earth.seismic_sense.ping"));
        assertFalse(SeismicDucking.ducks(true, "blocks", false, "avatarbending:earth.hero.seismic_pulse"));
    }

    @Test
    void tickableSoundsAreLeftAlone() {
        assertFalse(SeismicDucking.ducks(true, "neutral", true, "minecraft:entity.minecart.riding"));
    }

    @Test
    void volumeIsScaledAndSane() {
        assertEquals(0.25f, SeismicDucking.volume(1f, true), 1e-6);
        assertEquals(0.8f, SeismicDucking.volume(0.8f, false), 1e-6);
        assertEquals(0f, SeismicDucking.volume(Float.NaN, true), 1e-6);
        assertEquals(0f, SeismicDucking.volume(-3f, true), 1e-6);
    }
}
