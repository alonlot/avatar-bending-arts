package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.entity.GatePanelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Air temple block entities (ruling R-REGISTRIES). Later tasks append. */
public final class AirBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, AvatarBending.MODID);

    public static final RegistryObject<BlockEntityType<GatePanelBlockEntity>> GATE_PANEL =
            BLOCK_ENTITIES.register("gate_panel",
                    () -> BlockEntityType.Builder.of(GatePanelBlockEntity::new, AirBlocks.GATE_PANEL.get()).build(null));

    private AirBlockEntities() {}
    public static final RegistryObject<BlockEntityType<com.avatarbending.block.air.entity.AirballGoalBlockEntity>> AIRBALL_GOAL =
            BLOCK_ENTITIES.register("airball_goal", () -> BlockEntityType.Builder.of(
                    com.avatarbending.block.air.entity.AirballGoalBlockEntity::new, AirBlocks.AIRBALL_GOAL.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.avatarbending.block.air.entity.AirDoorLockBlockEntity>> AIR_DOOR_LOCK =
            BLOCK_ENTITIES.register("air_door_lock", () -> BlockEntityType.Builder.of(
                    com.avatarbending.block.air.entity.AirDoorLockBlockEntity::new, AirBlocks.AIR_DOOR_LOCK.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.avatarbending.block.air.entity.PresidingMasterBlockEntity>> PRESIDING_MASTER =
            BLOCK_ENTITIES.register("presiding_master", () -> BlockEntityType.Builder.of(
                    com.avatarbending.block.air.entity.PresidingMasterBlockEntity::new, AirBlocks.PRESIDING_MASTER.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.avatarbending.block.air.entity.SandPaintingBlockEntity>> SAND_PAINTING =
            BLOCK_ENTITIES.register("sand_painting", () -> BlockEntityType.Builder.of(
                    com.avatarbending.block.air.entity.SandPaintingBlockEntity::new, AirBlocks.SAND_PAINTING.get()).build(null));
}
