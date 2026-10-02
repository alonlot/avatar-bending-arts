package com.avatarbending.primitive;

/**
 * A bounded ring buffer of recent world positions - one per client tick - for anchor-trail
 * ribbons (Plan 1D task F4): the ribbon follows the anchor entity's real recent path instead of
 * a straight line. Fixed capacity, preallocated, allocation-free after construction (the dev
 * machine runs at 82-96% memory commit). Pure: no Minecraft types.
 */
public final class PositionHistory {

    private final double[] xyz;
    private final int capacity;
    private int start;
    private int size;

    public PositionHistory(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("capacity must be positive: " + capacity);
        this.capacity = capacity;
        this.xyz = new double[capacity * 3];
    }

    /** Appends the newest position, overwriting the oldest once full. */
    public void push(double x, double y, double z) {
        int slot;
        if (size < capacity) {
            slot = (start + size) % capacity;
            size++;
        } else {
            slot = start;
            start = (start + 1) % capacity;
        }
        xyz[slot * 3] = x;
        xyz[slot * 3 + 1] = y;
        xyz[slot * 3 + 2] = z;
    }

    /** Writes the position {@code index} steps after the oldest retained one (0 = oldest). */
    public void get(int index, double[] out) {
        if (index < 0 || index >= size) throw new IndexOutOfBoundsException(index + " of " + size);
        int slot = (start + index) % capacity;
        out[0] = xyz[slot * 3];
        out[1] = xyz[slot * 3 + 1];
        out[2] = xyz[slot * 3 + 2];
    }

    /** Writes the position {@code ago} ticks before the newest (0 = newest). */
    public void getRecent(int ago, double[] out) {
        get(size - 1 - ago, out);
    }

    public int size() {
        return size;
    }

    public int capacity() {
        return capacity;
    }

    public void clear() {
        start = 0;
        size = 0;
    }
}
