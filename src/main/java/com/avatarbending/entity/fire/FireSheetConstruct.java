package com.avatarbending.entity.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.fire.FireSheetMath;
import com.avatarbending.ability.fire.LegFormsMath;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A flat sheet of fire that TRAVELS along the ground (the kick wave of Leg Forms and the thrown
 * crescent of Fire Blade): a piercing {@link FireProjectileConstruct} (ruling R-PROJ) that cuts
 * through every creature on its path, hitting each once, stops at the first wall, and edits no
 * block (no vanilla fire is ever placed). It differs from the disc in its hit box: a creature's
 * box is grown by half the sheet's width sideways and by half its height
 * vertically ({@link #hitInflation}), so a 3 block wide, 0.8 block high sheet hurts what is in
 * its corridor and nothing beside or above it.
 *
 * <p>Subclasses only name the sheet's size, its shove and its look.
 */
public abstract class FireSheetConstruct extends FireProjectileConstruct {

    protected FireSheetConstruct(EntityType<? extends FireSheetConstruct> type, Level level) {
        super(type, level);
    }

    /** Width of the sheet, blocks. */
    protected abstract double sheetWidth();

    /** Height of the sheet, blocks. */
    protected abstract double sheetHeight();

    /** Horizontal shove along the travel on a landed hit, blocks per tick; 0 for none. */
    protected double knockback() { return 0.0; }

    /** Lift added with the shove. */
    protected double lift() { return 0.0; }

    @Override
    protected boolean pierces() { return true; }

    @Override
    protected boolean ignitesBlocks() { return false; }

    @Override
    protected Vec3 hitInflation(float radius) {
        Vec3 d = params() == null ? new Vec3(0, 0, 1) : params().direction();
        double[] g = FireSheetMath.inflation(new double[] {d.x, 0, d.z}, sheetWidth(), sheetHeight());
        return new Vec3(g[0], g[1], g[2]);
    }

    @Override
    protected void onPierced(ServerLevel level, ServerPlayer owner, LivingEntity target) {
        if (knockback() <= 0.0 || params() == null) return;
        Vec3 d = params().direction();
        double resistance = target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        double[] push = LegFormsMath.outwardPush(d.x, d.z, knockback(), lift(), resistance);
        Vec3 now = target.getDeltaMovement();
        // The hit's own vanilla knockback already lifted the creature: cap the total vertical speed at
        // lift() so the shove stays along the ground instead of throwing it into the air.
        double up = Math.min(now.y + push[1], Math.max(lift(), 0.0));
        target.setDeltaMovement(now.x + push[0], up, now.z + push[2]);
        target.hurtMarked = true;
        // The shove is a slide along the ground: a skid, never the central knockdown launch.
        com.avatarbending.server.combat.HitReactions.overrideQueued(target, com.avatarbending.core.combat.HitReaction.SKID);
    }

    /** A wall just ends the sheet: no scorch decal needed on a flat flame. */
    @Override
    protected VfxSpec blockImpactSpec(Vec3 at, Vec3 faceNormal) {
        return VfxSpec.builder().build();
    }
}
