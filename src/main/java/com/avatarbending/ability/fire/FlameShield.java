package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.entity.fire.FlameShieldConstruct;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.sound.FireCues;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: "flame shield" (also "wall of flames", "disappearing fire") - crossed forearms, then a
 * circular parry outward; Jeong Jeong. Fire spec
 * (docs/superpowers/specs/2026-09-17-fire-nation-design.md), ability 8, Adept tier.
 *
 * <p>This is the family root, the spec's <b>L hold: deflection shield</b>: a disc of flame held in
 * front of the caster, facing where they look and following their aim, for
 * {@link FlameShieldMath#DEFLECT_MIN_LIFE_TICKS}..{@link FlameShieldMath#DEFLECT_MAX_LIFE_TICKS}
 * ticks. The held-charge convention of this mod (an ability resolves once, at release, with an
 * accumulated {@code charge}, exactly as Fire Stream does) means "hold L" is the charge: the longer
 * the caster holds, the longer the shield stands. A tap raises a short shield. Labelled deviation
 * from "hold = shield up while held": the shield cannot be dropped early by releasing.
 *
 * <p>The disc is a {@link FlameShieldConstruct} ({@code Mode.DEFLECT}). It does two things: it
 * <b>intercepts projectiles</b> flying into it (fire-bending fireballs and vanilla fireballs are
 * absorbed, arrows and other solid projectiles are knocked away) and it burns and parries
 * creatures that close to melee range of it (once each, thrown outward). The interception rules,
 * the owner's own projectiles passing through, and the decision NOT to redirect fire back at its
 * caster (that is the Master gate's flame redirection) are documented on
 * {@link FlameShieldConstruct}. The variants are the spec's <b>R</b>, {@link FlameShieldWall}
 * (placed wall, MODIFIER, Adept) and the spec's <b>shift (master)</b>, {@link FlameShieldSphere}
 * (SHIFT, Master): one scroll, but the tier is checked per variant by the server, so the sphere
 * needs Master even though the scroll teaches the whole family.
 *
 * <p><b>Rules followed.</b> Damage is {@code FireDamage.source(level, shield, owner)} scaled ONCE at
 * cast time by {@code FireDamage.scale} (stance, sun, tier); a refused hit does nothing more
 * (milestone review M1). Visuals go through the VfxSpec seam ({@link FlameShieldVfx}); this class
 * imports nothing from the client packages. Sound is layered vanilla (fire spec section 7). The
 * shield edits no blocks.
 *
 * <p><b>Animation.</b> Clips {@code flame_shield_windup} / {@code flame_shield_charge_loop} /
 * {@code flame_shield_release}, plus the variants' releases {@code flame_shield_wall_release} and
 * {@code flame_shield_sphere_release}. Pose reference (docs/superpowers/specs/
 * 2026-10-02-animation-pose-reference.md, section 5.2 row 8, rated partial): windup, hold and
 * release all FA-5 ({@code fire_Jeong_Jeong_firebends.png}, {@code fire_Wave_of_fire.png}): a deep
 * wide horse stance, both arms raised overhead, a wall of fire erupting ahead. The spec's own
 * description supplies the sequence: crossed forearms (windup and hold), then the circular parry
 * outward (release) ending in the FA-5 overhead pose. The rig is rigid (no elbows), so the crossed
 * forearms are two straight arms crossing in front of the chest and the "elbows bent ~60, hands
 * near the head" of FA-5 is approximated by arms raised to pitch -165 with a slight outward roll.
 */
public class FlameShield implements ServerAbility {

    public static final String ID = "avatarbending:flame_shield";

    static final String WINDUP_CLIP = "avatarbending:flame_shield_windup";
    static final String LOOP_CLIP = "avatarbending:flame_shield_charge_loop";
    static final String RELEASE_CLIP = "avatarbending:flame_shield_release";
    static final String WALL_RELEASE_CLIP = "avatarbending:flame_shield_wall_release";
    static final String PARRY_CLIP = "avatarbending:flame_shield_parry";
    static final String SPHERE_RELEASE_CLIP = "avatarbending:flame_shield_sphere_release";

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 10f; }
    @Override public int cooldownTicks() { return FireTimings.cooldown(id()); }
    /** Held charge lengthens the disc, so chi is billed for it too (parallel-rules addendum 3). */
    @Override public boolean usesCharge() { return true; }

    /**
     * Registers the family (root + wall + sphere) and the animation clips: the ONE call
     * {@code FireAbilities.bootstrap} makes (ruling R-MS).
     *
     * <p>Clip layout (same as Blazing Ring, plus the charge hold): the held ability is the family
     * root, so the windup and the hold loop are stamped under the root. The release clip depends on
     * which id the cast packet carries: the root's own (it emits no player-emitter spec, so the
     * server's fallback RELEASE broadcast uses the root), and each variant's own because each emits
     * a cast-time flourish stamped with its id - so each variant has its own binding. The root's
     * {@code modifier} slot names the wall's clip. {@code strikeSeconds} is 0 everywhere: the shield
     * is a server-side entity visible at once; the server never waits for an animation beat.
     */
    public static void register(AbilityRegistry registry, AnimationBinding animations) {
        FlameShield root = new FlameShield();
        FlameShieldWall wall = new FlameShieldWall();
        FlameShieldSphere sphere = new FlameShieldSphere();
        registry.register(root);
        registry.register(wall);
        registry.register(sphere);
        animations.register(root.id(),
                new AnimationClipSet(WINDUP_CLIP, LOOP_CLIP, RELEASE_CLIP, WALL_RELEASE_CLIP), 0f);
        animations.register(wall.id(),
                new AnimationClipSet(WINDUP_CLIP, LOOP_CLIP, WALL_RELEASE_CLIP, null), FlameShieldWall.STRIKE_SECONDS);
        animations.register(sphere.id(),
                new AnimationClipSet(WINDUP_CLIP, LOOP_CLIP, SPHERE_RELEASE_CLIP, null), 0f);
        // The parry's catch-swing-throw clip, played by FireRedirect under a pseudo id (it is not a cast).
        animations.register(com.avatarbending.core.fire.FireRedirect.PARRY_ID.toString(),
                new AnimationClipSet(WINDUP_CLIP, null, PARRY_CLIP, null), 0f);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 centre = FlameShieldConstruct.deflectCentre(player);

        FlameShieldConstruct.spawnShield(player, ctx.abilityId(), FlameShieldConstruct.Mode.DEFLECT, centre,
                FlameShieldMath.deflectLifeTicks(ctx.charge()),
                FireDamage.scale(player, ctx.state(), FlameShieldMath.DEFLECT_DAMAGE),
                ramp(ctx), 0.0, 1.0);

        FireCues.play(level, player, "flame_shield.cast");
    }

    /** Blue fire is an opt-in for Masters (Azula's trait): the same FirePassives rule that adds its damage bonus. */
    static VfxRamp ramp(AbilityContext ctx) {
        return FirePassives.rampFor(ctx.state());
    }
}
