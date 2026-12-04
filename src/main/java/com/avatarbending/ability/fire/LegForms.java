package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.entity.fire.FireKickWaveConstruct;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.server.DelayedCasts;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.sound.FireCues;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: "somersault kick / fire dropkick / spiral flare kick / fire bomb" - a backflip with a
 * rising arc, an airborne downward double-leg, a jumping tornado kick (Azula on the drill; Korra vs.
 * Zaheer). Fire spec (docs/superpowers/specs/2026-09-17-fire-nation-design.md), ability 9, Adept
 * tier. The spec lists four inputs for ONE ability; as in the plan, this family has three ids:
 * <ul>
 *   <li><b>this class - the primary (the spec's L, and "jump+L")</b>: the SAME button read three ways
 *       by the caster's own stance. Standing on the ground it is the <b>kick wave</b>
 *       ({@link #kickWave}: a chambered kick that throws a long low sheet of fire which travels,
 *       canon: Azula's kick on the cable car); in the air and rising (a jump's ascent) it is the
 *       <b>spiral flare kick</b> ({@link #spiralFlareKick}); in the air and not rising it is the
 *       <b>somersault kick</b> ({@link #somersaultKick}, the flip). The server decides from
 *       {@code player.onGround()} and its vertical speed, so the client sends nothing new (and a
 *       client lying about it can only choose between the forms);</li>
 *   <li>{@link LegFormsDropkick} (R, MODIFIER): the fire dropkick;</li>
 *   <li>{@link LegFormsFireBomb} (shift, SHIFT): the fire bomb.</li>
 * </ul>
 * All three are Adept and the family root is this primary (learning teaches the family). Pure
 * numbers are in {@link LegFormsMath}; helpers in {@link LegFormsSupport}; the look in
 * {@link LegFormsVfx}.
 *
 * <p><b>Rules followed.</b> Damage is {@code FireDamage.source(level, player, player)} scaled ONCE
 * per hit by {@code FireDamage.scale}; a creature is ignited and moved only if {@code hurt()}
 * returned true (milestone review M1: a refused hit - PvP off, a claim mod, a fire-immune mob -
 * gets neither burning nor knockback). Targeting is {@code Targeting.raycastEntity} (nothing behind
 * cover) and, for the sweep, {@code Targeting.sphere} plus a block clip from the body. Visuals go
 * through the VfxSpec seam; sound is vanilla only.
 *
 * <p><b>Deviations from the plan's draft (labelled):</b>
 * <ul>
 *   <li>the plan dealt {@code playerAttack} damage and never ignited; this uses fire-bending damage
 *       and burns what it kicks;</li>
 *   <li>the plan launched a target by ADDING 1.2 to its velocity (stacking, and undone by nothing);
 *       this sets its vertical speed to {@value LegFormsMath#SOMERSAULT_LAUNCH} (never lower than it
 *       had, never stacked) scaled by knockback resistance;</li>
 *   <li>the plan's spiral sweep hit through walls and used an unscaled push of nothing; this needs
 *       a clear line from the body and pushes outward, resistance-scaled, only on a landed hit;</li>
 *   <li>the somersault hops the CASTER up and back ({@code HOP_UP} / {@code HOP_BACK}): canon's
 *       "backflip with rising arc" and the only way the clip's flip is not a spin on the spot. It is
 *       a bounded, one-shot velocity (same height as a normal jump) set server-side with
 *       {@code hurtMarked}, so it cannot be chained into flight (cooldown + chi).</li>
 * </ul>
 *
 * <h2>Animation</h2>
 * Pose reference (docs/superpowers/specs/2026-10-02-animation-pose-reference.md, section 5.2 row
 * 9, rated "partial": no reference shows the backflip itself). WINDUP uses FA-3 (one-leg stance,
 * kicking leg raised, lead arm punched forward at shoulder height, rear fist near the shoulder,
 * torso leaning back about 10 degrees) and FA-13 (airborne, one leg stretched forward, lead fist
 * forward). RELEASE uses FA-12 (high roundhouse, leg up at about 100 degrees, fists at chest and hip,
 * torso leaning back) and FA-13. The rig is rigid (no knees), so "leg up ~100 degrees" is a straight
 * leg at pitch -95. Four release clips, because the same id cannot pose two different kicks:
 * <ul>
 *   <li>{@code leg_forms_release} - the somersault: the whole body turns one backward revolution
 *       about the hips with the kicking leg driven up (FA-12) and the other tucked;</li>
 *   <li>{@code leg_forms_spiral_release} - the airborne tornado kick: one full turn about the
 *       vertical axis, the leg swung out level (FA-12 roundhouse, FA-13 airborne). Its animation
 *       id is {@link #SPIRAL_ANIMATION_ID}, a pseudo id that is NOT an ability: the spiral is the
 *       root's own cast, so its cast-time effect is stamped with this id (see
 *       {@link #spiralFlareKick}) to select the spiral clip instead of the somersault's;</li>
 *   <li>{@code leg_forms_dropkick_release} - see {@link LegFormsDropkick};</li>
 *   <li>{@code leg_forms_fire_bomb_release} - see {@link LegFormsFireBomb}.</li>
 * </ul>
 */
public class LegForms implements ServerAbility {

    public static final String ID = "avatarbending:leg_forms";
    /** Animation-only id of the airborne tornado kick (not an ability, never registered as one). */
    public static final String SPIRAL_ANIMATION_ID = "avatarbending:leg_forms_spiral";

    /** Animation-only id of the grounded kick wave (not an ability): selects {@code leg_forms_wave_release}. */
    public static final String WAVE_ANIMATION_ID = "avatarbending:leg_forms_wave";

    static final String WAVE_RELEASE_CLIP = "avatarbending:leg_forms_wave_release";
    static final String WINDUP_CLIP = "avatarbending:leg_forms_windup";
    static final String SOMERSAULT_RELEASE_CLIP = "avatarbending:leg_forms_release";
    static final String SPIRAL_RELEASE_CLIP = "avatarbending:leg_forms_spiral_release";
    static final String DROPKICK_RELEASE_CLIP = "avatarbending:leg_forms_dropkick_release";
    static final String FIRE_BOMB_RELEASE_CLIP = "avatarbending:leg_forms_fire_bomb_release";

    /**
     * Seconds into {@code leg_forms_wave_release} at which the leg snaps out (the kick wave leaves the
     * foot): after a 0.35 s chamber, whole ticks (7).
     */
    public static final float WAVE_STRIKE_SECONDS = 0.3f;
    /** Server ticks between the cast and the wave leaving the foot: the clip's strike beat. */
    public static final int WAVE_DELAY_TICKS = Math.round(WAVE_STRIKE_SECONDS * 20);
    /** Extra ticks the foot flame burns after the beat, until the sheet is visible. */
    public static final int FOOT_FLAME_TAIL_TICKS = 2;
    /** The airborne caster is rising (a jump's ascent) above this vertical speed: that is "jump+L", the spiral. */
    public static final double RISING_SPEED = 0.1;

    /** Seconds into {@code leg_forms_release} at which the kicking leg is fully up (4 ticks). */
    public static final float STRIKE_SECONDS = FireTimings.LEG_FORMS_STRIKE_SECONDS;
    /** Same for {@code leg_forms_spiral_release}: the leg is out level (4 ticks). */
    public static final float SPIRAL_STRIKE_SECONDS = 0.2f;

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 9f; }
    /** 14 t: a kick chain lands one kick every 13-15 ticks (fight feel M2); chi 9 still limits a burst. */
    @Override public int cooldownTicks() { return FireTimings.LEG_KICK_COOLDOWN_TICKS; }

    /**
     * Registers the family (root + dropkick + fire bomb) and its animation clips: the ONE call
     * {@code FireAbilities.bootstrap} makes (ruling R-MS). The held ability is the family root, so
     * the windup (the hold pose) is shared by all four; each release is looked up by the id stamped
     * on the cast-time effect: the root's own for the somersault, {@link #SPIRAL_ANIMATION_ID} for
     * the airborne kick, and the variants' own ids.
     */
    public static void register(AbilityRegistry registry, AnimationBinding animations) {
        registry.register(new LegForms());
        registry.register(new LegFormsDropkick());
        registry.register(new LegFormsFireBomb());

        animations.register(ID, new AnimationClipSet(WINDUP_CLIP, null, SOMERSAULT_RELEASE_CLIP,
                DROPKICK_RELEASE_CLIP), STRIKE_SECONDS);
        animations.register(WAVE_ANIMATION_ID, new AnimationClipSet(WINDUP_CLIP, null, WAVE_RELEASE_CLIP, null),
                WAVE_STRIKE_SECONDS);
        animations.register(SPIRAL_ANIMATION_ID, new AnimationClipSet(WINDUP_CLIP, null, SPIRAL_RELEASE_CLIP, null),
                SPIRAL_STRIKE_SECONDS);
        animations.register(LegFormsDropkick.ID, new AnimationClipSet(WINDUP_CLIP, null, DROPKICK_RELEASE_CLIP, null),
                LegFormsDropkick.STRIKE_SECONDS);
        animations.register(LegFormsFireBomb.ID, new AnimationClipSet(WINDUP_CLIP, null, FIRE_BOMB_RELEASE_CLIP, null),
                LegFormsFireBomb.STRIKE_SECONDS);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        if (player.onGround()) {
            kickWave(ctx);
        } else if (player.getDeltaMovement().y > RISING_SPEED) {
            spiralFlareKick(ctx); // jump+L: still rising from the jump
        } else {
            somersaultKick(ctx);  // in the air and not rising: the flip kick
        }
    }

    // ------------------------------------------------------------------------------------------
    // grounded: the kick wave
    // ------------------------------------------------------------------------------------------

    /**
     * The standing chambered kick: a 0.35 s chamber, then on the strike beat a long low sheet of fire
     * leaves the foot and travels ({@link FireKickWaveConstruct}). Chi and cooldown were settled at
     * the cast; the aim is read on the beat (like Fire Whip's lash), so a turn during the chamber is
     * followed.
     */
    private void kickWave(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        VfxRamp ramp = rampFor(ctx);
        ResourceLocation abilityId = ctx.abilityId();
        float damage = FireDamage.scale(player, ctx.state(), FireSheetMath.WAVE_DAMAGE);

        DelayedCasts.schedule(player.server, WAVE_DELAY_TICKS, player, () -> {
            if (player.isRemoved() || !player.isAlive() || player.serverLevel() != level) return;
            // The kick steps forward (about 0.7 block) so a chain advances on its target.
            if (player.onGround()) {
                double[] step = LegFormsMath.kickStep(player.getYRot());
                Vec3 v = player.getDeltaMovement();
                player.setDeltaMovement(v.x + step[0], v.y, v.z + step[2]);
                player.hurtMarked = true;
            }
            double[] d = FireSheetMath.horizontal(
                    new double[] {player.getLookAngle().x, player.getLookAngle().y, player.getLookAngle().z},
                    player.getYRot());
            var params = new FireProjectileConstruct.Params(
                    new Vec3(d[0], 0, d[2]),
                    FireSheetMath.WAVE_SPEED,
                    FireSheetMath.WAVE_RANGE,
                    0f,   // the box is grown by the sheet's width and height instead (FireSheetConstruct)
                    damage,
                    FireSheetMath.WAVE_IGNITE_SECONDS,
                    0,    // no vanilla fire block, ever
                    0,
                    rampFor(ctx),
                    1f);
            FireKickWaveConstruct.kick(player, abilityId, params,
                    FireSheetMath.lifeTicks(FireSheetMath.WAVE_RANGE, FireSheetMath.WAVE_SPEED));
            // The whoosh of a thrown blade (an existing cue): the sheet leaving the foot.
            FireCues.play(level, player, "fire_blade_disc.cast");
        });

        // Stamped with the wave's animation id, not the root's: the client picks the release clip from
        // the id on the cast-time effect, and the root's own clip is the somersault.
        Vec3 facing = horizontalFacing(player);
        new ServerVfxEmitter(player, new ResourceLocation(WAVE_ANIMATION_ID))
                .play(LegFormsVfx.waveChamber(player.position(), facing, ramp));

        // The flame on the kicking foot, every tick from the start of the extension until the sheet is on screen
        // (it shows about two ticks after the beat): no bare foot in between.
        for (int tick = 1; tick <= WAVE_DELAY_TICKS + FOOT_FLAME_TAIL_TICKS; tick++) {
            final int t = tick;
            DelayedCasts.schedule(player.server, tick, player, () -> {
                if (player.isRemoved() || !player.isAlive() || player.serverLevel() != level) return;
                new ServerVfxEmitter(player, new ResourceLocation(WAVE_ANIMATION_ID))
                        .playFollowUp(LegFormsVfx.kickFootFlame(player.position(), horizontalFacing(player), ramp, t));
            });
        }
    }

    /** Blue fire is an opt-in for Masters (Azula's trait): the same FirePassives rule that adds its damage bonus. */
    static VfxRamp rampFor(AbilityContext ctx) {
        return FirePassives.rampFor(ctx.state());
    }

    // ------------------------------------------------------------------------------------------
    // grounded: the somersault kick
    // ------------------------------------------------------------------------------------------

    private void somersaultKick(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();

        // The caster's own mount (and a boat's other passengers) is never the target (Flame Knives' rule).
        LivingEntity target = Targeting.raycastEntity(player, LegFormsMath.SOMERSAULT_REACH,
                e -> !LegFormsSupport.sharesVehicleWith(player, e));
        if (target != null) {
            float damage = FireDamage.scale(player, ctx.state(), LegFormsMath.SOMERSAULT_DAMAGE);
            if (target.hurt(FireDamage.source(level, player, player), damage)) {
                target.setSecondsOnFire(LegFormsMath.SOMERSAULT_IGNITE_SECONDS);
                Vec3 v = target.getDeltaMovement();
                // "Launches enemy skyward": the vertical speed is SET (see LegFormsMath.launchY).
                target.setDeltaMovement(v.x, LegFormsMath.launchY(v.y, LegFormsMath.SOMERSAULT_LAUNCH,
                        LegFormsSupport.resistanceOf(target)), v.z);
                target.hurtMarked = true; // a player target only receives velocity if it is flagged
            }
        }

        // The caster's own backflip hop, after the kick has been aimed (it moves them back).
        double[] hop = LegFormsMath.somersaultHop(player.getYRot());
        player.setDeltaMovement(hop[0], hop[1], hop[2]);
        player.hurtMarked = true;

        Vec3 facing = horizontalFacing(player);
        // A player-emitter play at cast time is the cast start (R29): it carries the release clip.
        ctx.vfx().play(LegFormsVfx.somersault(player.position(), facing, rampFor(ctx)));

        FireCues.play(level, player, "leg_forms.cast");
    }

    // ------------------------------------------------------------------------------------------
    // airborne: the spiral flare kick
    // ------------------------------------------------------------------------------------------

    private void spiralFlareKick(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 centre = player.position().add(0, 0.9, 0);

        float damage = FireDamage.scale(player, ctx.state(), LegFormsMath.SPIRAL_DAMAGE);
        DamageSource source = FireDamage.source(level, player, player);
        for (LivingEntity target : Targeting.sphere(level, centre, LegFormsMath.SPIRAL_RADIUS, player)) {
            if (LegFormsSupport.sharesVehicleWith(player, target)) continue;
            if (!LegFormsSupport.canReach(level, player, centre, target)) continue;
            if (!target.hurt(source, damage)) continue; // refused: no burning, no knockback either
            target.setSecondsOnFire(LegFormsMath.SPIRAL_IGNITE_SECONDS);
            LegFormsSupport.shove(target, LegFormsMath.outwardPush(target.getX() - centre.x, target.getZ() - centre.z,
                    LegFormsMath.SPIRAL_KNOCKBACK, LegFormsMath.SPIRAL_LIFT, LegFormsSupport.resistanceOf(target)));
        }

        // Stamped with the spiral's animation id, not the root's: the client picks the release clip
        // from the id on the cast-time effect, and the root's clip is the somersault.
        new ServerVfxEmitter(player, new ResourceLocation(SPIRAL_ANIMATION_ID))
                .play(LegFormsVfx.spiral(centre, rampFor(ctx)));

        FireCues.play(level, player, "leg_forms.spiral");
    }

    /** The caster's horizontal facing as a unit vector (Minecraft yaw 0 = +Z). */
    static Vec3 horizontalFacing(ServerPlayer player) {
        double yaw = Math.toRadians(player.getYRot());
        return new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
    }
}
