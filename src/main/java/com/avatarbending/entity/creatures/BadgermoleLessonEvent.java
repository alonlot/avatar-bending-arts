package com.avatarbending.entity.creatures;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.Event;

/**
 * Fired on {@code MinecraftForge.EVENT_BUS} (server side) when a player has stood still for 60
 * seconds beside a sniffing badgermole without bending or attacking (creatures spec 3.3, the
 * neutral-jing lesson; earth spec master gate beat 2). Ruling C-4: the creatures lane only fires
 * this; it grants nothing. The earth lane's master gate listens and certifies (seismic sense).
 * Fired once per unbroken streak; a player who moves and starts again can earn it again.
 */
public class BadgermoleLessonEvent extends Event {
    private final Player player;
    private final BadgermoleEntity badgermole;

    public BadgermoleLessonEvent(Player player, BadgermoleEntity badgermole) {
        this.player = player;
        this.badgermole = badgermole;
    }

    /** The still, listening player. */
    public Player getPlayer() { return player; }

    /** The badgermole that was sniffing them when the lesson completed. */
    public BadgermoleEntity getBadgermole() { return badgermole; }
}
