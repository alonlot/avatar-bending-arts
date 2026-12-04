package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.HeldMassReturnRules;
import com.avatarbending.core.water.SourceDrawRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Fight feel (spec 2.2): the held mass flows from move to move. {@link #take} lifts the held mass
 * out of the bender's hand for a whip or a bullet; {@link #coilBack} draws what is left of it back
 * from the strike point to the hands as one ribbon with a bright edge over
 * {@link HeldMassReturnRules#COIL_TICKS} ticks and then forms it as the held mass again.
 * {@link #afterProjectile} waits for a thrown bullet to end, then coils from where it ended.
 * The numbers are {@link HeldMassReturnRules}. Server thread only.
 */
public final class WaterMassReturn {
    /** What was taken from the hand: enough to form the mass again. */
    public record Taken(float size, int volume, int tint, boolean ice, List<BlockPos> origins) {}

    private WaterMassReturn() {}

    /** Lifts {@code held} out of the hand (it is discarded) and remembers what it was. */
    public static Taken take(WaterMassConstruct held) {
        Taken t = new Taken(held.size(), held.volume(), held.tint(), held.phase() == WaterPhase.ICE, held.origins());
        held.discard();
        return t;
    }

    /**
     * Coils {@code taken} back from {@code from} to the bender's hands, if the rules say it returns
     * ({@code spent}: a big move used it up). Does nothing for frozen or spent water.
     */
    public static void coilBack(AbilityContext ctx, ServerPlayer player, Vec3 from, Taken taken, boolean spent,
                                ResourceLocation abilityId) {
        if (taken == null || !HeldMassReturnRules.returns(taken.ice(), spent, taken.size())) return;
        step(ctx, player, from, taken, abilityId, 1);
    }

    private static void step(AbilityContext ctx, ServerPlayer player, Vec3 from, Taken taken, ResourceLocation id, int k) {
        ServerLevel level = player.serverLevel();
        StrikeTimer.schedule(level, 1, () -> {
            if (!player.isAlive() || player.isRemoved() || player.serverLevel() != level) return;
            if (k >= HeldMassReturnRules.COIL_TICKS) {
                form(level, player, taken, id);
                return;
            }
            Vec3 hands = WaterWhip.leadPalm(player);
            double head = HeldMassReturnRules.coilHead(k, HeldMassReturnRules.COIL_TICKS);
            double tail = HeldMassReturnRules.coilTail(k, HeldMassReturnRules.COIL_TICKS);
            if (head - tail > 0.02) {
                double[] pts = SourceDrawRules.path(arr(from), arr(hands), tail, head, 8);
                List<Vec3> line = new ArrayList<>(8);
                List<Vec3> edge = new ArrayList<>(8);
                for (int i = 0; i < 8; i++) {
                    Vec3 p = new Vec3(pts[i * 3], pts[i * 3 + 1], pts[i * 3 + 2]);
                    line.add(p);
                    edge.add(p.add(0, 0.05, 0));
                }
                float w = 0.14f + 0.1f * Math.min(2f, taken.size());
                ctx.vfx().play(VfxSpec.builder()
                        .ribbon(WaterLook.ribbon(line, w, 3, WaterPhase.LIQUID, 1.3f))
                        .ribbon(WaterLook.ribbon(edge, w * 0.3f, 3, WaterPhase.ICE, 2.2f))
                        .build());
            }
            step(ctx, player, from, taken, id, k + 1);
        });
    }

    /** The water gathers at the lead hand as the held mass again (unless the bender already holds one). */
    private static void form(ServerLevel level, ServerPlayer player, Taken taken, ResourceLocation id) {
        if (WaterConstructs.heldMass(player) != null) return;
        float size = HeldMassReturnRules.returnSize(taken.size());
        if (size <= 0f) return;
        WaterMassConstruct mass = WaterConstruct.spawnFor(level, WaterEntities.WATER_MASS.get(), player, id,
                WaterMassConstruct.hoverPosition(player, player.position(), player.getYRot(), 0, size),
                WaterMassConstruct.LIFE_TICKS, WaterPhase.LIQUID, size);
        mass.setVolume(HeldMassReturnRules.returnVolume(taken.volume(), taken.size()));
        mass.setSize(size);
        if (taken.tint() >= 0) mass.setTint(taken.tint());
        for (BlockPos p : taken.origins()) mass.addOrigin(p);
    }

    /**
     * Waits for a thrown bullet to end (it hits, or flies out), then coils from the last place it was.
     * Gives up waiting after {@link HeldMassReturnRules#MAX_WAIT_TICKS}.
     */
    public static void afterProjectile(AbilityContext ctx, ServerPlayer player, WaterProjectileConstruct bullet,
                                       Taken taken, boolean spent, ResourceLocation abilityId) {
        if (taken == null || !HeldMassReturnRules.returns(taken.ice(), spent, taken.size())) return;
        wait(ctx, player, bullet, bullet.position(), taken, abilityId, 0);
    }

    private static void wait(AbilityContext ctx, ServerPlayer player, WaterProjectileConstruct bullet, Vec3 last,
                             Taken taken, ResourceLocation id, int waited) {
        ServerLevel level = player.serverLevel();
        StrikeTimer.schedule(level, 1, () -> {
            if (!player.isAlive() || player.isRemoved()) return;
            if (bullet.isRemoved() || waited >= HeldMassReturnRules.MAX_WAIT_TICKS) {
                coilBack(ctx, player, last, taken, false, id);
            } else {
                wait(ctx, player, bullet, bullet.position(), taken, id, waited + 1);
            }
        });
    }

    private static double[] arr(Vec3 v) { return new double[] {v.x, v.y, v.z}; }
}
