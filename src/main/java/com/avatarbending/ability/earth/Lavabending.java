package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.LavabendingRules;
import com.avatarbending.entity.earth.LavaColumnConstruct;
import com.avatarbending.entity.earth.LavaDiscConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.LavabendingVfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Earth spec ability 14, <b>Lavabending</b> - the canon rare lava bending (Ghazan, Bolin), an
 * earthbending master art gated behind seismic sense and metalbending (ruling L-2). L tap: the
 * <b>lava disc</b> - three chips rise from the ground to the flat palm, melt and spin up
 * ({@link LavabendingRules#DISC_SPINUP_TICKS} ticks), then a sidearm flick at
 * {@link LavabendingRules#DISC_STRIKE_TICKS} ticks (0.9 s) sends a flat spinning disc along the aim
 * ({@link LavaDiscConstruct}). L hold: the <b>lava column</b> - the aimed ground glows while the key
 * is held, and on release a molten column erupts there ({@link LavaColumnConstruct}), taller for a
 * longer hold; it is a construct and never writes blocks. R and shift are the moat and Cool to Stone.
 *
 * <p>Animation (P-3): the disc flick and the column release are two clips on one root (the charged
 * release clip is the column's). Every visual is {@link LavabendingVfx}.
 */
public class Lavabending extends LavabendingAbility {
    public static final String WINDUP_CLIP = "avatarbending:lavabending_windup";
    public static final String CHARGE_LOOP_CLIP = "avatarbending:lavabending_charge_loop";
    public static final String RELEASE_CLIP = "avatarbending:lavabending_release";
    public static final String COLUMN_CLIP = "avatarbending:lavabending_column";

    public static final int STRIKE_TICKS = LavabendingRules.DISC_STRIKE_TICKS;
    public static final float STRIKE_SECONDS = LavabendingRules.seconds(STRIKE_TICKS);
    public static final float COLUMN_STRIKE_SECONDS = LavabendingRules.seconds(LavabendingRules.COLUMN_STRIKE_TICKS);

    public Lavabending() {
        super("lavabending", AbilityVariant.PRIMARY, 22f, 60);
    }

    @Override
    public boolean usesCharge() {
        return true;
    }

    /** The aimed ground glows while the column's hold builds. */
    @Override
    protected void chargingTick(ServerPlayer player, int ticksHeld) {
        if (ticksHeld % 4 != 0 || !unlocked(player)) return;
        BlockPos ground = aimedGround(player, LavabendingRules.COLUMN_REACH);
        if (ground != null) LavabendingVfx.aim(player, player.serverLevel(), ground, ticksHeld);
    }

    @Nullable
    @Override
    protected String worldPrecondition(ServerPlayer player) {
        return earthNearFeet(player) || aimedGround(player, LavabendingRules.COLUMN_REACH) != null ? null : noEarthKey();
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        if (EarthRules.held(ctx.charge())) {
            column(player, level, ctx.charge(), release);
        } else {
            disc(player, level, release);
        }
    }

    // ---------------------------------------------------------------- disc

    private void disc(ServerPlayer player, ServerLevel level, float release) {
        if (!earthNearFeet(player)) {
            fizzle(player, level);
            return;
        }
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.9f, 1.0f);
        // The windup shows for the whole cast up to the flick: chips rise (ticks 0-10), then the molten disc spins up on the palm.
        for (int t = 0; t < STRIKE_TICKS; t++) {
            final int tick = t;
            EarthScheduler.schedule(level, Math.max(1, t), player.getUUID(), () -> {
                if (player.isAlive() && !player.isRemoved()) {
                    LavabendingVfx.windup(player, level, tick, STRIKE_TICKS);
                }
            });
        }
        final float damage = EarthRules.scaled(LavabendingRules.DISC_DAMAGE, release);
        EarthScheduler.schedule(level, STRIKE_TICKS, player.getUUID(), () -> {
            if (!player.isAlive() || player.isRemoved()) return;
            Vec3 aim = player.getLookAngle();
            Vec3 palm = player.position().add(0, 1.1, 0).add(aim.scale(0.8));
            LavaDiscConstruct.fling(level, EarthEntities.LAVA_DISC.get(), player, id(), palm, aim, damage);
            LavabendingVfx.release(level, palm, aim);
            EarthSoundCues.play(level, palm, familyPath(), "release", 1.0f, 1.0f);
        });
    }

    // ---------------------------------------------------------------- column

    private void column(ServerPlayer player, ServerLevel level, float charge, float release) {
        BlockPos ground = aimedGround(player, EarthCastContext.range(player, LavabendingRules.COLUMN_REACH));
        if (ground == null) {
            fizzle(player, level);
            return;
        }
        final Vec3 foot = new Vec3(ground.getX() + 0.5, ground.getY() + 1.0, ground.getZ() + 0.5);
        final double height = LavabendingRules.columnHeight(charge);
        final float damage = EarthRules.scaled(LavabendingRules.COLUMN_DAMAGE, release);
        EarthSoundCues.play(level, foot, familyPath(), "windup", 0.9f, 0.9f);
        // The ground keeps glowing until the strike. Scheduled (not played inside the cast) and the eruption
        // itself comes from the construct, so none of the column's visuals waits on the disc's 18 tick
        // strike delay that the client applies to a spec sent during the cast.
        for (int t = 2; t < LavabendingRules.COLUMN_STRIKE_TICKS; t += 2) {
            final int held = 30 + t;
            EarthScheduler.schedule(level, t, player.getUUID(), () -> {
                if (player.isAlive() && !player.isRemoved()) LavabendingVfx.aim(player, level, ground, held);
            });
        }
        EarthScheduler.schedule(level, LavabendingRules.COLUMN_STRIKE_TICKS, player.getUUID(), () -> {
            if (!player.isAlive() || player.isRemoved()) return;
            LavaColumnConstruct.erupt(level, EarthEntities.LAVA_COLUMN.get(), player, id(), foot, height, damage);
            EarthSoundCues.play(level, foot, familyPath(), "release", 1.0f, 0.8f);
        });
    }

    /** The ground block the look ray meets (a side wall resolves to the ground beside it); null if none. */
    @Nullable
    static BlockPos aimedGround(ServerPlayer player, double reach) {
        BlockHitResult hit = Targeting.raycastBlock(player, reach);
        if (hit.getType() != HitResult.Type.BLOCK) return null;
        if (hit.getDirection() == Direction.UP) return hit.getBlockPos().immutable();
        if (hit.getDirection() == Direction.DOWN) return null;
        return EarthTargets.groundBelow(player.level(), hit.getBlockPos().relative(hit.getDirection()), 4);
    }
}
