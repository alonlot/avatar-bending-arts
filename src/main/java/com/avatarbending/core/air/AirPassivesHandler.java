package com.avatarbending.core.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Optional;
import java.util.UUID;

/**
 * Air cushion, heat regulation, enhanced agility, reed in the wind (Air spec §2 passives). The
 * rules live in the pure classes {@link AirCushion}, {@link AgilityModel}, {@link ReedInTheWind}
 * and {@link Evasion}; this class only reads the world and applies their answers.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AirPassivesHandler {
    public static final UUID STEP_MODIFIER_ID = UUID.fromString("0f3c2b7e-4a1d-4c55-8e0b-6a2f9d1c3e11");
    public static final UUID SPEED_MODIFIER_ID = UUID.fromString("7d2e9a41-5b3c-4f60-9c1a-2e8b4f6d0a22");

    private AirPassivesHandler() {}

    // ------------------------------------------------------------------ air cushion

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof Player player && AirBenders.isAirBender(player)) {
            event.setCanceled(true); // at any chi
            return;
        }
        if (entity.level().isClientSide
                || !AirCushion.wouldHurt(event.getDistance(), event.getDamageMultiplier(), jumpBoostLevels(entity))) return;
        for (ServerPlayer catcher : entity.level().getEntitiesOfClass(ServerPlayer.class,
                entity.getBoundingBox().inflate(AirCushion.CATCH_RADIUS))) {
            if (tryCatch(catcher, entity, event.getDistance(), event.getDamageMultiplier())) {
                event.setCanceled(true);
                return;
            }
        }
    }

    /** One airbender tries to cushion one faller at the vanilla damage multiplier 1. */
    public static boolean tryCatch(ServerPlayer catcher, LivingEntity falling, float distance) {
        return tryCatch(catcher, falling, distance, 1f);
    }

    /**
     * One airbender tries to cushion one faller. Public seam for GameTests. A landing that would
     * deal no damage anyway (multiplier 0, Jump Boost, a short drop) is not caught and costs no chi.
     */
    public static boolean tryCatch(ServerPlayer catcher, LivingEntity falling, float distance, float damageMultiplier) {
        if (catcher == falling || !AirCushion.wouldHurt(distance, damageMultiplier, jumpBoostLevels(falling))) return false;
        if (catcher.distanceToSqr(falling) > AirCushion.CATCH_RADIUS * AirCushion.CATCH_RADIUS) return false;
        Optional<BenderState> bender = AirBenders.airBenderState(catcher);
        return bender.isPresent() && bender.get().chi().spend(AirCushion.CATCH_CHI_COST);
    }

    private static int jumpBoostLevels(LivingEntity entity) {
        MobEffectInstance jump = entity.getEffect(MobEffects.JUMP);
        return jump == null ? 0 : jump.getAmplifier() + 1;
    }

    // ------------------------------------------------------------------ tick: heat + agility

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        Player player = event.player;
        boolean air = AirBenders.isAirBender(player);
        if (air) heatTick(player);
        if (player.tickCount % 20 == 0) refreshAgility(player, air);
    }

    /** Heat regulation: breathing keeps an airbender warm (powder snow included). */
    public static void heatTick(Player player) {
        if (player.getTicksFrozen() > 0) player.setTicksFrozen(0);
    }

    /** Step height and speed are attribute modifiers, which vanilla syncs to the owning client. */
    public static void refreshAgility(Player player, boolean enabled) {
        apply(player, ForgeMod.STEP_HEIGHT_ADDITION.get(), STEP_MODIFIER_ID, "Air agility step",
                enabled, AgilityModel.STEP_HEIGHT_BONUS, AttributeModifier.Operation.ADDITION);
        apply(player, Attributes.MOVEMENT_SPEED, SPEED_MODIFIER_ID, "Air agility speed",
                enabled, AgilityModel.SPEED_BONUS, AttributeModifier.Operation.MULTIPLY_BASE);
    }

    private static void apply(Player player, Attribute attribute, UUID id, String name,
                              boolean enabled, double amount, AttributeModifier.Operation op) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        boolean present = instance.getModifier(id) != null;
        if (enabled && !present) instance.addTransientModifier(new AttributeModifier(id, name, amount, op));
        else if (!enabled && present) instance.removeModifier(id);
    }

    /** Both sides: the owning client simulates its own jump (its BenderData is synced). */
    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof Player player && AirBenders.isAirBender(player)) {
            player.setDeltaMovement(player.getDeltaMovement().add(0, AgilityModel.JUMP_BOOST, 0));
        }
    }

    // ------------------------------------------------------------------ incoming blows

    /**
     * LOW priority (and cancelled events are not received): another mod's veto, or a shield or
     * invulnerability handled at normal priority, wins before an evasion is rolled or counted.
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onAttacked(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !AirBenders.isAirBender(player)) return;
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.IS_FREEZING)) {   // heat regulation
            event.setCanceled(true);
            return;
        }
        // A zero-damage post is a veto probe (e.g. fire breath asking "may I hit this player?"),
        // not a blow: it must neither roll an evasion nor count toward the fight or the streak.
        if (event.getAmount() <= 0f) return;
        // Agility and reed act only against a living attacker (not fire, lava, fall, /kill).
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == player) return;
        boolean melee = isMelee(source);
        AirData.of(player).ifPresent(data -> {
            Evasion.Outcome outcome = evade(player, data, melee, player.level().getGameTime(),
                    player.getRandom().nextFloat(), player.getRandom().nextFloat());
            if (outcome == Evasion.Outcome.WHIFF) {
                event.setCanceled(true); // a whiff harms no one
            } else if (outcome == Evasion.Outcome.DODGE
                    && com.avatarbending.server.combat.Dodges.autoSidestep(player, attacker)) {
                event.setCanceled(true); // a visible sidestep out of the way; on cooldown the blow lands
            }
        });
    }

    /** Decision + bookkeeping for one incoming blow. Public seam for deterministic GameTests. */
    public static Evasion.Outcome evade(ServerPlayer player, AirData data, boolean melee, long now,
                                        float reedRoll, float dodgeRoll) {
        data.markCombat(now);
        int fight = AgilityModel.fightSeconds(data.combatStartGameTime(), data.lastCombatGameTime(), now);
        boolean passive = ReedInTheWind.isPassive(data.lastAttackGameTime(), now);
        Evasion.Outcome outcome = Evasion.decide(melee, passive, data.reedStreak(), fight, reedRoll, dodgeRoll);
        if (melee && passive) data.setReedStreak(data.reedStreak() + 1);
        return outcome;
    }

    /**
     * A real melee blow: a vanilla player/mob attack type delivered by the attacker's own body.
     * Explosions, thorns, sonic booms, bending damage types and projectiles are not swings, even
     * when their direct and causing entity are the same creature.
     */
    public static boolean isMelee(DamageSource source) {
        Entity attacker = source.getEntity();
        if (attacker == null || source.getDirectEntity() != attacker) return false;
        return source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK)
                || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO);
    }
}
