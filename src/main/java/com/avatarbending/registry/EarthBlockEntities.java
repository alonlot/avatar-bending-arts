package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.BadgermoleTrialControllerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Earth block entity types. Registered ONCE on the mod bus in {@code AvatarBending} (earth block);
 * other earth lanes add their types here in place, never a second {@code register(modBus)} line
 * (ruling P-32).
 */
public final class EarthBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, AvatarBending.MODID);

    // ---- earth world lane: the badgermole cavern --------------------------------------------

    public static final RegistryObject<BlockEntityType<BadgermoleTrialControllerBlockEntity>> BADGERMOLE_TRIAL_CONTROLLER =
            BLOCK_ENTITIES.register("badgermole_trial_controller", () -> BlockEntityType.Builder.of(
                    BadgermoleTrialControllerBlockEntity::new, EarthBlocks.BADGERMOLE_TRIAL_CONTROLLER.get()).build(null));

    private EarthBlockEntities() {}
}
