package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.air.bending.ChannelRules;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * A "hold to maintain" air technique after its release (ruling R4B-CHANNEL). One channel per slot
 * per player; starting another in the same slot ends the first. Server side only. The runtime
 * ({@link AirChannels}) spends the per-tick drain, plays and stops the family's LOOP cue, applies
 * the end rules, and calls {@link #end} exactly once.
 *
 * <p>Looks: a channel's sustained effect is built by {@link AirVfx} (e.g. {@link AirVfx#stream},
 * {@link AirVfx#shell}, {@link AirVfx#column}) and started by the technique body; the channel renews
 * it in {@link #tick} with {@link AirVfx#keepAlive} (it knows its spec), and returning its handle
 * from {@link #sustained} makes the runtime stop it after {@link #end}, whatever ended the channel.
 */
public interface AirChannel {
    enum Slot { MOVEMENT, GUARD, STREAM, ARMED, SPIRIT }

    Slot slot();

    /** False for channels a re-press must not end (Wind Run: the recast is the cannonball). */
    default boolean endsOnRepress() { return true; }

    default void start(ServerPlayer player) {}

    /** One server tick. @return false when the channel has finished on its own. */
    boolean tick(ServerPlayer player, int age);

    /** Exactly once, whatever the reason; undo every attribute, grant and effect here. */
    default void end(ServerPlayer player, ChannelRules.EndReason why) {}

    /** The channel's running {@link AirVfx} effect, if any; the runtime stops it once the channel has ended. */
    @Nullable
    default VfxHandle sustained() { return null; }
}
