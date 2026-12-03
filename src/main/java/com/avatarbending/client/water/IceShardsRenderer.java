package com.avatarbending.client.water;

import com.avatarbending.core.water.IceShardRules;
import com.avatarbending.entity.water.IceShardsConstruct;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Draws the pointed ice shards of {@link IceShardsConstruct}: faceted four-sided crystals ({@link WaterMeshes#crystal})
 * thrust up out of the ground, each grown in over a few ticks and shrunk away at the end. The first shard of a spire
 * or a column cap is a tall cone over the whole block stack, so the silhouette is one point even where the blocks are
 * square.
 */
public class IceShardsRenderer extends EntityRenderer<IceShardsConstruct> {
    private static final float BACK = 0.12f;

    public IceShardsRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0f;
    }

    @Override
    public boolean shouldRender(IceShardsConstruct entity, Frustum frustum, double x, double y, double z) {
        return true; // a spire is far taller than its entity box
    }

    @Override
    public ResourceLocation getTextureLocation(IceShardsConstruct entity) { return InventoryMenu.BLOCK_ATLAS; }

    @Override
    public void render(IceShardsConstruct e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        light = LightTexture.FULL_BRIGHT; // the entity stands inside its own ice blocks: its own light level is black
        Vec3 origin = e.getPosition(partial);
        Vec3 cam = this.entityRenderDispatcher.camera.getPosition().subtract(origin);
        double age = e.tickCount + partial;
        IceShardRules.Kind kind = e.kind();
        int growTicks = switch (kind) { case SPIRE -> 6; case ROW -> 4; case RING -> com.avatarbending.core.water.IcePrisonRules.RING_GROW_TICKS; case COLUMN -> 3; };
        double fade = IceShardRules.fade(age, e.totalTicks(), IceShardsConstruct.FADE_TICKS);
        List<IceShardRules.Shard> shards = IceShardRules.shards(kind, e.param(), e.heading(), e.getId());
        for (int i = 0; i < shards.size(); i++) {
            IceShardRules.Shard s = shards.get(i);
            // the leading cone leaps up first; the lean shards and ring follow a tick apart
            double stagger = kind == IceShardRules.Kind.RING ? com.avatarbending.core.water.IcePrisonRules.ringStagger(i, shards.size()) : (i == 0 || kind == IceShardRules.Kind.ROW ? 0 : 1.0 + 0.4 * i);
            double g = IceShardRules.grow(age - stagger, growTicks) * fade;
            if (g < 0.02) continue;
            float length = (float) (s.length() * g);
            float scale = length / (1f + BACK);
            float width = (float) (s.radius() * (0.45 + 0.55 * g)) * (1f + BACK) / (length * 0.97f);
            WaterMeshes.Mesh mesh = WaterMeshes.crystal(e.getId() * 31L + i, 4, 1f, BACK, width, width);
            Vec3 dir = new Vec3(s.dx(), s.dy(), s.dz());
            Vec3 centre = new Vec3(s.ox(), s.oy(), s.oz()).add(dir.scale(BACK * scale));
            WaterBodyRenderer.ice(pose, buffers, light, centre, mesh, scale, dir, 0.7f * i, cam);
        }
        super.render(e, yaw, partial, pose, buffers, light);
    }
}
