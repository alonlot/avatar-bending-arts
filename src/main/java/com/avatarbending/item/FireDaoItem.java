package com.avatarbending.item;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import org.jetbrains.annotations.NotNull;

/**
 * Zuko's dao (Fire spec section 5): canon shows firebending <b>channeled down the blades</b>, so a
 * firebender wielding one lands bonus damage and sets the target alight; anyone else holds a
 * plain sword. This is the one weapon with a bending hook. Server side only: the bonus damage is
 * added by {@link FireDaoEvents} (inside the one real hit, so invulnerability frames cannot eat
 * it) and the ignite happens here in {@link #hurtEnemy}, which the server runs only for a hit
 * that actually landed.
 *
 * <p>The bonus is flat and element-gated, not scaled by mastery tier: the spec says only that the
 * dao "scale with bending", and a per-tier curve would be invented numbers.
 */
public class FireDaoItem extends SwordItem {
    /** Added to a firebender's melee hit with a dao in the main hand. */
    public static final float CHANNELED_BONUS_DAMAGE = 2.0f;
    public static final int CHANNELED_IGNITE_SECONDS = 2;

    public FireDaoItem(Tier tier, int attackDamageModifier, float attackSpeedModifier, Properties properties) {
        super(tier, attackDamageModifier, attackSpeedModifier, properties);
    }

    /** True for a server-side player whose element is fire. Anyone else is just swinging a sword. */
    public static boolean isChanneling(LivingEntity attacker) {
        return attacker instanceof ServerPlayer player
                && BenderData.of(player).map(d -> d.state().getElement() == Element.FIRE).orElse(false);
    }

    @Override
    public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
        if (isChanneling(attacker)) {
            target.setSecondsOnFire(CHANNELED_IGNITE_SECONDS);
        }
        return super.hurtEnemy(stack, target, attacker);
    }
}
