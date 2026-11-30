package com.avatarbending.core.air;

import java.util.HashMap;
import java.util.Map;

/**
 * Persistence format for {@link AirState} over plain maps (mirrors BenderCodec) so it is
 * testable without Minecraft. {@code AirData} translates to and from CompoundTag.
 */
public final class AirCodec {
    public static final String ATTACHMENT = "attachment";
    public static final String KILL_SCORE = "killScore";
    public static final String SECONDS_SINCE_KILL = "secondsSinceKill";
    public static final String TIERS = "tiers";
    public static final String TATTOOED = "tattooed";
    public static final String HEAD = "head";
    public static final String STRICT_VOW = "strictVow";
    public static final String TEMPLE_BARRED = "templeBarred";
    public static final String GLIDING = "gliding";

    private AirCodec() {}

    public static Map<String, Object> write(AirState s) {
        Map<String, Object> out = new HashMap<>();
        out.put(ATTACHMENT, s.getAttachment());
        out.put(KILL_SCORE, s.getKillScore());
        out.put(SECONDS_SINCE_KILL, s.getSecondsSinceLastKill());
        out.put(TIERS, s.tierMask());
        out.put(TATTOOED, s.isTattooed());
        out.put(HEAD, s.getHeadStyle().getSerializedName());
        out.put(STRICT_VOW, s.isStrictVow());
        out.put(TEMPLE_BARRED, s.isTempleBarred());
        out.put(GLIDING, s.isGliding());
        return out;
    }

    /** Missing or wrongly-typed keys fall back to the fresh-state default; nothing throws. */
    public static AirState read(Map<String, Object> in) {
        AirState s = new AirState();
        if (in.get(ATTACHMENT) instanceof Number n) s.setAttachment(n.floatValue());
        if (in.get(KILL_SCORE) instanceof Number n) s.setKillScore(n.floatValue());
        if (in.get(SECONDS_SINCE_KILL) instanceof Number n) s.setSecondsSinceLastKill(n.intValue());
        if (in.get(TIERS) instanceof Number n) s.restoreTierMask(n.longValue());
        if (in.get(TATTOOED) instanceof Boolean b) s.setTattooed(b);
        if (in.get(HEAD) instanceof String h) s.setHeadStyle(HeadStyle.byName(h));
        if (in.get(STRICT_VOW) instanceof Boolean b) s.setStrictVow(b);
        if (in.get(TEMPLE_BARRED) instanceof Boolean b) s.setTempleBarred(b);
        if (in.get(GLIDING) instanceof Boolean b) s.setGliding(b);
        return s;
    }
}
