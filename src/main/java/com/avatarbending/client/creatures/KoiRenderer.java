package com.avatarbending.client.creatures;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.creatures.model.KoiModel;
import com.avatarbending.entity.creatures.KoiEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import java.util.EnumMap;
import java.util.Map;

/** Renders koi with their pattern's texture. */
public class KoiRenderer extends MobRenderer<KoiEntity, KoiModel> {
    private static final Map<KoiEntity.Pattern, ResourceLocation> TEXTURES = new EnumMap<>(KoiEntity.Pattern.class);

    static {
        for (KoiEntity.Pattern p : KoiEntity.Pattern.values()) {
            TEXTURES.put(p, ResourceLocation.tryBuild(AvatarBending.MODID, "textures/entity/creatures/koi_" + p.id() + ".png"));
        }
    }

    public KoiRenderer(EntityRendererProvider.Context context) {
        super(context, new KoiModel(context.bakeLayer(CreatureClient.KOI)), 0.2f);
    }

    /** Koi are lit at full brightness so their patterns read through the water. */
    @Override
    protected int getBlockLightLevel(KoiEntity koi, net.minecraft.core.BlockPos pos) {
        return 15;
    }

    @Override
    public ResourceLocation getTextureLocation(KoiEntity koi) {
        return TEXTURES.get(koi.pattern());
    }
}
