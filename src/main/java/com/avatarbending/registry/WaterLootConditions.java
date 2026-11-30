package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.loot.water.BloodbendingEnabledCondition;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Plan C's loot condition types: an own DeferredRegister, registered once from
 *  {@link WaterWorldRegistries#bootstrap()} (AM-5, ruling P-10). */
public final class WaterLootConditions {

    public static final DeferredRegister<LootItemConditionType> CONDITIONS =
            DeferredRegister.create(Registries.LOOT_CONDITION_TYPE, AvatarBending.MODID);

    public static final RegistryObject<LootItemConditionType> BLOODBENDING_ENABLED = CONDITIONS.register(
            "bloodbending_enabled", () -> new LootItemConditionType(new BloodbendingEnabledCondition.Serializer()));

    private WaterLootConditions() {}
}
