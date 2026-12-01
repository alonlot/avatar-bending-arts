package com.avatarbending.block.water;

import com.avatarbending.culture.water.SpiritOasisSpringData;
import com.avatarbending.item.water.GearSounds;
import com.avatarbending.registry.WaterItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The spring in the Spirit Oasis pond (water spec 3): a glass bottle held to it becomes the
 * vial of Spirit Oasis water, once per world. Unbreakable; Plan C places it.
 */
public class SpiritOasisSpringBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 14, 16);

    public SpiritOasisSpringBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.GLASS_BOTTLE)) {
            player.displayClientMessage(Component.translatable("message.avatarbending.spirit_spring.hint"), true);
            return InteractionResult.CONSUME;
        }
        draw(serverPlayer, held);
        return InteractionResult.CONSUME;
    }

    /** Fills the held bottle with spirit water if this world's spring has not given it yet. */
    public static boolean draw(ServerPlayer player, ItemStack bottle) {
        SpiritOasisSpringData data = SpiritOasisSpringData.get(player.server);
        if (data.isClaimed()) {
            player.displayClientMessage(Component.translatable("message.avatarbending.spirit_spring.given",
                    data.claimedName()), true);
            return false;
        }
        data.claim(player.getUUID(), player.getGameProfile().getName());
        if (!player.getAbilities().instabuild) bottle.shrink(1);
        ItemStack vial = new ItemStack(WaterItems.SPIRIT_OASIS_VIAL.get());
        if (!player.getInventory().add(vial)) player.drop(vial, false);
        GearSounds.play(player, GearSounds.SPRING_DRAW);
        player.displayClientMessage(Component.translatable("message.avatarbending.spirit_spring.granted"), false);
        return true;
    }

    /** Gentle sparkle drifting up from the pale water. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) != 0) return;
        double x = pos.getX() + 0.25 + random.nextDouble() * 0.5;
        double z = pos.getZ() + 0.25 + random.nextDouble() * 0.5;
        level.addParticle(random.nextInt(4) == 0 ? ParticleTypes.END_ROD : ParticleTypes.GLOW,
                x, pos.getY() + 0.85, z, 0.0, 0.012 + random.nextDouble() * 0.01, 0.0);
    }
}
