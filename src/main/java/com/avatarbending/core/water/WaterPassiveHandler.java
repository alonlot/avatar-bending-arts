package com.avatarbending.core.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Optional;

/**
 * Water spec 2.1 passives that need the world: "Healer's touch" (Northern healers; Katara becomes
 * the best healer in the world), "Conductivity" (impure water conducts — how Mako beat Ming-Hua),
 * plus deviation D9's Adept promotion, checked once per second so every way of learning is covered.
 * Arm dependence, emotional state and push/pull are applied by Plan D's cast path.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class WaterPassiveHandler {
    private WaterPassiveHandler() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 20 != 0) return;
        if (!LunarEvents.isWaterBender(player)) return;
        applyHealersTouch(player);
        checkAdeptPromotion(player);
    }

    /** One second of healer's touch. @return HP healed. */
    public static float applyHealersTouch(ServerPlayer player) {
        if (!LunarEvents.isWaterBender(player)) return 0f;
        if (player.isDeadOrDying() || player.getHealth() >= player.getMaxHealth()) return 0f;
        if (WaterChiSampler.negatedNow(player)) return 0f;
        float amount = WaterPassives.healersTouchRegenPerSecond(standingInWater(player), inCombat(player));
        if (amount > 0f) player.heal(amount);
        return amount;
    }

    public static boolean standingInWater(ServerPlayer player) {
        return player.isInWater()
                || player.serverLevel().getFluidState(player.blockPosition()).is(FluidTags.WATER);
    }

    public static boolean inCombat(LivingEntity entity) {
        return entity.getLastHurtByMob() != null || entity.getLastHurtMob() != null;
    }

    /** D9: a NOVICE water bender who knows all five Novice roots becomes ADEPT. */
    public static boolean checkAdeptPromotion(ServerPlayer player) {
        Optional<BenderData> data = BenderData.of(player).resolve();
        if (data.isEmpty()) return false;
        BenderState state = data.get().state();
        if (state.getElement() != Element.WATER || state.getTier() != MasteryTier.NOVICE) return false;
        if (!WaterProgression.earnsAdept(state.getLearned())) return false;
        state.setTier(MasteryTier.ADEPT);
        BenderCapability.sync(player);
        player.displayClientMessage(Component.translatable("message.avatarbending.water.adept"), false);
        return true;
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!isLightning(event.getSource())) return;
        float m = WaterPassives.conductivityMultiplier(
                HeldWaterTracker.holdsLiquid(event.getEntity().getUUID()));
        if (m != 1f) event.setAmount(event.getAmount() * m);
    }

    public static boolean isLightning(DamageSource source) {
        return source.is(DamageTypes.LIGHTNING_BOLT) || source.getDirectEntity() instanceof LightningBolt;
    }

    @SubscribeEvent
    public static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        applyConsumeBonus(event.getEntity(), event.getItem());
    }

    /** Healer's touch: +1 HP when a player finishes food or a potion near (or as) a water bender. */
    public static float applyConsumeBonus(LivingEntity consumer, ItemStack consumed) {
        if (!(consumer instanceof Player)) return 0f;
        if (!(consumer.level() instanceof ServerLevel level)) return 0f;
        if (!(consumed.isEdible() || consumed.getItem() instanceof PotionItem)) return 0f;
        if (consumer.isDeadOrDying() || consumer.getHealth() >= consumer.getMaxHealth()) return 0f;
        boolean benderNearby = consumer instanceof ServerPlayer self && LunarEvents.isWaterBender(self);
        if (!benderNearby) {
            double r2 = WaterPassives.HEALERS_TOUCH_ALLY_RADIUS * WaterPassives.HEALERS_TOUCH_ALLY_RADIUS;
            for (ServerPlayer other : level.players()) {
                if (other != consumer && other.distanceToSqr(consumer) <= r2
                        && LunarEvents.isWaterBender(other)) {
                    benderNearby = true;
                    break;
                }
            }
        }
        float bonus = WaterPassives.consumeHealBonus(benderNearby);
        if (bonus > 0f) consumer.heal(bonus);
        return bonus;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        HeldWaterTracker.clear(event.getEntity().getUUID());
        WaterSourceScanner.forget(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
            HeldWaterTracker.clear(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        HeldWaterTracker.clearAll();
        WaterSourceScanner.forgetAll();
    }
}
