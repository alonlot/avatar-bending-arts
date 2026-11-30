package com.avatarbending.item.water;

import com.avatarbending.core.water.BetrothalRules;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.culture.water.Betrothal;
import com.avatarbending.culture.water.BetrothalData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * A betrothal necklace (blue stone pendant on a navy choker) or armband (Akuudan and
 * Tayagum's, so the item is not gendered) - water spec 5 and 6. Hand-carved: crafting stamps
 * the carver; sneak-use cycles the carved motif; use on another player to propose.
 */
public class BetrothalItem extends Item {
    public static final String CARVER = "Carver";
    public static final String MOTIF = "Motif";
    public static final String GIVER = "Giver";
    public static final String RECIPIENT = "Recipient";
    public static final String HEIRLOOM = "Heirloom";

    public BetrothalItem(Properties properties) {
        super(properties);
    }

    public static String carver(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getString(CARVER) : "";
    }

    public static String motif(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getString(MOTIF) : "";
    }

    public static boolean isGiven(ItemStack stack) {
        return stack.hasTag() && stack.getTag().contains(RECIPIENT);
    }

    public static void stampBond(ItemStack stack, String giver, String recipient) {
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.contains(CARVER)) tag.putString(CARVER, giver);
        if (!tag.contains(MOTIF)) tag.putString(MOTIF, BetrothalRules.MOTIFS.get(0));
        tag.putString(GIVER, giver);
        tag.putString(RECIPIENT, recipient);
    }

    /** An inherited pendant (Plan C's Southern-village loot uses the same NBT via set_nbt). */
    public static ItemStack heirloom(Item item, String carver, String motif) {
        ItemStack stack = new ItemStack(item);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(CARVER, carver);
        tag.putString(MOTIF, motif);
        tag.putBoolean(HEIRLOOM, true);
        return stack;
    }

    @Override
    public void onCraftedBy(ItemStack stack, Level level, Player player) {
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.contains(CARVER)) tag.putString(CARVER, player.getGameProfile().getName());
        if (!tag.contains(MOTIF)) tag.putString(MOTIF, BetrothalRules.MOTIFS.get(0));
        if (!level.isClientSide) GearSounds.play(player, GearSounds.BETROTHAL_CARVE);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Player)) return InteractionResult.PASS;
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer giver) || !(target instanceof ServerPlayer recipient)) return InteractionResult.PASS;
        if (isGiven(stack)) {
            giver.displayClientMessage(Component.translatable("message.avatarbending.betrothal.already_given"), true);
            return InteractionResult.FAIL;
        }
        Betrothal.BondResult result = Betrothal.bond(giver, recipient, stack);
        if (result != Betrothal.BondResult.BONDED) {
            giver.displayClientMessage(Component.translatable(
                    "message.avatarbending.betrothal." + result.name().toLowerCase(Locale.ROOT)), true);
            return InteractionResult.FAIL;
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) return InteractionResultHolder.success(stack);
        if (player.isShiftKeyDown() && !isGiven(stack)) {
            String next = BetrothalRules.nextMotif(stack.getOrCreateTag().getString(MOTIF));
            stack.getOrCreateTag().putString(MOTIF, next);
            GearSounds.play(player, GearSounds.BETROTHAL_CARVE);
            serverPlayer.displayClientMessage(Component.translatable("message.avatarbending.betrothal.motif",
                    Component.translatable("motif.avatarbending." + next)), true);
            return InteractionResultHolder.success(stack);
        }
        if (WaterProfiles.get(serverPlayer).getBetrothedTo() == null) {
            serverPlayer.displayClientMessage(Component.translatable("message.avatarbending.betrothal.unbound"), true);
        } else {
            BetrothalData.get(serverPlayer.server).markerFor(serverPlayer.getUUID()).ifPresentOrElse(
                    marker -> serverPlayer.displayClientMessage(Betrothal.markerMessage(marker), false),
                    () -> serverPlayer.displayClientMessage(Component.translatable("message.avatarbending.betrothal.safe"), true));
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (!stack.hasTag()) return;
        CompoundTag tag = stack.getTag();
        if (tag.contains(CARVER)) tooltip.add(Component.translatable("tooltip.avatarbending.betrothal.carver", tag.getString(CARVER)));
        if (tag.contains(MOTIF)) tooltip.add(Component.translatable("motif.avatarbending." + tag.getString(MOTIF)));
        if (tag.getBoolean(HEIRLOOM)) tooltip.add(Component.translatable("tooltip.avatarbending.betrothal.heirloom"));
        if (tag.contains(RECIPIENT)) tooltip.add(Component.translatable("tooltip.avatarbending.betrothal.given",
                tag.getString(GIVER), tag.getString(RECIPIENT)));
    }
}
