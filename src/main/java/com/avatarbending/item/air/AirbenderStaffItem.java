package com.avatarbending.item.air;

import com.avatarbending.core.air.GliderController;
import com.avatarbending.core.air.StaffFocus;
import com.avatarbending.core.air.StaffWear;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The glider staff (Air spec §3): item, quarterstaff, focus, and the key into GliderController.
 * <ul>
 *   <li>Sneak + use: snap all four wings open or shut. Snapping them open in mid-air catches the
 *       wind at once (an airbender starts gliding); snapping them shut mid-flight ends the glide.</li>
 *   <li>Use while open: launch on a burst of wind (airbenders only, chi).</li>
 *   <li>Hold use while closed: spin it (deflect in front on the ground, hover overhead in the air).</li>
 *   <li>Mechanist's glider in the off hand, closed: twist the handle for a snack.</li>
 * </ul>
 * Server-safe: the hanging pose and the open model are driven from client/air, never from here.
 */
public class AirbenderStaffItem extends Item implements AirFocusItem {

    public enum Variant {
        AIRBENDER_STAFF(120, StaffFocus.Kind.AIRBENDER_STAFF, 3.0, false),
        MECHANIST_GLIDER(400, StaffFocus.Kind.MECHANIST_GLIDER, 3.5, true);

        private final int durability;
        private final StaffFocus.Kind focus;
        private final double meleeDamage;
        private final boolean dispensesSnacks;

        Variant(int durability, StaffFocus.Kind focus, double meleeDamage, boolean dispensesSnacks) {
            this.durability = durability;
            this.focus = focus;
            this.meleeDamage = meleeDamage;
            this.dispensesSnacks = dispensesSnacks;
        }

        public int durability() { return durability; }
        public StaffFocus.Kind focus() { return focus; }
        public double meleeDamage() { return meleeDamage; }
        public boolean dispensesSnacks() { return dispensesSnacks; }
    }

    public static final String OPEN_TAG = "Open";
    public static final double ATTACK_SPEED = -2.8;
    private static final int USE_DURATION = 72000;

    private final Variant variant;
    private final Multimap<Attribute, AttributeModifier> mainHandModifiers;

    public AirbenderStaffItem(Properties properties, Variant variant) {
        super(properties.durability(variant.durability()));
        this.variant = variant;
        this.mainHandModifiers = ImmutableMultimap.of(
                Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Staff modifier",
                        variant.meleeDamage(), AttributeModifier.Operation.ADDITION),
                Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Staff modifier",
                        ATTACK_SPEED, AttributeModifier.Operation.ADDITION));
    }

    public Variant variant() { return variant; }

    public static boolean isOpen(ItemStack stack) {
        return stack.getItem() instanceof AirbenderStaffItem && stack.hasTag() && stack.getTag().getBoolean(OPEN_TAG);
    }

    public static void setOpen(ItemStack stack, boolean open) {
        stack.getOrCreateTag().putBoolean(OPEN_TAG, open);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {                       // "all four wings... with a single snap"
            if (!level.isClientSide && player instanceof ServerPlayer sp) GliderController.snap(sp, stack);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (variant.dispensesSnacks() && hand == InteractionHand.OFF_HAND && !isOpen(stack)) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) GliderController.dispenseSnack(sp, this);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (isOpen(stack)) {
            if (level.isClientSide) return InteractionResultHolder.success(stack);
            boolean launched = player instanceof ServerPlayer sp && GliderController.tryLaunch(sp);
            return launched ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);                         // spin the closed staff
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) { return USE_DURATION; }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.NONE; }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (!level.isClientSide && entity instanceof ServerPlayer player && !isOpen(stack)) {
            GliderController.spinTick(player);
        }
    }

    /** "Hitting people with it is the wrong way to use it": melee wears it down. */
    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(StaffWear.MELEE_WEAR, attacker, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? mainHandModifiers : super.getDefaultAttributeModifiers(slot);
    }

    /** Snapping the wings (an NBT change) must not replay the hand's re-equip dip. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }

    @Override
    public StaffFocus.Kind focusKind(ItemStack stack) {
        return isOpen(stack) ? StaffFocus.Kind.NONE : variant.focus();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(isOpen(stack)
                ? "tooltip.avatarbending.glider_staff.open" : "tooltip.avatarbending.glider_staff.closed")
                .withStyle(ChatFormatting.GRAY));
        if (variant.dispensesSnacks()) {
            tooltip.add(Component.translatable("tooltip.avatarbending.glider_staff.snack_handle")
                    .withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("tooltip.avatarbending.glider_staff.wrong_use")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
