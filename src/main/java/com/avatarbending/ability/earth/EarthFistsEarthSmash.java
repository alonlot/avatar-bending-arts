package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthSoundCues;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Earth Fists' R modifier - canon <i>earth smash</i>: "shatter an incoming earthen projectile or
 * break out of a binding". Implements the passive <b>earth is cancelled by earth</b>: another
 * earthbender's constructs in front of you are shattered (deleted, never dropped) and bindings
 * are broken outright - your own, and any on a target in front of you that someone else placed.
 *
 * <p>Animation (Hung Gar): a knee-lift and stomp into horse stance with the straight fist driven
 * through the rock ({@code earth_fists_smash}); the fist lands at {@link #STRIKE_SECONDS}.
 */
public class EarthFistsEarthSmash extends EarthAbility {
    public static final String SMASH_CLIP = "avatarbending:earth_fists_smash";
    public static final float STRIKE_SECONDS = 0.35f;

    static final double RANGE = 7.0;
    static final double HALF_ANGLE = 50.0;

    public EarthFistsEarthSmash() {
        super("earth_fists_earth_smash", "earth_fists", AbilityVariant.MODIFIER, MasteryTier.NOVICE, 5f, 20);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        BlockState ground = EarthFists.groundState(player);
        double cos = Math.cos(Math.toRadians(HALF_ANGLE));
        int shattered = 0;
        for (EarthBlockConstruct c : level.getEntitiesOfClass(EarthBlockConstruct.class,
                player.getBoundingBox().inflate(RANGE), c -> !c.ownedBy(player))) {
            Vec3 to = c.position().add(0, c.getBbHeight() / 2.0, 0).subtract(eye);
            double d = to.length();
            if (d > RANGE) continue;
            if (d > 1.0 && to.normalize().dot(look) < cos) continue;
            EarthSoundCues.play(level, c.position(), familyPath(), "impact", 1.0f, 0.9f);
            c.crumble();
            shattered++;
        }
        if (EarthBindings.release(player)) {
            EarthFistsVfx.freed(level, player.position().add(0, 0.8, 0), ground);
        }
        for (LivingEntity t : Targeting.cone(player, RANGE, HALF_ANGLE)) {
            UUID owner = EarthBindings.owner(t);
            if (EarthBindings.isBound(t) && (owner == null || !owner.equals(player.getUUID()))) {
                EarthBindings.release(t);
                EarthFistsVfx.freed(level, t.position().add(0, t.getBbHeight() / 2.0, 0), ground);
            }
        }
        EarthFistsVfx.smash(level, player.position(), eye.add(look.scale(1.5)), ground);
        EarthSoundCues.play(level, player.position(), familyPath(), "release", 1.0f, shattered > 0 ? 0.75f : 0.85f);
    }
}
