package com.avatarbending.entity.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.fire.FireRedirectVfx;
import com.avatarbending.registry.FireEntities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * The blast a flame-shield parry sends back ({@code FireRedirect}): a {@link FireProjectileConstruct} owned by
 * the redirector, with a larger flight effect ({@link FireRedirectVfx#blastFlight}). Everything else (swept
 * collision, owner immunity, range, expiry) is the base class.
 */
public class FireRedirectBlast extends FireProjectileConstruct {

    public FireRedirectBlast(EntityType<? extends FireRedirectBlast> type, Level level) {
        super(type, level);
    }

    public static FireRedirectBlast launchBlast(ServerPlayer owner, ResourceLocation abilityId, Params params,
                                                int lifeTicks) {
        return launchAs(FireEntities.FIRE_REDIRECT_BLAST.get(), owner, abilityId, params, lifeTicks);
    }

    @Override
    protected VfxSpec flightSpec() {
        return FireRedirectVfx.blastFlight(params().ramp());
    }
}
