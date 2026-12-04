package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.CompactBallShape;
import com.avatarbending.core.earth.EarthRules;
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
import com.avatarbending.network.ServerVfxEmitter;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Sand Spout's R modifier - sand <b>compaction</b>. Looking down (pitch over {@link #FOOTING_PITCH}):
 * the 3x3 of sand underfoot packs into sandstone - firm footing. Otherwise a block of sand (the
 * aimed one, else the sand one or two blocks ahead of the feet: LB-2) is pulled out of the
 * ground, carried up to chest height while it is squeezed (drawn shrinking, loose sand spiralling
 * in: a HELD construct), cracks into hard sandstone on the clip's push beat and is thrown at the
 * creature the bender looks at (else their aim). Sand only (sand to sandstone, red sand to red
 * sandstone, {@code EarthConversions.compress}); the stone lands and stays as a real block.
 *
 * <p>Animation ({@code sand_spout_compaction}): the sandbending spiral closing in, both hands
 * squeezing together at the chest, then a straight two-handed push at {@link #STRIKE_SECONDS}.
 */
public class SandSpoutCompaction extends EarthAbility {
    public static final String CLIP = "avatarbending:sand_spout_compaction";
    /** Ticks the sand is squeezed while it rises before the push sends it: the clip's push beat. */
    static final int LIFT_TICKS = 11;
    public static final float STRIKE_SECONDS = LIFT_TICKS / 20f;
    static final double RANGE = 8.0;
    static final float DAMAGE = 6f;
    static final double SPEED = 1.8;
    static final float SQUEEZE_FROM = 1.4f;
    static final float SQUEEZED = 0.5f;
    static final float FOOTING_PITCH = 60f;

    public SandSpoutCompaction() {
        super("sand_spout_compaction", "sand_spout", AbilityVariant.MODIFIER, MasteryTier.ADEPT, 10f, 40);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        if (player.getXRot() > FOOTING_PITCH) {
            footing(player, level);
            return;
        }
        float release = EarthCastContext.release(player);
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), 1)) {
            EarthTargets.Source src = sandSource(player, s, EarthCastContext.range(player, RANGE));
            if (src == null) {
                fizzle(player, level);
                return;
            }
            EarthEditSession.Take take = s.take(src.pos(), src.face());
            if (!take.construct()) {
                fizzle(player, level);
                return;
            }
            BlockState stone = EarthStates.compressed(take.state());
            SandSpoutVfx.pulled(level, src.pos(), src.face(), take.state());
            EarthSoundCues.play(level, Vec3.atCenterOf(src.pos()), familyPath(), "windup", 0.9f, 1.2f);
            Vec3 from = Vec3.atBottomCenterOf(src.pos());
            EarthBlockConstruct rock = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                            from, take.state(), id(), 100)
                    .damage(EarthRules.scaled(DAMAGE, release), 0).reaction(com.avatarbending.core.combat.HitReaction.SKID)
                    .hold(from, SQUEEZE_FROM);
            if (take.phantom()) rock.phantom();
            List<LivingEntity> seen = Targeting.cone(player, EarthCastContext.range(player, SandSpout.RANGE), Mire.CONE_DEGREES);
            squeezeWhileRising(level, player, rock, from, take.state(), stone, seen.isEmpty() ? null : seen.get(0), 0);
        }
        EarthSoundCues.hero(level, player.position(), "sand_hiss", 0.8f, 1.3f);
    }

    /**
     * The squeeze: the loose sand is carried up to chest height in front of the bender while it
     * shrinks (drawn from {@link #SQUEEZE_FROM} down to {@link #SQUEEZED}) with sand spiralling in on
     * it; on the push beat it cracks into stone (fuse) and is thrown at the creature looked at.
     */
    private void squeezeWhileRising(ServerLevel level, ServerPlayer player, EarthBlockConstruct rock, Vec3 from,
                                    BlockState sand, BlockState stone, LivingEntity target, int tick) {
        EarthScheduler.schedule(level, 1, () -> {
            if (rock.isRemoved()) return;
            Vec3 c = rock.position().add(0, 0.5, 0);
            if (tick + 1 >= LIFT_TICKS) {
                rock.fuse(stone).ball().scaled(SQUEEZED).launchAfter(1, SPEED, 100).aimAt(target);
                SandSpoutVfx.compacted(level, c, stone);
                ServerVfxEmitter fx = new ServerVfxEmitter(player, new ResourceLocation(id()));
                fx.play(SandSpoutVfx.compactSpec(c));
                followFlight(level, fx, rock, c, 0);
                EarthSoundCues.play(level, c, familyPath(), "release", 1.0f, 1.25f);
                return;
            }
            double t = (tick + 1) / (double) LIFT_TICKS;
            double e = 1.0 - (1.0 - t) * (1.0 - t);
            Vec3 chest = player.position().add(EarthTargets.horizontalLook(player).scale(1.4)).add(0, 0.8, 0);
            rock.hold(from.lerp(chest, e), CompactBallShape.scaleAt(t, SQUEEZE_FROM, SQUEEZED));
            if (CompactBallShape.rounded(t)) rock.ball();
            SandSpoutVfx.squeeze(level, c, sand, tick);
            squeezeWhileRising(level, player, rock, from, sand, stone, target, tick + 1);
        });
    }

    /** Follows the thrown stone; where it stops (a hit, a landing) the impact jolt plays. */
    private void followFlight(ServerLevel level, ServerVfxEmitter fx, EarthBlockConstruct rock, Vec3 last, int tick) {
        EarthScheduler.schedule(level, 1, () -> {
            if (rock.isRemoved() || rock.mode() == EarthBlockConstruct.Mode.FALL) {
                fx.play(SandSpoutVfx.impactSpec(rock.isRemoved() ? last : rock.position().add(0, 0.5, 0)));
                return;
            }
            if (tick < 100) followFlight(level, fx, rock, rock.position().add(0, 0.5, 0), tick + 1);
        });
    }

    /** Firm footing: the sand underfoot packs down into sandstone. */
    private void footing(ServerPlayer player, ServerLevel level) {
        BlockPos under = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
        BlockState sandShown = null;
        BlockState stoneShown = null;
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), 9)) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = under.offset(dx, 0, dz);
                    BlockState st = level.getBlockState(p);
                    if (!SandSpout.isSand(st)) continue;
                    BlockState firm = EarthStates.compressed(st);
                    if (firm != st && s.convert(p, firm, Direction.UP) == EarthEditSession.Outcome.EDITED) {
                        sandShown = st;
                        stoneShown = firm;
                    }
                }
            }
        }
        if (stoneShown == null) {
            fizzle(player, level);
            return;
        }
        SandSpoutVfx.footing(level, player.position(), sandShown, stoneShown);
        EarthSoundCues.play(level, player.position(), familyPath(), "impact", 0.8f, 1.2f);
    }

    /** The aimed sand (with its face), else the sand one or two blocks ahead of the feet. */
    @Nullable
    static EarthTargets.Source sandSource(ServerPlayer p, EarthEditSession s, double reach) {
        Level level = p.level();
        BlockHitResult hit = Targeting.raycastBlock(p, reach);
        if (hit.getType() == HitResult.Type.BLOCK && s.canBend(hit.getBlockPos())
                && SandSpout.isSand(level.getBlockState(hit.getBlockPos()))) {
            return new EarthTargets.Source(hit.getBlockPos().immutable(), hit.getDirection());
        }
        Direction facing = p.getDirection();
        BlockPos under = BlockPos.containing(p.getX(), p.getY() - 0.2, p.getZ());
        for (int i = 1; i <= 2; i++) {
            BlockPos c = under.relative(facing, i);
            if (s.canBend(c) && SandSpout.isSand(level.getBlockState(c)) && level.getBlockState(c.above()).isAir()) {
                return new EarthTargets.Source(c.immutable(), Direction.UP);
            }
        }
        return null;
    }

    private void fizzle(ServerPlayer player, ServerLevel level) {
        SandSpoutVfx.fizzle(level, player.position(), EarthFists.groundState(player));
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
    }
}
