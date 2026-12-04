package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.ShelterShape;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

/**
 * Earth Wall's shift variant - canon <i>earth shelter</i>: a closed dome of real earth closes over
 * the bender, for cover or to sleep in (Toph's travel shelters). It closes ring by ring from the
 * ground up ({@link ShelterShape#layers}), a ring every {@link #RING_INTERVAL} ticks from the
 * gather's beat, so the whole dome stands within half a second. Material is conserved: every
 * shell block is drawn out of the ground beneath the bender (two to four blocks under the floor
 * first, then the layer right under it), leaving hidden voids, so the floor stays and no stone is
 * conjured. Sand and gravel are never used (a roof of them would fall on the sleeper). The dome
 * stays until someone bends or breaks it.
 *
 * <p>Animation (Hung Gar): a two-handed upward-and-over gather - both palms scoop up from the
 * ground and sweep over the head - ending in a deep crouch as the roof closes ({@link #SHELTER_CLIP}).
 */
public class EarthWallEarthShelter extends EarthAbility {
    public static final String SHELTER_CLIP = "avatarbending:earth_wall_earth_shelter";
    /** Ticks into the clip where the gather sweeps up: the first ring rises. */
    public static final int FIRST_RING_TICKS = 8;
    public static final float STRIKE_SECONDS = FIRST_RING_TICKS / 20f;
    static final int RING_INTERVAL = 3;
    static final int RADIUS = 2;
    /** Horizontal reach (from the feet) of the ground the dome draws its earth from. */
    static final int SOURCE_RADIUS = RADIUS + 1;
    static final int CAP_PER_RING = 48;

    public EarthWallEarthShelter() {
        super("earth_wall_earth_shelter", "earth_wall", AbilityVariant.SHIFT, MasteryTier.NOVICE, 14f, 100);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        BlockPos feet = BlockPos.containing(player.getX(), player.getY() + 0.1, player.getZ());
        BlockState ground = EarthWall.groundState(player);
        EarthWallVfx.shelterHeave(level, player.position(), ground);
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 1.0f, 0.75f);
        List<List<int[]>> layers = ShelterShape.layers(RADIUS);
        String id = id();
        for (int i = 0; i < layers.size(); i++) {
            List<int[]> ring = layers.get(i);
            boolean roof = i == layers.size() - 1;
            EarthScheduler.schedule(level, FIRST_RING_TICKS + i * RING_INTERVAL,
                    () -> closeRing(player, level, id, feet, ring, roof));
        }
    }

    /** One ring of the dome: each empty shell cell filled with earth drawn from below. */
    private void closeRing(ServerPlayer player, ServerLevel level, String abilityId, BlockPos feet,
                           List<int[]> ring, boolean roof) {
        if (player.isRemoved() || player.level() != level) return;
        List<BlockPos> placed = new ArrayList<>();
        BlockState last = null;
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, abilityId, CAP_PER_RING)) {
            Deque<BlockPos> sources = sources(level, s, feet);
            for (int[] o : ring) {
                BlockPos cell = feet.offset(o[0], o[1], o[2]);
                if (!s.isPlaceable(cell)) continue;
                if (!s.writesAllowed()) break;
                BlockPos src = sources.pollFirst();
                if (src == null) break;
                EarthEditSession.Take take = s.take(src, Direction.UP);
                if (take.outcome() != EarthEditSession.Outcome.EDITED) continue;
                if (s.place(cell, shellState(take.state(), o), Direction.UP) != EarthEditSession.Outcome.EDITED) {
                    s.place(src, take.state(), Direction.UP); // put the earth back where it came from
                    continue;
                }
                placed.add(cell);
                last = take.state();
            }
        }
        if (last == null) return;
        EarthWallVfx.shelterRing(level, placed, last);
        EarthSoundCues.play(level, Vec3.atCenterOf(feet), familyPath(), roof ? "impact" : "release",
                roof ? 1.0f : 0.8f, roof ? 0.7f : 0.85f + 0.05f * ring.get(0)[1]);
        if (roof) {
            EarthWallVfx.shelterClosed(level, Vec3.atBottomCenterOf(feet), RADIUS, EarthWall.groundState(player), last);
            EarthSoundCues.hero(level, Vec3.atCenterOf(feet), "earthquake_thud", 0.6f, 1.2f);
        }
    }

    /**
     * What the shell cell {@code o} is built of: a full block of the drawn earth on the ground ring and the
     * roof cap, and on every other cell a stair of the ground's rock look with its high side toward the
     * bender ({@link ShelterShape#stairFacing}), so the dome rounds off.
     */
    static BlockState shellState(BlockState earth, int[] o) {
        int[] f = ShelterShape.stairFacing(o[0], o[1], o[2]);
        if (f == null) return earth;
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(earth.getBlock());
        Block stair = BuiltInRegistries.BLOCK.get(new ResourceLocation("minecraft", ShelterShape.stairPath(id.getPath())));
        if (!(stair instanceof StairBlock)) stair = Blocks.COBBLESTONE_STAIRS;
        return stair.defaultBlockState().setValue(StairBlock.FACING, Direction.fromDelta(f[0], 0, f[1]));
    }

    /**
     * Bendable, non-falling earth under the bender, in the order it is drawn: two, three, then four
     * blocks under the floor, then the layer just under the floor; nearest the bender first in each
     * layer. Never a cell under sand or gravel (it would fall into the void).
     */
    static Deque<BlockPos> sources(ServerLevel level, EarthEditSession s, BlockPos feet) {
        BlockPos floor = feet.below();
        Deque<BlockPos> out = new ArrayDeque<>();
        for (int depth : new int[]{2, 3, 4, 1}) {
            List<BlockPos> layer = new ArrayList<>();
            for (int dx = -SOURCE_RADIUS; dx <= SOURCE_RADIUS; dx++) {
                for (int dz = -SOURCE_RADIUS; dz <= SOURCE_RADIUS; dz++) {
                    BlockPos p = floor.offset(dx, -depth, dz);
                    if (!s.canBend(p)) continue;
                    if (level.getBlockState(p).getBlock() instanceof FallingBlock) continue;
                    if (level.getBlockState(p.above()).getBlock() instanceof FallingBlock) continue;
                    layer.add(p);
                }
            }
            layer.sort(Comparator.comparingInt(p -> (p.getX() - feet.getX()) * (p.getX() - feet.getX())
                    + (p.getZ() - feet.getZ()) * (p.getZ() - feet.getZ())));
            out.addAll(layer);
        }
        return out;
    }
}
