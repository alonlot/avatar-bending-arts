package com.avatarbending.item.earth;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraftforge.common.ForgeMod;

import java.util.UUID;

/**
 * Earth Kingdom melee weapons (earth spec 6) whose profile fits neither SwordItem nor AxeItem:
 * damage and speed are set directly, and long weapons add real entity reach through Forge's
 * {@code forge:entity_reach} attribute. The modifier map is built on first use, not in the
 * constructor, because items register before the attribute RegistryObject is guaranteed bound.
 */
public class EarthMeleeWeaponItem extends TieredItem {
    public static final UUID REACH_UUID = UUID.fromString("5f2d4a8e-3b1c-4e6f-9a7d-2c8b1e0f4a31");
    public static final UUID KNOCKBACK_UUID = UUID.fromString("9c41e2b7-5d38-4f0a-8e16-3b7d2a9c0f52");

    private final float attackDamage;
    private final float attackSpeed;
    private final double reachBonus;
    private final double knockbackBonus;
    private Multimap<Attribute, AttributeModifier> mainHand;

    public EarthMeleeWeaponItem(Tier tier, float attackDamage, float attackSpeed, double reachBonus, Properties properties) {
        this(tier, attackDamage, attackSpeed, reachBonus, 0.0, properties);
    }

    /** {@code knockbackBonus} adds {@code generic.attack_knockback}: heavy blunt heads throw a
     *  target back (Gow's war hammers send soldiers flying). */
    public EarthMeleeWeaponItem(Tier tier, float attackDamage, float attackSpeed, double reachBonus,
                                double knockbackBonus, Properties properties) {
        super(tier, properties);
        this.attackDamage = attackDamage;
        this.attackSpeed = attackSpeed;
        this.reachBonus = reachBonus;
        this.knockbackBonus = knockbackBonus;
    }

    public double knockbackBonus() {
        return knockbackBonus;
    }

    public double reachBonus() {
        return reachBonus;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) return super.getDefaultAttributeModifiers(slot);
        if (mainHand == null) {
            ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
            b.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier",
                    attackDamage + getTier().getAttackDamageBonus(), AttributeModifier.Operation.ADDITION));
            b.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier",
                    attackSpeed, AttributeModifier.Operation.ADDITION));
            if (reachBonus != 0.0) {
                b.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH_UUID, "Weapon reach",
                        reachBonus, AttributeModifier.Operation.ADDITION));
            }
            if (knockbackBonus != 0.0) {
                b.put(Attributes.ATTACK_KNOCKBACK, new AttributeModifier(KNOCKBACK_UUID, "Weapon knockback",
                        knockbackBonus, AttributeModifier.Operation.ADDITION));
            }
            mainHand = b.build();
        }
        return mainHand;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }
}
