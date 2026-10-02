package com.avatarbending.gametest;

import com.avatarbending.entity.fire.FireProjectileConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.EventPriority;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Helpers for GameTests of travelling projectiles (Plan 1D T1+FFP): a projectile does not act in
 * the tick it is cast, so tests watch for its arrival over the following ticks.
 */
public final class ProjectileGameTestSupport {

    private ProjectileGameTestSupport() {}

    /**
     * Records the test tick, and the damage, at which a target FIRST loses health. Register it
     * BEFORE casting with {@link #watch}; read {@link #tick} (-1 until the hit) from a
     * {@code succeedWhen} body. Compares health only, so it sees the first hit's damage before any
     * burning adds more.
     */
    public static final class Arrival {
        private final LivingEntity target;
        private final float startHealth;
        /** Test tick of the first health loss, or -1 while the target is untouched. */
        public long tick = -1;
        /** Health lost at that first tick. */
        public float damage;

        private Arrival(LivingEntity target) {
            this.target = target;
            this.startHealth = target.getHealth();
        }

        private void sample(long now) {
            if (tick < 0 && target.getHealth() < startHealth) {
                tick = now;
                damage = startHealth - target.getHealth();
            }
        }
    }

    /** Samples {@code target}'s health on every tick of the test; see {@link Arrival}. */
    public static Arrival watch(GameTestHelper helper, LivingEntity target) {
        Arrival arrival = new Arrival(target);
        helper.onEachTick(() -> arrival.sample(helper.getTick()));
        return arrival;
    }

    /**
     * Every damage source aimed at one entity, recorded from Forge's {@code LivingAttackEvent},
     * which {@code LivingEntity.hurt} posts BEFORE its immunity checks - so it also sees hits on
     * a fire-immune mob that deal no damage. Global bus listener: {@link #close()} it in a
     * {@code finally}.
     */
    public static final class AttackLog implements AutoCloseable {
        public final List<DamageSource> sources = new ArrayList<>();
        private final Consumer<LivingAttackEvent> listener;

        private AttackLog(LivingEntity target, boolean cancel) {
            listener = e -> {
                if (e.getEntity() != target) return;
                sources.add(e.getSource());
                // What a claim / PvP-protection mod does: veto the attack before vanilla resolves it.
                if (cancel) e.setCanceled(true);
            };
            MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingAttackEvent.class, listener);
        }

        @Override
        public void close() {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
    }

    public static AttackLog logAttacksOn(LivingEntity target) {
        return new AttackLog(target, false);
    }

    /** Like {@link #logAttacksOn}, but also CANCELS every attack on {@code target}, so its
     *  {@code hurt} returns false - the way a claim or PvP-protection mod refuses a hit. */
    public static AttackLog blockAttacksOn(LivingEntity target) {
        return new AttackLog(target, true);
    }

    /**
     * The live fire projectiles launched by {@code caster}. Filtered by owner because GameTests of
     * one batch run in the same level at the same time: only this test's caster has this UUID.
     */
    public static List<FireProjectileConstruct> projectilesOf(GameTestHelper helper, ServerPlayer caster) {
        AABB wide = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(64.0);
        return helper.getLevel().getEntitiesOfClass(FireProjectileConstruct.class, wide,
                p -> caster.getUUID().equals(p.ownerId()));
    }

    /** True if any fire block exists inside the empty template's volume (16 x 6 x 12). */
    public static boolean anyFireInTestArea(GameTestHelper helper) {
        for (int x = 0; x < AbilityGameTestSupport.WIDTH; x++) {
            for (int y = 0; y < 6; y++) {
                for (int z = 0; z < AbilityGameTestSupport.DEPTH; z++) {
                    if (helper.getBlockState(new BlockPos(x, y, z)).is(Blocks.FIRE)) return true;
                }
            }
        }
        return false;
    }
}
