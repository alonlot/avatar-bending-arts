package com.avatarbending.core.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.network.Net;
import com.avatarbending.network.air.SSyncAirPacket;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Registration, attachment, clone survival and sync for {@link AirData} (R-AIRDATA). */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AirCapability {

    public static final Capability<AirData> AIR = CapabilityManager.get(new CapabilityToken<>() {});
    public static final ResourceLocation ID = new ResourceLocation(AvatarBending.MODID, "air");

    private AirCapability() {}

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.register(AirData.class);
    }

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        if (!(event.getObject() instanceof Player)) return;
        if (event.getCapabilities().containsKey(ID)) return;
        event.addCapability(ID, new Provider());
    }

    /**
     * Survives death and dimension change. Revives the original's caps itself rather than relying
     * on BenderCapability's clone listener, because listener order is not defined and that
     * listener invalidates the caps when it finishes.
     */
    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        AirData.of(event.getOriginal()).ifPresent(old ->
                AirData.of(event.getEntity()).ifPresent(fresh -> {
                    fresh.deserializeNBT(old.serializeNBT());
                    if (event.isWasDeath()) fresh.state().setGliding(false);
                }));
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

    /** A player who starts seeing an airbender learns their tattoos/head/glider state. */
    @SubscribeEvent
    public static void startTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target
                && event.getEntity() instanceof ServerPlayer tracker
                && tracker.connection != null) {
            AirData.of(target).ifPresent(d ->
                    Net.sendToClient(tracker, SSyncAirPacket.appearance(target.getId(), d.state())));
        }
    }

    /**
     * Owner: full packet. Everyone tracking the owner: appearance packet. Detached GameTest
     * players have no connection; skipping them is the only difference from real play.
     */
    public static void sync(ServerPlayer player) {
        if (player.connection == null) return;
        AirData.of(player).ifPresent(d -> {
            Net.sendToClient(player, SSyncAirPacket.self(player.getId(), d.state()));
            Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> player),
                    SSyncAirPacket.appearance(player.getId(), d.state()));
        });
    }

    private static class Provider implements ICapabilityProvider, INBTSerializable<CompoundTag> {
        private final AirData data = new AirData();
        private final LazyOptional<AirData> optional = LazyOptional.of(() -> data);

        @Override
        public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap,
                                                          @Nullable Direction side) {
            return cap == AIR ? optional.cast() : LazyOptional.empty();
        }

        @Override public CompoundTag serializeNBT() { return data.serializeNBT(); }
        @Override public void deserializeNBT(CompoundTag tag) { data.deserializeNBT(tag); }
    }
}
