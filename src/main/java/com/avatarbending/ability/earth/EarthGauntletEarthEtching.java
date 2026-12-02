package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EtchGroove;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthGlyphs;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStates;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Earth Gauntlet's R modifier - canon <i>earth etching</i>: "wave two fingers over the ground
 * without touching it to engrave a mark; used for claim sigils and for arming a trap glyph" (Toph
 * tracing a line while training Aang). The first etch carves the aimed stone into its chiselled or
 * polished form (the claim sigil, {@code EarthConversions.etch}); etching a carved stone arms it as
 * an {@code avatarbending:earth_glyph} owned by the etcher, which catches anyone else who steps on
 * it in Slab Shackles' rock cuffs ({@code EarthGlyphBlock}). Looking level across flat ground (the
 * ray meets the ground out of reach) etches the stone just in front of the feet.
 *
 * <p>Animation (spec #4): a still, upright pose, wrist loose, two fingers tracing in the air over the
 * ground. Clip {@code earth_gauntlet_etching}; the mark bites in on {@link #CARVE_TICKS}.
 */
public class EarthGauntletEarthEtching extends EarthAbility {
    public static final String ETCHING_CLIP = "avatarbending:earth_gauntlet_etching";
    static final double RANGE = 6.0;
    /** The fingers trace three strokes; the mark bites in after the last. */
    public static final int CARVE_TICKS = 12;

    public EarthGauntletEarthEtching() {
        super("earth_gauntlet_earth_etching", "earth_gauntlet", AbilityVariant.MODIFIER, MasteryTier.NOVICE, 4f, 20);
    }

    /** A stone to etch: the aimed face, or (level look) the first etchable ground just ahead of the feet. */
    record Mark(BlockPos pos, Direction face) {}

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Mark mark = find(player, level);
        if (mark == null) {
            EarthGauntletVfx.fizzle(level, player.position(), SlabShackles.groundState(player));
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.3f, 1.6f);
            return;
        }
        BlockPos pos = mark.pos();
        BlockState before = level.getBlockState(pos);
        boolean arming = EarthStates.isEtched(before);
        BlockState to = arming ? EarthBlocks.EARTH_GLYPH.get().defaultBlockState() : EarthStates.etched(before).orElse(null);
        if (to == null) return;
        for (int stroke = 0; stroke < 3; stroke++) {
            int k = stroke;
            EarthScheduler.schedule(level, 2 + 4 * k, () -> EarthGauntletVfx.trace(level, pos, mark.face(), before, k));
        }
        EarthSoundCues.play(level, Vec3.atCenterOf(pos), familyPath(), "loop", 0.4f, 1.5f);
        // The glowing groove draws itself along the sigil over EtchGroove.DRAW_TICKS (0.5 s), ending as the mark bites in.
        for (int k = 0; k < EtchGroove.DRAW_TICKS; k++) {
            double from = EtchGroove.drawn(k), upTo = EtchGroove.drawn(k + 1);
            EarthScheduler.schedule(level, CARVE_TICKS - EtchGroove.DRAW_TICKS + k,
                    () -> EarthGauntletVfx.emit(player, id(), EarthGauntletVfx.grooveSpec(pos, mark.face(), from, upTo)));
        }
        // The stone changes when the groove has finished (server authority, testable on CARVE_TICKS).
        EarthScheduler.schedule(level, CARVE_TICKS, () -> {
            boolean done;
            try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), 1)) {
                done = s.convert(pos, to, mark.face()) == EarthEditSession.Outcome.EDITED;
            }
            if (!done) return;
            if (arming) EarthGlyphs.get(level).arm(pos, player.getUUID());
            BlockState now = level.getBlockState(pos);
            EarthGauntletVfx.emit(player, id(), EarthGauntletVfx.markSpec(pos, mark.face(), arming));
            if (arming) {
                EarthGauntletVfx.armed(level, pos, now);
                EarthSoundCues.play(level, Vec3.atCenterOf(pos), familyPath(), "impact", 0.8f, 1.5f);
            } else {
                EarthGauntletVfx.carved(level, pos, mark.face(), now);
                EarthSoundCues.play(level, Vec3.atCenterOf(pos), familyPath(), "impact", 0.6f, 1.8f);
            }
        });
    }

    @Nullable
    static Mark find(ServerPlayer player, ServerLevel level) {
        BlockHitResult hit = Targeting.raycastBlock(player, RANGE);
        if (hit.getType() == HitResult.Type.BLOCK && etchable(level.getBlockState(hit.getBlockPos()))
                && EarthTargets.bendableAt(level, hit.getBlockPos())) {
            return new Mark(hit.getBlockPos().immutable(), hit.getDirection());
        }
        Direction facing = player.getDirection();
        BlockPos under = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
        for (int i = 1; i <= 3; i++) {
            for (int dy : new int[]{0, -1, 1}) {
                BlockPos c = under.relative(facing, i).above(dy);
                if (etchable(level.getBlockState(c)) && EarthTargets.bendableAt(level, c)
                        && level.getBlockState(c.above()).getCollisionShape(level, c.above()).isEmpty()) {
                    return new Mark(c.immutable(), Direction.UP);
                }
            }
        }
        return null;
    }

    /** Stone that can take a sigil, or a sigil that can be armed (an armed glyph cannot be etched again). */
    static boolean etchable(BlockState state) {
        if (state.is(EarthBlocks.EARTH_GLYPH.get())) return false;
        Optional<BlockState> carved = EarthStates.etched(state);
        return carved.isPresent() || EarthStates.isEtched(state);
    }
}
