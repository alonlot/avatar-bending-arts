package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.SlabShacklesRules;
import com.avatarbending.entity.earth.RockBindingConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Slab Shackles' R modifier - canon <i>slab shackles</i>: "two triangular slabs clap over the
 * arms; only lands on a target already rooted, downed or slowed, per canon" (earth spec #6; Lin and
 * Suyin on Zaheer). Two slabs are torn out of the real ground on either side of the target, rise
 * beside it and clap shut over its arms: the target is pinned
 * ({@link EarthBindings.Kind#SLAB_SHACKLES}: immobile, weakened, mining-fatigued, every attack it
 * makes cancelled). When the shackles let go the slabs settle back into their holes. A free target
 * is refused with an action-bar line and nothing is taken.
 *
 * <p>Animation (spec #6): the same mantis trap clap, done big - both arms sweep low and wide to
 * scoop the slabs out of the ground, then swing in and clap at chest height in a sinking horse
 * stance. Clip {@code slab_shackles_shackles}; the slabs clap on its clap beat
 * ({@link SlabShacklesRules#SLAB_CLAP_TICK}).
 */
public class SlabShacklesSlabShackles extends EarthAbility {
    public static final String SHACKLES_CLIP = "avatarbending:slab_shackles_shackles";
    /** Seconds into the shackles clip where the arms clap shut. */
    public static final float STRIKE_SECONDS = SlabShacklesRules.SLAB_CLAP_TICK / 20f;
    public static final String NEED_ROOTED_KEY = "message.avatarbending.earth.shackles_need_rooted";

    public SlabShacklesSlabShackles() {
        super("slab_shackles_slab_shackles", "slab_shackles", AbilityVariant.MODIFIER, MasteryTier.ADEPT, 14f, 80);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        LivingEntity target = SlabShackles.aim(player, EarthCastContext.range(player, SlabShackles.RANGE));
        if (target == null) {
            fizzle(player, level, player.position());
            return;
        }
        if (!landsOn(target)) {
            if (player.connection != null) player.displayClientMessage(Component.translatable(NEED_ROOTED_KEY), true);
            fallShort(player, level, target);
            return;
        }
        float release = EarthCastContext.release(player);
        int ticks = SlabShacklesRules.bindTicks(SlabShacklesRules.SHACKLE_TICKS, release);
        BlockPos under = SlabShackles.groundBelowFeet(target);
        BlockState rock = under == null ? SlabShackles.groundState(player) : level.getBlockState(under);
        if (rock.isAir()) rock = SlabShackles.groundState(player);

        // The slabs come out of the ground on the target's two sides, across the bender's line of sight.
        List<BlockPos> holes = new ArrayList<>();
        if (under != null) {
            Vec3 toTarget = target.position().subtract(player.position());
            Direction along = Direction.getNearest(toTarget.x, 0, toTarget.z);
            if (along.getAxis().isVertical()) along = player.getDirection();
            Direction side = along.getClockWise();
            try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), 2)) {
                for (Direction d : new Direction[]{side, side.getOpposite()}) {
                    BlockPos p = under.relative(d);
                    if (!s.canBend(p) || !level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) continue;
                    EarthEditSession.Take take = s.take(p, Direction.UP);
                    if (!take.construct()) continue;
                    if (holes.isEmpty()) rock = take.state();
                    if (!take.phantom()) holes.add(p);
                    SlabShacklesVfx.slabTearOut(level, p, take.state());
                }
            }
        }
        EarthBindings.bind(target, EarthBindings.Kind.SLAB_SHACKLES, ticks, player);
        RockBindingConstruct.create(level, EarthEntities.ROCK_BINDING.get(), player, id(), target,
                RockBindingConstruct.Shape.SHACKLES, rock, target.getY(), ticks + 10).returnsTo(holes);
        EarthSoundCues.play(level, target.position(), familyPath(), "windup", 1.0f, 0.9f);
        BlockState slab = rock;
        EarthScheduler.schedule(level, SlabShacklesRules.SLAB_CLAP_TICK, () -> {
            if (!target.isAlive()) return;
            Vec3 chest = target.position().add(0, target.getBbHeight() * 0.62, 0);
            SlabShacklesVfx.slabsClap(level, chest, slab);
            EarthSoundCues.play(level, chest, familyPath(), "impact", 1.0f, 0.8f);
            EarthSoundCues.play(level, chest, familyPath(), "release", 0.8f, 0.7f);
        });
    }

    /** Canon precondition: rooted (any earth binding), downed (lying or crawling) or slowed. */
    static boolean landsOn(LivingEntity target) {
        boolean downed = target.getPose() == Pose.SLEEPING || (target.getPose() == Pose.SWIMMING && !target.isInWater());
        return SlabShacklesRules.shacklesLand(EarthBindings.isBound(target),
                target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), downed);
    }

    /**
     * Canon refusal made visible: the slabs still rise beside the free target and lean in, but stop
     * short, sink back and crumble. Nothing is taken from the ground and nothing is bound.
     */
    private void fallShort(ServerPlayer player, ServerLevel level, LivingEntity target) {
        BlockPos under = SlabShackles.groundBelowFeet(target);
        BlockState rock = under == null ? SlabShackles.groundState(player) : level.getBlockState(under);
        if (rock.isAir()) rock = SlabShackles.groundState(player);
        RockBindingConstruct.create(level, EarthEntities.ROCK_BINDING.get(), player, id(), target,
                RockBindingConstruct.Shape.SHACKLES_FAIL, rock, target.getY(), SlabShacklesRules.SLAB_FAIL_TICKS);
        SlabShacklesVfx.slabsFallShort(level, target.position(), rock);
        EarthSoundCues.play(level, target.position(), familyPath(), "windup", 0.9f, 0.7f);
    }

    private void fizzle(ServerPlayer player, ServerLevel level, Vec3 at) {
        SlabShacklesVfx.fizzle(level, at, SlabShackles.groundState(player));
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
    }
}
