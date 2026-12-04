package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.combat.HitReaction;
import com.avatarbending.core.earth.EarthFistsRules;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.RockShapes;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStates;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Earth spec ability 1, <b>Earth Fists</b> - canon <i>earth and stone levitation</i>,
 * <i>earth block</i>, <i>earth compression</i>. L: levitate a nearby block (really taken out of
 * the ground, or out of the wall you aim at) and punch it at the target; it lands and stays as a
 * real block. Hold: <b>earth compression</b> - two to four surface chunks are torn up, glide
 * together and are squeezed into one dense rock (gravel to stone, stone to deepslate, master spec
 * 5.4), slower and heavier. Canon: Haru; Tyro and Haru compressing coal (the ordinary,
 * non-Avatar compression).
 *
 * <p>Animation (Hung Gar): deep <b>horse stance</b>, weight dropped straight down through both
 * heels. The rock rises on an upward scooping bridge-hand; the punch is a straight fist from the
 * hip with the shoulders square - force travels floor to fist. The charge loop holds the rock at
 * chest height, both palms pressing inward, elbows wide, visibly squeezing. Clips:
 * {@code earth_fists_windup}, {@code earth_fists_charge_loop}, {@code earth_fists_release}; the
 * lift lasts {@link #LIFT_TICKS}, so the rock leaves exactly on the release clip's punch beat
 * ({@link #STRIKE_SECONDS}).
 */
public class EarthFists extends EarthAbility {
    public static final String WINDUP_CLIP = "avatarbending:earth_fists_windup";
    public static final String CHARGE_LOOP_CLIP = "avatarbending:earth_fists_charge_loop";
    /** The tap: knee-lift, stamp, punch. */
    public static final String RELEASE_CLIP = "avatarbending:earth_fists_release";
    /** The hold's release: the rock is already held at the chest, so no stamp, just the punch. */
    public static final String RELEASE_CHARGED_CLIP = "avatarbending:earth_fists_release_charged";
    /** The low kick-launch (a tap with the look more than {@link EarthFistsRules#KICK_PITCH_DEG} below the horizon). */
    public static final String KICK_CLIP = "avatarbending:earth_fists_kick";
    /** Animation-only binding of the kick (not an ability): started by {@link #kick}, like the war hammer swing. */
    public static final String KICK_BINDING = "avatarbending:earth_fists_kick";

    static final double SOURCE_REACH = 5.0;
    static final float PUNCH_DAMAGE = 4f;
    static final double PUNCH_SPEED = 1.6;
    /**
     * The tap, from the cast: {@link #STAMP_TICKS} of knee-lift (the rock sits in its hole), the stamp, then
     * the rock pops out for {@link #RISE_TICKS} (show: 1-2 ticks, dust jets at its base), hangs
     * {@link #HOVER_TICKS} and the fist meets it on the release clip's punch beat, {@link #LIFT_TICKS} after the cast.
     */
    static final int STAMP_TICKS = 6;
    /** The rock comes out of the ground in 2 ticks (show: 1-2), hangs {@link #HOVER_TICKS}, then the fist meets it. */
    static final int RISE_TICKS = 2;
    static final int HOVER_TICKS = 4;
    static final int LIFT_TICKS = STAMP_TICKS + RISE_TICKS + HOVER_TICKS;
    static final double LIFT_HEIGHT = 1.6;
    /** Seconds into the (tap) release clip where the straight fist is fully extended. */
    public static final float STRIKE_SECONDS = LIFT_TICKS / 20f;
    /** The stamp: the beat the knee comes down and the rock leaves the ground (seconds into the tap clip). */
    public static final float STAMP_SECONDS = STAMP_TICKS / 20f;
    /** The hold's release: the held rock is punched on this beat of {@link #RELEASE_CHARGED_CLIP}. */
    static final int CHARGED_LIFT_TICKS = 8;
    public static final float CHARGED_STRIKE_SECONDS = CHARGED_LIFT_TICKS / 20f;

    /** Kick: the foot meets the rock this many ticks after the cast (seconds into {@link #KICK_CLIP}). */
    static final int KICK_TICKS = 8;
    /** The kick's rock sits in its hole while the leg winds back, then pops out (2 ticks) and hangs 1 before the kick. */
    static final int KICK_POP_AT = 5;
    static final int KICK_RISE_TICKS = 2;
    public static final float KICK_STRIKE_SECONDS = KICK_TICKS / 20f;
    /** Blocks per tick a kicked rock skims along the floor. */
    static final double KICK_SPEED = 1.1;
    /** The rock pops up out of its hole to the surface (hole depth 1) plus this much before it is kicked. */
    static final double KICK_POP = 1.15;
    /** A kick aims at the creature nearest the horizontal look within this many degrees and blocks. */
    static final double KICK_AIM_DEGREES = 22.0;
    static final double KICK_AIM_RANGE = 24.0;

    static final float COMPRESSED_MIN = 5f;
    static final float COMPRESSED_MAX = 10f;
    static final double COMPRESSED_SPEED = 1.0;
    static final int GATHER_RADIUS = 3;
    /** The chunks glide together while the dense rock rises to chest height, then it is punched. */
    static final int GATHER_TICKS = CHARGED_LIFT_TICKS;
    static final double GATHER_RISE = 0.6;
    static final float CHUNK_SCALE = 0.45f;
    static final float SQUEEZE_FROM = 1.35f;
    static final int MAX_CHUNKS = 4;
    /** Half the construct's 0.98 box: its centre above its feet. */
    static final double ROCK_HALF = 0.49;

    public EarthFists() {
        super("earth_fists", "earth_fists", AbilityVariant.PRIMARY, MasteryTier.NOVICE, 6f, 10);
    }

    /**
     * Registers the animation bindings: the root's four clips (the tap release is the stamp-and-punch), the
     * hold's own release, and the kick's animation-only binding.
     */
    public static void bindAnimations(AnimationBinding animations, EarthFists root, EarthFistsEarthSmash smash) {
        animations.register(root.id(), new AnimationClipSet(WINDUP_CLIP, CHARGE_LOOP_CLIP, RELEASE_CLIP,
                EarthFistsEarthSmash.SMASH_CLIP), STRIKE_SECONDS);
        animations.registerChargedRelease(root.id(), RELEASE_CHARGED_CLIP, EarthRules.HOLD_THRESHOLD);
        animations.register(smash.id(), new AnimationClipSet(WINDUP_CLIP, null,
                EarthFistsEarthSmash.SMASH_CLIP, null), EarthFistsEarthSmash.STRIKE_SECONDS);
        animations.register(KICK_BINDING, new AnimationClipSet(WINDUP_CLIP, null, KICK_CLIP, null), KICK_STRIKE_SECONDS);
    }

    /** Hold-L compression scales with the charge (R-INPUT: hold = PRIMARY cast with charge). */
    @Override
    public boolean usesCharge() {
        return true;
    }

    /** Compression shown during the hold: the chunks tear out, gather and are squeezed at the chest. */
    @Override
    protected void chargingTick(ServerPlayer player, int ticksHeld) {
        EarthFistsHold.charging(player, ticksHeld);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        if (release > 1f) {
            EarthFistsVfx.jingRelease(level, player.position(), groundState(player));
            EarthSoundCues.hero(level, player.position(), "earth_release", 1.0f, 1.0f);
        }
        try (EarthEditSession session = EarthWorldEdit.begin(level, player, id(), MAX_CHUNKS + 1)) {
            if (EarthRules.held(ctx.charge())) {
                EarthFistsHold.Gathered held = EarthFistsHold.claim(player);
                if (held != null) {
                    throwHeld(player, level, held, ctx.charge(), release);
                } else {
                    compress(player, level, session, ctx.charge(), release);
                }
            } else if (EarthFistsRules.isKick(player.getXRot())) {
                kick(player, level, session, release);
            } else {
                levitateAndPunch(player, level, session, release);
            }
        }
    }

    private void levitateAndPunch(ServerPlayer player, ServerLevel level, EarthEditSession session, float release) {
        EarthTargets.Source src = EarthTargets.bendableSourceHit(player, session,
                EarthCastContext.range(player, SOURCE_REACH));
        if (src == null) {
            fizzle(player, level);
            return;
        }
        EarthEditSession.Take take = session.take(src.pos(), src.face());
        if (!take.construct()) {
            fizzle(player, level);
            return;
        }
        EarthBlockConstruct rock = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                Vec3.atBottomCenterOf(src.pos()), take.state(), id(), 100);
        // Loose ground is flicked as a round boulder, solid rock as a rough faceted chunk (show: both).
        rock.look(RockShapes.lookForSource(net.minecraft.core.registries.BuiltInRegistries.BLOCK
                .getKey(take.state().getBlock()).getPath()));
        rock.damage(EarthRules.scaled(PUNCH_DAMAGE, release), 0)
                .reaction(HitReaction.SKID)
                .aimAt(aimed(player))
                .rise(RISE_TICKS, PUNCH_SPEED, src.face(), LIFT_HEIGHT)
                .hover(HOVER_TICKS)
                .delayRise(STAMP_TICKS);
        if (take.phantom()) rock.phantom();
        BlockState state = take.state();
        // The stamp (Hung Gar knee-lift-and-stamp): the foot comes down, the ground tears and the rock rises.
        EarthScheduler.schedule(level, STAMP_TICKS, () -> {
            if (rock.isRemoved()) return;
            EarthFistsVfx.stamp(level, player.position(), groundState(player));
            EarthFistsVfx.tearOut(level, src.pos(), state, src.face(), false);
            EarthSoundCues.play(level, Vec3.atCenterOf(src.pos()), familyPath(), "windup", 0.9f, 1.0f);
        });
        punchAt(level, rock, LIFT_TICKS, 1.0f, false);
        for (int t = STAMP_TICKS; t < STAMP_TICKS + 1; t++) { // one set of jets as the rock leaves the ground, not a carpet
            EarthScheduler.schedule(level, t, () -> {
                if (!rock.isRemoved()) EarthFistsVfx.riseJets(level, rock.position(), rock.carried());
            });
        }
    }

    /**
     * The low kick-launch (show: invasion earthbenders kick round boulders along the ground at shin height):
     * a tap with the look below the horizon by more than {@link EarthFistsRules#KICK_PITCH_DEG}. A round
     * boulder pops out of the ground just ahead of the feet, the leg sweeps through it on the kick beat
     * ({@link #KICK_TICKS}) with a ring of dust, and it skims the floor at knee height along the horizontal
     * look (or at the creature nearest it) instead of flying at the chest.
     */
    private void kick(ServerPlayer player, ServerLevel level, EarthEditSession session, float release) {
        EarthTargets.Source src = EarthTargets.bendableNearFeet(player, session);
        if (src == null) {
            fizzle(player, level);
            return;
        }
        EarthEditSession.Take take = session.take(src.pos(), src.face());
        if (!take.construct()) {
            fizzle(player, level);
            return;
        }
        BlockState state = take.state();
        Vec3 heading = kickHeading(player, level);
        EarthBlockConstruct rock = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                Vec3.atBottomCenterOf(src.pos()), state, id(), 100);
        rock.boulder().scaled(EarthFistsRules.KICK_ROCK_SCALE)
                .damage(EarthRules.scaled(PUNCH_DAMAGE, release), 0)
                .reaction(HitReaction.SKID)
                .rise(KICK_RISE_TICKS, KICK_SPEED, Direction.UP, KICK_POP)
                .hover(KICK_TICKS - KICK_POP_AT - KICK_RISE_TICKS)
                .delayRise(KICK_POP_AT)
                .skim(heading);
        if (take.phantom()) rock.phantom();
        // the kick animation replaces the punch on every client (noting an emission stops the default broadcast)
        AnimationSync.broadcastPhase(player, KICK_BINDING, AnimationPhase.RELEASE);
        AnimationSync.noteVfxEmitted(player);
        Vec3 base = Vec3.atBottomCenterOf(src.pos()).add(0, 1.0, 0);
        // the rock tears out of the ground on the beat the knee comes through, then the foot meets it
        EarthScheduler.schedule(level, KICK_POP_AT, () -> {
            if (rock.isRemoved()) return;
            EarthFistsVfx.tearOut(level, src.pos(), state, src.face(), false);
            EarthSoundCues.play(level, Vec3.atCenterOf(src.pos()), familyPath(), "windup", 0.8f, 0.9f);
        });
        EarthScheduler.schedule(level, KICK_TICKS, () -> {
            if (rock.isRemoved()) return;
            EarthFistsVfx.kickRing(level, base, state);
            EarthSoundCues.play(level, base, familyPath(), "release", 1.0f, 1.15f);
        });
    }

    /**
     * The horizontal unit direction a kicked rock flies: at the creature nearest the horizontal look (within
     * {@link #KICK_AIM_DEGREES} and {@link #KICK_AIM_RANGE}), else straight along the horizontal look. The look
     * itself points at the floor, so unlike the punch the 3D look ray is no use.
     */
    static Vec3 kickHeading(ServerPlayer player, ServerLevel level) {
        Vec3 look = EarthTargets.horizontalLook(player);
        double minCos = Math.cos(Math.toRadians(KICK_AIM_DEGREES));
        LivingEntity best = null;
        double bestCos = minCos;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(KICK_AIM_RANGE, 4.0, KICK_AIM_RANGE), x -> x != player && x.isAlive())) {
            Vec3 to = new Vec3(e.getX() - player.getX(), 0, e.getZ() - player.getZ());
            double len = to.length();
            if (len < 0.5 || len > KICK_AIM_RANGE) continue;
            double cos = to.dot(look) / len;
            if (cos > bestCos) {
                bestCos = cos;
                best = e;
            }
        }
        if (best == null) return look;
        Vec3 to = new Vec3(best.getX() - player.getX(), 0, best.getZ() - player.getZ());
        return to.normalize();
    }

    private void compress(ServerPlayer player, ServerLevel level, EarthEditSession session, float charge, float release) {
        int wanted = Math.min(MAX_CHUNKS, EarthRules.compressionChunks(charge, release));
        List<BlockPos> sources = EarthTargets.bendableSurfaceAround(player, session, GATHER_RADIUS, wanted);
        Vec3 bottom = player.position().add(EarthTargets.horizontalLook(player).scale(1.6)).add(0, 0.3, 0);
        Vec3 heart = bottom.add(0, ROCK_HALF + GATHER_RISE, 0);
        BlockState first = null;
        int taken = 0;
        boolean phantom = false;
        for (BlockPos p : sources) {
            EarthEditSession.Take t = session.take(p, Direction.UP);
            if (!t.construct()) continue;
            if (first == null) first = t.state();
            taken++;
            phantom |= t.phantom();
            EarthFistsVfx.tearOut(level, p, t.state(), Direction.UP, false);
            EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                            Vec3.atBottomCenterOf(p), t.state(), id(), GATHER_TICKS + 20)
                    .converge(heart, GATHER_TICKS, CHUNK_SCALE);
        }
        if (first == null) {
            fizzle(player, level);
            return;
        }
        BlockState dense = EarthStates.compressed(first);
        float damage = EarthRules.compressedDamage(COMPRESSED_MIN, COMPRESSED_MAX, charge, taken, wanted, release);
        EarthBlockConstruct rock = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                bottom, dense, id(), 120);
        rock.boulder().damage(damage, 0).reaction(HitReaction.KNOCKDOWN)
                .squeeze(SQUEEZE_FROM)
                .rise(GATHER_TICKS, COMPRESSED_SPEED, Direction.UP, GATHER_RISE);
        if (phantom) rock.phantom();
        EarthFistsVfx.gather(level, heart, first);
        EarthSoundCues.play(level, heart, familyPath(), "loop", 1.0f, 0.8f);
        punchAt(level, rock, GATHER_TICKS, 0.7f, true);
        EarthFistsDustWall.follow(level, player, rock, GATHER_TICKS);
    }

    /**
     * The release of a real hold: the rock {@link EarthFistsHold} gathered and squeezed at the
     * chest is punched away on the release clip's strike beat.
     */
    private void throwHeld(ServerPlayer player, ServerLevel level, EarthFistsHold.Gathered held, float charge,
                           float release) {
        float damage = EarthRules.compressedDamage(COMPRESSED_MIN, COMPRESSED_MAX, charge, held.taken(),
                held.planned(), release);
        held.rock().damage(damage, 0).reaction(HitReaction.KNOCKDOWN)
                .aimAt(aimed(player))
                .launchAfter(CHARGED_LIFT_TICKS, COMPRESSED_SPEED, 120);
        EarthSoundCues.play(level, held.rock().position(), familyPath(), "windup", 0.7f, 0.7f);
        punchAt(level, held.rock(), CHARGED_LIFT_TICKS, 0.7f, false);
        // show: a low wall of dust rolls along with the boulder and shoves what it reaches
        EarthFistsDustWall.follow(level, player, held.rock(), CHARGED_LIFT_TICKS);
    }

    /** The creature on the bender's look line, which the punched rock flies at (null: the look point). */
    static LivingEntity aimed(ServerPlayer player) {
        return Targeting.raycastEntity(player, 32.0, e -> e != player);
    }

    /** On the punch beat: the crack of the fist meeting the rock, and (compression) the fuse puff. */
    private void punchAt(ServerLevel level, EarthBlockConstruct rock, int ticks, float pitch, boolean fused) {
        EarthScheduler.schedule(level, ticks, () -> {
            if (rock.isRemoved()) return;
            Vec3 c = rock.position().add(0, rock.getBbHeight() / 2.0, 0);
            if (fused) EarthFistsVfx.fused(level, c, rock.carried());
            EarthFistsVfx.punch(level, c, rock.carried());
            EarthSoundCues.play(level, c, familyPath(), "release", 1.0f, pitch);
        });
    }

    private void fizzle(ServerPlayer player, ServerLevel level) {
        EarthFistsVfx.fizzle(level, player.position(), groundState(player));
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
    }

    static BlockState groundState(ServerPlayer player) {
        BlockPos g = EarthTargets.groundUnder(player, 2);
        BlockState s = g == null ? null : player.level().getBlockState(g);
        return s == null || s.isAir() ? Blocks.DIRT.defaultBlockState() : s;
    }
}
