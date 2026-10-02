package com.avatarbending.primitive;

import com.avatarbending.ability.CastResult;
import com.avatarbending.ability.CastRules.Refusal;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.RefusalMessages.AbilityName;
import com.avatarbending.primitive.RefusalMessages.Message;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RefusalMessagesTest {
    private static final String P = RefusalMessages.PREFIX;
    private static final Path LANG = Paths.get("src", "main", "resources", "assets", "avatarbending",
            "lang", "en_us.json");

    private static CastResult result(Refusal r, float need, float have, int cd, MasteryTier tier) {
        return new CastResult(r, "fire_fists", need, have, cd, tier);
    }

    @Test
    void notEnoughChiCarriesNeedAndHave() {
        Message m = RefusalMessages.forResult(result(Refusal.NOT_ENOUGH_CHI, 12f, 7f, 0, null));
        assertEquals(P + "not_enough_chi", m.key());
        assertEquals(List.of("12", "7"), m.args());
    }

    @Test
    void chiNumbersRoundSoHaveNeverReadsAsEnough() {
        // need 12.04 rounds UP, have 11.96 rounds DOWN: the message must never say "need 12, have 12".
        Message m = RefusalMessages.forResult(result(Refusal.NOT_ENOUGH_CHI, 12.04f, 11.96f, 0, null));
        assertEquals(List.of("12.1", "11.9"), m.args());
        assertEquals(List.of("0.5", "0"),
                RefusalMessages.forResult(result(Refusal.NOT_ENOUGH_CHI, 0.5f, -3f, 0, null)).args());
    }

    @Test
    void onCooldownNamesTheAbilityAndTheSecondsLeft() {
        Message m = RefusalMessages.forResult(result(Refusal.ON_COOLDOWN, 0f, 0f, 24, null));
        assertEquals(P + "on_cooldown", m.key());
        assertEquals(List.of(new AbilityName("fire_fists"), "1.2s"), m.args());
    }

    @Test
    void secondsAreRoundedUpToOneDecimal() {
        assertEquals("1.2s", RefusalMessages.seconds(24));
        assertEquals("0.1s", RefusalMessages.seconds(1));
        assertEquals("0.1s", RefusalMessages.seconds(2));
        assertEquals("0.2s", RefusalMessages.seconds(3));
        assertEquals("0.0s", RefusalMessages.seconds(0));
        assertEquals("0.0s", RefusalMessages.seconds(-5));
        assertEquals("10.0s", RefusalMessages.seconds(200));
        assertEquals("12.5s", RefusalMessages.seconds(249));
    }

    @Test
    void eclipseHasNoArguments() {
        Message m = RefusalMessages.forResult(CastResult.refused(Refusal.ECLIPSE, "fire_fists"));
        assertEquals(P + "eclipse", m.key());
        assertTrue(m.args().isEmpty());
    }

    @Test
    void tierTooLowNamesTheTierTheAbilityNeeds() {
        assertEquals(P + "tier_too_low.adept",
                RefusalMessages.forResult(result(Refusal.TIER_TOO_LOW, 0, 0, 0, MasteryTier.ADEPT)).key());
        assertEquals(P + "tier_too_low.master",
                RefusalMessages.forResult(result(Refusal.TIER_TOO_LOW, 0, 0, 0, MasteryTier.MASTER)).key());
        assertEquals(List.of(new AbilityName("fire_fists")),
                RefusalMessages.forResult(result(Refusal.TIER_TOO_LOW, 0, 0, 0, MasteryTier.ADEPT)).args());
        assertNull(RefusalMessages.forResult(result(Refusal.TIER_TOO_LOW, 0, 0, 0, null)),
                "no tier known: nothing sensible to say");
    }

    @Test
    void notLearnedAndNotEquippedNameTheAbility() {
        assertEquals(new Message(P + "not_learned", List.of(new AbilityName("fire_fists"))),
                RefusalMessages.forResult(CastResult.refused(Refusal.NOT_LEARNED, "fire_fists")));
        assertEquals(new Message(P + "not_equipped", List.of(new AbilityName("fire_fists"))),
                RefusalMessages.forResult(CastResult.refused(Refusal.NOT_EQUIPPED, "fire_fists")));
    }

    @Test
    void reasonsNobodyCanActOnShowNothing() {
        for (Refusal r : new Refusal[]{Refusal.NONE, Refusal.NOT_A_BENDER, Refusal.WRONG_ELEMENT,
                Refusal.CANNOT_ACT, Refusal.UNKNOWN_ABILITY}) {
            assertNull(RefusalMessages.forResult(CastResult.refused(r, "fire_fists")), r.name());
        }
        // and a named-ability message with no ability to name is dropped, never "null recharging"
        assertNull(RefusalMessages.forResult(CastResult.refused(Refusal.NOT_LEARNED, "")));
        assertNull(RefusalMessages.forResult(new CastResult(Refusal.ON_COOLDOWN, "", 0, 0, 20, null)));
    }

    @Test
    void everyKeyTheMapperCanProduceExistsInTheLangFile() throws IOException {
        JsonObject lang = JsonParser.parseString(Files.readString(LANG, StandardCharsets.UTF_8)).getAsJsonObject();
        List<CastResult> samples = List.of(
                result(Refusal.NOT_ENOUGH_CHI, 12, 7, 0, null),
                result(Refusal.ON_COOLDOWN, 0, 0, 24, null),
                result(Refusal.ECLIPSE, 0, 0, 0, null),
                result(Refusal.TIER_TOO_LOW, 0, 0, 0, MasteryTier.ADEPT),
                result(Refusal.TIER_TOO_LOW, 0, 0, 0, MasteryTier.MASTER),
                result(Refusal.NOT_LEARNED, 0, 0, 0, null),
                result(Refusal.NOT_EQUIPPED, 0, 0, 0, null));
        for (CastResult sample : samples) {
            Message m = RefusalMessages.forResult(sample);
            assertNotNull(m, sample.toString());
            assertTrue(lang.has(m.key()), "missing lang key " + m.key());
            String text = lang.get(m.key()).getAsString();
            int placeholders = text.split("%s", -1).length - 1;
            assertEquals(m.args().size(), placeholders, m.key() + " placeholders vs args");
        }
    }

    @Test
    void theWordingIsExactlyWhatThePlayerIsPromised() throws IOException {
        JsonObject lang = JsonParser.parseString(Files.readString(LANG, StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals("Not enough chi (need %s, have %s)", lang.get(P + "not_enough_chi").getAsString());
        assertEquals("%s recharging — %s", lang.get(P + "on_cooldown").getAsString());
        assertEquals("Solar eclipse: your firebending is gone", lang.get(P + "eclipse").getAsString());
    }
}
