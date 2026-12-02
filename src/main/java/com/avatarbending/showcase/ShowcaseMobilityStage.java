package com.avatarbending.showcase;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Staging extras for the air MOBILITY takes (dev tooling, appended to the recorder): a pool for
 * Wind Run's water run, a close dummy for the Air Scooter's passenger, a stand of timber for the air
 * wheel to cut. Called by {@link ShowcaseStage#stage} after the dummies are placed; the next take's
 * arena reset reverts every block placed here.
 */
public final class ShowcaseMobilityStage {
    private ShowcaseMobilityStage() {}

    /**
     * Ends whatever air channel, ride or hover the caster still has from the previous take (a spout,
     * a board, a scooter ball) so every take starts on the ground. Called before the caster is staged.
     */
    static void resetCaster(net.minecraft.server.level.ServerPlayer player) {
        com.avatarbending.core.BenderData.of(player).ifPresent(d -> com.avatarbending.ability.air.AirChannels.stopAll(
                player, d.state(), com.avatarbending.core.air.bending.ChannelRules.EndReason.FINISHED));
        com.avatarbending.ability.air.AirMotion.forget(player);
        player.stopRiding();
    }

    /**
     * The unassisted-flight take: a SURVIVAL airbender who has cleared all thirty-six tiers, carries
     * nothing and has never killed (R-FLIGHT), with nothing equipped (the recorder's bend tap does
     * nothing); flight is granted at once so the scripted double-tap of jump takes off.
     */
    static void afterCaster(net.minecraft.server.level.ServerPlayer player, ShowcaseRoster.Take take) {
        ShowcaseSpiritHold.arm(take.abilityId().startsWith("avatarbending:spiritual_projection")); // recorder staging: hold the ghost by the target
        if (!ShowcaseMotion.PROFILE_FLIGHT.equals(take.profile())) return;
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        com.avatarbending.core.air.AirData.of(player).ifPresent(d -> {
            d.state().setClearedTierCount(com.avatarbending.core.air.AirState.TIER_COUNT);
            d.state().setAttachment(0f);
        });
        com.avatarbending.core.BenderData.of(player).ifPresent(d -> d.state().restoreEquipped(""));
        com.avatarbending.core.BenderCapability.sync(player);
        com.avatarbending.ability.air.AirFlight.evaluate(player);
    }

    static void apply(ServerLevel level, int y0, String profile) {
        int cx = ShowcaseStage.CASTER_X, cz = ShowcaseStage.CASTER_Z;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        switch (profile) {
            case ShowcaseMotion.PROFILE_WATER_AHEAD -> {
                // To the caster's right (toward the camera) and ahead: flat water flush with the floor.
                for (int x = -7; x <= -1; x++) {
                    for (int z = 2; z <= 17; z++) {
                        set(level, p.set(cx + x, y0, cz + z), Blocks.WATER.defaultBlockState());
                        set(level, p.set(cx + x, y0 - 1, cz + z), Blocks.WATER.defaultBlockState());
                        set(level, p.set(cx + x, y0 - 2, cz + z), Blocks.STONE.defaultBlockState());
                    }
                }
            }
            case ShowcaseMotion.PROFILE_CLOSE_DUMMY -> {
                // The run goes through open floor: the stage's own dummies are taken off the lane (recorder staging only).
                for (Mob dummy : level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(cx - 20, y0 - 2, cz - 20, cx + 20, y0 + 6, cz + 30),
                        m -> m.getCustomName() != null && m.getCustomName().getString().startsWith("dummy"))) {
                    dummy.discard();
                }
                Mob mob = EntityType.HUSK.create(level);
                if (mob != null) {
                    mob.moveTo(cx + 0.5, y0 + 1, cz + 2.5, 180f, 0f);
                    mob.setYHeadRot(180f);
                    mob.setYBodyRot(180f);
                    mob.setPersistenceRequired();
                    mob.setSilent(true);
                    mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
                    mob.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(0.0);
                    mob.setCustomName(Component.literal("passenger"));
                    level.addFreshEntity(mob);
                }
            }
            case ShowcaseMotion.PROFILE_TIMBER_AHEAD -> {
                // Two trunks and a hedge across the line, short of the first dummy.
                for (int y = 1; y <= 3; y++) {
                    set(level, p.set(cx, y0 + y, cz + 3), Blocks.OAK_LOG.defaultBlockState());
                    set(level, p.set(cx - 1, y0 + y, cz + 5), Blocks.BIRCH_LOG.defaultBlockState());
                }
                for (int x = -2; x <= 2; x++) {
                    set(level, p.set(cx + x, y0 + 1, cz + 4), Blocks.OAK_LEAVES.defaultBlockState());
                    set(level, p.set(cx + x, y0 + 2, cz + 4), Blocks.OAK_LEAVES.defaultBlockState());
                }
            }
            default -> { }
        }
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }
}
