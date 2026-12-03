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
 * Leg Forms' kick wave (canon: Azula's blue kick on the cable car, Zuko's orange one): a long, low
 * horizontal sheet of flame that leaves the kicking foot on the strike beat and races away along the
 * ground, {@link FireSheetMath#WAVE_WIDTH} blocks wide and {@link FireSheetMath#WAVE_HEIGHT} high,
 * {@link FireSheetMath#WAVE_RANGE} blocks. It hurts, burns and shoves what it passes (each once) and
 * places no fire block. Spawn it with {@link #kick}.
 */
public class FireKickWaveConstruct extends FireSheetConstruct {

    public FireKickWaveConstruct(EntityType<? extends FireKickWaveConstruct> type, Level level) {
        super(type, level);
    }

    /**
     * Sends a wave from the owner's foot: {@code feet} is the owner's position, {@code params} flies
     * horizontally. It leaves {@link FireSheetMath#WAVE_FOOT_REACH} ahead of the feet at shin height,
     * or from inside the body if a block is in the way.
     */
    public static FireKickWaveConstruct kick(ServerPlayer owner, ResourceLocation abilityId, Params params, int lifeTicks) {
        Vec3 feet = owner.position();
        Vec3 d = params.direction();
        Vec3 hip = feet.add(0, FireSheetMath.WAVE_RISE, 0);
        Vec3 start = hip.add(d.x * FireSheetMath.WAVE_FOOT_REACH, 0, d.z * FireSheetMath.WAVE_FOOT_REACH);
        return launchFrom(FireEntities.FIRE_KICK_WAVE.get(), owner, abilityId, params, lifeTicks, hip, start);
    }

    @Override protected double sheetWidth() { return FireSheetMath.WAVE_WIDTH; }
    @Override protected double sheetHeight() { return FireSheetMath.WAVE_HEIGHT; }
    @Override protected double knockback() { return FireSheetMath.WAVE_KNOCKBACK; }
    @Override protected double lift() { return FireSheetMath.WAVE_LIFT; }

    @Override
    protected VfxSpec flightSpec() {
        return FireSheetVfx.waveFlight(params().ramp(), params().direction());
    }

    @Override
    protected VfxSpec launchSpec() {
        return FireSheetVfx.waveLaunch(position(), params().ramp(), params().direction());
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
        return FireSheetVfx.waveTail(position(), params().ramp(), params().direction());
    }
}
