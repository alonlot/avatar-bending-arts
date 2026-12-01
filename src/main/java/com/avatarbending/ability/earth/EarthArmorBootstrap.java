package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.world.earth.EarthStatuses;

/** Registers Earth Armor (#15): its three abilities, their clips and the three status behaviours. */
final class EarthArmorBootstrap {
    private EarthArmorBootstrap() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        EarthArmor armor = new EarthArmor();
        EarthArmorEarthTunneling tunneling = new EarthArmorEarthTunneling();
        EarthArmorMeteorFall meteor = new EarthArmorMeteorFall();
        registry.register(armor);
        registry.register(tunneling);
        registry.register(meteor);
        animations.register(armor.id(), new AnimationClipSet(EarthArmor.WINDUP_CLIP, null,
                EarthArmor.RELEASE_CLIP, null), EarthArmor.STRIKE_SECONDS);
        animations.register(tunneling.id(), new AnimationClipSet(EarthArmorEarthTunneling.WINDUP_CLIP, null,
                EarthArmorEarthTunneling.CLIP, null));
        animations.register(meteor.id(), new AnimationClipSet(EarthArmorMeteorFall.WINDUP_CLIP, null,
                EarthArmorMeteorFall.CLIP, null));
        EarthStatuses.register(EarthStatus.EARTH_ARMOR, new com.avatarbending.world.earth.EarthArmorBehaviour());
        EarthStatuses.register(EarthStatus.EARTH_TUNNELING, new com.avatarbending.world.earth.EarthTunnelingBehaviour());
        EarthStatuses.register(EarthStatus.METEOR_FALL, new com.avatarbending.world.earth.MeteorFallBehaviour());
    }
}
