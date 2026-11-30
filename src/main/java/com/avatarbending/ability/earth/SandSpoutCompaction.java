package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Sand Spout's R modifier - sand <b>compaction</b>. Looking down (pitch over {@link #FOOTING_PITCH}):
 * the 3x3 of sand underfoot packs into sandstone - firm footing. Otherwise a block of sand (the
 * aimed one, else the sand one or two blocks ahead of the feet: LB-2) is pulled out of the
 * ground, squeezed while it rises (drawn shrinking: loose sand spiralling in) into a hard
 * sandstone stone, and thrown on the clip's push beat. Sand only (sand to sandstone, red sand to red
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
    static final double LIFT_HEIGHT = 1.4;
    static final float SQUEEZE_FROM = 1.5f;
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
            EarthBlockConstruct rock = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                            Vec3.atBottomCenterOf(src.pos()), stone, id(), 100)
                    .damage(EarthRules.scaled(DAMAGE, release), 0.8 * release)
                    .squeeze(SQUEEZE_FROM)
                    .rise(LIFT_TICKS, SPEED, src.face(), LIFT_HEIGHT);
            if (take.phantom()) rock.phantom();
            squeezeWhileRising(level, rock, take.state(), 0);
        }
        EarthSoundCues.hero(level, player.position(), "sand_hiss", 0.8f, 1.3f);
    }

    /** Loose sand spirals in on the rising stone every tick; on the push beat it cracks hard. */
    private void squeezeWhileRising(ServerLevel level, EarthBlockConstruct rock, BlockState sand, int tick) {
        EarthScheduler.schedule(level, 1, () -> {
            if (rock.isRemoved()) return;
            Vec3 c = rock.position().add(0, 0.5, 0);
            if (tick + 1 < LIFT_TICKS) {
                SandSpoutVfx.squeeze(level, c, sand, tick);
                squeezeWhileRising(level, rock, sand, tick + 1);
            } else {
                SandSpoutVfx.compacted(level, c, rock.carried());
                EarthSoundCues.play(level, c, familyPath(), "release", 1.0f, 1.25f);
            }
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
