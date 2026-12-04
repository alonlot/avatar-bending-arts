package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.MudSurge;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStates;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Mire's shift variant - canon <i>mudbending</i>: a block of soil or sand is churned out of the
 * ground into a wet bolus of mud (the block really leaves the ground), scooped up to chest height in
 * front of the bender (a HELD construct) and thrown with a two-handed push at the creature they
 * look at (else their aim). Whoever it hits is blinded and slowed (the construct's
 * {@code MUD_BLIND} impact); the bolus always bursts into a wet splat and never becomes a block.
 * Source: the aimed soil block, else the soil one or two blocks ahead of the feet (it works when
 * the bender looks level at a target, LB-2).
 *
 * <p>On a Jing-full release the shift becomes the <i>mud surge</i> ({@link MireMudSurge}): the plug of mud shoved
 * forward, and a mesa under a bender standing in the pool.
 *
 * <p>Animation ({@code mire_mudbending}): the Mire churn gathered into both palms low, a scooping
 * lift, then a two-handed push at {@link #STRIKE_SECONDS} - the bolus leaves on that beat.
 */
public class MireMudbending extends EarthAbility {
    public static final String CLIP = "avatarbending:mire_mudbending";
    /** Ticks the bolus is lifted before the push meets it: the clip's push beat. */
    static final int LIFT_TICKS = 12;
    public static final float STRIKE_SECONDS = LIFT_TICKS / 20f;
    static final double SOURCE_REACH = 5.0;
    static final double SPEED = 1.3;
    static final float DAMAGE = 1f;
    static final int LIFE = 80;

    public MireMudbending() {
        super("mire_mudbending", "mire", AbilityVariant.SHIFT, MasteryTier.ADEPT, 8f, 30);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        // Jing-full release (this shift variant has no held charge): the mud surge; no mud to push: the tap below
        if (MudSurge.isSurge(EarthCastContext.release(player)) && MireMudSurge.cast(id(), familyPath(), player, level)) return;
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), 1)) {
            EarthTargets.Source src = mireSource(player, s, EarthCastContext.range(player, SOURCE_REACH));
            if (src == null) {
                fizzle(player, level);
                return;
            }
            var was = level.getBlockState(src.pos());
            EarthEditSession.Take take = s.take(src.pos(), src.face());
            if (!take.construct()) {
                fizzle(player, level);
                return;
            }
            MireVfx.gatherBolus(level, src.pos(), src.face(), was);
            EarthSoundCues.play(level, Vec3.atCenterOf(src.pos()), familyPath(), "windup", 0.9f, 1.1f);
            Vec3 from = Vec3.atBottomCenterOf(src.pos());
            EarthBlockConstruct bolus = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                            from, Mire.quicksandFor(was), id(), LIFE)
                    .damage(DAMAGE * EarthCastContext.release(player), 0).reaction(com.avatarbending.core.combat.HitReaction.FLINCH)
                    .mud().phantom()
                    .hold(from, 0.5f);
            List<LivingEntity> seen = Targeting.cone(player, EarthCastContext.range(player, Mire.RANGE), Mire.CONE_DEGREES);
            LivingEntity target = seen.isEmpty() ? null : seen.get(0);
            scoop(level, player, bolus, from, target, 1);
            follow(level, bolus, 1, bolus.position());
        }
    }

    /**
     * The two-handed scoop: the bolus is carried from the ground up to chest height in front of the
     * bender (growing as the churned mud gathers) over {@link #LIFT_TICKS}, then pushed away on the
     * clip's beat at the creature the bender looked at (else their aim).
     */
    private void scoop(ServerLevel level, ServerPlayer player, EarthBlockConstruct bolus, Vec3 from,
                       LivingEntity target, int tick) {
        EarthScheduler.schedule(level, 1, () -> {
            if (bolus.isRemoved()) return;
            if (tick >= LIFT_TICKS) {
                bolus.launchAfter(1, SPEED, LIFE).aimAt(target);
                EarthSoundCues.play(level, bolus.position(), familyPath(), "release", 1.0f, 1.15f);
                return;
            }
            double t = tick / (double) LIFT_TICKS;
            double e = 1.0 - (1.0 - t) * (1.0 - t);
            Vec3 chest = player.position().add(EarthTargets.horizontalLook(player).scale(1.3)).add(0, 0.7, 0);
            bolus.hold(from.lerp(chest, e), (float) (0.5 + 0.3 * e));
            scoop(level, player, bolus, from, target, tick + 1);
        });
    }

    /** Every tick while the bolus lives: it drips; when it is gone: the wet splat where it burst. */
    private void follow(ServerLevel level, EarthBlockConstruct bolus, int tick, Vec3 last) {
        EarthScheduler.schedule(level, 1, () -> {
            if (bolus.isRemoved()) {
                MireVfx.splat(level, last.add(0, 0.5, 0));
                EarthSoundCues.play(level, last, familyPath(), "impact", 0.8f, 1.2f);
                return;
            }
            Vec3 centre = bolus.position().add(0, 0.5, 0);
            if (tick > 2) MireVfx.bolusDrip(level, centre, tick);
            if (tick < LIFE + 5) follow(level, bolus, tick + 1, bolus.position());
        });
    }

    /**
     * A block that can be churned to mud: the aimed soil or sand (with the face hit), else the
     * soil one or two blocks ahead of the feet, coming out of its top face.
     */
    @Nullable
    static EarthTargets.Source mireSource(ServerPlayer p, EarthEditSession s, double reach) {
        Level level = p.level();
        BlockHitResult hit = Targeting.raycastBlock(p, reach);
        if (hit.getType() == HitResult.Type.BLOCK && s.canBend(hit.getBlockPos())
                && EarthStates.mireable(level.getBlockState(hit.getBlockPos()))) {
            return new EarthTargets.Source(hit.getBlockPos().immutable(), hit.getDirection());
        }
        Direction facing = p.getDirection();
        BlockPos under = BlockPos.containing(p.getX(), p.getY() - 0.2, p.getZ());
        for (int i = 1; i <= 2; i++) {
            BlockPos c = under.relative(facing, i);
            if (s.canBend(c) && EarthStates.mireable(level.getBlockState(c)) && level.getBlockState(c.above()).isAir()) {
                return new EarthTargets.Source(c.immutable(), Direction.UP);
            }
        }
        return null;
    }

    private void fizzle(ServerPlayer player, ServerLevel level) {
        MireVfx.fizzle(level, player.position(), EarthFists.groundState(player));
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
    }
}
