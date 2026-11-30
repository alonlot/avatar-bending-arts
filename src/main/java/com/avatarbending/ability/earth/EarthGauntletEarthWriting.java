package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.PebbleFont;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Earth Gauntlet's shift variant - canon <i>earth writing</i>: "spell a short message in pebbles at
 * range". The text (the offhand item's custom name, else the bender's name; upper-cased, 12
 * characters, a 3x5 pebble font, {@link PebbleFont}) is raised one block out of the floor where the
 * bender aims, facing the writer (top line farthest), letter by letter as the fingers write it.
 * Looking level across flat ground (the ray meets the floor beyond reach) writes on the ground
 * {@link #LEVEL_DISTANCE} blocks ahead. Each pebble is a material-conserving raise.
 *
 * <p>Animation (spec #4: the etching pose): upright, wrist loose, two fingers tracing the letters in
 * the air across the body, then a small lifting palm. Clip {@code earth_gauntlet_writing}.
 */
public class EarthGauntletEarthWriting extends EarthAbility {
    public static final String WRITING_CLIP = "avatarbending:earth_gauntlet_writing";
    static final double RANGE = 12.0;
    static final int LEVEL_DISTANCE = 5;
    static final int CAP = 400;
    /** The first letter rises on this tick, each next one {@link #TICKS_PER_LETTER} later. */
    static final int FIRST_LETTER_TICK = 4;
    static final int TICKS_PER_LETTER = 3;

    public EarthGauntletEarthWriting() {
        super("earth_gauntlet_earth_writing", "earth_gauntlet", AbilityVariant.SHIFT, MasteryTier.NOVICE, 8f, 40);
    }

    /** Ticks until the whole of {@code text} has been raised. */
    public static int writingTicks(String text) {
        return FIRST_LETTER_TICK + TICKS_PER_LETTER * Math.max(0, text.length() - 1) + 1;
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        ctx.vfx().play(VfxSpec.builder().build()); // Ruling LB-A3: viewers play this variant's clip
        String text = PebbleFont.sanitize(message(player), PebbleFont.MAX_CHARS);
        BlockPos anchor = anchor(player, level);
        if (text.isBlank() || anchor == null) {
            EarthGauntletVfx.fizzle(level, player.position(), SlabShackles.groundState(player));
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.3f, 1.6f);
            return;
        }
        Direction facing = player.getDirection();
        Direction right = facing.getClockWise();
        int half = PebbleFont.widthOf(text) / 2;
        // Group the pebbles by letter so they rise one letter at a time.
        List<List<BlockPos>> letters = new ArrayList<>();
        for (int i = 0; i < text.length(); i++) letters.add(new ArrayList<>());
        for (PebbleFont.Cell cell : PebbleFont.layout(text)) {
            BlockPos at = anchor.relative(right, cell.col() - half).relative(facing, (PebbleFont.HEIGHT - 1) - cell.row());
            letters.get(cell.col() / (PebbleFont.WIDTH + PebbleFont.SPACING)).add(at);
        }
        String id = id();
        for (int i = 0; i < letters.size(); i++) {
            List<BlockPos> cells = letters.get(i);
            if (cells.isEmpty()) continue;
            EarthScheduler.schedule(level, FIRST_LETTER_TICK + TICKS_PER_LETTER * i, () -> {
                if (player.isRemoved()) return;
                List<BlockPos> raised = new ArrayList<>();
                try (EarthEditSession s = EarthWorldEdit.begin(level, player, id, CAP)) {
                    for (BlockPos at : cells) {
                        BlockPos ground = EarthTargets.groundBelow(level, at.above(2), 4);
                        if (ground == null) continue;
                        BlockState rock = level.getBlockState(ground);
                        if (s.raise(ground, Direction.UP, 1) > 0) {
                            EarthGauntletVfx.pebble(level, ground.above(), rock);
                            raised.add(ground.above());
                        }
                    }
                }
                if (!raised.isEmpty()) EarthGauntletVfx.emit(player, id, EarthGauntletVfx.letterSpec(raised));
                EarthSoundCues.play(level, Vec3.atCenterOf(cells.get(0)), familyPath(), "release", 0.45f, 1.35f);
            });
        }
        EarthSoundCues.play(level, Vec3.atCenterOf(anchor), familyPath(), "loop", 0.4f, 1.4f);
    }

    /** The offhand item's custom name, else the bender's own name. */
    static String message(ServerPlayer player) {
        ItemStack offhand = player.getOffhandItem();
        return !offhand.isEmpty() && offhand.hasCustomHoverName()
                ? offhand.getHoverName().getString() : player.getName().getString();
    }

    /** The bottom-centre cell of the text: the aimed floor, or (level look) the floor a few blocks ahead. */
    @Nullable
    static BlockPos anchor(ServerPlayer player, ServerLevel level) {
        Targeting.SurfacePick pick = Targeting.surfacePick(player, RANGE);
        if (pick != null && pick.face() == Direction.UP) return pick.surface();
        BlockPos feet = BlockPos.containing(player.getX(), player.getY() + 0.1, player.getZ());
        return EarthTargets.groundBelow(level, feet.relative(player.getDirection(), LEVEL_DISTANCE).above(2), 6);
    }
}
