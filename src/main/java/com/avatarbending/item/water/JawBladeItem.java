package com.avatarbending.item.water;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The jaw blade (water spec 5): the sharpened jawbone and teeth of an arctic wolf. One edge saws,
 * the other scrapes hides, and it amplifies environmental vibrations: held in either hand, every
 * {@link #SENSE_INTERVAL_TICKS} ticks it tells its holder how many mobs or players are moving within
 * {@link #SENSE_RADIUS} blocks and how close the nearest is (action bar). Sneaking muffles an
 * intruder, as it does for vanilla sculk vibrations.
 */
public class JawBladeItem extends WaterMeleeItem {
    public static final int SENSE_RADIUS = 16;
    public static final int SENSE_INTERVAL_TICKS = 40;

    public JawBladeItem(Tier tier, Properties properties) {
        super(tier, 2.0f, -2.0f, properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;
        if (player.tickCount % SENSE_INTERVAL_TICKS != 0) return;
        if (!isHeld(player, stack)) return;
        List<LivingEntity> found = intruders(player, area(player));
        if (found.isEmpty()) return;
        double nearest = found.stream().mapToDouble(e -> Math.sqrt(e.distanceToSqr(player))).min().orElse(0);
        player.displayClientMessage(Component.translatable("message.avatarbending.jaw_blade.sense",
                found.size(), (int) Math.round(nearest)), true);
        GearSounds.play(level, player.getX(), player.getY(), player.getZ(), GearSounds.JAW_BLADE_SENSE, 0.6f, 1.0f);
    }

    /** Held in the main hand or the off hand (the stack itself, not merely another jaw blade). */
    public static boolean isHeld(Player player, ItemStack stack) {
        return player.getMainHandItem() == stack || player.getOffhandItem() == stack;
    }

    /** How many intruders the holder can feel right now, anywhere within {@link #SENSE_RADIUS}. */
    public static int sense(ServerPlayer holder) {
        return senseWithin(holder, area(holder));
    }

    /**
     * {@link #sense} restricted to {@code area} (GameTests pass their own plot, so neighbouring
     * plots never count; drift D-9). The radius and the sneaking rule still apply.
     */
    public static int senseWithin(ServerPlayer holder, AABB area) {
        return intruders(holder, area).size();
    }

    private static AABB area(ServerPlayer holder) {
        return holder.getBoundingBox().inflate(SENSE_RADIUS);
    }

    private static List<LivingEntity> intruders(ServerPlayer holder, AABB area) {
        double r2 = (double) SENSE_RADIUS * SENSE_RADIUS;
        return holder.level().getEntitiesOfClass(LivingEntity.class, area, e ->
                e != holder && e.isAlive() && !e.isSpectator() && !e.isShiftKeyDown()
                        && (e instanceof Mob || e instanceof Player)
                        && e.distanceToSqr(holder) <= r2);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY));
    }
}
