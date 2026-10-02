package com.avatarbending.primitive;

/**
 * Bounds how many blocks a single ability invocation may edit — master spec 5.4's per-ability
 * block cap, so one move cannot try to move or burn thousands of blocks and stall the server.
 * Pure logic: no Minecraft types, so it is unit testable.
 */
public final class BlockEditBudget {
    private final int cap;
    private int spent;

    public BlockEditBudget(int cap) {
        this.cap = Math.max(0, cap);
    }

    /** True and increments the counter if there is budget left; false and changes nothing otherwise. */
    public boolean take() {
        if (spent >= cap) return false;
        spent++;
        return true;
    }

    public int spent() { return spent; }
    public int remaining() { return Math.max(0, cap - spent); }
    public boolean exhausted() { return spent >= cap; }
}
