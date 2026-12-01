package com.avatarbending.ability.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jetbrains.annotations.Nullable;

/**
 * The small stone pieces earth writing lays on the floor: a low flat cube drawn by a vanilla block
 * display entity. No world block is ever touched, so nothing is left behind once a piece is discarded.
 */
final class PebblePieces {
    /** Edge of a piece (blocks) and its height; a cell pitch of {@code PebbleFont.PITCH} leaves a thin gap. */
    static final float SIZE = 0.29f;
    static final float HEIGHT = 0.14f;
    /** Ticks a piece pops up over. */
    static final int POP_TICKS = 4;

    private PebblePieces() {}

    /** A dark stone on a light floor, a light one on a dark floor, so the letters stand out. */
    static BlockState pieceFor(BlockState floor, ServerLevel level, BlockPos pos) {
        int col = floor.getMapColor(level, pos).col;
        double lum = 0.299 * ((col >> 16) & 255) + 0.587 * ((col >> 8) & 255) + 0.114 * (col & 255);
        return (lum >= 70 ? Blocks.POLISHED_BLACKSTONE : Blocks.CALCITE).defaultBlockState();
    }

    /** Spawns a piece standing on the floor at {@code base} (the floor's top surface, centre of the cell). */
    @Nullable
    static Display.BlockDisplay spawn(ServerLevel level, Vec3 base, BlockState block, float yawRadians) {
        Display.BlockDisplay piece = EntityType.BLOCK_DISPLAY.create(level);
        if (piece == null) return null;
        CompoundTag tag = base(base, block);
        tag.put("transformation", transform(0.02f, 0.02f, yawRadians));
        piece.load(tag);
        PebbleExpiry.mark(piece, level.getGameTime() + EarthGauntletEarthWriting.PIECE_TICKS);
        level.addFreshEntity(piece);
        return piece;
    }

    /** Starts the pop: the piece grows to full size over {@link #POP_TICKS}. */
    static void pop(Display.BlockDisplay piece, Vec3 base, BlockState block, float yawRadians) {
        CompoundTag tag = base(base, block);
        tag.put("transformation", transform(SIZE, HEIGHT, yawRadians));
        tag.putInt("interpolation_duration", POP_TICKS);
        tag.putInt("start_interpolation", 0);
        piece.load(tag);
    }

    private static CompoundTag base(Vec3 pos, BlockState block) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:block_display");
        ListTag p = new ListTag();
        p.add(net.minecraft.nbt.DoubleTag.valueOf(pos.x));
        p.add(net.minecraft.nbt.DoubleTag.valueOf(pos.y));
        p.add(net.minecraft.nbt.DoubleTag.valueOf(pos.z));
        tag.put("Pos", p);
        CompoundTag state = new CompoundTag();
        Block b = block.getBlock();
        state.putString("Name", BuiltInRegistries.BLOCK.getKey(b).toString());
        tag.put("block_state", state);
        return tag;
    }

    /** A cube of {@code size} x {@code height} x {@code size} centred over the entity position, yawed a little. */
    private static CompoundTag transform(float size, float height, float yaw) {
        Quaternionf q = new Quaternionf().rotationY(yaw);
        Vector3f centre = new Vector3f(size / 2f, height / 2f, size / 2f);
        q.transform(centre);
        Vector3f t = new Vector3f(0f, height / 2f, 0f).sub(centre);
        CompoundTag out = new CompoundTag();
        out.put("left_rotation", floats(q.x, q.y, q.z, q.w));
        out.put("right_rotation", floats(0f, 0f, 0f, 1f));
        out.put("translation", floats(t.x, t.y, t.z));
        out.put("scale", floats(size, height, size));
        return out;
    }

    private static ListTag floats(float... v) {
        ListTag l = new ListTag();
        for (float f : v) l.add(FloatTag.valueOf(f));
        return l;
    }
}
