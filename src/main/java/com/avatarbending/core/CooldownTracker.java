package com.avatarbending.core;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Per-ability cooldowns in ticks. Pure logic: no Minecraft types. */
public class CooldownTracker {
    private final Map<String, Integer> cooldowns = new HashMap<>();

    public void set(String abilityId, int ticks) {
        if (ticks <= 0) {
            cooldowns.remove(abilityId);
            return;
        }
        cooldowns.put(abilityId, ticks);
    }

    public boolean isReady(String abilityId) {
        return !cooldowns.containsKey(abilityId);
    }

    public int remaining(String abilityId) {
        return cooldowns.getOrDefault(abilityId, 0);
    }

    /** Advances every cooldown by one tick, dropping the ones that reach zero. */
    public void tick() {
        Iterator<Map.Entry<String, Integer>> it = cooldowns.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Integer> entry = it.next();
            int left = entry.getValue() - 1;
            if (left <= 0) it.remove();
            else entry.setValue(left);
        }
    }

    public Map<String, Integer> snapshot() {
        return new HashMap<>(cooldowns);
    }

    public void restore(Map<String, Integer> saved) {
        cooldowns.clear();
        saved.forEach((id, ticks) -> { if (ticks > 0) cooldowns.put(id, ticks); });
    }

    public void clear() { cooldowns.clear(); }
}
