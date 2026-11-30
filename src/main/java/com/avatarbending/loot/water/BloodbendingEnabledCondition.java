package com.avatarbending.loot.water;

import com.avatarbending.config.BloodbendingSwitch;
import com.avatarbending.registry.WaterLootConditions;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;

/**
 * Loot condition {@code avatarbending:bloodbending_enabled} (ruling P-7: "when false the scroll
 * never generates"). Evaluated when a chest's loot is rolled -- i.e. when a player first opens it
 * -- so it always reads the live server config, never a stale load-time value
 * ({@code WaterConfig.bloodbendingEnabled()} falls back to the default before the config loads).
 */
public final class BloodbendingEnabledCondition implements LootItemCondition {

    public static final BloodbendingEnabledCondition INSTANCE = new BloodbendingEnabledCondition();

    private BloodbendingEnabledCondition() {}

    @Override
    public LootItemConditionType getType() {
        return WaterLootConditions.BLOODBENDING_ENABLED.get();
    }

    @Override
    public boolean test(LootContext context) {
        return BloodbendingSwitch.enabled();
    }

    public static final class Serializer
            implements net.minecraft.world.level.storage.loot.Serializer<BloodbendingEnabledCondition> {
        @Override
        public void serialize(JsonObject json, BloodbendingEnabledCondition condition, JsonSerializationContext context) {
        }

        @Override
        public BloodbendingEnabledCondition deserialize(JsonObject json, JsonDeserializationContext context) {
            return INSTANCE;
        }
    }
}
