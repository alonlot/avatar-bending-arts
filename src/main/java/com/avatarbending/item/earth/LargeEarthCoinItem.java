package com.avatarbending.item.earth;

import com.avatarbending.entity.earth.LargeEarthCoinEntity;
import com.avatarbending.registry.EarthSounds;
import com.avatarbending.world.earth.EarthBenders;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Places, stacks or (earthbenders only) throws a large earth coin (P-9). */
public class LargeEarthCoinItem extends Item {
    public static final double PLACE_REACH = 5.0;

    public LargeEarthCoinItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        if (placeOrThrow(level, player) == null) return InteractionResultHolder.fail(stack);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }

    @Nullable
    public static LargeEarthCoinEntity placeOrThrow(Level level, Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(PLACE_REACH));
        AABB sweep = player.getBoundingBox().expandTowards(look.scale(PLACE_REACH)).inflate(1.0);
        EntityHitResult onCoin = ProjectileUtil.getEntityHitResult(level, player, eye, end, sweep,
                e -> e instanceof LargeEarthCoinEntity);

        LargeEarthCoinEntity coin;
        if (onCoin != null && onCoin.getEntity() instanceof LargeEarthCoinEntity base) {
            // Stacked into a makeshift lookout tower: same orientation, resting on the coin below.
            coin = LargeEarthCoinEntity.create(level, new Vec3(base.getX(), base.getBoundingBox().maxY, base.getZ()),
                    base.getYRot(), base.isFlat());
        } else {
            BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
            if (hit.getType() == HitResult.Type.BLOCK) {
                BlockPos at = hit.getBlockPos().relative(hit.getDirection());
                coin = LargeEarthCoinEntity.create(level, Vec3.atBottomCenterOf(at), player.getYRot(), player.isShiftKeyDown());
            } else if (EarthBenders.isEarthbender(player)) {
                coin = LargeEarthCoinEntity.create(level,
                        eye.add(look.scale(2.0)).subtract(0, LargeEarthCoinEntity.HEIGHT / 2, 0), player.getYRot(), false);
                if (!fits(level, coin)) return null;
                level.addFreshEntity(coin);
                coin.hurl(player, look);
                return coin;
            } else {
                player.displayClientMessage(Component.translatable("message.avatarbending.large_coin_needs_bender"), true);
                return null;
            }
        }
        if (!fits(level, coin)) return null;
        level.addFreshEntity(coin);
        EarthSounds.play(level, null, coin.getX(), coin.getY(), coin.getZ(), EarthSounds.LARGE_COIN_PLACE,
                SoundSource.BLOCKS, 1.0f, 1.0f);
        return coin;
    }

    /**
     * Room for the coin. {@code Level#noCollision} counts every entity whose box, inflated by 1e-7,
     * merely TOUCHES the test box, so a coin flush against its neighbour (a wall) or resting on the
     * coin below (a tower) would be refused; the test box is shrunk by 1e-4 so touching is allowed
     * and overlapping is not.
     */
    static boolean fits(Level level, LargeEarthCoinEntity coin) {
        return level.noCollision(coin, coin.getBoundingBox().deflate(1.0E-4));
    }

    @Override
    public void appendHoverText(net.minecraft.world.item.ItemStack stack, @org.jetbrains.annotations.Nullable Level level,
                                java.util.List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.avatarbending.large_earth_coin")
                .withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
