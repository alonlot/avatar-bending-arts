package com.avatarbending.block.earth;

import com.avatarbending.ability.earth.SlabShackles;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthGlyphs;
import com.avatarbending.world.earth.EarthParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * An armed trap glyph (earth spec #4 <i>earth etching</i>: "used for claim sigils and for arming a
 * trap glyph"): a carved stone that catches anyone but its maker in Slab Shackles' rock cuffs
 * ({@link SlabShackles#cuff}) when they step on it. Sneaking past avoids it (vanilla skips
 * {@code stepOn} for a careful step). The glyph stays armed; breaking or replacing it disarms it.
 * No block entity (owners live in {@link EarthGlyphs}), no loot.
 */
public class EarthGlyphBlock extends Block {
    public static final int CUFF_TICKS = 80;
    public static final String ABILITY_ID = "avatarbending:earth_gauntlet_earth_etching";

    public EarthGlyphBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (level instanceof ServerLevel server && entity instanceof LivingEntity living) {
            trigger(server, pos, living);
        }
        super.stepOn(level, pos, state, entity);
    }

    /** Cuffs {@code living} if the glyph is armed by someone else and it is not already bound. */
    public static boolean trigger(ServerLevel level, BlockPos pos, LivingEntity living) {
        UUID owner = EarthGlyphs.get(level).owner(pos);
        if (owner == null || owner.equals(living.getUUID()) || EarthBindings.isBound(living)) return false;
        if (living instanceof ServerPlayer p && p.isSpectator()) return false;
        ServerPlayer ownerPlayer = level.getServer().getPlayerList().getPlayer(owner);
        if (!SlabShackles.cuff(level, ownerPlayer, living, CUFF_TICKS, ABILITY_ID)) return false;
        // The glyph flares: grit thrown off the carved face.
        EarthParticles.chips(level, Vec3.atCenterOf(pos).add(0, 0.55, 0), level.getBlockState(pos), 14, 0.3);
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server) {
            EarthGlyphs.get(server).disarm(pos);
        }
        super.onRemove(state, level, pos, newState, moving);
    }
}
