package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Pure per-holder expiry bookkeeping: each key is active while {@code now < until}. */
public final class TimedFlags<K extends Enum<K>> {
    private final EnumMap<K, Long> until;

    public TimedFlags(Class<K> type) {
        this.until = new EnumMap<>(type);
    }

    public void set(K key, long untilTick) {
        until.put(key, untilTick);
    }

    public boolean active(K key, long now) {
        Long u = until.get(key);
        return u != null && now < u;
    }

    public boolean clear(K key) {
        return until.remove(key) != null;
    }

    public List<K> expired(long now) {
        List<K> out = new ArrayList<>();
        for (Map.Entry<K, Long> e : until.entrySet()) if (now >= e.getValue()) out.add(e.getKey());
        return out;
    }

    public List<K> active(long now) {
        List<K> out = new ArrayList<>();
        for (Map.Entry<K, Long> e : until.entrySet()) if (now < e.getValue()) out.add(e.getKey());
        return out;
    }

    public List<K> keys() {
        return new ArrayList<>(until.keySet());
    }

    public boolean isEmpty() {
        return until.isEmpty();
    }
}
