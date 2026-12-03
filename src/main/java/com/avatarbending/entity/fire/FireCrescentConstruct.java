package com.avatarbending.entity.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.fire.FireSheetMath;
import com.avatarbending.ability.fire.FireSheetVfx;
import com.avatarbending.registry.FireEntities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Fire Blade's thrown crescent (canon: Zuko's two-arm swing in a horse stance throws a broad flat
 * crescent of flame): the horizontal crescent that wrapped round the caster's waist on the swing
 * leaves forward at waist height, {@link FireSheetMath#CRESCENT_WIDTH} blocks across, and flies
 * {@link FireSheetMath#CRESCENT_RANGE} blocks, cutting through every creature on its path once. Like
 * the arc and the disc it slices without destroying: no ignition, no block edit.
 */
public class FireCrescentConstruct extends FireSheetConstruct {

    public FireCrescentConstruct(EntityType<? extends FireCrescentConstruct> type, Level level) {
        super(type, level);
    }

    /** Throws a crescent from the owner's waist, {@link FireSheetMath#CRESCENT_FORE_REACH} ahead. */
    public static FireCrescentConstruct throwCrescent(ServerPlayer owner, ResourceLocation abilityId, Params params,
                                                      int lifeTicks) {
        Vec3 feet = owner.position();
        Vec3 d = params.direction();
        Vec3 waist = feet.add(0, FireSheetMath.CRESCENT_RISE, 0);
        Vec3 start = waist.add(d.x * FireSheetMath.CRESCENT_FORE_REACH, 0, d.z * FireSheetMath.CRESCENT_FORE_REACH);
        return launchFrom(FireEntities.FIRE_CRESCENT.get(), owner, abilityId, params, lifeTicks, waist, start);
    }

    @Override protected double sheetWidth() { return FireSheetMath.CRESCENT_WIDTH; }
    @Override protected double sheetHeight() { return FireSheetMath.CRESCENT_HEIGHT; }

    @Override
    protected VfxSpec flightSpec() {
        return FireSheetVfx.crescentFlight(params().ramp(), params().direction());
    }

    @Override
    protected VfxSpec launchSpec() {
        return null; // the wrap round the waist is the cast-time effect
    }

    @Override
    protected VfxSpec impactSpec(Vec3 at) {
        return FireSheetVfx.sheetImpact(at, params().ramp(), params().direction());
    }

    @Override
    protected VfxSpec pierceSpec(Vec3 at) {
        return FireSheetVfx.sheetImpact(at, params().ramp(), params().direction());
    }

    @Override
    protected VfxSpec fizzleSpec() {
        return FireSheetVfx.crescentTail(position(), params().ramp(), params().direction());
    }
}
