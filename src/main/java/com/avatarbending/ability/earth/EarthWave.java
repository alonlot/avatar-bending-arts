package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthWaveRules;
import com.avatarbending.entity.earth.EarthWaveConstruct;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWaveVfx;
import com.avatarbending.network.ServerVfxEmitter;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Earth spec ability 8, <b>Earth Wave</b> - canon <i>earth wave / earth skating</i>: a wave of the
 * ground rises under the bender and carries them (Aang and Toph riding). Hold L to gather it: the
 * ground under the feet swells and a lip builds in front ({@link #chargingTick}); on release the
 * crest heaves up on the clip's lift beat ({@link #STRIKE_TICKS}) and the bender rides it along
 * their look ({@link EarthWaveConstruct.Mode#WAVE}) - 3 s tapped, 8 s at a full hold (longer at
 * full Jing), faster and taller the longer the hold. Riding costs chi every tick; Concentration:
 * any damage ends it. Sneak or cast again to step off.
 *
 * <p>Animation (Hung Gar, pose reference EA-7): a knee lift and stamp, the body sinking while both
 * arms sweep down and back as if gathering the ground; on the beat the bender rises into the
 * surfer's stance turned inward - lead knee deep, rear leg extended straight, trunk turned to the
 * travel direction, both arms trailing back and down dragging the ground along - which
 * {@link #RIDE_CLIP} holds for as long as the ride lasts (played by the client off the vehicle).
 */
public class EarthWave extends EarthAbility {
    public static final String WINDUP_CLIP = "avatarbending:earth_wave_windup";
    public static final String CHARGE_LOOP_CLIP = "avatarbending:earth_wave_charge_loop";
    public static final String RELEASE_CLIP = "avatarbending:earth_wave_release";
    /** The surfer's stance, looped while riding. */
    public static final String RIDE_CLIP = "avatarbending:earth_wave_ride";
    /** Sustained poses the client plays off the synced vehicle (not cast bindings). */
    public static final List<String> POSE_CLIPS = List.of(RIDE_CLIP, EarthWaveEarthElevator.RIDE_CLIP);
    /** Ticks into the release clip where the bender rises onto the crest: the wave heaves up. */
    public static final int STRIKE_TICKS = 6;
    public static final float STRIKE_SECONDS = STRIKE_TICKS / 20f;

    /** How far below the feet the wave looks for earth to rise from. */
    static final int GROUND_DEPTH = 2;
    /** Ticks into a hold at which the lip starts building in front. */
    static final int LIP_FROM = 10;
    static final int LOOP_SOUND_EVERY = 16;
    /** Ticks between two camera rumbles while the wave gathers. */
    static final int RUMBLE_EVERY = 8;

    public EarthWave() {
        super("earth_wave", "earth_wave", AbilityVariant.PRIMARY, MasteryTier.ADEPT, 16f, 80);
    }

    /** Hold L: a longer, faster, taller ride (R-INPUT: hold = PRIMARY cast with charge). */
    @Override
    public boolean usesCharge() {
        return true;
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        if (player.getVehicle() instanceof EarthWaveConstruct riding) {
            riding.collapse(); // cast again while riding: step off
            return;
        }
        if (player.isPassenger()) return;
        BlockPos ground = earthUnder(player);
        if (ground == null) {
            EarthWaveVfx.fizzle(level, player.position(), groundState(player));
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
            return;
        }
        float release = EarthCastContext.release(player);
        float charge = ctx.charge();
        int life = EarthWaveRules.rideTicks(charge, release);
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.9f, 0.9f + 0.2f * (1f - charge));
        if (release > 1f) EarthSoundCues.hero(level, player.position(), "earth_release", 1.0f, 1.0f);
        String id = id();
        EarthScheduler.schedule(level, STRIKE_TICKS, player.getUUID(), () -> launch(player, level, id, life, charge));
    }

    /** On the lift beat: the crest heaves up under the bender and the ride begins. */
    static void launch(ServerPlayer player, ServerLevel level, String abilityId, int life, float charge) {
        if (!casterLive(player, level) || player.isPassenger()) return;
        BlockPos ground = earthUnder(player);
        if (ground == null) {
            EarthWaveVfx.fizzle(level, player.position(), groundState(player));
            return;
        }
        BlockState state = level.getBlockState(ground);
        EarthWaveConstruct wave = EarthWaveConstruct.ride(level, player, state, ground.getY() + 1, life, charge, abilityId);
        EarthWaveVfx.launch(level, Vec3.atBottomCenterOf(ground.above()), state, wave.crestScale());
        EarthSoundCues.play(level, player.position(), "earth_wave", "release", 1.0f, charge >= 0.5f ? 0.8f : 1.0f);
        EarthSoundCues.hero(level, player.position(), "earth_grind_loop", 0.8f, 0.8f);
    }

    /**
     * Whether a scheduled step may still act for {@code player}: alive, not removed, still in the
     * same level and still connected (a bender who logged out or died during the windup gets no wave).
     */
    public static boolean casterLive(ServerPlayer player, ServerLevel level) {
        return !player.isRemoved() && player.isAlive() && player.level() == level && !player.hasDisconnected();
    }

    /** The bendable ground the bender stands on (within {@link #GROUND_DEPTH}), or null. */
    @Nullable
    static BlockPos earthUnder(ServerPlayer player) {
        BlockPos g = EarthTargets.groundUnder(player, GROUND_DEPTH);
        return g != null && EarthTargets.bendableAt(player.level(), g) ? g : null;
    }

    /**
     * Hold feedback: the ground under the feet swells - a ring of grit churning around them that
     * widens with the hold, dust lifting, and from {@link #LIP_FROM} a lip of chips building in front
     * along the look. Sneaking means the elevator is coming: nothing here.
     */
    @Override
    public void chargingTick(ServerPlayer player, int ticksHeld) {
        if (player.isShiftKeyDown() || player.isPassenger()) return;
        ServerLevel level = player.serverLevel();
        BlockPos ground = earthUnder(player);
        if (ground == null) return;
        float charge = Math.min(1f, ticksHeld / (float) ChargeClock.MAX_CHARGE_TICKS);
        BlockState state = level.getBlockState(ground);
        EarthWaveVfx.swell(level, Vec3.atBottomCenterOf(ground.above()), EarthTargets.horizontalLook(player), state,
                ticksHeld, charge, LIP_FROM);
        if (ticksHeld >= LIP_FROM && ticksHeld % RUMBLE_EVERY == 0) {
            EarthWaveVfx.rumble(new ServerVfxEmitter(player, new ResourceLocation(id())), player.position(),
                    0.1 * charge);
        }
        if (ticksHeld == LIP_FROM || (ticksHeld > LIP_FROM && ticksHeld % LOOP_SOUND_EVERY == 0)) {
            EarthSoundCues.play(level, player.position(), familyPath(), "loop", 0.4f + 0.4f * charge, 0.7f + 0.2f * charge);
        }
    }

    static BlockState groundState(ServerPlayer player) {
        BlockPos g = EarthTargets.groundUnder(player, GROUND_DEPTH);
        BlockState s = g == null ? null : player.level().getBlockState(g);
        return s == null || s.isAir() ? Blocks.DIRT.defaultBlockState() : s;
    }
}
