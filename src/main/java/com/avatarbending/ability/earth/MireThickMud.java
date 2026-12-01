package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStates;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Mire's R modifier - canon <i>thick mud</i>: the top layer of the aimed 3x3 of soil or sand
 * becomes thick mud, "sticky and slowing rather than sinking": it keeps its floor, but whoever
 * crosses it crawls and can barely jump ({@code ThickMudBlock}). Same aim as {@link Mire}.
 *
 * <p>Animation: the Mire churn, slower and heavier, ending with both palms pressed flat and held
 * ({@code mire_thick_mud}).
 */
public class MireThickMud extends EarthAbility {
    public static final String CLIP = "avatarbending:mire_thick_mud";
    public static final float STRIKE_SECONDS = 0.45f;
    static final int RADIUS = 1;

    public MireThickMud() {
        super("mire_thick_mud", "mire", AbilityVariant.MODIFIER, MasteryTier.ADEPT, 12f, 60);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        BlockPos centre = Mire.aimPatch(player, EarthCastContext.range(player, Mire.RANGE));
        BlockState mud = EarthBlocks.THICK_MUD.get().defaultBlockState();
        int converted = 0;
        BlockState was = centre == null ? null : level.getBlockState(centre);
        if (centre != null) {
            try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), 9)) {
                for (int dx = -RADIUS; dx <= RADIUS; dx++) {
                    for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                        BlockPos p = centre.offset(dx, 0, dz);
                        if (EarthStates.mireable(level.getBlockState(p))
                                && s.convert(p, mud, Direction.UP) == EarthEditSession.Outcome.EDITED) {
                            converted++;
                        }
                    }
                }
            }
        }
        if (converted == 0) {
            MireVfx.fizzle(level, player.position(), EarthFists.groundState(player));
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
            return;
        }
        MireVfx.thickMud(level, centre, was, mud);
        Vec3 at = Vec3.atCenterOf(centre);
        EarthSoundCues.play(level, at, familyPath(), "release", 0.9f, 0.75f);
        EarthSoundCues.play(level, at, familyPath(), "impact", 0.7f, 0.6f);
    }
}
