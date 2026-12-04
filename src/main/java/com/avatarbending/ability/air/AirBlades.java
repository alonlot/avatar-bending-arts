package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.AnimationBinding;
import net.minecraft.world.phys.Vec3;

/**
 * Air spec ability 14, Air Blades (master bracket; ADEPT per R-BRACKET-TIER). Canon: <i>air blades</i>
 * - a focused slicing current that cuts stone or timber.
 * <ul>
 *   <li>PRIMARY - a thin razor blade of air off the knife-hand. It cuts the first {@code air_cuttable}
 *       block it meets (timber, leaves, the soft stones; never metal or anything outside the tag) and
 *       shears the plants in its path; held, it cuts through up to {@link #cutsThrough} blocks in a line
 *       (1 on a tap, 5 at a full hold). It strikes the first creature it meets hard.</li>
 *   <li>MODIFIER {@link #STAFF} - the canon-preferred form: with an airbender staff (or a mechanist's
 *       glider) in hand, the staff's narrow profile focuses the current into a longer, sharper
 *       crescent ({@link #STAFF_HALF_WIDTH} each side) that pierces everyone in its arc and cuts a
 *       three-wide row, row after row as it is held. Without a staff it is the ordinary blade
 *       (R4B-STAFF-FALLBACK); the staff is checked on the strike.</li>
 * </ul>
 * Every block edit goes through {@code AirWorldEdit} (mobGriefing, claims, spawn protection, caps,
 * nothing dropped). Animation (no still): short, hard, stopped motions - the one place air abandons
 * follow-through: a knife-hand from a high guard dropping on a diagonal, the hips a beat late; with
 * the staff a two-handed reaping arc, the shaft edge-on (clips {@code air_blades_*}). The current
 * leaves on the release clip's strike keyframe ({@link AirCast#atStrike}, ruling R-AIR-STRIKE).
 * Looks: {@link AirVfx#bladeRelease} (the cutting slash left in the air - a diagonal for the hand,
 * a long flat reaping crescent for the staff), {@link AirVfx#bladeFlight} (a thin razor crescent),
 * {@link AirVfx#bladeCut} with the cut block's own chips (wood chips, leaf bits) where it cuts.
 * Sound per beat: {@code air_windup_gather} on the guard, {@code air_blades_release} on the strike,
 * {@code air_blades_impact} where the blade spends itself.
 *
 * <p>The blade's numbers are pure ({@link #blade}, {@link #cutsThrough}) so the definition test pins them.
 */
public final class AirBlades {
    public static final String ID = "avatarbending:air_blades";
    public static final String STAFF = "avatarbending:air_blades_staff";
    /** CONSTANT: the blade's half width: a thin edge; the staff crescent cuts a three-wide row. */
    static final float BLADE_HALF_WIDTH = 0.35f;
    static final float STAFF_HALF_WIDTH = 1.2f;
    /**
     * CONSTANT: blocks per tick. Fight feel 2.4: a crescent lives 3-5 ticks in flight (the show's 5-tick cycle), so the
     * base range of {@link #RANGE} blocks is covered in {@link #flightTicks} = 5 ticks (the staff form flies
     * {@link #STAFF_RANGE_BONUS} times faster over its longer range, also 5).
     */
    static final double BLADE_SPEED = 3.4;
    /** CONSTANT: the crescent's longest and shortest flight (ticks), fight feel 2.4. */
    static final int MIN_FLIGHT_TICKS = 3;
    static final int MAX_FLIGHT_TICKS = 5;

    /** Ticks a current of {@code range} blocks at {@code speed} blocks a tick stays in flight (pure). */
    static int flightTicks(double range, double speed) {
        return (int) Math.ceil(range / Math.max(1e-6, speed));
    }
    /** CONSTANT: base range; the staff crescent reaches this much further (its narrow profile). */
    static final float RANGE = 16f;
    static final float STAFF_RANGE_BONUS = 1.25f;
    /** CONSTANT: base damage, and what a full hold adds; the staff crescent is sharper. */
    static final float DAMAGE = 5f;
    static final float HELD_DAMAGE = 2f;
    static final float STAFF_DAMAGE_BONUS = 1.2f;

    private AirBlades() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, c -> launch(c, false));
        AirAbilities.add(registry, animations, STAFF, c -> launch(c, true));
    }

    // ------------------------------------------------------------------ the blade (pure)

    /** Blocks (rows, for the staff) a blade cuts through in a line: 1 on a tap, 5 at a full hold. */
    static int cutsThrough(float charge) {
        return 1 + Math.round(4f * clamp(charge));
    }

    /**
     * The blade along {@code dir}. {@code staffForm}: the long piercing crescent that cuts a three-wide
     * row per {@link #cutsThrough}; otherwise the thin blade. {@code rangeMul}/{@code damageMul} are the focus.
     */
    static AirProjectileConstruct.Params blade(Vec3 dir, float charge, boolean staffForm, float rangeMul, float damageMul) {
        float p = clamp(charge);
        int rows = cutsThrough(p);
        return AirProjectileConstruct.Params.builder(dir)
                .speed(BLADE_SPEED * (staffForm ? STAFF_RANGE_BONUS : 1f)).range(RANGE * rangeMul * (staffForm ? STAFF_RANGE_BONUS : 1f)).hitRadius(0.2f)
                .size(staffForm ? STAFF_HALF_WIDTH : BLADE_HALF_WIDTH, 0.1f)
                .damage((DAMAGE + HELD_DAMAGE * p) * damageMul * (staffForm ? STAFF_DAMAGE_BONUS : 1f))
                .knockback(0.3f, 0.05f).pierce(staffForm)
                .cuts(true).shears(true).editBudget(staffForm ? 3 * rows : rows)
                .hit(AirLinks.Hit.GUST).shape(AirProjectileConstruct.Shape.BLADE).power(p)
                .build();
    }

    // ------------------------------------------------------------------ body

    /** {@code staffVariant}: the R input; it is the crescent only while a staff is in hand on the strike. */
    static void launch(AirCast c, boolean staffVariant) {
        float p = c.charge();
        boolean staffNow = staffVariant && AirLinks.holdsStaff(c.player());
        c.atStrike(() -> {
            boolean staffForm = staffVariant && AirLinks.holdsStaff(c.player());
            AirProjectileConstruct.launch(c.player(), c.abilityId(), c.hand(),
                    blade(c.look(), p, staffForm, c.range(1f), c.damage(1f)));
            c.cue(AirLinks.Phase.RELEASE);
        });
        c.castLook(AirVfx.bladeRelease(c.hand(), c.look(), staffNow ? STAFF_HALF_WIDTH : BLADE_HALF_WIDTH, p, staffNow));
    }

    private static float clamp(float v) { return Float.isNaN(v) ? 0f : Math.max(0f, Math.min(1f, v)); }
}
