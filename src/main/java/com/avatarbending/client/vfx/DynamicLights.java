package com.avatarbending.client.vfx;

import com.avatarbending.AvatarBending;
import com.avatarbending.primitive.vfx.LightPicker;
import com.avatarbending.vfx.VfxConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Cheap dynamic light for fire effects, with no dependency: CLIENT-ONLY vanilla light blocks
 * placed in air cells near the brightest effects for as long as they last, moved as they move.
 * The server never hears of them (nothing is sent; the client level is never saved), the vanilla
 * light engine lights the surroundings, and a light block is invisible, has no collision and is
 * replaceable, so it never gets in a player's way. Only air cells are used, and a cell is only
 * restored if it still holds the exact light block placed there (a real block the server sent in
 * the meantime is left alone).
 *
 * <p>Cost: every move re-lights and re-meshes one chunk section, so lights are capped
 * ({@link #MAX_LIGHTS}) and only change when an effect crosses a block boundary. Off with the
 * viewer's "dynamicLights" setting and at Low quality.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class DynamicLights {

    public static final int MAX_LIGHTS = 6;

    private static final LightPicker PICKER = new LightPicker();
    /** Cell -> the light level we placed there. */
    private static final Map<Long, Integer> PLACED = new HashMap<>();
    private static ClientLevel placedIn;

    private DynamicLights() {}

    public static boolean enabled() {
        return VfxConfig.dynamicLights() && VfxConfig.get().ordinal() > com.avatarbending.primitive.VfxQuality.LOW.ordinal();
    }

    /** An effect offers a light at a world position this tick. */
    static void offer(double x, double y, double z, int level) {
        if (level <= 0) return;
        PICKER.offer((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z), level);
    }

    /** End of a client tick: move the placed lights to this tick's picks. */
    static void apply(ClientLevel level) {
        if (level != placedIn) {
            PLACED.clear(); // the old level's client blocks went with it
            placedIn = level;
        }
        if (!enabled()) {
            PICKER.clear();
            removeAll(level);
            return;
        }
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        List<LightPicker.Pick> picks = PICKER.pick(MAX_LIGHTS, cam.x, cam.y, cam.z);
        PICKER.clear();
        Map<Long, Integer> want = new HashMap<>();
        for (LightPicker.Pick p : picks) {
            BlockPos pos = new BlockPos(p.x(), p.y(), p.z());
            long key = pos.asLong();
            Integer mine = PLACED.get(key);
            if (mine == null && !level.getBlockState(pos).isAir()) {
                // Not air (a block, water, a real fire): try the cell above once instead.
                pos = pos.above();
                key = pos.asLong();
                mine = PLACED.get(key);
                if (mine == null && !level.getBlockState(pos).isAir()) continue;
            }
            want.merge(key, p.level(), Math::max);
        }
        // Remove lights no longer wanted (or whose level changed), then place the new ones.
        PLACED.entrySet().removeIf(e -> {
            Integer w = want.get(e.getKey());
            if (w != null && w.equals(e.getValue())) return false;
            restore(level, BlockPos.of(e.getKey()), e.getValue());
            return true;
        });
        for (Map.Entry<Long, Integer> e : want.entrySet()) {
            if (PLACED.containsKey(e.getKey())) continue;
            BlockPos pos = BlockPos.of(e.getKey());
            if (!level.getBlockState(pos).isAir()) continue;
            level.setBlock(pos, lightState(e.getValue()), 18);
            PLACED.put(e.getKey(), e.getValue());
        }
    }

    private static BlockState lightState(int lvl) {
        return Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, Math.max(1, Math.min(15, lvl)));
    }

    private static void restore(ClientLevel level, BlockPos pos, int lvl) {
        if (level.getBlockState(pos).equals(lightState(lvl))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 18);
        }
    }

    private static void removeAll(ClientLevel level) {
        if (PLACED.isEmpty()) return;
        for (Map.Entry<Long, Integer> e : PLACED.entrySet()) restore(level, BlockPos.of(e.getKey()), e.getValue());
        PLACED.clear();
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        PLACED.clear();
        PICKER.clear();
        placedIn = null;
    }
}
