package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.EarthWavePalisade;
import com.avatarbending.core.earth.EarthWaveRules;
import com.avatarbending.entity.earth.EarthWaveConstruct;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWaveVfx;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Earth Wave's R modifier - General Fong's <i>outward surge</i>: the wave forced away from the
 * bender as an offensive swell, three crests abreast racing along the ground
 * ({@link EarthWaveConstruct.Mode#SURGE}), striking and throwing back every creature in its path
 * (4 damage x Jing, knockback along the surge) and crashing into a two-high berm of real earth,
 * three wide, where it ends (8 blocks out at a plain release, 5..14). The direction is the
 * horizontal look, so a level look works.
 *
 * <p>On a Jing-full release (the modifier has no held charge; the neutral-jing meter is its "held" path, release
 * {@link EarthWavePalisade#MIN_RELEASE}) the crest is drawn as the Dai Li palisade instead: five thin upright planks
 * leaning forward across the path, which break apart on the first creature they strike. The plain tap keeps the low
 * surge.
 *
 * <p>Animation (Hung Gar): from the wave's crouch both arms trail low, the body coils back over the
 * rear leg, then an outward double push - both palms thrust forward and down in a deep bow stance
 * on {@link #PUSH_TICKS}, the surge leaving on that beat - and the long follow-through.
 */
public class EarthWaveOutwardSurge extends EarthAbility {
    public static final String SURGE_CLIP = "avatarbending:earth_wave_outward_surge";
    /** Ticks into the surge clip where the double push lands: the surge leaves. */
    public static final int PUSH_TICKS = 14;
    public static final float STRIKE_SECONDS = PUSH_TICKS / 20f;
    static final float DAMAGE = 4f;

    public EarthWaveOutwardSurge() {
        super("earth_wave_outward_surge", "earth_wave", AbilityVariant.MODIFIER, MasteryTier.ADEPT, 16f, 80);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        BlockPos ground = EarthTargets.groundUnder(player, EarthWave.GROUND_DEPTH);
        if (ground == null) {
            EarthWaveVfx.fizzle(level, player.position(), EarthWave.groundState(player));
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
            return;
        }
        float release = EarthCastContext.release(player);
        int length = EarthWaveRules.surgeLength(release);
        float damage = EarthRules.scaled(DAMAGE, release);
        String id = id();
        boolean palisade = EarthWavePalisade.isPalisade(release);
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.9f, 1.1f);
        EarthScheduler.schedule(level, PUSH_TICKS, player.getUUID(), () -> push(player, level, id, length, damage, palisade));
    }

    private static void push(ServerPlayer player, ServerLevel level, String abilityId, int length, float damage,
                             boolean palisade) {
        if (!EarthWave.casterLive(player, level)) return;
        Vec3 dir = EarthTargets.horizontalLook(player);
        BlockPos ground = EarthTargets.groundUnder(player, EarthWave.GROUND_DEPTH + 2);
        BlockState state = ground == null ? EarthWave.groundState(player) : level.getBlockState(ground);
        Vec3 feet = ground == null ? player.position() : new Vec3(player.getX(), ground.getY() + 1, player.getZ());
        EarthWaveConstruct.surge(level, player, state, feet, dir, length, damage, abilityId, palisade);
        EarthWaveVfx.push(level, feet, dir, state);
        EarthSoundCues.play(level, feet, "earth_wave", "release", 1.0f, 0.85f);
        EarthSoundCues.hero(level, feet, "earth_grind_loop", 0.9f, 1.3f);
    }
}
