package com.avatarbending.item.earth;

import com.avatarbending.core.earth.MetalbendingEligibility;
import com.avatarbending.registry.EarthSounds;
import com.avatarbending.world.earth.EarthBenders;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Meteorite ("space metal", earth spec 6): easier to bend than other metals, and canonically
 * reformed into a lockpick. A metalbender uses it on an iron door or iron trapdoor to open it.
 */
public class MeteoriteIngotItem extends Item {
    public MeteoriteIngotItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = context.getPlayer();
        boolean lock = state.is(Blocks.IRON_DOOR) || state.is(Blocks.IRON_TRAPDOOR);
        if (!lock || player == null) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!EarthBenders.knows(player, MetalbendingEligibility.METALBENDING_ID)) {
            player.displayClientMessage(Component.translatable("message.avatarbending.lockpick_needs_metalbending"), true);
            return InteractionResult.FAIL;
        }
        if (state.getBlock() instanceof DoorBlock door) {
            door.setOpen(player, level, state, pos, !door.isOpen(state));
        } else {
            level.setBlock(pos, state.cycle(TrapDoorBlock.OPEN), Block.UPDATE_ALL);
        }
        EarthSounds.play(level, null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                EarthSounds.LOCKPICK, SoundSource.BLOCKS, 0.8f, 1.0f);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.avatarbending.meteorite_ingot").withStyle(ChatFormatting.GRAY));
    }
}
