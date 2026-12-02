package com.avatarbending.entity.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.fire.FireBladeVfx;
import com.avatarbending.registry.FireEntities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Fire Blade's R variant (Fire spec ability 7; canon "fire blade / fire pinwheel"): the "whirling
 * long-range disc". It is a {@link FireProjectileConstruct} (ruling R-PROJ: no hand-rolled bolts)
 * with three differences, all through the base class's hooks:
 * <ul>
 *   <li>it <b>pierces</b>: it cuts through every creature in its path, hitting each once, instead
 *       of stopping on the first (the plan: "travels the full distance, hitting each target
 *       once");</li>
 *   <li>it never ignites blocks: a blade "slices without destroying", so a wall just stops it
 *       with a small burst and nothing is edited (and the Params it is thrown with burn nobody
 *       either: {@code igniteSeconds} 0);</li>
 *   <li>its flight effect is a spinning ring, not a fireball ({@link FireBladeVfx#discFlight}).</li>
 * </ul>
 * Everything else - swept collision, owner immunity, range, expiry, persistence - is the base
 * class. Spawn it with {@link #throwDisc}.
 */
public class FireBladeDiscConstruct extends FireProjectileConstruct {

    public FireBladeDiscConstruct(EntityType<? extends FireBladeDiscConstruct> type, Level level) {
        super(type, level);
    }

    /** Throws a disc for {@code owner}: same muzzle/wall rules as {@link #launch}. */
    public static FireBladeDiscConstruct throwDisc(ServerPlayer owner, ResourceLocation abilityId,
                                                   Params params, int lifeTicks) {
        return launchAs(FireEntities.FIRE_BLADE_DISC.get(), owner, abilityId, params, lifeTicks);
    }

    @Override
    protected boolean pierces() { return true; }

    @Override
    protected boolean ignitesBlocks() { return false; }

    @Override
    protected VfxSpec flightSpec() {
        return FireBladeVfx.discFlight(params().ramp(), params().power(), params().direction());
    }

    @Override
    protected VfxSpec impactSpec(net.minecraft.world.phys.Vec3 at) {
        return FireBladeVfx.discImpact(at, params().ramp(), params().power());
    }

    @Override
    protected VfxSpec pierceSpec(net.minecraft.world.phys.Vec3 at) {
        return FireBladeVfx.discImpact(at, params().ramp(), params().power());
    }
}
