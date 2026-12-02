package com.avatarbending.core.air;

import java.util.Map;

/**
 * Air Nomad clothing set bonuses (Air spec section 6, lines 356-378, R-ARMOR). Pure.
 * Numbers are CONSTANT (balance, not canon).
 * DEVIATION: the spec lists "glider efficiency" among what sets grant (line 366) without naming a
 * set; it is given to the young airbender garb, the pupil's everyday flying clothes.
 */
public final class AirClothing {

    public enum Garment {
        YOUNG_GARB("young_garb", 3),          // line 371
        MONK_ROBES("monk_robes", 2),          // line 372
        NUN_ROBES("nun_robes", 2),            // line 373: same stat line, a second model
        ANOINTING_ROBE("anointing_robe", 2),  // line 374: ceremonial, cosmetic
        PILGRIM_WRAP("pilgrim_wrap", 2);      // line 375: no bending bonuses

        private final String textureName;
        private final int pieces;

        Garment(String textureName, int pieces) {
            this.textureName = textureName;
            this.pieces = pieces;
        }

        public String textureName() { return textureName; }
        public int pieces() { return pieces; }
    }

    /**
     * @param speed                MULTIPLY_BASE movement-speed bonus
     * @param jumpBoost            extra upward velocity on jump, blocks/tick
     * @param chiRegen             fractional chi-regen bonus (consumed by Plan 4B, R-CHIWIRE)
     * @param attachmentResistance fraction of attachment gain ignored (see AttachmentModel)
     * @param gliderDrainFactor    multiplier on glider chi drain (1 = none)
     */
    public record Bonus(float speed, float jumpBoost, float chiRegen, float attachmentResistance,
                        float gliderDrainFactor) {
        public static final Bonus NONE = new Bonus(0f, 0f, 0f, 0f, 1f);
    }

    private AirClothing() {}

    /** Sculpted style (air_garments.json) of a garment's chest piece, or null for the vanilla model. */
    public static String chestStyle(Garment garment) {
        return switch (garment) {
            case YOUNG_GARB -> "young_shawl";
            case MONK_ROBES -> "monk_robe";
            case NUN_ROBES -> "nun_robe";
            case ANOINTING_ROBE -> "anointing_robe";
            default -> null;
        };
    }

    /** Sculpted hood style of a garment's helmet slot, or null for the vanilla model. */
    public static String headStyle(Garment garment) {
        return garment == Garment.ANOINTING_ROBE ? "anointing_hood" : null;
    }

    /** Sculpted robe-skirt style of a garment's leggings, or null for the vanilla model. */
    public static String legsStyle(Garment garment) {
        return switch (garment) {
            case YOUNG_GARB -> "young_skirt";
            case MONK_ROBES -> "monk_skirt";
            case NUN_ROBES -> "nun_skirt";
            default -> null;
        };
    }

    public static Bonus fullSet(Garment garment) {
        return switch (garment) {
            case YOUNG_GARB -> new Bonus(0.10f, 0.08f, 0f, 0f, 0.85f);
            case MONK_ROBES, NUN_ROBES -> new Bonus(0f, 0f, 0.15f, 0.25f, 1f);
            case ANOINTING_ROBE, PILGRIM_WRAP -> Bonus.NONE;
        };
    }

    public static Bonus bonus(Garment garment, int piecesWorn) {
        int worn = Math.max(0, Math.min(garment.pieces(), piecesWorn));
        if (worn == 0) return Bonus.NONE;
        Bonus full = fullSet(garment);
        if (worn == garment.pieces()) return full;
        float f = worn / (float) garment.pieces();
        return new Bonus(full.speed() * f, full.jumpBoost() * f, full.chiRegen() * f,
                full.attachmentResistance() * f, 1f - (1f - full.gliderDrainFactor()) * f);
    }

    public static Bonus combine(Map<Garment, Integer> piecesWorn) {
        float speed = 0f, jump = 0f, chi = 0f, resistance = 0f, drain = 1f;
        for (Map.Entry<Garment, Integer> e : piecesWorn.entrySet()) {
            Bonus b = bonus(e.getKey(), e.getValue());
            speed += b.speed();
            jump += b.jumpBoost();
            chi += b.chiRegen();
            resistance += b.attachmentResistance();
            drain *= b.gliderDrainFactor();
        }
        Bonus result = new Bonus(speed, jump, chi, resistance, drain);
        return result.equals(new Bonus(0f, 0f, 0f, 0f, 1f)) ? Bonus.NONE : result;
    }
}
