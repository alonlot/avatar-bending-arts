package com.avatarbending.item;

import org.jetbrains.annotations.Nullable;

/**
 * An armor piece that renders with a sculpted 3D model instead of vanilla's flat armor model. The
 * client side ({@code client.gear.SculptedGear}) reads the geometry named by {@link #sculptGeometry()}
 * and attaches the baked style as the piece's armor model. This interface names no client type
 * (ItemEntityClientBoundaryTest).
 */
public interface SculptedArmor {
    /** The sculpted style id inside the geometry file, or null to keep vanilla's model. */
    @Nullable
    String sculptStyle();

    /** Geometry file base name under assets/avatarbending/headgear/, e.g. "fire_headgear". */
    String sculptGeometry();

    /** The texture path of a sculpted headgear style for a material id such as {@code avatarbending:fire_sage}. */
    static String headgearTexture(String style, String materialName) {
        String path = materialName.contains(":") ? materialName.substring(materialName.indexOf(':') + 1) : materialName;
        return "avatarbending:textures/models/armor/headgear/" + style + "_" + path + ".png";
    }

    /** The texture path of a sculpted garment style (chest, leggings, boots). */
    static String garmentTexture(String style, String materialName) {
        String path = materialName.contains(":") ? materialName.substring(materialName.indexOf(':') + 1) : materialName;
        return "avatarbending:textures/models/armor/garments/" + style + "_" + path + ".png";
    }
}
