package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.DragonOfferingAltarBlock;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.registry.FireBlocks;
import com.avatarbending.registry.FireItems;
import com.avatarbending.worldgen.fire.RanShawChoreography;
import com.avatarbending.worldgen.fire.RanShawRite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Fire lane scenes for the recorder ({@code /bending showcase scene:ran_shaw}), routed by the same
 * {@code scene:} prefix as {@link NpcScenes}: the arena is staged as for any take, then the scene puts
 * the dragon altar under the caster's mark, gives the caster a burning Eternal Flame (and no bending,
 * so the take's bend key does nothing) and makes the offering a few ticks into capture. Ran and Shaw
 * rise, circle, breathe and leave; the take runs the whole rite ({@link #SCENE_TICKS}).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class FireScenes {
    public static final Set<String> NAMES = Set.of("ran_shaw");
    /** The whole rite plus a short tail. */
    public static final int SCENE_TICKS = RanShawChoreography.TOTAL + 20;

    private record Pending(ServerPlayer player, BlockPos altar, Direction facing, long dueTick) {}

    private static final List<Pending> PENDING = new ArrayList<>();

    private FireScenes() {}

    public static boolean owns(String profile) {
        return profile.startsWith(NpcScenes.PREFIX) && NAMES.contains(profile.substring(NpcScenes.PREFIX.length()));
    }

    static void apply(ServerPlayer player, ShowcaseRoster.Take take, ShowcaseStage.Placement at) {
        var level = player.serverLevel();
        // The altar where the caster stands; the caster on top. FACING to the caster's right, so the
        // two caves (and the dragons' rise) sit left and right of the camera behind the caster.
        BlockPos altar = BlockPos.containing(at.x(), at.y(), at.z());
        Direction facing = Direction.fromYRot(at.yaw()).getClockWise();
        level.setBlockAndUpdate(altar, FireBlocks.DRAGON_OFFERING_ALTAR.get().defaultBlockState()
                .setValue(DragonOfferingAltarBlock.FACING, facing));
        player.teleportTo(level, at.x(), altar.getY() + 1, at.z(), at.yaw(), at.pitch());
        player.getInventory().add(new ItemStack(FireItems.ETERNAL_FLAME.get()));
        BenderData.of(player).ifPresent(d -> d.state().restoreLearned(Set.of()));
        BenderCapability.sync(player);
        PENDING.add(new Pending(player, altar, facing, level.getGameTime() + 24));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PENDING.isEmpty()) return;
        PENDING.removeIf(p -> {
            if (p.player().level().getGameTime() < p.dueTick()) return false;
            AvatarBending.LOGGER.info("[showcase] scene ran_shaw: offering -> {}",
                    RanShawRite.begin(p.player().serverLevel(), p.altar(), p.facing(), p.player()));
            return true;
        });
    }
}
