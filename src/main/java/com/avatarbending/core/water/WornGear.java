package com.avatarbending.core.water;

/**
 * Which Water Tribe gear a player visibly wears, as a small bit mask the server tells clients (pure rules).
 *
 * <ul>
 *   <li>Water skin: "carried" when it is in a hotbar slot (0-8) or the off-hand. It then hangs from a belt at
 *       the player's right hip - except while a skin is held in the main hand (the held one is drawn in the
 *       hand, never twice).</li>
 *   <li>Betrothal necklace and armband: "worn" when they are anywhere in the player's carried inventory
 *       (main inventory, hotbar or off-hand; not an armour slot). Canon: a betrothal pendant is always worn.</li>
 * </ul>
 */
public final class WornGear {
    public static final int SKIN = 1;
    public static final int SKIN_FULL = 2;
    public static final int NECKLACE = 4;
    public static final int ARMBAND = 8;
    public static final int ALL_BITS = SKIN | SKIN_FULL | NECKLACE | ARMBAND;

    public static final int HOTBAR_SLOTS = 9;
    public static final int MAIN_INVENTORY_SLOTS = 36;
    public static final int OFFHAND_SLOT = 40;

    private WornGear() {}

    /** Inventory slot index (Inventory numbering: 0-8 hotbar, 9-35 main, 36-39 armour, 40 off-hand). */
    public static boolean isSkinCarrySlot(int slot) {
        return (slot >= 0 && slot < HOTBAR_SLOTS) || slot == OFFHAND_SLOT;
    }

    public static boolean isPendantSlot(int slot) {
        return (slot >= 0 && slot < MAIN_INVENTORY_SLOTS) || slot == OFFHAND_SLOT;
    }

    /** A skin counts as full when it holds any water (it then draws plump). */
    public static int skinBits(boolean carried, boolean hasWater) {
        return carried ? (hasWater ? SKIN | SKIN_FULL : SKIN) : 0;
    }

    public static int sanitize(int mask) {
        return mask & ALL_BITS;
    }

    /** The hip skin is drawn only when one is carried and none is held in the main hand. */
    public static boolean showHipSkin(int mask, boolean skinInMainHand) {
        return (mask & SKIN) != 0 && !skinInMainHand;
    }

    public static boolean showNecklace(int mask) {
        return (mask & NECKLACE) != 0;
    }

    public static boolean showArmband(int mask) {
        return (mask & ARMBAND) != 0;
    }
}
