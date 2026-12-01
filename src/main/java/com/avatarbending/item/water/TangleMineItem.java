package com.avatarbending.item.water;

import com.avatarbending.entity.water.TangleMineEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Sets a tangle mine. Aimed at water within reach, the mine is laid on that water's surface;
 * otherwise it is set 1.5 blocks ahead of the player, drifting gently forward (and floats if it
 * lands in water).
 */
public class TangleMineItem extends Item {
    public TangleMineItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            Vec3 look = player.getLookAngle();
            BlockHitResult water = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
            TangleMineEntity mine;
            if (water.getType() == HitResult.Type.BLOCK
                    && level.getFluidState(water.getBlockPos()).isSource()) {
                Vec3 at = water.getLocation();
                mine = TangleMineEntity.place(level, at.x, at.y - TangleMineEntity.FLOAT_DEPTH, at.z);
            } else {
                Vec3 at = player.getEyePosition().add(look.scale(1.5));
                mine = TangleMineEntity.place(level, at.x, at.y - 0.5, at.z);
                mine.setDeltaMovement(look.x * 0.2, 0.1, look.z * 0.2);
            }
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.avatarbending.tangle_mine.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
