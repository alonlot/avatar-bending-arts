package com.avatarbending.ability.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Sand Spout's hold feedback (lane ruling LB-2: a hold must be visible while it charges). While an
 * earthbender standing on sand holds the BEND key on Sand Spout (the server's stamped charge start),
 * sand lifts off the ground round their feet in a climbing spiral that rises higher as the charge
 * grows, with a soft hiss every second. Visuals are {@link SandSpoutVfx#chargeWhirl}; no world write.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class SandSpoutCharge {
    static final String FAMILY = EarthAbility.NS + "sand_spout";
    static final int SHOW_AFTER = 3;

    private SandSpoutCharge() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        BenderData.of(player).ifPresent(data -> tick(player, data.state()));
    }

    /** One server tick of the hold feedback for {@code player} (public for GameTests). */
    public static boolean tick(ServerPlayer player, BenderState state) {
        ChargeClock.Start start = state.chargeStart();
        if (start == null || !FAMILY.equals(start.abilityId())) return false;
        int held = player.server.getTickCount() - start.tick();
        if (held < SHOW_AFTER || held > 20 * 30 || player.isPassenger()) return false;
        BlockPos ground = EarthTargets.groundUnder(player, 1);
        ServerLevel level = player.serverLevel();
        if (ground == null) return false;
        BlockState sand = level.getBlockState(ground);
        if (!SandSpout.isSand(sand)) return false;
        float charge = Math.min(1f, held / (float) ChargeClock.MAX_CHARGE_TICKS);
        SandSpoutVfx.chargeWhirl(level, player.position(), sand, held, charge);
        if (held % 20 == SHOW_AFTER) {
            EarthSoundCues.play(level, player.position(), "sand_spout", "windup", 0.4f + 0.4f * charge, 0.9f + 0.3f * charge);
        }
        return true;
    }
}
