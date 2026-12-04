package com.avatarbending.primitive;

/** Default key codes of the bending-bar keys (GLFW values as literals so tests need no Minecraft). */
public final class BendingKeyDefaults {
    private BendingKeyDefaults() {}

    /** GLFW_KEY_G */
    public static final int STANCE = 71;
    /** GLFW_KEY_K */
    public static final int LOADOUT = 75;
    /** GLFW_KEY_V */
    public static final int BEND = 86;
    /** GLFW_KEY_R */
    public static final int WHEEL = 82;
    /** GLFW_KEY_LEFT_ALT */
    public static final int MODIFIER = 342;
    /** GLFW_KEY_X */
    public static final int MOUNT_DESCEND = 88;
    /**
     * GLFW_KEY_H. It was V until 2026-12-04, the same key as {@link #BEND}: Forge clicks every mapping on a key, so each
     * bend press also tried to enter the Avatar State (a chat line for most players, a wasted state for the Avatar).
     */
    public static final int AVATAR_STATE = 72;
    /** GLFW_KEY_B */
    public static final int AVATAR_MOVE = 66;

    /** Every default key of this mod (unbound keys such as Energybend are left out). */
    public static int[] all() {
        return new int[]{BEND, WHEEL, MODIFIER, STANCE, LOADOUT, MOUNT_DESCEND, AVATAR_STATE, AVATAR_MOVE};
    }
}
