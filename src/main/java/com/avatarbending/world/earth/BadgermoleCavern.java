package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.BadgermoleCavernGeometry;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * The badgermole cavern as a place (earth spec 3): its zones, its dark and its shifting maze, in
 * world coordinates around a controller position. Geometry lives in {@link BadgermoleCavernGeometry}.
 */
public final class BadgermoleCavern {
    private BadgermoleCavern() {}

    public static boolean inCavern(BlockPos ctrl, Vec3 pos) {
        return BadgermoleCavernGeometry.inCavern(Mth.floor(pos.x) - ctrl.getX(), Mth.floor(pos.y) - ctrl.getY(),
                Mth.floor(pos.z) - ctrl.getZ());
    }

    public static boolean inChamber(BlockPos ctrl, Vec3 pos) {
        return BadgermoleCavernGeometry.inChamber(Mth.floor(pos.x) - ctrl.getX(), Mth.floor(pos.y) - ctrl.getY(),
                Mth.floor(pos.z) - ctrl.getZ());
    }

    /** The maze template's volume (where a re-stamp writes), in world coordinates. */
    public static AABB mazeBox(BlockPos ctrl) {
        int[] o = BadgermoleCavernGeometry.MAZE_ORIGIN;
        int s = BadgermoleCavernGeometry.MAZE_SIZE;
        return new AABB(ctrl.getX() + o[0], ctrl.getY() + o[1], ctrl.getZ() + o[2],
                ctrl.getX() + o[0] + s, ctrl.getY() + o[1] + BadgermoleCavernGeometry.MAZE_HEIGHT, ctrl.getZ() + o[2] + s);
    }

    /**
     * A body in the maze corridors: its box touches the maze volume and it is not standing in the
     * den. A re-stamp now could entomb it.
     */
    public static boolean inMaze(BlockPos ctrl, Player player) {
        return player.getBoundingBox().intersects(mazeBox(ctrl)) && !inChamber(ctrl, player.position());
    }

    /** The floor block of tremor pad {@code index}. */
    public static BlockPos padPos(BlockPos ctrl, int index) {
        int[] pad = BadgermoleCavernGeometry.PADS[index];
        return ctrl.offset(pad[0], 0, pad[1]);
    }

    /** The pad under a player's feet, or -1. */
    public static int padUnder(BlockPos ctrl, Player player) {
        if (!player.onGround()) return -1;
        Vec3 p = player.position();
        if (Mth.floor(p.y) - ctrl.getY() != 1) return -1;
        return BadgermoleCavernGeometry.padIndex(Mth.floor(p.x) - ctrl.getX(), Mth.floor(p.z) - ctrl.getZ());
    }

    /** P-8: stamp maze layout {@code layout} at the maze origin. The templates hold maze cells only. */
    public static boolean stamp(ServerLevel level, BlockPos ctrl, int layout) {
        ResourceLocation id = new ResourceLocation(AvatarBending.MODID, BadgermoleCavernGeometry.LAYOUT_NAMES[layout]);
        Optional<StructureTemplate> template = level.getStructureManager().get(id);
        if (template.isEmpty()) {
            AvatarBending.LOGGER.error("Badgermole maze layout {} is missing; the cavern cannot reconfigure", id);
            return false;
        }
        int[] o = BadgermoleCavernGeometry.MAZE_ORIGIN;
        BlockPos origin = ctrl.offset(o[0], o[1], o[2]);
        return template.get().placeInWorld(level, origin, origin,
                new StructurePlaceSettings().setIgnoreEntities(true), level.getRandom(), Block.UPDATE_CLIENTS);
    }

    /** A light-emitting block item in either hand (a torch, a lantern, glowstone...). */
    public static boolean holdsLight(Player player) {
        return emitsLight(player.getMainHandItem()) || emitsLight(player.getOffhandItem());
    }

    private static boolean emitsLight(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof BlockItem item
                && item.getBlock().defaultBlockState().getLightEmission() > 0;
    }

    /**
     * "Torches are extinguished at the threshold": every light-emitting block placed in the dark
     * zone is broken and dropped as an item. Returns how many went out.
     */
    public static int sweepLight(ServerLevel level, BlockPos ctrl) {
        int x0 = ctrl.getX() + BadgermoleCavernGeometry.CAVERN_MIN_X;
        int x1 = ctrl.getX() + BadgermoleCavernGeometry.CAVERN_MAX_X;
        int z0 = ctrl.getZ() - BadgermoleCavernGeometry.CAVERN_HALF_Z;
        int z1 = ctrl.getZ() + BadgermoleCavernGeometry.CAVERN_HALF_Z;
        int y0 = ctrl.getY() + 1;
        int y1 = ctrl.getY() + BadgermoleCavernGeometry.CHAMBER_TOP;
        if (!level.hasChunksAt(x0, y0, z0, x1, y1, z1)) return 0;
        int snuffed = 0;
        BlockPos last = null;
        for (BlockPos p : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) {
            BlockState s = level.getBlockState(p);
            if (s.isAir() || s.getLightEmission() <= 0) continue;
            level.destroyBlock(p, true);
            last = p.immutable();
            snuffed++;
        }
        if (last != null) {
            EarthSounds.play(level, null, last.getX() + 0.5D, last.getY() + 0.5D, last.getZ() + 0.5D,
                    EarthSounds.get("earth.gate.torch_snuff"), SoundSource.BLOCKS, 0.9F, 1.0F);
        }
        return snuffed;
    }

    /** Enter without light: no night vision in the badgermoles' dark. Returns whether it was stripped. */
    public static boolean stripNightVision(Player player) {
        if (!player.hasEffect(MobEffects.NIGHT_VISION)) return false;
        player.removeEffect(MobEffects.NIGHT_VISION);
        return true;
    }
}
