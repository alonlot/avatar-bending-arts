package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.AwakeningVigil;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The earth awakening trial (P-20; master spec 8). A non-bender standing on the academy's
 * {@link com.avatarbending.block.earth.EarthAwakeningStoneBlock} barefoot and still for
 * {@link AwakeningVigil#REQUIRED_TICKS} ticks awakens as a Novice earthbender. Declared
 * deviation: canon names the academy, not a ceremony; the ceremony is built from the earth spec's
 * canon on bare feet and neutral jing. Server-side; per-player state is transient (a relog restarts
 * the ten seconds, which is correct: the vigil is unbroken stillness).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthAwakening {
    /** A player moving less than 0.01 blocks in a tick counts as still. */
    public static final double STILL_EPSILON_SQ = 1.0E-4D;

    private static final Map<UUID, AwakeningVigil> VIGILS = new HashMap<>();
    private static final Map<UUID, Vec3> LAST_POSITION = new HashMap<>();

    private EarthAwakening() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (event.player instanceof ServerPlayer player) tickPlayer(player);
    }

    /** One server tick of the trial for {@code player}; public so GameTests drive the real path. */
    public static AwakeningVigil.Outcome tickPlayer(ServerPlayer player) {
        UUID id = player.getUUID();
        BenderData data = BenderData.of(player).resolve().orElse(null);
        BlockPos under = player.blockPosition().below();
        boolean nonBender = data != null && !data.state().getElement().isBender();
        boolean onStone = player.level().getBlockState(under).is(EarthBlocks.EARTH_AWAKENING_STONE.get());
        if (!nonBender || !onStone) {
            VIGILS.remove(id);
            LAST_POSITION.remove(id);
            return AwakeningVigil.Outcome.IDLE;
        }
        boolean barefoot = player.getItemBySlot(EquipmentSlot.FEET).isEmpty();
        Vec3 now = player.position();
        Vec3 before = LAST_POSITION.put(id, now);
        boolean still = before != null && before.distanceToSqr(now) < STILL_EPSILON_SQ;
        AwakeningVigil vigil = VIGILS.computeIfAbsent(id, k -> new AwakeningVigil());
        AwakeningVigil.Outcome outcome = vigil.tick(true, true, barefoot, still);
        switch (outcome) {
            case VIGIL -> {
                if (vigil.ticks() % 20 == 1) {
                    int secondsLeft = (AwakeningVigil.REQUIRED_TICKS - vigil.ticks()) / 20 + 1;
                    player.displayClientMessage(
                            Component.translatable("message.avatarbending.awakening_listen", secondsLeft), true);
                }
            }
            case AWAKENED -> awaken(player, data.state(), under);
            case IDLE -> {
                if (!barefoot && player.tickCount % 40 == 0) {
                    player.displayClientMessage(
                            Component.translatable("message.avatarbending.awakening_barefoot"), true);
                }
            }
        }
        return outcome;
    }

    private static void awaken(ServerPlayer player, BenderState state, BlockPos stone) {
        if (!state.awaken(Element.EARTH)) return;
        state.setTier(MasteryTier.NOVICE);
        BenderCapability.sync(player);
        VIGILS.remove(player.getUUID());
        LAST_POSITION.remove(player.getUUID());
        ServerLevel level = player.serverLevel();
        EarthSounds.play(level, null, stone.getX() + 0.5D, stone.getY() + 1.0D, stone.getZ() + 0.5D,
                EarthSounds.get("earth.world.awakening"), SoundSource.PLAYERS, 1.3F, 1.0F);
        level.playSound(null, stone, SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 0.8F, 0.6F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(stone)),
                player.getX(), player.getY(), player.getZ(), 40, 0.6D, 0.1D, 0.6D, 0.15D);
        player.displayClientMessage(Component.translatable("message.avatarbending.awakened_earth"), false);
    }
}
