package com.avatarbending.core;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * The Avatar's part of a {@link BenderState} (NPC/Avatar spec 3), with no Minecraft types: whether
 * this bender is the Avatar, the elements opened beyond the birth element with their tiers, the
 * Avatar State clock and cooldown, the Lion Turtle's blessing, and the element energybending took
 * from this bender (so it can be restored). Everything defaults to "not the Avatar".
 */
public final class AvatarData {
    /** Canon Avatar cycle: Fire -> Air -> Water -> Earth -> Fire. */
    public static final Element[] CYCLE = {Element.FIRE, Element.AIR, Element.WATER, Element.EARTH};

    private boolean avatar;
    private final EnumMap<Element, MasteryTier> extra = new EnumMap<>(Element.class);
    private int stateTicks;
    private long stateReadyAt;
    private boolean lionTurtleBlessed;
    private long energyReadyAt;
    private Element taken = Element.NONE;

    public boolean isAvatar() { return avatar; }
    public void setAvatar(boolean avatar) {
        this.avatar = avatar;
        if (!avatar) {
            extra.clear();
            stateTicks = 0;
        }
    }

    public Map<Element, MasteryTier> extraElements() { return Collections.unmodifiableMap(extra); }
    public void openElement(Element e) { if (e.isBender()) extra.putIfAbsent(e, MasteryTier.NOVICE); }
    public void setExtraTier(Element e, MasteryTier tier) { if (extra.containsKey(e)) extra.put(e, tier); }

    /** The element after {@code e} in the cycle. */
    public static Element nextInCycle(Element e) {
        for (int i = 0; i < CYCLE.length; i++) if (CYCLE[i] == e) return CYCLE[(i + 1) % CYCLE.length];
        return Element.NONE;
    }

    /**
     * The element the Avatar may open next: the one after the last element in cycle order starting
     * from the birth element; NONE when all four are open (or not the Avatar).
     */
    public Element nextToOpen(Element birth) {
        if (!avatar || !birth.isBender()) return Element.NONE;
        Element e = birth;
        for (int i = 0; i < 3; i++) {
            e = nextInCycle(e);
            if (!extra.containsKey(e)) return e;
        }
        return Element.NONE;
    }

    /** The element before {@code next} in the Avatar's cycle (the one that must be mastered first). */
    public static Element previousInCycle(Element e) {
        for (int i = 0; i < CYCLE.length; i++) if (CYCLE[i] == e) return CYCLE[(i + CYCLE.length - 1) % CYCLE.length];
        return Element.NONE;
    }

    public int stateTicks() { return stateTicks; }
    public void setStateTicks(int ticks) { stateTicks = Math.max(0, ticks); }
    public boolean inAvatarState() { return stateTicks > 0; }
    public long stateReadyAt() { return stateReadyAt; }
    public void setStateReadyAt(long gameTime) { stateReadyAt = gameTime; }

    public boolean lionTurtleBlessed() { return lionTurtleBlessed; }
    public void setLionTurtleBlessed(boolean blessed) { lionTurtleBlessed = blessed; }
    public long energyReadyAt() { return energyReadyAt; }
    public void setEnergyReadyAt(long gameTime) { energyReadyAt = gameTime; }

    public Element taken() { return taken; }
    public void setTaken(Element e) { taken = e == null ? Element.NONE : e; }

    /** True when nothing here differs from a non-Avatar default (the codec then writes nothing). */
    public boolean isDefault() {
        return !avatar && extra.isEmpty() && stateTicks == 0 && stateReadyAt == 0 && !lionTurtleBlessed
                && energyReadyAt == 0 && taken == Element.NONE;
    }

    public Map<String, Object> write() {
        Map<String, Object> out = new HashMap<>();
        out.put("isAvatar", avatar);
        Map<String, Object> ex = new HashMap<>();
        extra.forEach((e, t) -> ex.put(e.getSerializedName(), t.getSerializedName()));
        out.put("extra", ex);
        out.put("stateTicks", stateTicks);
        out.put("stateReadyAt", stateReadyAt);
        out.put("lionTurtle", lionTurtleBlessed);
        out.put("energyReadyAt", energyReadyAt);
        out.put("taken", taken.getSerializedName());
        return out;
    }

    public void read(Map<String, Object> in) {
        avatar = in.get("isAvatar") instanceof Boolean b && b;
        extra.clear();
        if (in.get("extra") instanceof Map<?, ?> ex) {
            ex.forEach((k, v) -> {
                Element e = Element.byName(String.valueOf(k));
                if (e.isBender()) extra.put(e, MasteryTier.byName(String.valueOf(v)));
            });
        }
        stateTicks = in.get("stateTicks") instanceof Number n ? n.intValue() : 0;
        stateReadyAt = in.get("stateReadyAt") instanceof Number n ? n.longValue() : 0;
        lionTurtleBlessed = in.get("lionTurtle") instanceof Boolean b && b;
        energyReadyAt = in.get("energyReadyAt") instanceof Number n ? n.longValue() : 0;
        taken = Element.byName(in.get("taken") instanceof String s ? s : null);
    }

    public void copyFrom(AvatarData other) { read(other.write()); }
}
