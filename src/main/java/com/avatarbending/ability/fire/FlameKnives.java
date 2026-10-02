package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: "flame knives" / "finger flame jet" / "heat metal" - knife-hand guard, short slashing arcs;
 * Korra cutting Tenzin's chains. Fire spec, ability 4 (a Novice scroll). Three inputs, one family:
 * <ul>
 *   <li><b>this class - the primary (L)</b>: burning-fist melee, a quick low-cooldown knife-hand
 *       slash that hurts and ignites the first living thing within arm's reach;</li>
 *   <li>{@link FlameKnivesBlowtorch} (R, MODIFIER): a blowtorch beam that melts thin metal;</li>
 *   <li>{@link FlameKnivesHeatTouch} (shift, SHIFT): heat an object by touch.</li>
 * </ul>
 * All three are Novice, and the family root is this primary (learning teaches the family).
 *
 * <p><b>Damage</b> is fire damage via {@code FireDamage.source(level, player, player)} and
 * {@code FireDamage.scale(...)} exactly once; ignition only if {@code hurt()} accepted the hit
 * (a protection mod that vetoes the attack leaves the target unburnt - milestone review M1).
 * Targeting is {@link Targeting#raycastEntity}, so nothing behind cover can be hit.
 *
 * <p><b>VFX</b> go through the seam ({@code ctx.vfx()}, a {@code VfxSpec} from
 * {@link FlameKnivesVfx}); blue fire at Master. Sound is vanilla only.
 *
 * <h2>Animation</h2>
 * There is NO image reference for Flame Knives (pose reference 5.2: "3, 4 Fireball Barrage, Flame
 * Knives - none - no image"). The clips follow the Fire spec's pose text ("knife-hand guard,
 * elbows close, short slashing arcs") and the Northern Shaolin real-posture notes (pose reference
 * 2.4 [R]; master spec 7.1): a low bow stance (the same +/-24 degree split and 1 px drop as Fire
 * Fists, pose ref 2.3 point 1), the off hand held up as a guard, the striking hand a "knife hand"
 * (shuto, a flat palm-edge chop) wound out to the outside and then cut across the body in a short
 * horizontal arc with the hips driving it (torso yaw -15 to +20, as in Fire Fists). The vanilla arm
 * is rigid, so "elbows close" is approximated by raising the guard arm only to about -60 pitch.
 * Clips: {@code flame_knives_windup} (the guard), {@code flame_knives_release} (the slash),
 * {@code flame_knives_blowtorch_release} (arm thrust straight out along the beam) and
 * {@code flame_knives_heat_touch_release} (a palm reaching forward and low). Keyframes use the same
 * units and signs as {@code FireFistsAnimation}'s javadoc; arm YAW is keyed here (roll stays 0, so
 * the ZYX composition cannot tilt the hand): positive arm yaw swings a forward-pointing arm toward
 * the player's right, negative across the body to the left.
 */
public class FlameKnives implements ServerAbility {
    public static final String ID = "avatarbending:flame_knives";

    /** The release clip's slash lands on tick 2 (0.1 s): the beat the VFX is drawn on. */
    public static final float STRIKE_SECONDS = 0.1f;

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 5f; }
    @Override public int cooldownTicks() { return 6; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        VfxRamp ramp = rampFor(ctx);

        // The caster's own mount (and a boat's other passengers) is never the target: the rider's eye
        // sits just above a mount's box, so a slightly downward slash would otherwise burn the horse.
        LivingEntity target = Targeting.raycastEntity(player, FlameKnivesMath.MELEE_RANGE,
                e -> e != player.getRootVehicle() && !player.isPassengerOfSameVehicle(e));
        if (target != null) {
            float damage = FireDamage.scale(player, ctx.state().getTier(), FlameKnivesMath.MELEE_DAMAGE);
            boolean hurt = target.hurt(FireDamage.source(level, player, player), damage);
            if (hurt) target.setSecondsOnFire(FlameKnivesMath.MELEE_IGNITE_SECONDS);
        }

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double[][] arc = FlameKnivesMath.slashArc(eye.x, eye.y, eye.z, look.x, look.y, look.z);
        ctx.vfx().play(FlameKnivesVfx.slash(FlameKnivesVfx.toVec3(arc), ramp));

        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 0.7f, 1.8f);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 0.5f, 1.4f);
    }

    /** Master tier throws blue fire (R-C): the same FirePassives rule that adds its damage bonus. */
    static VfxRamp rampFor(AbilityContext ctx) {
        return FirePassives.blueFireUnlocked(ctx.state().getTier()) ? VfxRamp.BLUE_FIRE : VfxRamp.FIRE;
    }

    /**
     * Registers the family: this root, its R (MODIFIER) and shift (SHIFT) variants, and the clip
     * sets. Called by ONE line in {@code FireAbilities.bootstrap} (ruling R-MS).
     *
     * <p>Animation (see the class javadoc: no image reference, Northern Shaolin description; pose
     * reference 2.4 and the 5.2 table row "3, 4 ... none"). The WINDUP clip is the family's guard
     * pose and is shared by the variants - the client begins a hold with the family root's id - and
     * each ability has its own RELEASE clip, looked up by the id of the cast ability. No loop clip
     * (Flame Knives does not charge) and no MODIFIER-slot clip (each variant has its own release).
     */
    public static void register(AbilityRegistry registry, AnimationBinding animations) {
        registry.register(new FlameKnives());
        registry.register(new FlameKnivesBlowtorch());
        registry.register(new FlameKnivesHeatTouch());

        animations.register(ID, new AnimationClipSet(
                "avatarbending:flame_knives_windup", null,
                "avatarbending:flame_knives_release", null), STRIKE_SECONDS);
        animations.register(FlameKnivesBlowtorch.ID, new AnimationClipSet(
                "avatarbending:flame_knives_windup", null,
                "avatarbending:flame_knives_blowtorch_release", null));
        animations.register(FlameKnivesHeatTouch.ID, new AnimationClipSet(
                "avatarbending:flame_knives_windup", null,
                "avatarbending:flame_knives_heat_touch_release", null));
    }
}
