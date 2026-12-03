package com.avatarbending.npc;

/**
 * Which skin texture an NPC wears (spec 1.4): {@code textures/entity/npc/<name>.png}. Pure, so the
 * resource test can check every combination resolves to a shipped file.
 */
public final class NpcSkins {
    /** Civilian skins: 0 plain tunic, 1 merchant/elder robe, 2 child; fire and earth also have 3, a second child. */
    public static int civilianVariants(NpcNation nation) {
        return nation == NpcNation.FIRE_NATION || nation == NpcNation.EARTH_KINGDOM ? 4 : 3;
    }

    /** True for the child civilian skins (the selector reaches them from every skin value, one in three or four). */
    public static boolean isChildSkin(NpcNation nation, int skin) {
        return Math.floorMod(skin, civilianVariants(nation)) >= 2;
    }

    private NpcSkins() {}

    public static String textureName(NpcNation nation, NpcRole role, NpcRank rank, int skin) {
        if (role == NpcRole.CIVILIAN) {
            String prefix = switch (nation) {
                case FIRE_NATION -> "fire";
                case WATER_TRIBE -> "water";
                case EARTH_KINGDOM -> "earth";
                default -> "air";
            };
            return prefix + "_civilian_" + Math.floorMod(skin, civilianVariants(nation));
        }
        boolean master = rank == NpcRank.MASTER || rank == NpcRank.NAMED_MASTER;
        String base;
        int variants;
        switch (nation) {
            case FIRE_NATION -> {
                if (role == NpcRole.SAGE) { base = "fire_sage"; variants = 1; }
                else if (master) { base = "fire_master"; variants = 2; }
                else if (rank == NpcRank.VETERAN) { base = "fire_officer"; variants = 1; }
                else { base = "fire_soldier"; variants = 2; }
            }
            case WATER_TRIBE -> {
                if (master || role == NpcRole.SAGE) { base = "water_master"; variants = 1; }
                else if (role == NpcRole.HEALER) { base = "water_healer"; variants = 1; }
                else { base = "water_warrior"; variants = 2; }
            }
            case EARTH_KINGDOM -> {
                if (master || role == NpcRole.SAGE) { base = "earth_master"; variants = 1; }
                else if (role == NpcRole.AGENT) { base = "earth_agent"; variants = 1; }
                else if (rank == NpcRank.VETERAN) { base = "earth_officer"; variants = 1; }
                else { base = "earth_soldier"; variants = 2; }
            }
            default -> {
                if (master || role == NpcRole.SAGE) { base = "air_elder"; variants = 1; }
                else { base = "air_monk"; variants = 2; }
            }
        }
        return base + "_" + Math.floorMod(skin, variants);
    }
}
