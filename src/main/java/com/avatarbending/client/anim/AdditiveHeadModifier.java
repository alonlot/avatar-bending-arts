package com.avatarbending.client.anim;

import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractModifier;
import dev.kosmx.playerAnim.core.util.Vec3f;

/**
 * Makes a clip's {@code head} keys an OFFSET on top of where the player is looking, instead of an
 * absolute pose that would freeze the head while a clip (or a long charge loop) plays.
 *
 * <p>playerAnimator samples a keyed part absolutely: {@code KeyframeAnimationPlayer} returns the
 * keyframe value and ignores the incoming vanilla value, so a keyed head would stop following the
 * mouse for the whole clip. This modifier asks the wrapped animation (fades included) for the head
 * with a zero input, which yields exactly the keyed offset (zero when the head is not keyed, a
 * scaled offset while a fade runs) and adds it to the vanilla look rotation and position. Every
 * other part passes through unchanged.
 *
 * <p>It is added as the FIRST modifier of the bending layer ({@link PlayerAnimSetup}), so the
 * fade modifiers that {@code ModifierLayer.replaceAnimationWithFade} appends sit inside it.
 */
public final class AdditiveHeadModifier extends AbstractModifier {

    static final String HEAD = "head";

    @Override
    public Vec3f get3DTransform(String modelName, TransformType type, float tickDelta, Vec3f value0) {
        if (!HEAD.equals(modelName) || type == TransformType.BEND) {
            return super.get3DTransform(modelName, type, tickDelta, value0);
        }
        Vec3f offset = super.get3DTransform(modelName, type, tickDelta, Vec3f.ZERO);
        return value0.add(offset);
    }
}
