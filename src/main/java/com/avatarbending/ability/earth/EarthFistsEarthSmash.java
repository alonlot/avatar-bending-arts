package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthSoundCues;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Earth Fists' R modifier - canon <i>earth smash</i>: "shatter an incoming earthen projectile or
 * break out of a binding". Implements the passive <b>earth is cancelled by earth</b>: another
 * earthbender's constructs in front of you are shattered (deleted, never dropped) and bindings
 * are broken outright - your own, and any on a target in front of you that someone else placed.
 *
 * <p>Animation (Hung Gar): a knee-lift and stomp into horse stance with a short downward/forward
 * chop ({@code earth_fists_smash}); the hand lands at {@link #STRIKE_SECONDS}. The chop always
 * visibly strikes: on its beat the ground in front cracks in a short ripple running away from the
 * bender - each cell bursts into grit and a small chunk of it is kicked up and crumbles back
 * ({@link #pulse}). The ripple is visual only (phantom chunks, no world edit, no damage); what the
 * smash breaks is decided at the cast, by the rules above.
 */
public class EarthFistsEarthSmash extends EarthAbility {
    public static final String SMASH_CLIP = "avatarbending:earth_fists_smash";
    public static final float STRIKE_SECONDS = 0.35f;

    static final double RANGE = 7.0;
    static final double HALF_ANGLE = 50.0;
    static final int STRIKE_TICKS = Math.round(STRIKE_SECONDS * 20f);
    /** Cells of the strike ripple ahead of the feet, and the ticks between them. */
    static final int PULSE_CELLS = 3;
    static final int PULSE_STEP = 2;

    public EarthFistsEarthSmash() {
        super("earth_fists_earth_smash", "earth_fists", AbilityVariant.MODIFIER, MasteryTier.NOVICE, 5f, 20);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        BlockState ground = EarthFists.groundState(player);
        double cos = Math.cos(Math.toRadians(HALF_ANGLE));
        int shattered = 0;
        for (EarthBlockConstruct c : level.getEntitiesOfClass(EarthBlockConstruct.class,
                player.getBoundingBox().inflate(RANGE), c -> !c.ownedBy(player))) {
            Vec3 to = c.position().add(0, c.getBbHeight() / 2.0, 0).subtract(eye);
            double d = to.length();
            if (d > RANGE) continue;
            if (d > 1.0 && to.normalize().dot(look) < cos) continue;
            EarthSoundCues.play(level, c.position(), familyPath(), "impact", 1.0f, 0.9f);
            c.crumble();
            shattered++;
        }
        if (EarthBindings.release(player)) {
            EarthFistsVfx.freed(level, player.position().add(0, 0.8, 0), ground);
        }
        for (LivingEntity t : Targeting.cone(player, RANGE, HALF_ANGLE)) {
            UUID owner = EarthBindings.owner(t);
            if (EarthBindings.isBound(t) && (owner == null || !owner.equals(player.getUUID()))) {
                EarthBindings.release(t);
                EarthFistsVfx.freed(level, t.position().add(0, t.getBbHeight() / 2.0, 0), ground);
            }
        }
        EarthFistsVfx.smash(level, player.position(), eye.add(look.scale(1.5)), ground);
        EarthSoundCues.play(level, player.position(), familyPath(), "release", 1.0f, shattered > 0 ? 0.75f : 0.85f);
        pulse(level, player);
        // The engine's no-VFX fallback after a cast names the FAMILY ROOT (the held key), which would
        // play Earth Fists' punch for R. Earth smash starts its own chop clip under its own id and
        // marks the cast's animation as started, so that fallback stays silent.
        AnimationSync.broadcastPhase(player, id(), AnimationPhase.RELEASE);
        AnimationSync.noteVfxEmitted(player);
    }

    /** Earth under {@code at} (or one cell to either side) that an earthbender could move; null if none. */
    private static BlockPos bendableGroundNear(ServerLevel level, Vec3 at, double feetY, Vec3 dir) {
        Vec3 side = new Vec3(-dir.z, 0, dir.x);
        for (double s : new double[]{0.0, -1.0, 1.0}) {
            BlockPos g = EarthTargets.groundBelow(level, BlockPos.containing(at.x + side.x * s, feetY + 0.5, at.z + side.z * s), 3);
            if (g != null && EarthTargets.bendableAt(level, g)) return g;
        }
        return null;
    }

    /** The chop's ripple through the ground in front: cell after cell bursts, a chunk hops up and crumbles. */
    private void pulse(ServerLevel level, ServerPlayer player) {
        Vec3 dir = EarthTargets.horizontalLook(player);
        Vec3 feet = player.position();
        for (int i = 1; i <= PULSE_CELLS; i++) {
            Vec3 at = feet.add(dir.scale(0.6 + 1.1 * i));
            int step = i;
            EarthScheduler.schedule(level, STRIKE_TICKS + PULSE_STEP * (i - 1), () -> {
                if (player.isRemoved()) return;
                BlockPos g = bendableGroundNear(level, at, feet.y, dir);
                if (g == null) return;
                BlockState state = level.getBlockState(g);
                Vec3 surface = new Vec3(g.getX() + 0.5, g.getY() + 1.0, g.getZ() + 0.5);
                EarthFistsVfx.groundStrike(level, surface, state);
                EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                                surface.subtract(0, 0.2, 0), state, id(), 40)
                        .phantom()
                        .scaled(0.62f - 0.08f * step)
                        .rise(4, 0.0, Direction.UP, 0.9 - 0.15 * step);
                EarthSoundCues.play(level, surface, familyPath(), "impact", 0.8f, 0.8f + 0.1f * step);
            });
        }
    }
}
