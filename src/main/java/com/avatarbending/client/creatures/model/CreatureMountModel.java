package com.avatarbending.client.creatures.model;

import com.avatarbending.entity.creatures.CreatureMount;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Model of a horse-rules mount (ostrich horse, polar bear dog, komodo rhino). The geometry and
 * keyframes are generated per species (rulings C-1/C-2); this class layers them the same way for
 * all: reset, walk + idle (or rear while standing), head look, one-shots (call, attack), and shows
 * the saddle and reins only when saddled.
 */
public class CreatureMountModel<T extends CreatureMount> extends HierarchicalModel<T> {
    /** The species' animations. */
    public record Anims(AnimationDefinition walk, AnimationDefinition idle, AnimationDefinition call,
                        AnimationDefinition attack, AnimationDefinition rear, float walkSpeed, float walkScale) {}

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart saddle;
    private final ModelPart reins;
    private final Anims anims;

    public CreatureMountModel(ModelPart root, Anims anims) {
        this.root = root;
        this.anims = anims;
        this.head = find(root, "head");
        this.saddle = find(root, "saddle");
        this.reins = find(root, "reins");
    }

    private static ModelPart find(ModelPart root, String name) {
        return root.getAllParts().filter(p -> p.hasChild(name)).findFirst()
                .map(p -> p.getChild(name)).orElseThrow(() -> new IllegalStateException("no part " + name));
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(T mount, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                          float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        saddle.visible = mount.isSaddled();
        reins.visible = mount.isSaddled() && mount.isVehicle();
        if (mount.isStanding()) {
            applyStatic(anims.rear());
            animate(mount.idleState, anims.rear(), ageInTicks);
        } else {
            animateWalk(anims.walk(), limbSwing, limbSwingAmount, anims.walkSpeed(), anims.walkScale());
            animate(mount.idleState, anims.idle(), ageInTicks);
        }
        head.yRot += Mth.clamp(netHeadYaw, -40f, 40f) * Mth.DEG_TO_RAD * 0.5f;
        head.xRot += Mth.clamp(headPitch, -25f, 25f) * Mth.DEG_TO_RAD * 0.5f;
        animate(mount.callState, anims.call(), ageInTicks);
        animate(mount.attackState, anims.attack(), ageInTicks);
        if (mount.isBaby()) head.xScale = head.yScale = head.zScale = 1.4f;
    }
}
