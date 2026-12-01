package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthArmorRule;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.core.earth.MetalArmorRule;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Earth armor (earth spec #15) drawn ON the body: blocks of the ground's own model, scaled to
 * plates and fixed to the torso (breast, back, belt, sternum ridge), both shoulders and forearms, and
 * both thighs, knees and shins, so the armour reads as stone plates strapped round the bender
 * and follows every pose of every clip. They clap on with a small overshoot a beat after the cast
 * ({@link EarthArmorRule#plateScale}, in step with the plating clip's cross-chest beat). The
 * plates are drawn as dark rock (see {@link #rock}) with a visored helmet, whatever ground they were torn from,
 * see {@link ClientEarthStatuses#armourMaterial}.
 */
public final class ArmorPlatesLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    /** A plate box in the part's own model space, in pixels: centre (x, y, z) and size (x, y, z). */
    record Plate(float cx, float cy, float cz, float sx, float sy, float sz) {
        Plate(double cx, double cy, double cz, double sx, double sy, double sz) {
            this((float) cx, (float) cy, (float) cz, (float) sx, (float) sy, (float) sz);
        }
    }

    static final Plate[] TORSO = {
            new Plate(0, 4.4, -2.9, 8.8, 7.6, 1.9),   // breastplate
            new Plate(0, 4.4, 2.9, 8.8, 7.6, 1.9),    // back plate
            new Plate(0, 11.0, 0, 9.2, 2.4, 5.2),     // belt of rock
            new Plate(0, 2.6, -4.1, 3.2, 3.2, 1.4),   // raised sternum ridge
            new Plate(-4.7, 1.0, 0, 1.8, 2.4, 4.6),   // right collar
            new Plate(4.7, 1.0, 0, 1.8, 2.4, 4.6),    // left collar
    };
    /** Helmet in the head's model space (y runs down, the face looks to -z): a cap, a brow and a jaw guard with a
     *  visor slit between them at eye height, both cheeks and the back. */
    static final Plate[] HEAD = {
            new Plate(0, -6.9, 0, 9.4, 3.2, 9.4),     // cap
            new Plate(0, -4.9, -4.5, 9.0, 1.4, 1.2),  // brow (the slit lies under it)
            new Plate(0, -1.4, -4.5, 9.0, 2.8, 1.2),  // jaw guard
            new Plate(-4.5, -3.2, 0, 1.2, 5.6, 9.0),  // right cheek
            new Plate(4.5, -3.2, 0, 1.2, 5.6, 9.0),   // left cheek
            new Plate(0, -3.2, 4.5, 9.0, 5.6, 1.2),   // back
    };
    static final Plate[] RIGHT_ARM = {
            new Plate(-1.0, -0.8, 0, 6.6, 3.6, 6.6),  // pauldron
            new Plate(-1.0, 6.4, 0, 5.2, 4.8, 5.2),   // vambrace
    };
    static final Plate[] LEFT_ARM = {
            new Plate(1.0, -0.8, 0, 6.6, 3.6, 6.6),
            new Plate(1.0, 6.4, 0, 5.2, 4.8, 5.2),
    };
    static final Plate[] LEG = {
            new Plate(0, 2.8, 0, 5.2, 5.2, 5.2),      // thigh
            new Plate(0, 6.4, -2.9, 3.6, 3.0, 1.6),   // knee guard
            new Plate(0, 9.4, 0, 5.0, 5.0, 5.0),      // greave
    };

    /** Metal Clan plates (metal armor): breast and back plates, collar, belt, pauldrons, bracers, knee and shin guards. */
    static final Plate[] METAL_TORSO = {
            new Plate(0, 4.4, -2.9, 9.0, 7.8, 2.0),   // breastplate
            new Plate(0, 4.4, 2.9, 9.0, 7.8, 2.0),    // back plate
            new Plate(0, 11.0, 0, 9.4, 2.4, 5.4),     // belt
            new Plate(-4.8, 1.0, 0, 1.8, 2.4, 4.8),   // right collar
            new Plate(4.8, 1.0, 0, 1.8, 2.4, 4.8),    // left collar
    };
    static final Plate[] METAL_RIGHT_ARM = {
            new Plate(-1.0, -0.8, 0, 6.8, 3.6, 6.8),  // pauldron
            new Plate(-1.0, 7.0, 0, 5.4, 4.6, 5.4),   // bracer
    };
    static final Plate[] METAL_LEFT_ARM = {
            new Plate(1.0, -0.8, 0, 6.8, 3.6, 6.8),
            new Plate(1.0, 7.0, 0, 5.4, 4.6, 5.4),
    };
    static final Plate[] METAL_LEG = {
            new Plate(0, 6.4, -2.9, 3.8, 3.0, 1.8),   // knee guard
            new Plate(0, 9.6, 0, 5.2, 5.0, 5.2),      // shin guard
    };

    private final BlockRenderDispatcher blocks;

    public ArmorPlatesLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
        this.blocks = Minecraft.getInstance().getBlockRenderer();
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        int id = player.getId();
        if (player.isInvisible()) return;
        if (ClientEarthStatuses.has(id, EarthStatus.METAL_ARMOR)) renderMetal(pose, buffers, light, id, partialTick);
        if (!ClientEarthStatuses.has(id, EarthStatus.EARTH_ARMOR)) return;
        float scale = EarthArmorRule.plateScale(ClientEarthStatuses.armourTicks(id) + partialTick);
        if (scale <= 0f) return;
        BlockState source = ClientEarthStatuses.armourMaterial(id);
        if (source.getRenderShape() != RenderShape.MODEL) return;
        BlockState state = rock(source);
        PlayerModel<AbstractClientPlayer> m = getParentModel();
        plates(pose, buffers, light, state, m.head, HEAD, scale);
        plates(pose, buffers, light, state, m.body, TORSO, scale);
        plates(pose, buffers, light, state, m.rightArm, RIGHT_ARM, scale);
        plates(pose, buffers, light, state, m.leftArm, LEFT_ARM, scale);
        plates(pose, buffers, light, state, m.rightLeg, LEG, scale);
        plates(pose, buffers, light, state, m.leftLeg, LEG, scale);
    }

    private void renderMetal(PoseStack pose, MultiBufferSource buffers, int light, int id, float partialTick) {
        float scale = MetalArmorRule.plateScale(ClientEarthStatuses.metalArmorTicks(id) + partialTick);
        if (scale <= 0f) return;
        BlockState state = Blocks.IRON_BLOCK.defaultBlockState();
        PlayerModel<AbstractClientPlayer> m = getParentModel();
        plates(pose, buffers, light, state, m.body, METAL_TORSO, scale);
        plates(pose, buffers, light, state, m.rightArm, METAL_RIGHT_ARM, scale);
        plates(pose, buffers, light, state, m.leftArm, METAL_LEFT_ARM, scale);
        plates(pose, buffers, light, state, m.rightLeg, METAL_LEG, scale);
        plates(pose, buffers, light, state, m.leftLeg, METAL_LEG, scale);
    }

    /**
     * The worn plates are always dark rock so they stand out of the ground they were torn from (dirt, sand and
     * stone floors alike): cobbled deepslate, or blackstone when the source already is deepslate.
     */
    static BlockState rock(BlockState source) {
        boolean dark = source.is(Blocks.DEEPSLATE) || source.is(Blocks.COBBLED_DEEPSLATE)
                || source.is(Blocks.POLISHED_DEEPSLATE) || source.is(Blocks.DEEPSLATE_BRICKS);
        return (dark ? Blocks.BLACKSTONE : Blocks.COBBLED_DEEPSLATE).defaultBlockState();
    }

    private void plates(PoseStack pose, MultiBufferSource buffers, int light, BlockState state, ModelPart part,
                        Plate[] plates, float scale) {
        pose.pushPose();
        part.translateAndRotate(pose);
        for (Plate p : plates) {
            pose.pushPose();
            // The model's y runs down: turn half a turn about z so the block stands upright.
            // Plates fly in from a little way out while they are still small.
            float out = 1f + Math.max(0f, 1f - scale) * 0.6f;
            pose.translate(p.cx() / 16f * out, p.cy() / 16f * out, p.cz() / 16f * out);
            pose.mulPose(Axis.ZP.rotationDegrees(180f));
            pose.scale(p.sx() / 16f * scale, p.sy() / 16f * scale, p.sz() / 16f * scale);
            pose.translate(-0.5, -0.5, -0.5);
            blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
    }

    /** Puts the layer on both player models (wide and slim). */
    @Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void addLayers(EntityRenderersEvent.AddLayers event) {
            for (String skin : event.getSkins()) {
                PlayerRenderer renderer = event.getSkin(skin);
                if (renderer != null) renderer.addLayer(new ArmorPlatesLayer(renderer));
            }
        }
    }
}
