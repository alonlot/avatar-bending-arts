package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthEquipmentRules;
import com.avatarbending.registry.EarthArmorMaterials;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/**
 * Earth spec 5 set effects that need no NPC. Server side only; maths in EarthEquipmentRules.
 * LivingHurtEvent fires before armour absorption (Forge's actuallyHurt hook), so the Kyoshi
 * reflection returns a share of the blow as dealt, not as absorbed.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthArmorEffects {
    private static final EquipmentSlot[] ARMOR_SLOTS =
            {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private EarthArmorEffects() {}

    @Nullable
    private static EarthArmorMaterials material(ItemStack stack) {
        return stack.getItem() instanceof ArmorItem armor && armor.getMaterial() instanceof EarthArmorMaterials m ? m : null;
    }

    /** Si Wong head wraps and goggles keep out sand: Plan 3B's Dust Cloud skips blinding this player. */
    public static boolean immuneToDustBlind(Player player) {
        return material(player.getItemBySlot(EquipmentSlot.HEAD)) == EarthArmorMaterials.SI_WONG_SANDBENDER;
    }

    public static boolean wearsBenderHelmet(LivingEntity entity) {
        EarthArmorMaterials m = material(entity.getItemBySlot(EquipmentSlot.HEAD));
        return m != null && m.benderHelmet();
    }

    public static int kyoshiPieces(LivingEntity entity) {
        int n = 0;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (material(entity.getItemBySlot(slot)) == EarthArmorMaterials.KYOSHI_WARRIOR) n++;
        }
        return n;
    }

    static boolean frontal(LivingEntity victim, @Nullable Vec3 source) {
        if (source == null) return false;
        Vec3 look = victim.getViewVector(1f);
        return EarthEquipmentRules.isFrontal(look.x, look.z, source.x - victim.getX(), source.z - victim.getZ());
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player victim) || victim.level().isClientSide) return;
        DamageSource source = event.getSource();
        boolean front = frontal(victim, source.getSourcePosition());
        float original = event.getAmount();

        float factor = EarthEquipmentRules.helmetShieldFactor(wearsBenderHelmet(victim),
                victim.isShiftKeyDown(), source.is(DamageTypeTags.IS_FIRE), front);

        Entity direct = source.getDirectEntity();
        boolean melee = direct instanceof LivingEntity && direct == source.getEntity()
                && !source.is(DamageTypeTags.IS_PROJECTILE) && !source.is(DamageTypes.THORNS);
        EarthEquipmentRules.Counter counter = EarthEquipmentRules.kyoshiCounter(kyoshiPieces(victim), melee, front);
        factor *= counter.takenFactor();

        if (factor != 1f) event.setAmount(original * factor);
        if (counter.reflectFraction() > 0f && direct instanceof LivingEntity attacker) {
            attacker.hurt(victim.damageSources().thorns(victim), original * counter.reflectFraction());
        }
    }
}
