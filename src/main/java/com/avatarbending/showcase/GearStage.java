package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.command.air.AirCommand;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.AirData;
import com.avatarbending.core.air.GliderController;
import com.avatarbending.registry.AirItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/**
 * Server half of an air gear take (dev tooling, an append-only extension of the recorder): on the
 * freshly reset arena, makes the recorder's player an airbender with the arrow tattoos and the
 * shaved head (through the same helpers as {@code /bending air tattoo|head}), hands over the gear
 * and, for the glider, builds the raised starting platform. It never opens the wings or launches:
 * the director does that through the real input path.
 */
public final class GearStage {
    /** Glider start: the arena's +x side, near the back; flies +Z, then turns toward -x. */
    public static final int GLIDER_X = 4;
    public static final int GLIDER_Z = -17;

    private GearStage() {}

    public static ShowcaseStage.Placement stage(ServerPlayer player, ShowcaseRoster.Take take, int y0) {
        GearTakes.Spec spec = GearTakes.spec(take).orElseThrow(
                () -> new IllegalArgumentException("no gear take " + take.profile()));
        ServerLevel level = player.serverLevel();
        boolean glider = spec.action().equals("glider");
        double x = glider ? GLIDER_X + 0.5 : ShowcaseStage.CASTER_X + 0.5;
        double z = glider ? GLIDER_Z + 0.5 : ShowcaseStage.CASTER_Z + 0.5;
        double y = y0 + 1 + spec.startHeight();
        if (glider) {
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    level.setBlock(p.set(GLIDER_X + dx, y0 + spec.startHeight(), GLIDER_Z + dz),
                            Blocks.POLISHED_ANDESITE.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }

        // Teleport first, then reset: the player must not carry a glide, a status or fall damage over.
        player.setGameMode(GameType.CREATIVE);
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        player.removeAllEffects();
        player.clearFire();
        player.setHealth(player.getMaxHealth());
        player.getInventory().clearContent();
        if ("glider".equals(spec.action())) ShowcaseStage.dressTrailerCaster(player, Element.AIR); // trailer only
        player.stopRiding();
        AirData.of(player).ifPresent(d -> GliderController.stopGliding(player, d));
        GliderController.forceVanillaPhysics(player);
        player.teleportTo(level, x, y, z, 0f, 0f);
        player.setYHeadRot(0f);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0f;

        BenderData.of(player).ifPresent(data -> {
            data.state().forceElement(Element.AIR);
            data.state().setTier(MasteryTier.MASTER);
            data.state().restoreLearned(Set.of());
            data.state().clearChargeStart();
            data.state().cooldowns().clear();
            data.state().chi().setFraction(1f);
        });
        BenderCapability.sync(player);
        // The look every gear take shows: arrow tattoos and the shaved head.
        AirCommand.setTattooed(player, true);
        AirCommand.setHeadStyle(player, "shaved");

        switch (spec.action()) {
            case "glider" -> player.getInventory().setItem(0, new ItemStack(AirItems.AIRBENDER_STAFF.get()));
            case "items" -> {
                player.getInventory().setItem(0, new ItemStack(AirItems.METAL_FANS.get()));
                player.getInventory().setItem(1, new ItemStack(AirItems.AIRBENDER_STAFF.get()));
            }
            default -> { }
        }
        player.getInventory().selected = 0;
        AvatarBending.LOGGER.info("Showcase staged gear take {} at {},{},{}", take.label(), x, y, z);
        return new ShowcaseStage.Placement(x, y, z, 0f, 0f);
    }
}
