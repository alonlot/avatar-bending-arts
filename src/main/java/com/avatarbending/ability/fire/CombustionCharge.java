package com.avatarbending.ability.fire;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.core.fire.CombustionRules;
import com.avatarbending.network.CCancelChargePacket;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.server.AbilityCaster;
import com.avatarbending.sound.FireCues;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The charge of Combustion, watched on the server: every tick of a hold it sends the charge look (glow, rings,
 * sparkles) and applies the canon weakness through {@link CombustionRules#misfires}: damage to the caster
 * ({@link LivingHurtEvent}) or the head in water ends the charge in a small explosion at the head that hurts the
 * caster too, with the full cooldown. Nothing here runs after the release (the release consumes the charge start).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class CombustionCharge {
    private CombustionCharge() {}

    /** Ticks held of an active combustion charge of {@code player}, or -1 when not charging it. */
    public static int heldTicks(ServerPlayer player) {
        BenderState state = BenderData.of(player).resolve().map(BenderData::state).orElse(null);
        if (state == null) return -1;
        ChargeClock.Start start = state.chargeStart();
        if (start == null || !CombustionRules.FAMILY.equals(start.abilityId())
                || !CombustionRules.FAMILY.equals(state.getEquipped())) return -1;
        return Math.max(0, player.server.getTickCount() - start.tick());
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        tick(player);
    }

    /** One tick for one player (the tick handler; GameTests drive detached players with it). */
    public static void tick(ServerPlayer player) {
        if (player.isRemoved() || !AbilityCaster.canAct(player)) return;
        int held = heldTicks(player);
        if (held < 0) return;
        boolean water = headInWater(player);
        if (CombustionRules.misfires(true, false, water)) {
            misfire(player);
            return;
        }
        if (held > 0 && held % CombustionVfx.PULSE_PERIOD == 0) {
            Vec3 look = player.getLookAngle();
            Vec3 forehead = CombustionVfx.forehead(player.getEyePosition(), look);
            emitter(player).play(CombustionVfx.charge(forehead, look, CombustionRules.glow(held)));
        }
    }

    /** True when the eye is under water (the fluid at the eye block reaches above the eye); rain does not count. */
    public static boolean headInWater(ServerPlayer player) {
        net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.containing(player.getEyePosition());
        var fluid = player.level().getFluidState(pos);
        return fluid.is(FluidTags.WATER) && pos.getY() + fluid.getHeight(player.level(), pos) > player.getEyeY();
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAmount() <= 0f) return;
        if (CombustionRules.misfires(heldTicks(player) >= 0, true, false)) misfire(player);
    }

    private static ServerVfxEmitter emitter(ServerPlayer player) {
        return new ServerVfxEmitter(player, new ResourceLocation(CombustionRules.FAMILY));
    }

    /**
     * The misfire: ends the charge, explodes at the head (hurting the caster), starts the full cooldown.
     *
     * @return false if there was no combustion charge to end
     */
    public static boolean misfire(ServerPlayer player) {
        if (!CCancelChargePacket.cancel(player, CombustionRules.FAMILY)) return false;
        ServerLevel level = player.serverLevel();
        BenderState state = BenderData.of(player).resolve().map(BenderData::state).orElse(null);
        if (state != null && !player.getAbilities().instabuild) {
            state.cooldowns().set(CombustionRules.FAMILY, CombustionRules.MISFIRE_COOLDOWN_TICKS);
            state.cooldowns().set(CombustionRules.SPARK, CombustionRules.MISFIRE_COOLDOWN_TICKS);
        }
        Vec3 head = CombustionVfx.forehead(player.getEyePosition(), player.getLookAngle());
        emitter(player).play(CombustionVfx.explosion(head, CombustionRules.MISFIRE_RADIUS, true));
        FireCues.play(level, head, "combustion.impact");
        CombustionBlast.detonate(level, player, head, CombustionRules.MISFIRE_RADIUS, CombustionRules.MISFIRE_DAMAGE,
                CombustionRules.KNOCKBACK * 0.4, CombustionRules.SPARK_FIRE_SECONDS, true, 0);
        if (player.connection != null) com.avatarbending.core.BenderCapability.sync(player);
        return true;
    }
}
