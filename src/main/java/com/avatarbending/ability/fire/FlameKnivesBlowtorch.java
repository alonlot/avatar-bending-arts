package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.server.DelayedCasts;
import com.avatarbending.core.sound.Beat;
import com.avatarbending.sound.FireCues;
import com.avatarbending.sound.LoopingSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Canon: "heat metal" / "finger flame jet" - the blowtorch beam that melts metal (Korra cutting
 * Tenzin's chains). Fire spec, ability 4, R variant of {@link FlameKnives} (MODIFIER).
 *
 * <p>The beam is a straight line of sight from the eye, range {@link FlameKnivesMath#BEAM_RANGE}.
 * It does NOT pass through walls: it clips block by block ({@link FlameKnivesMath.BeamMarch}); a
 * thin metal fixture it meets (iron bars, iron door or trapdoor, chain, lantern - see
 * {@link FireWorldEdit#isMeltableMetal}) is cut through {@link FireWorldEdit#meltMetal} (vetoable,
 * no drops, never a block entity, at most {@link FlameKnivesMath#BEAM_MAX_CUTS} per cast) and the
 * beam continues; any other block, or a fixture a claim mod refuses to let go, ends the beam. The
 * hit block IS the block to edit ({@code hit.getBlockPos()}) and the real hit face is passed on
 * (rulings R-D / R-FWE): no position is derived from the hit location.
 *
 * <p>Deviation (labelled): the beam does no damage - the spec describes it only as a beam "that
 * melts metal".
 */
public class FlameKnivesBlowtorch implements ServerAbility {
    public static final String ID = "avatarbending:flame_knives_blowtorch";
    /** How long the beam is on screen (FlameKnivesVfx.TORCH_LIFE_TICKS), so how long its hiss loops. */
    private static final int HISS_TICKS = FlameKnivesVfx.TORCH_LIFE_TICKS;

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 7f; }
    @Override public int cooldownTicks() { return FireTimings.cooldown(id()); }
    @Override public String family() { return FlameKnives.ID; }
    @Override public AbilityVariant variant() { return AbilityVariant.MODIFIER; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        BlockEditBudget budget = new BlockEditBudget(FlameKnivesMath.BEAM_MAX_CUTS);

        FlameKnivesMath.BeamMarch march =
                new FlameKnivesMath.BeamMarch(FlameKnivesMath.BEAM_RANGE, FlameKnivesMath.BEAM_MAX_CUTS);
        Vec3 beamEnd = eye.add(look.scale(march.range()));
        List<Vec3> cuts = new ArrayList<>();
        BlockHitResult stopHit = null;
        while (march.active()) {
            Vec3 from = eye.add(look.scale(march.start()));
            BlockHitResult hit = level.clip(new ClipContext(from, beamEnd,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (hit.getType() == HitResult.Type.MISS) {
                march.finish();
                break;
            }
            double distance = eye.distanceTo(hit.getLocation());
            BlockPos pos = hit.getBlockPos();
            if (FireWorldEdit.meltMetal(level, player, pos, hit.getDirection(), budget)) {
                cuts.add(Vec3.atCenterOf(pos));
                march.passThrough(distance);
            } else {
                march.stopAt(distance);
                stopHit = hit;
            }
        }

        VfxRamp ramp = FlameKnives.rampFor(ctx);
        Vec3 hand = eye.add(look.scale(0.9)).add(0, -0.3, 0);
        Vec3 end = eye.add(look.scale(march.length()));
        // The block the beam stopped on, when it is close enough to be worked by the torch: it glows there.
        Vec3 worked = null, normal = null;
        if (stopHit != null && eye.distanceTo(stopHit.getLocation()) <= FlameKnivesVfx.WORK_RANGE + 0.9) {
            worked = stopHit.getLocation();
            normal = Vec3.atLowerCornerOf(stopHit.getDirection().getNormal());
        }
        ctx.vfx().play(FlameKnivesVfx.blowtorch(hand, end, cuts, worked, normal, ramp));
        // The torch flickers while it burns: tongues and sparks again every few ticks (visual only).
        final Vec3 fWorked = worked, fNormal = normal;
        final Vec3 aim = end.subtract(hand);
        for (int delay = 4; delay <= DelayedCasts.MAX_DELAY_TICKS; delay += 4) {
            DelayedCasts.schedule(level.getServer(), delay, player,
                    () -> ctx.vfx().playFollowUp(FlameKnivesVfx.blowtorchPulse(hand, aim, fWorked, fNormal, ramp)));
        }

        FireCues.play(level, player, "flame_knives_blowtorch.cast");
        // The torch hisses for as long as its beam is drawn (a one-tick hitscan whose effect lasts HISS_TICKS).
        LoopingSounds.startBeat(player, "blowtorch", ctx.abilityId().toString(), Beat.LOOP, HISS_TICKS);
        if (!cuts.isEmpty()) {
            FireCues.play(level, BlockPos.containing(cuts.get(0)), "flame_knives_blowtorch.impact", SoundSource.BLOCKS);
        }
    }
}
