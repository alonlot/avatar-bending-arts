package com.avatarbending.core.fire;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The pure bookkeeping of Lightning's redirection stance (Fire spec ability 13, "lightning
 * redirection": Iroh's path, in through one arm, guided through the stomach, out the other). No
 * Minecraft types, so every rule is unit tested; {@link LightningRedirectHandler} is the thin
 * Forge-event layer on top.
 *
 * <p><b>What can be redirected (the contract).</b> A strike on a player in the stance is turned
 * away only if it is an <i>original</i> bolt - generation 0:
 * <ul>
 *   <li>a real vanilla {@code LightningBolt} that would strike the player (natural thunderstorm,
 *       a Channeling trident, {@code /summon}, another mod's bolt), seen through Forge's
 *       {@code EntityStruckByLightningEvent}, which is generation 0 by definition;</li>
 *   <li>this mod's own primary Lightning bolt (generation 0).</li>
 * </ul>
 * A bolt that was itself redirected (generation 1) is never redirected again, so two redirecting
 * benders cannot play ping-pong: the chain is exactly one reflection long. A redirected bolt
 * creates no vanilla lightning at all, so there is no chain reaction either. Nothing else is
 * touched: fire, explosions, other bending and melee damage are not lightning.
 *
 * <p><b>Bounds.</b> A stance lasts a fixed number of ticks; absorbs at most a fixed number of
 * DISTINCT bolts (a vanilla bolt strikes the same entity on several consecutive ticks, so repeats
 * of an already-absorbed bolt are cancelled for free and never reflected a second time); and once
 * its last absorb is used it only lingers {@link #REPEAT_GRACE_TICKS} ticks, to swallow the
 * remaining repeat strikes of that very bolt. Re-casting replaces the stance rather than adding
 * to it. Time is the caller's monotonic game-tick counter.
 */
public final class LightningRedirectLedger {

    /** Longest stance a caller may ask for (10 s); decoder-style bound. */
    public static final int MAX_DURATION_TICKS = 200;
    public static final int MAX_ABSORBS = 4;
    /** Only bolts of generation 0 can be redirected: a redirected bolt is generation 1. */
    public static final int MAX_REDIRECTABLE_GENERATION = 0;
    /** After the last absorb the stance ends within this many ticks (a bolt strikes for ~3 ticks). */
    public static final int REPEAT_GRACE_TICKS = 5;

    public enum Verdict {
        /** No stance, it ran out, or it was spent: the strike lands normally. */
        NOT_ACTIVE,
        /** The bolt was itself a redirected one: the strike lands normally (ping-pong bound). */
        NOT_REDIRECTABLE,
        /** A new bolt: cancel the strike and send a bolt back out. */
        ABSORBED_NEW,
        /** A bolt already absorbed (it strikes on consecutive ticks): cancel, send nothing. */
        ABSORBED_REPEAT
    }

    /** What {@link #absorb} decided; {@code damage} is the stance's reflected-bolt damage (only
     *  meaningful for {@link Verdict#ABSORBED_NEW}). */
    public record Outcome(Verdict verdict, float damage) {}

    private static final class Stance {
        long until;
        int absorbsLeft;
        final float damage;
        final Set<UUID> seen = new HashSet<>();

        Stance(long until, int absorbsLeft, float damage) {
            this.until = until;
            this.absorbsLeft = absorbsLeft;
            this.damage = damage;
        }
    }

    private final Map<UUID, Stance> stances = new HashMap<>();

    /** Whether a bolt of this generation may be redirected at all. */
    public static boolean redirectable(int generation) {
        return generation >= 0 && generation <= MAX_REDIRECTABLE_GENERATION;
    }

    /** The generation of a bolt redirected from one of generation {@code generation} (saturating). */
    public static int nextGeneration(int generation) {
        return generation >= Integer.MAX_VALUE ? Integer.MAX_VALUE : Math.max(0, generation) + 1;
    }

    /**
     * Starts (or replaces) {@code player}'s stance: active for ticks {@code now} up to, not
     * including, {@code now + durationTicks}.
     *
     * @param damage the reflected bolt's damage, already scaled; finite and non-negative
     */
    public void activate(UUID player, long now, int durationTicks, int absorbs, float damage) {
        if (durationTicks < 1 || durationTicks > MAX_DURATION_TICKS) {
            throw new IllegalArgumentException("durationTicks " + durationTicks);
        }
        if (absorbs < 1 || absorbs > MAX_ABSORBS) throw new IllegalArgumentException("absorbs " + absorbs);
        if (!(damage >= 0f) || !Float.isFinite(damage)) throw new IllegalArgumentException("damage " + damage);
        stances.put(player, new Stance(now + durationTicks, absorbs, damage));
    }

    /**
     * Decides what a strike by {@code bolt} (of the given generation) on {@code player} does at
     * game tick {@code now}. An absorbed bolt is remembered, so its repeats cost nothing.
     */
    public Outcome absorb(UUID player, UUID bolt, int generation, long now) {
        Stance stance = stances.get(player);
        if (stance == null || now >= stance.until) {
            stances.remove(player);
            return new Outcome(Verdict.NOT_ACTIVE, 0f);
        }
        if (!redirectable(generation)) return new Outcome(Verdict.NOT_REDIRECTABLE, 0f);
        if (stance.seen.contains(bolt)) return new Outcome(Verdict.ABSORBED_REPEAT, 0f);
        if (stance.absorbsLeft <= 0) return new Outcome(Verdict.NOT_ACTIVE, 0f);
        stance.absorbsLeft--;
        stance.seen.add(bolt);
        if (stance.absorbsLeft == 0) stance.until = Math.min(stance.until, now + REPEAT_GRACE_TICKS);
        return new Outcome(Verdict.ABSORBED_NEW, stance.damage);
    }

    /** Whether {@code player} has a stance that has neither run out nor been spent at {@code now}. */
    public boolean isActive(UUID player, long now) {
        Stance stance = stances.get(player);
        return stance != null && now < stance.until && stance.absorbsLeft > 0;
    }

    /** Whether {@code player} has a stance on record that is over at {@code now} (expired, or
     *  spent and past its grace): the caller should {@link #end} it and stop its effect. */
    public boolean isOver(UUID player, long now) {
        Stance stance = stances.get(player);
        return stance != null && now >= stance.until;
    }

    /** Whether any stance (even a spent one still in its grace) is on record for {@code player}. */
    public boolean has(UUID player) {
        return stances.containsKey(player);
    }

    /** Absorbs still available to {@code player}, or 0 with no stance. */
    public int absorbsLeft(UUID player) {
        Stance stance = stances.get(player);
        return stance == null ? 0 : stance.absorbsLeft;
    }

    /** Ends {@code player}'s stance (death, logout, dimension change, expiry). @return whether one existed. */
    public boolean end(UUID player) {
        return stances.remove(player) != null;
    }

    /** Ends every stance (server stopping). */
    public void clear() {
        stances.clear();
    }
}
