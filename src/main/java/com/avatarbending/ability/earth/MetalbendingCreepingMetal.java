package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.MetalRipple;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthDamage;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthWorldEdit;
import com.avatarbending.world.earth.Metal;
import com.avatarbending.world.earth.MetalbendingVfx;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Metalbending's R modifier - canon <i>creeping metal</i>: squeeze a metal surface so a ripple of
 * warped metal races along it to the target, snapping around their feet. The ripple follows an
 * unbroken metal path (no path, no ripple); it is dust, glints, rising lumps and sound, not a
 * world edit (ruling P-24: Minecraft blocks cannot warp).
 *
 * <p>Animation (P-3): {@code metalbending_creeping_metal} - the squeeze first (both hands close
 * slowly on nothing, forearms tensing, the metal underfoot shivering), then both palms pressed down
 * and pushed along the floor at {@link #STRIKE_SECONDS}, where the ripple starts to run.
 */
public class MetalbendingCreepingMetal extends EarthAbility {
    public static final String CLIP = "avatarbending:metalbending_creeping_metal";
    /** The squeeze before the ripple runs, ticks (the clip's push beat). */
    public static final int SQUEEZE_TICKS = 14;
    public static final float STRIKE_SECONDS = SQUEEZE_TICKS / 20f;
    static final double RANGE = 16.0;
    static final double CONE_DEGREES = 12.0;
    static final float DAMAGE = 6f;
    static final int CUFF_TICKS = 40;
    /** The whole race lasts at most this many ticks, however long the path. */
    static final int MAX_RACE_TICKS = 30;

    public MetalbendingCreepingMetal() {
        super("metalbending_creeping_metal", "metalbending", AbilityVariant.MODIFIER, MasteryTier.MASTER, 14f, 60);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        LivingEntity target = target(player);
        if (target == null) return;
        BlockPos start = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
        if (!Metal.isRippleMetal(level, start)) {
            try (EarthEditSession s = EarthWorldEdit.beginMetal(level, player, id(), 0)) {
                start = Metal.aimed(player, s, 6.0);
            }
        }
        if (start == null) {
            tell(player);
            return;
        }
        BlockPos goal = target.blockPosition();
        List<int[]> path = MetalRipple.path(new int[]{start.getX(), start.getY(), start.getZ()},
                new int[]{goal.getX(), goal.getY(), goal.getZ()},
                (x, y, z) -> Metal.isRippleMetal(level, new BlockPos(x, y, z)), MetalRipple.MAX_NODES);
        if (path.isEmpty()) {
            tell(player);
            return;
        }
        final BlockPos origin = start;
        final int perTick = Math.max(1, (int) Math.ceil(path.size() / (double) MAX_RACE_TICKS));
        EarthSoundCues.hero(level, player.position(), "metal_groan_ping", 0.8f, 0.8f);
        // The squeeze: glints onto the closing hands and a shiver of the metal where the ripple starts.
        MetalbendingVfx.squeeze(player, 0, 0f);
        for (int t = 1; t < SQUEEZE_TICKS; t++) {
            final int tick = t;
            EarthScheduler.schedule(level, t, () -> {
                if (!player.isAlive()) return;
                MetalbendingVfx.squeeze(player, tick, tick / (float) SQUEEZE_TICKS);
                if (tick % 3 == 0) MetalbendingVfx.shudder(player, level, origin, level.getBlockState(origin), tick);
            });
        }
        // The ripple runs: one step of cells per tick from the push, a bright thread over each stretch.
        float damage = EarthRules.scaled(DAMAGE, release);
        for (int i = 0; i < path.size(); i++) {
            final int index = i;
            BlockPos cell = new BlockPos(path.get(i)[0], path.get(i)[1], path.get(i)[2]);
            EarthScheduler.schedule(level, SQUEEZE_TICKS + i / perTick, () -> {
                MetalbendingVfx.rippleCell(player, level, cell, index);
                if (index % 6 == 0) {
                    List<Vec3> thread = new ArrayList<>();
                    for (int k = index; k < Math.min(path.size(), index + 7); k++) {
                        thread.add(Vec3.atCenterOf(new BlockPos(path.get(k)[0], path.get(k)[1], path.get(k)[2])).add(0, 0.6, 0));
                    }
                    MetalbendingVfx.rippleThread(player, thread);
                }
            });
        }
        int[] last = path.get(path.size() - 1);
        BlockPos end = new BlockPos(last[0], last[1], last[2]);
        EarthScheduler.schedule(level, SQUEEZE_TICKS + (path.size() - 1) / perTick + 1, () -> {
            BlockPos now = target.blockPosition();
            if (!target.isAlive() || !MetalRipple.arrived(new int[]{end.getX(), end.getY(), end.getZ()},
                    new int[]{now.getX(), now.getY(), now.getZ()})) return;
            target.hurt(EarthDamage.source(player), damage);
            EarthBindings.bind(target, EarthBindings.Kind.ROCK_CUFFS, CUFF_TICKS, player);
            MetalbendingVfx.snap(player, level, target.position(), level.getBlockState(end));
            EarthSoundCues.play(level, target.position(), familyPath(), "impact", 0.9f, 0.9f);
        });
    }

    /** The creature in the bender's sights (the look ray, then a narrow cone), or null. */
    static LivingEntity target(ServerPlayer player) {
        LivingEntity hit = Targeting.raycastEntity(player, RANGE);
        if (hit != null) return hit;
        List<LivingEntity> cone = Targeting.cone(player, RANGE, CONE_DEGREES);
        return cone.isEmpty() ? null : cone.get(0);
    }

    private static void tell(ServerPlayer player) {
        if (player.connection != null) {
            player.displayClientMessage(Component.translatable("message.avatarbending.earth.no_metal_path"), true);
        }
    }
}
