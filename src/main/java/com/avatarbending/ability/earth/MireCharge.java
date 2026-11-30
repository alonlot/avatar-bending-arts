package com.avatarbending.ability.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthSoundCues;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Mire's hold feedback (lane ruling LB-2: a hold must be visible while it charges, not only at
 * release). While an earthbender holds the BEND key on Mire (the server's stamped charge start,
 * {@code CBeginChargePacket}), the ground they are aiming at visibly churns: grit circling the
 * patch and tightening as the charge grows, slurry bubbling at its centre, and a low churning
 * loop every second. Visuals are {@link MireVfx#chargeChurn}; nothing is written to the world.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class MireCharge {
    static final String FAMILY = EarthAbility.NS + "mire";
    /** Ticks of hold before the churn shows (a tap never shows it). */
    static final int SHOW_AFTER = 3;

    private MireCharge() {}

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
        if (held < SHOW_AFTER || held > 20 * 30) return false;
        if ((held & 1) != 0) return false;
        ServerLevel level = player.serverLevel();
        BlockPos centre = Mire.falling(player) ? null
                : Mire.aimPatch(player, EarthCastContext.range(player, Mire.RANGE));
        if (centre == null) return false;
        float charge = Math.min(1f, held / (float) ChargeClock.MAX_CHARGE_TICKS);
        BlockState ground = level.getBlockState(centre);
        MireVfx.chargeChurn(level, Vec3.atCenterOf(centre).add(0, 0.55, 0), player.position(), ground, held, charge);
        if (held % 20 == SHOW_AFTER + 1) {
            EarthSoundCues.play(level, Vec3.atCenterOf(centre), "mire", "loop", 0.35f + 0.35f * charge, 0.8f + 0.2f * charge);
        }
        return true;
    }
}
