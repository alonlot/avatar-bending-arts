package com.avatarbending.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Vanishable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeMod;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * The Fire Nation's heavy and long-hafted melee weapons (Fire spec section 5): dadao, spear, jii
 * and kanabo. They do not map onto vanilla's Sword/Axe formulas, so their attack attributes are
 * set directly, using vanilla's own base-damage and base-speed modifier ids so the tooltip shows
 * them as the weapon's real stats ("10 Attack Damage") rather than as a bonus line.
 *
 * <p>Reach: the spear and jii are long-hafted, so they carry a {@link ForgeMod#ENTITY_REACH}
 * modifier. Forge 47.4.23 enforces that attribute on both sides (the client's picker and the
 * server's interact check), so it is a real extension of range and not just flavour. The plan's
 * draft said 1.20.1 had no reach attribute; Forge adds one, and this uses it.
 */
public class HeavyWeaponItem extends TieredItem implements Vanishable {
    /** Only the reach modifier needs an id of our own; damage and speed use Item's base ids. */
    private static final UUID REACH_UUID = UUID.fromString("5d0f6c1e-7a3b-4f52-9b8e-1c4a2e7d9f30");

    private final float damageModifier;
    private final float speedModifier;
    private final double reachBonus;
    /** Built on first use: ForgeMod's attribute registry object may not be bound yet at construction. */
    private volatile Multimap<Attribute, AttributeModifier> attributes;

    /**
     * @param attackDamage extra damage on top of the tier's own bonus (the player's base 1.0 is added by the game)
     * @param attackSpeed  speed modifier added to the player's base 4.0
     * @param reachBonus   added to the base entity reach of 3.0; 0 for none
     */
    public HeavyWeaponItem(Tier tier, float attackDamage, float attackSpeed, double reachBonus,
                           Properties properties) {
        super(tier, properties);
        this.damageModifier = attackDamage + tier.getAttackDamageBonus();
        this.speedModifier = attackSpeed;
        this.reachBonus = reachBonus;
    }

    @Override
    public @NotNull Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(@NotNull EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) return super.getDefaultAttributeModifiers(slot);
        Multimap<Attribute, AttributeModifier> built = attributes;
        if (built == null) {
            ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
            b.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID,
                    "Weapon modifier", damageModifier, AttributeModifier.Operation.ADDITION));
            b.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID,
                    "Weapon modifier", speedModifier, AttributeModifier.Operation.ADDITION));
            if (reachBonus != 0.0) {
                b.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH_UUID,
                        "Weapon modifier", reachBonus, AttributeModifier.Operation.ADDITION));
            }
            built = b.build();
            attributes = built;
        }
        return built;
    }

    /** A TieredItem does not wear on hit by itself (SwordItem does), so do it here. */
    @Override
    public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }

    /** Like a sword: a creative player swinging it does not break the block they aim at. */
    @Override
    public boolean canAttackBlock(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos,
                                  @NotNull Player player) {
        return !player.isCreative();
    }
}
