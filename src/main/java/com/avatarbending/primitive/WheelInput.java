package com.avatarbending.primitive;

/**
 * Decision logic for the hold-to-open, release-to-select ability wheel. Pure: no Minecraft types,
 * so the open/close rules are unit-testable without a game.
 *
 * Why the release cannot be read from the key mapping: {@code Minecraft.setScreen} calls
 * {@code KeyMapping.releaseAll()}, and while a screen is open key events go to the screen instead
 * of to key mappings. So the instant the wheel opens, the mapping reports "not down" and keeps
 * reporting it while the key is still held. Treating that as a release closed the wheel on the
 * very next tick. The release is instead taken from the screen's own key-released event, or from
 * the raw physical key state (unaffected by {@code releaseAll}).
 */
public final class WheelInput {

    public enum Action { NONE, OPEN, CONFIRM_AND_CLOSE }

    private WheelInput() {}

    /**
     * @param noScreen         no screen of any kind is open (typing R in chat must never open it)
     * @param wheelOpen        the wheel screen is the open screen
     * @param mappingDown      the key mapping's {@code isDown()} (unreliable while a screen is open)
     * @param physicalKnown    the raw physical state of the bound key could be read
     * @param physicallyDown   raw physical state of the bound key (only meaningful if known)
     * @param releaseEventSeen the wheel screen received a key-released event for the bound key
     * @param latched          the wheel was already used for this press (see {@link #nextLatch})
     */
    public static Action decide(boolean noScreen, boolean wheelOpen, boolean mappingDown,
                                boolean physicalKnown, boolean physicallyDown,
                                boolean releaseEventSeen, boolean latched) {
        if (wheelOpen) {
            if (releaseEventSeen) return Action.CONFIRM_AND_CLOSE;
            // Safety net for a release the screen never saw (focus loss etc.). The mapping's
            // isDown() is deliberately NOT consulted here: it is false while the key is held.
            if (physicalKnown && !physicallyDown) return Action.CONFIRM_AND_CLOSE;
            return Action.NONE;
        }
        if (noScreen && mappingDown && !latched) return Action.OPEN;
        return Action.NONE;
    }

    /**
     * The latch stops the wheel reopening while the key is still held after it was dismissed
     * without a release (e.g. Escape; key-repeat events can set the mapping down again). It is
     * set when the wheel opens and cleared only once the key is genuinely up. The physical state
     * is used when known, because the mapping is cleared by {@code releaseAll} on every screen
     * change and would drop the latch while the key is still held.
     */
    public static boolean nextLatch(boolean latched, boolean openedThisTick, boolean mappingDown,
                                    boolean physicalKnown, boolean physicallyDown) {
        if (openedThisTick) return true;
        boolean keyUp = physicalKnown ? !physicallyDown : !mappingDown;
        return keyUp ? false : latched;
    }
}
