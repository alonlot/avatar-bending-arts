package com.avatarbending.client.water;

import com.avatarbending.AvatarBending;
import com.mojang.datafixers.util.Pair;
import net.minecraft.client.model.ListModel;
import net.minecraft.client.model.RaftModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.vehicle.Boat;

/**
 * The swamp skiff (ruling B-12): vanilla's flat raft hull geometry with the skiff's own texture
 * (dark swamp wood, moss, vine lashings), so it never reads as a vanilla bamboo raft.
 */
public class SwampSkiffRenderer extends BoatRenderer {
    public static final ResourceLocation TEXTURE =
            new ResourceLocation(AvatarBending.MODID, "textures/entity/swamp_skiff.png");

    private final Pair<ResourceLocation, ListModel<Boat>> skiff;

    public SwampSkiffRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, false);
        skiff = Pair.of(TEXTURE, new RaftModel(ctx.bakeLayer(ModelLayers.createBoatModelName(Boat.Type.BAMBOO))));
    }

    @Override
    public Pair<ResourceLocation, ListModel<Boat>> getModelWithLocation(Boat boat) {
        return skiff;
    }

    @Override
    public ResourceLocation getTextureLocation(Boat boat) {
        return TEXTURE;
    }
}
