package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.entity.earth.RockBindingConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthDamage;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Earth spec ability 4, <b>Earth Gauntlet</b> - canon <i>earth gauntlet</i> (Aang on the drill).
 * L: rock climbs out of the ground under the bender and sheathes the right fist; a short, hard,
 * close-range straight lands on the strike beat with heavy knockback. Hold: <b>both gauntlets</b>,
 * slower but stronger (both fists sheathed while charging, a harder blow, a crack under the
 * target). Canon: the gauntlet "gives some of earth armour's protection while leaving the body
 * flexible" - Resistance I for 3 s (both: Resistance II). The rock is drawn from and returns to the
 * ground: no net world edit. R is {@link EarthGauntletEarthEtching}, shift
 * {@link EarthGauntletEarthWriting}.
 *
 * <p>Animation (Hung Gar, spec #4): the gauntlet forms as a tiger-claw grab pulled in to the ribs,
 * then the punch is a short, hard, close-range straight with the elbow dropped; the stance stays
 * mobile (a short bow stance). Clips {@code earth_gauntlet_windup} (claw to the ribs),
 * {@code earth_gauntlet_charge_loop} (both fists chambered, forearms tense) and
 * {@code earth_gauntlet_release} (the straight, {@link #STRIKE_SECONDS} = the hit).
 */
public class EarthGauntlet extends EarthAbility {
    public static final String ID = "avatarbending:earth_gauntlet";
    public static final String WINDUP_CLIP = "avatarbending:earth_gauntlet_windup";
    public static final String CHARGE_LOOP_CLIP = "avatarbending:earth_gauntlet_charge_loop";
    public static final String RELEASE_CLIP = "avatarbending:earth_gauntlet_release";
    /** Ticks from the release to the fist landing: the release clip's full extension. */
    public static final int STRIKE_TICKS = 5;
    public static final float STRIKE_SECONDS = STRIKE_TICKS / 20f;

    static final double REACH = 3.5;
    /** Forgiving melee aim: within this half-angle at arm's length (spec passive "lack of need for precision"). */
    static final double AIM_CONE = 25.0;
    static final float ONE_DAMAGE = 5f;
    static final float BOTH_DAMAGE = 8f;
    static final double ONE_KNOCKBACK = 1.5;
    static final double BOTH_KNOCKBACK = 2.4;
    static final int ARMOUR_TICKS = 60;
    /** The sheath stays on the fist through the punch and its follow-through. */
    static final int SHEATH_TICKS = 24;

    /** The gauntlets a bender is holding while charging (server thread only). */
    private static final Map<UUID, RockBindingConstruct> HELD = new HashMap<>();

    public EarthGauntlet() {
        super("earth_gauntlet", "earth_gauntlet", AbilityVariant.PRIMARY, MasteryTier.NOVICE, 7f, 16);
    }

    /** Hold L is both gauntlets (R-INPUT: hold = PRIMARY cast with charge). */
    @Override
    public boolean usesCharge() {
        return true;
    }

    /** LB-2: while the bender holds, the rock climbs onto both fists (visible from the sixth tick). */
    @Override
    protected void chargingTick(ServerPlayer player, int ticksHeld) {
        if (ticksHeld < 3) return;
        ServerLevel level = player.serverLevel();
        BlockState rock = SlabShackles.groundState(player);
        float charge = Math.min(1f, ticksHeld / (float) ChargeClock.MAX_CHARGE_TICKS);
        if ((ticksHeld & 1) == 0) EarthGauntletVfx.gathering(level, player, rock, charge, ticksHeld);
        if (ticksHeld >= 6) {
            RockBindingConstruct held = HELD.get(player.getUUID());
            if (held == null || held.isRemoved()) {
                held = RockBindingConstruct.create(level, EarthEntities.ROCK_BINDING.get(), player, id(), player,
                        RockBindingConstruct.Shape.GAUNTLETS, rock, player.getY(), 6);
                HELD.put(player.getUUID(), held);
                EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.8f, 0.9f);
            }
            held.live(6);
        }
        if (ticksHeld % 10 == 0) {
            EarthSoundCues.play(level, player.position(), familyPath(), "loop", 0.4f + 0.3f * charge, 0.8f + 0.2f * charge);
        }
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        boolean both = EarthRules.held(ctx.charge());
        float release = EarthCastContext.release(player);
        // Ambient, no swirl: the rock on the fists is the visible armour.
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ARMOUR_TICKS, both ? 1 : 0, true, false, true));
        BlockState rock = SlabShackles.groundState(player);
        RockBindingConstruct.Shape shape = both ? RockBindingConstruct.Shape.GAUNTLETS : RockBindingConstruct.Shape.GAUNTLET;
        RockBindingConstruct held = HELD.remove(player.getUUID());
        if (held == null || held.isRemoved() || held.shape() != shape) {
            if (held != null && !held.isRemoved()) held.discard();
            held = RockBindingConstruct.create(level, EarthEntities.ROCK_BINDING.get(), player, id(), player,
                    shape, rock, player.getY(), SHEATH_TICKS);
            EarthGauntletVfx.sheathe(level, player, rock, both);
            ctx.vfx().play(EarthGauntletVfx.sheatheSpec(player.position()));
        }
        held.live(SHEATH_TICKS);
        EarthSoundCues.play(level, player.position(), familyPath(), "release", 0.8f, both ? 0.75f : 1.0f);
        float damage = EarthRules.scaled(both ? BOTH_DAMAGE : ONE_DAMAGE, release);
        double knock = (both ? BOTH_KNOCKBACK : ONE_KNOCKBACK) * release;
        EarthScheduler.schedule(level, STRIKE_TICKS, () -> strike(player, level, rock, both, damage, knock));
    }

    /** On the strike beat: whoever is at arm's length in front takes the blow. */
    private void strike(ServerPlayer player, ServerLevel level, BlockState rock, boolean both, float damage, double knock) {
        if (player.isRemoved() || !player.isAlive()) return;
        LivingEntity target = aim(player, REACH);
        if (target == null) {
            EarthGauntletVfx.whiff(level, EarthGauntletVfx.fist(player, true), rock);
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.5f, 1.3f);
            return;
        }
        target.hurt(EarthDamage.source(player), damage);
        Vec3 look = EarthTargets.horizontalLook(player);
        target.knockback(knock, -look.x, -look.z);
        target.hurtMarked = true;
        Vec3 chest = target.position().add(0, target.getBbHeight() * 0.55, 0);
        EarthGauntletVfx.impact(level, chest, target.position(), rock, both);
        EarthGauntletVfx.emit(player, id(), EarthGauntletVfx.impactSpec(chest, target.position(), both));
        EarthSoundCues.play(level, target.position(), familyPath(), "impact", 1.0f, both ? 0.7f : 0.95f);
    }

    /** The creature at arm's length the bender means: the look ray, else the nearest in a wide cone. */
    @Nullable
    static LivingEntity aim(ServerPlayer player, double reach) {
        LivingEntity hit = Targeting.raycastEntity(player, reach);
        if (hit != null) return hit;
        List<LivingEntity> cone = Targeting.cone(player, reach + 0.6, AIM_CONE);
        return cone.isEmpty() ? null : cone.get(0);
    }
}
