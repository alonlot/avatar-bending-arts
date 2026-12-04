package com.avatarbending.core;

import com.avatarbending.AvatarBending;
import com.avatarbending.network.Net;
import com.avatarbending.network.SSyncBenderPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public class BenderCapability {

    public static final Capability<BenderData> BENDER =
            CapabilityManager.get(new CapabilityToken<>() {});

    public static final ResourceLocation ID =
            new ResourceLocation(AvatarBending.MODID, "bender");

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.register(BenderData.class);
    }

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        if (!(event.getObject() instanceof Player)) return;
        if (event.getCapabilities().containsKey(ID)) return;
        event.addCapability(ID, new Provider());
    }

    /** Bending survives death and dimension change. */
    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        BenderData.of(event.getOriginal()).ifPresent(old ->
                BenderData.of(event.getEntity()).ifPresent(fresh ->
                        fresh.deserializeNBT(old.serializeNBT())));
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void syncOnJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void syncOnRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void syncOnDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    /** Server-side tick: cooldowns count down and chi regenerates. */
    @SubscribeEvent
    public static void tickPlayer(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        BenderData.of(player).ifPresent(data -> {
            BenderState state = data.state();
            if (!state.getElement().isBender()) return;
            state.cooldowns().tick();
            if (state.getElement() == Element.FIRE) {
                // Plan 1D Task 4: fire's chi conditions (sun, biome, weather, eclipse); sampled every 10 ticks.
                com.avatarbending.core.fire.FireChiSampler.tickRegen(player, state.chi());
            } else if (state.getElement() == Element.WATER) {
                // Phase 2 water: lunar/biome/source chi conditions, sampled every 10 ticks.
                if (player.tickCount % 10 == 0) {
                    com.avatarbending.core.water.WaterChiSampler.tick(player, state.chi(), 10);
                }
            } else if (state.getElement() == Element.AIR) {
                // Plan 4B (R-CHIWIRE): air chi conditions x spiritual awareness x clothing.
                com.avatarbending.core.air.bending.AirChiRegen.tickRegen(player, state.chi());
            } else if (state.getElement() == Element.EARTH) {
                // Phase 3 earth: ground contact, bare feet, spring, stone biome (tracked ground).
                state.chi().tick(0.25f, com.avatarbending.world.earth.EarthChiSampler.regenMultiplier(player, state));
            } else {
                flatChiRegen(state.chi()); // other elements' conditions arrive with their plans
            }
            // Full snapshot each second; in between, every 10 ticks when chi changed, so the chi bar is smooth.
            // (A player with no connection, e.g. a detached GameTest player, has nothing to sync to.)
            if (player.connection != null
                    && ChiSyncGate.shouldSync(player.tickCount, state.chi().get(), state.lastSyncedChi())) {
                sync(player);
            }
        });
    }

    /** The flat default chi regeneration per tick, for an element whose plan has not wired its own conditions. */
    public static final float FLAT_CHI_REGEN_PER_TICK = 0.25f;

    /** One tick of the flat default (the chi tick's final branch); public so a GameTest can pin it directly. */
    public static void flatChiRegen(ChiPool chi) {
        chi.tick(FLAT_CHI_REGEN_PER_TICK, 1.0f);
    }

    public static void sync(ServerPlayer player) {
        BenderData.of(player).ifPresent(data -> {
            prepareLoadout(data.state());
            data.state().markChiSynced();
            Net.sendToClient(player, new SSyncBenderPacket(data.serializeNBT()));
        });
        com.avatarbending.network.FireLookSync.onSync(player);
    }

    /** Settles the ability bar before it is written: legacy equipped placed, defaults filled, equipped == active slot. */
    static void prepareLoadout(BenderState state) {
        if (!state.getElement().isBender()) return;
        LoadoutRules.reconcile(state); // places a legacy equipped ability first so defaults fill around it
        for (Element e : Element.values()) {
            if (!e.isBender() || !state.bends(e)) continue;
            java.util.List<String> roots = new java.util.ArrayList<>();
            for (var a : com.avatarbending.ability.Abilities.REGISTRY.available(state)) {
                if (a.element() == e) roots.add(a.id());
            }
            LoadoutRules.fillDefaults(state, roots, e);
        }
        LoadoutRules.reconcile(state);
    }

    private static class Provider implements ICapabilityProvider, INBTSerializable<CompoundTag> {
        private final BenderData data = new BenderData();
        private final LazyOptional<BenderData> optional = LazyOptional.of(() -> data);

        @Override
        public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap,
                                                          @Nullable Direction side) {
            return cap == BENDER ? optional.cast() : LazyOptional.empty();
        }

        @Override public CompoundTag serializeNBT() { return data.serializeNBT(); }
        @Override public void deserializeNBT(CompoundTag tag) { data.deserializeNBT(tag); }
    }
}
