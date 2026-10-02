package com.avatarbending.entity.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.fire.FireballBarrageVfx;
import com.avatarbending.registry.FireEntities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * One dart of Fireball Barrage (canon "fireball barrage / cloud of flame darts", Fire spec ability 3).
 * A {@link FireProjectileConstruct} (ruling R-PROJ: no hand-rolled bolts) with two differences,
 * both through the base class's hooks:
 * <ul>
 *   <li>it {@linkplain #ignoresHurtFrames() ignores the target's hurt frames}: a volley is several
 *       small darts in quick succession at the same creature, and each must land its own hit
 *       (vanilla's 10-tick window would otherwise swallow every dart after the first);</li>
 *   <li>it ignites blocks only when it was thrown with a block budget (the scatter variant: "darts
 *       that start fires"); the primary's darts burn out on impact without editing anything;</li>
 *   <li>its flight effect is a lean small-dart look ({@link FireballBarrageVfx#dartFlight}), since
 *       up to nine of them fly at once.</li>
 * </ul>
 * Everything else - swept collision, owner immunity, range, expiry, persistence - is the base
 * class. Spawn it with {@link #throwDart}.
 */
public class FireDartConstruct extends FireProjectileConstruct {

    public FireDartConstruct(EntityType<? extends FireDartConstruct> type, Level level) {
        super(type, level);
    }

    /** Throws a dart for {@code owner}: same muzzle/wall rules as {@link #launch}. */
    public static FireDartConstruct throwDart(ServerPlayer owner, ResourceLocation abilityId,
                                              Params params, int lifeTicks) {
        return launchAs(FireEntities.FIRE_DART.get(), owner, abilityId, params, lifeTicks);
    }

    @Override
    protected boolean ignoresHurtFrames() { return true; }

    @Override
    protected boolean ignitesBlocks() {
        Params p = params();
        return p != null && p.blockBudget() > 0;
    }

    @Override
    protected VfxSpec flightSpec() {
        return FireballBarrageVfx.dartFlight(params().ramp(), params().power());
    }
}
