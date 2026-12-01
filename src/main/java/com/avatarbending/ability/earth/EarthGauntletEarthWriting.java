package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.PebbleFont;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Earth Gauntlet's shift variant - canon <i>earth writing</i>: "spell a short message in pebbles at
 * range". The text (the offhand item's custom name, else the bender's name; upper-cased, 12
 * characters, a 3x5 pebble font, {@link PebbleFont}) lies flat on the ground in front of the aimed
 * spot, letter by letter as the fingers write it: every lit cell is one small stone piece (a low
 * block display entity, about a quarter block), a letter about one block wide, reading left to right
 * for the writer with the top line farthest. The far edge of the text is at the aim point and it
 * reaches back toward the writer. Looking level across flat ground (the ray meets the floor beyond
 * reach) writes on the ground {@link #LEVEL_DISTANCE} blocks ahead. The pieces pop up with a puff of
 * dust, stay {@link #PIECE_TICKS}, then crumble away; no world block is changed.
 *
 * <p>Animation (spec #4: the etching pose): upright, wrist loose, two fingers tracing the letters in
 * the air across the body, then a small lifting palm. Clip {@code earth_gauntlet_writing}.
 */
public class EarthGauntletEarthWriting extends EarthAbility {
    public static final String WRITING_CLIP = "avatarbending:earth_gauntlet_writing";
    static final double RANGE = 12.0;
    static final int LEVEL_DISTANCE = 3;
    /** The first letter appears on this tick, each next one {@link #TICKS_PER_LETTER} later. */
    static final int FIRST_LETTER_TICK = 4;
    static final int TICKS_PER_LETTER = 3;
    /** How long a letter stays before it crumbles (about 20 s). */
    public static final int PIECE_TICKS = 400;
    /** The nearest the text may come to the writer, blocks. */
    static final double MIN_CLEARANCE = 1.0;

    public EarthGauntletEarthWriting() {
        super("earth_gauntlet_earth_writing", "earth_gauntlet", AbilityVariant.SHIFT, MasteryTier.NOVICE, 8f, 40);
    }

    /** Ticks until the whole of {@code text} has been written. */
    public static int writingTicks(String text) {
        return FIRST_LETTER_TICK + TICKS_PER_LETTER * Math.max(0, text.length() - 1) + 1;
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        String text = PebbleFont.sanitize(message(player), PebbleFont.MAX_CHARS);
        BlockPos anchor = anchor(player, level);
        if (text.isBlank() || anchor == null) {
            EarthGauntletVfx.fizzle(level, player.position(), SlabShackles.groundState(player));
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.3f, 1.6f);
            return;
        }
        Direction facing = player.getDirection();
        Direction right = facing.getClockWise();
        // The far edge of the text is at the aim point; keep the near edge clear of the writer.
        double ax = anchor.getX() + 0.5, az = anchor.getZ() + 0.5;
        double ahead = (ax - player.getX()) * facing.getStepX() + (az - player.getZ()) * facing.getStepZ();
        double shift = Math.max(0, MIN_CLEARANCE + PebbleFont.depth() - ahead);
        double ox = ax + facing.getStepX() * shift, oz = az + facing.getStepZ() * shift;
        // Group the pieces by letter so they appear one letter at a time.
        List<List<Vec3>> letters = new ArrayList<>();
        for (int i = 0; i < text.length(); i++) letters.add(new ArrayList<>());
        for (PebbleFont.Cell cell : PebbleFont.layout(text)) {
            PebbleFont.Offset o = PebbleFont.offsetOf(cell, text.length());
            double x = ox + right.getStepX() * o.right() + facing.getStepX() * o.forward();
            double z = oz + right.getStepZ() * o.right() + facing.getStepZ() * o.forward();
            letters.get(cell.col() / (PebbleFont.WIDTH + PebbleFont.SPACING)).add(new Vec3(x, anchor.getY() + 1, z));
        }
        String id = id();
        RandomSource rng = level.random;
        for (int i = 0; i < letters.size(); i++) {
            List<Vec3> cells = letters.get(i);
            if (cells.isEmpty()) continue;
            EarthScheduler.schedule(level, FIRST_LETTER_TICK + TICKS_PER_LETTER * i, () -> {
                if (player.isRemoved()) return;
                List<Display.BlockDisplay> pieces = new ArrayList<>();
                List<Vec3> bases = new ArrayList<>();
                List<BlockState> blocks = new ArrayList<>();
                List<Float> yaws = new ArrayList<>();
                List<BlockPos> puffs = new ArrayList<>();
                for (Vec3 at : cells) {
                    BlockPos ground = EarthTargets.groundBelow(level, BlockPos.containing(at.x, anchor.getY() + 2, at.z), 4);
                    if (ground == null) continue;
                    BlockState floor = level.getBlockState(ground);
                    double top = ground.getY() + floor.getCollisionShape(level, ground).max(Direction.Axis.Y);
                    Vec3 base = new Vec3(at.x, top, at.z);
                    BlockState block = PebblePieces.pieceFor(floor, level, ground);
                    float yaw = (rng.nextFloat() - 0.5f) * 0.4f;
                    Display.BlockDisplay piece = PebblePieces.spawn(level, base, block, yaw);
                    if (piece == null) continue;
                    pieces.add(piece);
                    bases.add(base);
                    blocks.add(block);
                    yaws.add(yaw);
                    puffs.add(BlockPos.containing(base));
                    EarthGauntletVfx.pebble(level, base, floor);
                }
                if (pieces.isEmpty()) return;
                EarthScheduler.schedule(level, 1, () -> {
                    for (int k = 0; k < pieces.size(); k++) {
                        if (!pieces.get(k).isRemoved()) PebblePieces.pop(pieces.get(k), bases.get(k), blocks.get(k), yaws.get(k));
                    }
                });
                EarthScheduler.schedule(level, PIECE_TICKS, () -> {
                    for (int k = 0; k < pieces.size(); k++) {
                        if (pieces.get(k).isRemoved()) continue;
                        EarthGauntletVfx.crumbleAway(level, bases.get(k), blocks.get(k));
                        pieces.get(k).discard();
                    }
                });
                EarthGauntletVfx.emit(player, id, EarthGauntletVfx.letterSpec(puffs));
                EarthSoundCues.play(level, cells.get(0), familyPath(), "release", 0.45f, 1.35f);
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
