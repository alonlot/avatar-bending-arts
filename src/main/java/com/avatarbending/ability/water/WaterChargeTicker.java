package com.avatarbending.ability.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.core.water.WaterChargeVisual;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.server.AbilityCaster;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The ONE server ticker behind the water charge-hold build-up: every server tick, for a player who
 * can act and whose server-stamped charge start ({@code BenderState.chargeStart()}) names the
 * equipped water ability, and that ability opted in ({@link WaterChargeVisual#optedIn}), it draws
 * {@link WaterChargeVfx#hold} at the casting hand with the ticks held so far. Feedback only: no
 * world write, nothing spent.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class WaterChargeTicker {
    private WaterChargeTicker() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (event.player instanceof ServerPlayer player) tick(player);
    }

    /** One tick for one player; true when the build-up was drawn. */
    public static boolean tick(ServerPlayer player) {
        if (player.isRemoved() || !AbilityCaster.canAct(player)) return false;
        BenderState state = BenderData.of(player).resolve().map(BenderData::state).orElse(null);
        if (state == null) return false;
        ChargeClock.Start start = state.chargeStart();
        if (start == null || !start.abilityId().equals(state.getEquipped())) return false;
        if (!(Abilities.REGISTRY.get(start.abilityId()).orElse(null) instanceof WaterAbility wa)) return false;
        int held = player.server.getTickCount() - start.tick();
        if (held == WaterChargeVisual.SHOW_AFTER && wa.usesCharge() && WaterChargeVisual.drawsOnHold(start.abilityId())
                && WaterSourceDraw.wantsHeldDraw(wa, player)) {
            // The hold has begun: the water the move will use rises from its source and flows to the hands now.
            WaterSourceDraw.playHeld(wa, player);
        }
        if (WaterChargeVisual.heldMass(start.abilityId()) && wa.usesCharge()) return heldMass(player, wa, start.abilityId(), held);
        if (!WaterChargeVisual.optedIn(start.abilityId())) return false;
        if (!WaterChargeVisual.visible(held) || held > 20 * 30 || player.connection == null) return false;
        ResourceLocation id = ResourceLocation.tryParse(start.abilityId());
        if (id == null) return false;
        float charge = WaterChargeVisual.charge(held, ChargeClock.MAX_CHARGE_TICKS);
        new ServerVfxEmitter(player, id).playFollowUp(WaterChargeVisual.twinWhips(start.abilityId())
                ? WaterChargeVfx.twinWhips(player.getEyePosition(), charge, held)
                : WaterChargeVisual.twinLoops(start.abilityId())
                ? WaterChargeVfx.twinLoops(player.getEyePosition(), player.getLookAngle(),
                        WaterWhip.rightOf(player), charge, held)
                : WaterChargeVfx.hold(WaterWhip.leadPalm(player), player.getLookAngle(), charge, held));
        return true;
    }

    /** The held water mass at the hand from the draw's arrival until the cast starts; true when drawn. */
    private static boolean heldMass(ServerPlayer player, WaterAbility wa, String abilityId, int held) {
        if (!WaterChargeVisual.massVisible(held, WaterSourceDraw.heldDrawTravel(wa, player))) return false;
        if (held > 20 * 30 || player.connection == null) return false;
        ResourceLocation id = ResourceLocation.tryParse(abilityId);
        if (id == null) return false;
        float charge = WaterChargeVisual.massCharge(WaterChargeVisual.charge(held, ChargeClock.MAX_CHARGE_TICKS));
        new ServerVfxEmitter(player, id).playFollowUp(
                WaterChargeVfx.hold(WaterWhip.leadPalm(player), player.getLookAngle(), charge, held));
        return true;
    }
}
