package com.avatarbending.core.air;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;

import java.util.HashMap;
import java.util.Map;

/**
 * Capability holder for {@link AirState}. The format itself is owned by {@link AirCodec}; this
 * class only bridges its map form to CompoundTag. Later tasks add session-only counters here
 * (never serialized).
 */
public class AirData implements INBTSerializable<CompoundTag> {
    private final AirState state = new AirState();

    // --- Session only: never serialized (Task 7, Spiritual awareness) ---
    private final MeditationTracker meditation = new MeditationTracker();
    private long lastAttackGameTime = Long.MIN_VALUE / 4;
    private int cachedStoredUnits;

    public AirState state() { return state; }

    public MeditationTracker meditation() { return meditation; }
    public long lastAttackGameTime() { return lastAttackGameTime; }
    public void setLastAttackGameTime(long gameTime) { lastAttackGameTime = gameTime; }
    public int cachedStoredUnits() { return cachedStoredUnits; }
    public void setCachedStoredUnits(int units) { cachedStoredUnits = Math.max(0, units); }

    // --- Session only: never serialized (Task 8, agility + reed in the wind) ---
    private long combatStartGameTime = -1L;
    private long lastCombatGameTime = Long.MIN_VALUE / 4;
    private int reedStreak;

    public long combatStartGameTime() { return combatStartGameTime; }
    public long lastCombatGameTime() { return lastCombatGameTime; }

    public void markCombat(long now) {
        combatStartGameTime = AgilityModel.nextCombatStart(combatStartGameTime, lastCombatGameTime, now);
        lastCombatGameTime = now;
    }

    public int reedStreak() { return reedStreak; }
    public void setReedStreak(int streak) { reedStreak = Math.max(0, streak); }

    // --- Session only: never serialized (Task 9, hypersensitivity cue rate limit) ---
    private long lastCueGameTime = Long.MIN_VALUE / 4;

    public long lastCueGameTime() { return lastCueGameTime; }
    public void setLastCueGameTime(long gameTime) { lastCueGameTime = gameTime; }

    // --- Session only: never serialized (batch-3 review: net giving, pre-meal food level) ---
    private int receivedGiftUnits;
    private int foodLevelAtUseStart = -1;

    /** Valuable units picked up from other people's tosses and not yet given away again. */
    public int receivedGiftUnits() { return receivedGiftUnits; }
    public void setReceivedGiftUnits(int units) { receivedGiftUnits = Math.max(0, units); }
    /** Food level when the current item use started, or -1 if none was recorded. */
    public int foodLevelAtUseStart() { return foodLevelAtUseStart; }
    public void setFoodLevelAtUseStart(int level) { foodLevelAtUseStart = level < 0 ? -1 : level; }
    // --- Session only: never serialized (Task 11, glider staff) ---
    private int hoverTicks;
    private long glideStartGameTime = Long.MIN_VALUE / 4;
    private long lastGlideGameTime = Long.MIN_VALUE / 4;

    public int hoverTicks() { return hoverTicks; }
    public void setHoverTicks(int ticks) { hoverTicks = Math.max(0, ticks); }
    public long glideStartGameTime() { return glideStartGameTime; }
    public void setGlideStartGameTime(long gameTime) { glideStartGameTime = gameTime; }
    /** The last game tick a glide tick ran: the landing tick is still covered by the glide. */
    public long lastGlideGameTime() { return lastGlideGameTime; }
    public void setLastGlideGameTime(long gameTime) { lastGlideGameTime = gameTime; }

    /** Forgets the glider session (hover budget, launch grace, landing cover). The flag is on AirState. */
    public void resetGliderSession() {
        hoverTicks = 0;
        glideStartGameTime = Long.MIN_VALUE / 4;
        lastGlideGameTime = Long.MIN_VALUE / 4;
    }

    public static LazyOptional<AirData> of(Player player) {
        return player.getCapability(AirCapability.AIR);
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        AirCodec.write(state).forEach((key, value) -> {
            if (value instanceof Float f) tag.putFloat(key, f);
            else if (value instanceof Integer i) tag.putInt(key, i);
            else if (value instanceof Long l) tag.putLong(key, l);
            else if (value instanceof Boolean b) tag.putBoolean(key, b);
            else if (value instanceof String s) tag.putString(key, s);
            else throw new IllegalStateException("AirCodec wrote an unsupported type for " + key);
        });
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        state.copyFrom(AirCodec.read(toMap(tag)));
    }

    /** Only keys the tag really has, so a partial/legacy tag maps to AirCodec's defaults. */
    private static Map<String, Object> toMap(CompoundTag tag) {
        Map<String, Object> flat = new HashMap<>();
        if (tag.contains(AirCodec.ATTACHMENT)) flat.put(AirCodec.ATTACHMENT, tag.getFloat(AirCodec.ATTACHMENT));
        if (tag.contains(AirCodec.KILL_SCORE)) flat.put(AirCodec.KILL_SCORE, tag.getFloat(AirCodec.KILL_SCORE));
        if (tag.contains(AirCodec.SECONDS_SINCE_KILL)) flat.put(AirCodec.SECONDS_SINCE_KILL, tag.getInt(AirCodec.SECONDS_SINCE_KILL));
        if (tag.contains(AirCodec.TIERS)) flat.put(AirCodec.TIERS, tag.getLong(AirCodec.TIERS));
        if (tag.contains(AirCodec.TATTOOED)) flat.put(AirCodec.TATTOOED, tag.getBoolean(AirCodec.TATTOOED));
        if (tag.contains(AirCodec.HEAD)) flat.put(AirCodec.HEAD, tag.getString(AirCodec.HEAD));
        if (tag.contains(AirCodec.STRICT_VOW)) flat.put(AirCodec.STRICT_VOW, tag.getBoolean(AirCodec.STRICT_VOW));
        if (tag.contains(AirCodec.TEMPLE_BARRED)) flat.put(AirCodec.TEMPLE_BARRED, tag.getBoolean(AirCodec.TEMPLE_BARRED));
        if (tag.contains(AirCodec.GLIDING)) flat.put(AirCodec.GLIDING, tag.getBoolean(AirCodec.GLIDING));
        return flat;
    }
}
