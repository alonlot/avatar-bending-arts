package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.config.WaterConfig;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.LunarEclipseSchedule;
import com.avatarbending.core.water.PhaseChangeRules;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.core.water.WaterChiConditions;
import com.avatarbending.core.water.WaterChiSampler;
import com.avatarbending.core.water.WaterPassives;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;

/**
 * Per-cast power, read once at the start of every water ability (spec 2.1 passives):
 * <ul>
 *   <li><b>Lunar attunement</b>: construct size scales with the moon - {@code constructScale}
 *       (about 2.0 at a full-moon night).</li>
 *   <li><b>Emotional state</b>: below 30% health constructs grow and aim degrades.</li>
 *   <li><b>Push and pull</b>: an offensive cast while the window is open hits harder and CLOSES
 *       the window (the cost discount was already applied by the gate).</li>
 *   <li><b>D1</b>: the caster's freeze - Novice slow, brittle and short-lived; Phase Change
 *       learned makes it instant ({@code PhaseChangeRules.freezeFor}).</li>
 * </ul>
 */
public final class WaterCast {
    /** "hold L" variants switch at this charge (ruling R-D5; R-INPUT: hold = charge). */
    public static final float HOLD_THRESHOLD = 0.6f;

    public record Power(float scale, float damageMultiplier, float spreadDegrees,
                        PhaseChangeRules.Freeze freeze, boolean phaseChangeLearned) {
        public float damage(float base) { return base * damageMultiplier * (0.75f + 0.25f * scale); }

        public int blocks(int base) { return Math.max(1, Math.round(base * scale)); }
    }

    private WaterCast() {}

    public static Power power(AbilityContext ctx, WaterAbility ability) {
        ServerPlayer player = ctx.player();
        WaterChiConditions.Inputs in = WaterChiSampler.inputsFor(player);
        float hp = player.getHealth() / Math.max(1f, player.getMaxHealth());
        float scale = clamp(WaterChiConditions.constructScale(in, WaterConfig.eclipsePeriod())
                * WaterPassives.emotionalScale(hp), 0.5f, 2.5f);
        float damage = 1f;
        if (ability.offensive() && pushPullOpen(player)) {
            damage = WaterPassives.pushPullDamageMultiplier(true);
            setPushPullWindow(player, 0L);
        }
        boolean learned = phaseChangeLearned(ctx.state());
        // Plan A's emotionalAccuracyPenalty already returns DEGREES (0..12).
        return new Power(scale, damage, WaterPassives.emotionalAccuracyPenalty(hp),
                PhaseChangeRules.freezeFor(ctx.state().getTier(), learned), learned);
    }

    public static boolean phaseChangeLearned(BenderState state) {
        return state.hasLearned(WaterAbilityIds.id(WaterAbilityIds.PHASE_CHANGE));
    }

    /** The freeze a construct's owner commands right now (constructs have no AbilityContext). */
    public static PhaseChangeRules.Freeze freezeOf(ServerPlayer owner) {
        return BenderData.of(owner).resolve()
                .map(d -> PhaseChangeRules.freezeFor(d.state().getTier(), phaseChangeLearned(d.state())))
                .orElse(PhaseChangeRules.freezeFor(MasteryTier.NOVICE, false));
    }

    /** A lunar eclipse is on (same clock as Plan A's sampler: fixed-time dimensions read as noon). */
    public static boolean eclipseNow(ServerLevel level) {
        return LunarEclipseSchedule.isEclipse(WaterChiSampler.lunarDayTime(level), WaterConfig.eclipsePeriod());
    }

    public static boolean stripped(ServerPlayer player) { return WaterChiSampler.inputsFor(player).eclipseStripped(); }

    /** Lunar eclipse or koi-stripped: no waterbending at all, and constructs collapse. */
    public static boolean bendingNegated(ServerPlayer player) { return WaterChiSampler.negatedNow(player); }

    public static boolean pushPullOpen(ServerPlayer player) {
        return WaterProfiles.get(player).pushPullWindowOpen(player.serverLevel().getGameTime());
    }

    /** Called by a successful #4 / #12 deflection (spec 2.1 push and pull). */
    public static void openPushPullWindow(ServerPlayer player) {
        setPushPullWindow(player, player.serverLevel().getGameTime() + WaterPassives.PUSH_PULL_WINDOW_TICKS);
    }

    private static void setPushPullWindow(ServerPlayer player, long until) {
        WaterProfile profile = WaterProfiles.get(player);
        profile.setPushPullWindowUntil(until);
        WaterProfiles.save(player, profile);
    }

    /** The look vector, jittered by the emotional-state spread. */
    public static Vec3 aim(ServerPlayer player, float spreadDegrees) {
        Vec3 look = player.getLookAngle();
        if (spreadDegrees <= 0f) return look;
        RandomSource r = player.getRandom();
        float yaw = (r.nextFloat() * 2f - 1f) * spreadDegrees;
        float pitch = (r.nextFloat() * 2f - 1f) * spreadDegrees;
        return look.yRot((float) Math.toRadians(yaw)).xRot((float) Math.toRadians(pitch)).normalize();
    }

    /**
     * Whether {@code other} is on the bender's side: the bender, a body on the same scoreboard team,
     * or a pet they own. Area effects (maelstrom, suspending rain) never touch these.
     */
    public static boolean isAlly(@org.jetbrains.annotations.Nullable ServerPlayer bender, Entity other) {
        if (bender == null || other == null) return false;
        if (other == bender || other.getUUID().equals(bender.getUUID())) return true;
        if (other.isAlliedTo(bender)) return true;
        return other instanceof TamableAnimal pet && pet.isOwnedBy(bender);
    }

    private static float clamp(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }
}
