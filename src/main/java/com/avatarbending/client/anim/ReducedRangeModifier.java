package com.avatarbending.client.anim;

import com.avatarbending.client.earth.ClientEarthStatuses;
import com.avatarbending.core.earth.EarthArmorRule;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractModifier;
import dev.kosmx.playerAnim.core.util.Vec3f;

/**
 * Earth armor's canon trade (earth spec #15): "while armoured, clips play at reduced range". Once
 * the plates have settled ({@link EarthArmorRule#rangeScale}) every rotation of the arms, legs and
 * torso a clip (or vanilla's own swing) asks for is pulled toward zero, so the stone limits the
 * range of motion. The head and the body's drop are left alone; the assembly clip itself plays at
 * full range because the scale only drops after the plates have clapped on.
 */
public final class ReducedRangeModifier extends AbstractModifier {
    private final net.minecraft.world.entity.Entity player;

    /** The entity id is read at use: a client player gets its server id after it is constructed. */
    public ReducedRangeModifier(net.minecraft.world.entity.Entity player) {
        this.player = player;
    }

    @Override
    public Vec3f get3DTransform(String modelName, TransformType type, float tickDelta, Vec3f value0) {
        Vec3f out = super.get3DTransform(modelName, type, tickDelta, value0);
        if (type != TransformType.ROTATION) return out;
        float k = EarthArmorRule.rangeScale(ClientEarthStatuses.armourTicks(player.getId()));
        if (k >= 1f) return out;
        return switch (modelName) {
            case "rightArm", "leftArm", "rightLeg", "leftLeg" -> new Vec3f(out.getX() * k, out.getY() * k, out.getZ() * k);
            case "torso" -> {
                float t = 0.5f + 0.5f * k;
                yield new Vec3f(out.getX() * t, out.getY() * t, out.getZ() * t);
            }
            default -> out;
        };
    }
}
