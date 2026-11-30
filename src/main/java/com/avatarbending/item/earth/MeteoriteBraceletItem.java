package com.avatarbending.item.earth;

import com.avatarbending.registry.EarthSounds;
import com.avatarbending.world.earth.EarthBenders;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Toph's meteorite bracelet (earth spec 3, 6): meteorite metal vibrates when a latent
 * metalbender is near — the tell that the player is eligible (P-6). The server writes the state
 * into the stack's NBT, which is what the client tooltip and glint read.
 */
public class MeteoriteBraceletItem extends Item {
    public static final String TREMBLING = "Trembling";
    public static final int CHECK_INTERVAL = 40;
    public static final double SENSE_RADIUS = 8.0;

    public MeteoriteBraceletItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player holder) || holder.tickCount % CHECK_INTERVAL != 0) return;
        List<Player> nearby = level.getEntitiesOfClass(Player.class, holder.getBoundingBox().inflate(SENSE_RADIUS));
        updateTremble(stack, holder, nearby);
    }

    public static boolean shouldTremble(Player holder, List<? extends Player> nearby) {
        if (EarthBenders.latentMetalbender(holder)) return true;
        for (Player p : nearby) {
            if (p != holder && p.distanceTo(holder) <= SENSE_RADIUS && EarthBenders.latentMetalbender(p)) return true;
        }
        return false;
    }

    public static boolean updateTremble(ItemStack stack, Player holder, List<? extends Player> nearby) {
        boolean tremble = shouldTremble(holder, nearby);
        CompoundTag tag = stack.getTag();
        boolean was = tag != null && tag.getBoolean(TREMBLING);
        if (was != tremble) stack.getOrCreateTag().putBoolean(TREMBLING, tremble);
        if (tremble && holder.level() instanceof ServerLevel level) {
            EarthSounds.play(level, null, holder.getX(), holder.getY(), holder.getZ(),
                    EarthSounds.BRACELET_TREMBLE, SoundSource.PLAYERS, 0.5f, 1.0f);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, holder.getX(), holder.getY() + 1.0, holder.getZ(),
                    4, 0.25, 0.25, 0.25, 0.02);
        }
        return tremble;
    }

    public static boolean isTrembling(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().getBoolean(TREMBLING);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isTrembling(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(isTrembling(stack)
                ? "tooltip.avatarbending.meteorite_bracelet.trembling"
                : "tooltip.avatarbending.meteorite_bracelet.still").withStyle(ChatFormatting.GRAY));
    }
}
