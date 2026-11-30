package com.avatarbending.core.water;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Water-only per-player data (ruling P-11), persisted by WaterProfiles under the player's
 * persisted Forge NBT so it survives death. The format is a plain map, the same pattern as
 * core/BenderCodec, so it is unit tested without Minecraft.
 *
 * <ul>
 *   <li>bloodbender — learned from Hama's scroll; permanent and public (water spec 2.3)</li>
 *   <li>eclipseStrippedUntilDay — harming Tui or La strips bending until the next full moon (spec 6)</li>
 *   <li>oasisBlessingUntil — the full-moon offering's temporary lunar blessing (spec 6)</li>
 *   <li>pushPullWindowUntil — "Push and pull" window after a block or deflect (spec 2.1)</li>
 *   <li>iceDodgingMark — Mark of the Brave / Wise / Trusted (spec 6)</li>
 *   <li>betrothedTo — the betrothal partner (spec 6)</li>
 *   <li>waterSkinGranted — the ice-dodging run's first water skin was given (spec 6)</li>
 * </ul>
 */
public final class WaterProfile {
    public static final String BLOODBENDER = "bloodbender";
    public static final String ECLIPSE_STRIPPED_UNTIL_DAY = "eclipseStrippedUntilDay";
    public static final String OASIS_BLESSING_UNTIL = "oasisBlessingUntil";
    public static final String PUSH_PULL_WINDOW_UNTIL = "pushPullWindowUntil";
    public static final String ICE_DODGING_MARK = "iceDodgingMark";
    public static final String BETROTHED_TO = "betrothedTo";
    public static final String WATER_SKIN_GRANTED = "waterSkinGranted";

    public static final Set<String> MARKS = Set.of("", "brave", "wise", "trusted");

    private boolean bloodbender;
    private long eclipseStrippedUntilDay = -1L;
    private long oasisBlessingUntil = -1L;
    private long pushPullWindowUntil = -1L;
    private String iceDodgingMark = "";
    private UUID betrothedTo;
    private boolean waterSkinGranted;

    public boolean isBloodbender() { return bloodbender; }
    public void setBloodbender(boolean value) { bloodbender = value; }

    public long getEclipseStrippedUntilDay() { return eclipseStrippedUntilDay; }
    public void setEclipseStrippedUntilDay(long day) { eclipseStrippedUntilDay = day; }

    public long getOasisBlessingUntil() { return oasisBlessingUntil; }
    public void setOasisBlessingUntil(long gameTime) { oasisBlessingUntil = gameTime; }

    public long getPushPullWindowUntil() { return pushPullWindowUntil; }
    public void setPushPullWindowUntil(long gameTime) { pushPullWindowUntil = gameTime; }

    public String getIceDodgingMark() { return iceDodgingMark; }
    /**
     * Anything other than "", "brave", "wise" or "trusted" (exact, lower case) is stored as "".
     * The null check matters: {@code Set.of(...).contains(null)} throws NullPointerException.
     */
    public void setIceDodgingMark(String mark) {
        iceDodgingMark = mark != null && MARKS.contains(mark) ? mark : "";
    }

    public UUID getBetrothedTo() { return betrothedTo; }
    public void setBetrothedTo(UUID partner) { betrothedTo = partner; }

    public boolean isWaterSkinGranted() { return waterSkinGranted; }
    public void setWaterSkinGranted(boolean value) { waterSkinGranted = value; }

    public boolean isStripped(long currentDay) {
        return eclipseStrippedUntilDay >= 0L && currentDay < eclipseStrippedUntilDay;
    }

    public boolean hasOasisBlessing(long gameTime) {
        return oasisBlessingUntil >= 0L && gameTime < oasisBlessingUntil;
    }

    public boolean pushPullWindowOpen(long gameTime) {
        return pushPullWindowUntil >= 0L && gameTime < pushPullWindowUntil;
    }

    public Map<String, Object> write() {
        Map<String, Object> out = new HashMap<>();
        out.put(BLOODBENDER, bloodbender);
        out.put(ECLIPSE_STRIPPED_UNTIL_DAY, eclipseStrippedUntilDay);
        out.put(OASIS_BLESSING_UNTIL, oasisBlessingUntil);
        out.put(PUSH_PULL_WINDOW_UNTIL, pushPullWindowUntil);
        out.put(ICE_DODGING_MARK, iceDodgingMark);
        if (betrothedTo != null) out.put(BETROTHED_TO, betrothedTo.toString());
        out.put(WATER_SKIN_GRANTED, waterSkinGranted);
        return out;
    }

    public static WaterProfile read(Map<String, Object> in) {
        WaterProfile p = new WaterProfile();
        if (in == null) return p;
        p.bloodbender = in.get(BLOODBENDER) instanceof Boolean b && b;
        p.eclipseStrippedUntilDay = readLong(in, ECLIPSE_STRIPPED_UNTIL_DAY);
        p.oasisBlessingUntil = readLong(in, OASIS_BLESSING_UNTIL);
        p.pushPullWindowUntil = readLong(in, PUSH_PULL_WINDOW_UNTIL);
        p.setIceDodgingMark(in.get(ICE_DODGING_MARK) instanceof String s ? s : "");
        if (in.get(BETROTHED_TO) instanceof String s) {
            try {
                p.betrothedTo = UUID.fromString(s);
            } catch (IllegalArgumentException malformed) {
                p.betrothedTo = null;
            }
        }
        p.waterSkinGranted = in.get(WATER_SKIN_GRANTED) instanceof Boolean b && b;
        return p;
    }

    private static long readLong(Map<String, Object> in, String key) {
        return in.get(key) instanceof Number n ? n.longValue() : -1L;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof WaterProfile p)) return false;
        return bloodbender == p.bloodbender
                && eclipseStrippedUntilDay == p.eclipseStrippedUntilDay
                && oasisBlessingUntil == p.oasisBlessingUntil
                && pushPullWindowUntil == p.pushPullWindowUntil
                && iceDodgingMark.equals(p.iceDodgingMark)
                && Objects.equals(betrothedTo, p.betrothedTo)
                && waterSkinGranted == p.waterSkinGranted;
    }

    @Override
    public int hashCode() {
        return Objects.hash(bloodbender, eclipseStrippedUntilDay, oasisBlessingUntil,
                pushPullWindowUntil, iceDodgingMark, betrothedTo, waterSkinGranted);
    }

    @Override
    public String toString() {
        return "WaterProfile" + write();
    }
}
