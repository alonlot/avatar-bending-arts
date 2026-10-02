package com.avatarbending.core.fire;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Fire spec passive "fan the flame" - Zuko's candles, Roku vs. Zhao: nearby fires visibly
 * intensify. Implemented as a real mechanic rather than a visual only: every
 * {@link FanTheFlameRules#PERIOD_TICKS} ticks, a firebender standing near existing fire spreads
 * it one block further than it would on its own, bounded by a small per-pulse block budget
 * ({@link FanTheFlameRules#MAX_SPREAD_PER_PULSE}) so an idle player near a bonfire cannot
 * silently torch a forest. Extinguishing on demand is Flame Knives/Fire Breathing's job (direct
 * player intent); this passive only ever adds fire, never removes it.
 *
 * <p>Every new fire goes through {@link FireWorldEdit#ignite} (vetoable place event with the
 * bender as actor, no block entities touched, nothing dropped). The edit face is the direction
 * from the burning block to the new fire (the new fire sits against the fire it spreads from),
 * per the hit-face rule (R-D).
 *
 * <p>Vanilla fire manners (Plan 1D final review): the passive does nothing while the
 * {@code doFireTick} game rule is off; it never lights a cell whose floor is an infiniburn block
 * (netherrack and friends - that fire would never burn out); and it never lights a cell a living
 * creature stands in, so it cannot ignite the bender's own cell. The decisions are in
 * {@link FanTheFlameRules#mayScan} / {@link FanTheFlameRules#mayLight}.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class FanTheFlameHandler {
    private FanTheFlameHandler() {}

    @SubscribeEvent
    public static void pulse(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (!FanTheFlameRules.isPulseTick(player.tickCount)) return;

        BenderData.of(player).ifPresent(data -> {
            if (data.state().getElement() != Element.FIRE) return;
            spread(player.serverLevel(), player);
        });
    }

    private static void spread(ServerLevel level, ServerPlayer player) {
        if (!FanTheFlameRules.mayScan(level.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK))) return;
        int radius = FanTheFlameRules.RADIUS;
        BlockEditBudget budget = new BlockEditBudget(FanTheFlameRules.MAX_SPREAD_PER_PULSE);
        BlockPos center = player.blockPosition();

        for (BlockPos pos : BlockPos.betweenClosed(
                center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            if (budget.exhausted()) return;
            if (!level.hasChunkAt(pos) || !level.getBlockState(pos).is(BlockTags.FIRE)) continue;
            for (Direction dir : Direction.values()) {
                if (budget.exhausted()) return;
                BlockPos target = pos.relative(dir);
                if (!level.getBlockState(target).isAir()) continue; // cheap exit before the entity query
                boolean infiniburnFloor = level.getBlockState(target.below()).is(level.dimensionType().infiniburn());
                boolean occupied = !level.getEntitiesOfClass(LivingEntity.class, new AABB(target),
                        e -> e.isAlive() && !e.isSpectator()).isEmpty();
                if (!FanTheFlameRules.mayLight(infiniburnFloor, occupied)) continue;
                FireWorldEdit.ignite(level, player, target, dir, budget);
            }
        }
    }
}
