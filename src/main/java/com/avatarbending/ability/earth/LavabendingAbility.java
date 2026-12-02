package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.LavabendingRules;
import com.avatarbending.world.earth.EarthCastGate;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import com.avatarbending.world.earth.LavabendingVfx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * Common definition for the three Lavabending abilities: the third gate (ruling L-2). Casting any
 * lavabending id is refused, before chi or cooldown is spent, unless the caster has learned both the
 * seismic sense and the metalbending families ("the earth only melts for one who has felt its pulse
 * and bent its metal").
 */
public abstract class LavabendingAbility extends EarthAbility {
    /** The refusal shown on the action bar when the gate is not passed. */
    public static final String GATE_KEY = "message.avatarbending.lava_gate";

    protected LavabendingAbility(String path, AbilityVariant variant, float chi, int cooldown) {
        super(path, "lavabending", variant, MasteryTier.MASTER, chi, cooldown);
    }

    /** True if {@code player} has learned seismic sense and metalbending (the Avatar included). */
    public static boolean unlocked(ServerPlayer player) {
        if (player instanceof com.avatarbending.npc.NpcCasterProxy proxy) { // an NPC caster: its body holds the state
            return LavabendingRules.gatePasses(
                    proxy.body().state().hasLearned(LavabendingRules.GATE_FAMILIES.get(0)),
                    proxy.body().state().hasLearned(LavabendingRules.GATE_FAMILIES.get(1)));
        }
        return BenderData.of(player).resolve().map(d -> LavabendingRules.gatePasses(
                d.state().hasLearned(LavabendingRules.GATE_FAMILIES.get(0)),
                d.state().hasLearned(LavabendingRules.GATE_FAMILIES.get(1)))).orElse(false);
    }

    /** The gate, then whatever {@link #worldPrecondition} adds. */
    @Override
    public final String precondition(ServerPlayer player) {
        if (!unlocked(player)) return GATE_KEY;
        return worldPrecondition(player);
    }

    /** A world condition the cast needs on top of the gate (default none). */
    @Nullable
    protected String worldPrecondition(ServerPlayer player) {
        return null;
    }

    /** True if bendable earth lies within three blocks of the feet (the "earth source near the feet" check). */
    protected boolean earthNearFeet(ServerPlayer player) {
        try (EarthEditSession s = EarthWorldEdit.begin(player.serverLevel(), player, id(), 1)) {
            return !EarthTargets.bendableSurfaceAround(player, s, 3, 1).isEmpty()
                    || s.canBend(net.minecraft.core.BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ()));
        }
    }

    protected String noEarthKey() {
        return EarthCastGate.NO_EARTH_KEY;
    }

    protected void fizzle(ServerPlayer player, ServerLevel level) {
        LavabendingVfx.fizzle(level, player.position().add(0, 0.2, 0));
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
    }
}
