package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.sound.FireCues;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: "heat an object by touch" - heat control, applied at arm's reach (canon: Baku the
 * blacksmith heating steel between his palms). Fire spec, ability 4, shift variant of
 * {@link FlameKnives} (SHIFT); master spec 5.4's fire heat control.
 *
 * <p>The targeted block is {@code hit.getBlockPos()} of {@link Targeting#raycastBlock} and the REAL
 * hit face goes to {@link FireWorldEdit#heatTransform} (sand/red sand to glass, cobblestone to
 * stone, clay to terracotta; vetoable, one block, never a block entity, no drops). Do not seed this
 * with {@code BlockPos.containing(hitLocation)}: that lands one block off for rays travelling in
 * the negative axis directions (the hit location sits on the block's far face).
 * The cast always plays its glow (so the strike animation runs); sparks only if a block changed.
 */
public class FlameKnivesHeatTouch implements ServerAbility {
    public static final String ID = "avatarbending:flame_knives_heat_touch";

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 4f; }
    @Override public int cooldownTicks() { return FireTimings.cooldown(id()); }
    @Override public String family() { return FlameKnives.ID; }
    @Override public AbilityVariant variant() { return AbilityVariant.SHIFT; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        BlockHitResult hit = Targeting.raycastBlock(player, FlameKnivesMath.TOUCH_RANGE);

        boolean changed = false;
        Vec3 blockCentre = hit.getLocation();
        if (hit.getType() == HitResult.Type.BLOCK) {
            changed = FireWorldEdit.heatTransform(level, player, hit.getBlockPos(), hit.getDirection(),
                    new BlockEditBudget(FlameKnivesMath.TOUCH_MAX_EDITS));
            blockCentre = Vec3.atCenterOf(hit.getBlockPos());
        }

        VfxRamp ramp = FlameKnives.rampFor(ctx);
        Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.8)).add(0, -0.4, 0);
        ctx.vfx().play(FlameKnivesVfx.touch(hand, blockCentre, changed,
                hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : null,
                hit.getType() == HitResult.Type.BLOCK ? Vec3.atLowerCornerOf(hit.getDirection().getNormal()) : null, ramp));

        FireCues.play(level, player, "flame_knives_heat_touch.cast");
        if (changed) {
            FireCues.play(level, hit.getBlockPos(), "flame_knives_heat_touch.impact", SoundSource.BLOCKS);
        }
    }
}
