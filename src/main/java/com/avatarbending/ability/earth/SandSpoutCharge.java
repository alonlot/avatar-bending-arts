package com.avatarbending.ability.earth;

import com.avatarbending.core.ChargeClock;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.network.ServerVfxEmitter;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Sand Spout's hold feedback (lane ruling LB-2: a hold must be visible while it charges), run by
 * {@link SandSpout#chargingTick} from the shared {@code EarthChargeTicker}. While an earthbender
 * standing on sand holds Sand Spout, sand streams up off the ground round them in a climbing
 * spiral that rises higher (to above the head) and tightens as the charge grows, with a soft hiss
 * every second. Visuals are {@link SandSpoutVfx#chargeWhirl}; no world write.
 */
public final class SandSpoutCharge {
    static final String FAMILY = EarthAbility.NS + "sand_spout";
    static final int SHOW_AFTER = 3;

    private SandSpoutCharge() {}

    /** One server tick of the hold feedback, {@code held} ticks in; true when the whirl was drawn. */
    public static boolean tick(ServerPlayer player, int held) {
        if (held < SHOW_AFTER || held > 20 * 30 || player.isPassenger()) return false;
        BlockPos ground = EarthTargets.groundUnder(player, 1);
        ServerLevel level = player.serverLevel();
        if (ground == null) return false;
        BlockState sand = level.getBlockState(ground);
        if (!SandSpout.isSand(sand)) return false;
        float charge = Math.min(1f, held / (float) ChargeClock.MAX_CHARGE_TICKS);
        SandSpoutVfx.chargeWhirl(level, player.position(), sand, held, charge);
        if ((held & 1) == 0) {
            new ServerVfxEmitter(player, new ResourceLocation(FAMILY)).play(SandSpoutVfx.chargeSpec(player.position(), charge, held));
        }
        if (held % 20 == SHOW_AFTER) {
            EarthSoundCues.play(level, player.position(), "sand_spout", "windup", 0.4f + 0.4f * charge, 0.9f + 0.3f * charge);
        }
        return true;
    }
}
