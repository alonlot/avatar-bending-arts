package com.avatarbending.core.water;

/**
 * Ability-id helpers shared by the water rules. Ability ids are stored namespaced
 * ("avatarbending:water_whip"); the contract's family lists are bare paths. Pure.
 */
public final class WaterIds {
    public static final String NAMESPACE_PREFIX = "avatarbending:";

    private WaterIds() {}

    public static String path(String id) {
        if (id == null) return "";
        return id.startsWith(NAMESPACE_PREFIX) ? id.substring(NAMESPACE_PREFIX.length()) : id;
    }

    /** True for the family root itself and its variants ("ice_sled", "ice_sled_ramp"). */
    public static boolean inFamily(String id, String root) {
        String p = path(id);
        return p.equals(root) || p.startsWith(root + "_");
    }
}
