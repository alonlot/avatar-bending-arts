package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.RockShapes;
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
    public static final String RELEASE_CLIP = "avatarbending:earth_fists_release";

    static final double SOURCE_REACH = 5.0;
    static final float PUNCH_DAMAGE = 4f;
    static final double PUNCH_KNOCKBACK = 0.6;
    static final double PUNCH_SPEED = 1.6;
    /** Ticks the rock is levitated before the fist meets it: the release clip's punch beat. */
    static final int LIFT_TICKS = 8;
    static final double LIFT_HEIGHT = 1.6;
    /** Seconds into the release clip where the straight fist is fully extended. */
    public static final float STRIKE_SECONDS = LIFT_TICKS / 20f;

    static final float COMPRESSED_MIN = 5f;
    static final float COMPRESSED_MAX = 10f;
    static final double COMPRESSED_KNOCKBACK = 1.2;
    static final double COMPRESSED_SPEED = 1.0;
    static final int GATHER_RADIUS = 3;
    /** The chunks glide together while the dense rock rises to chest height, then it is punched. */
    static final int GATHER_TICKS = LIFT_TICKS;
    static final double GATHER_RISE = 0.6;
    static final float CHUNK_SCALE = 0.45f;
    static final float SQUEEZE_FROM = 1.35f;
    static final int MAX_CHUNKS = 4;
    /** Half the construct's 0.98 box: its centre above its feet. */
    static final double ROCK_HALF = 0.49;

    public EarthFists() {
        super("earth_fists", "earth_fists", AbilityVariant.PRIMARY, MasteryTier.NOVICE, 6f, 10);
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
        EarthFistsVfx.tearOut(level, src.pos(), take.state(), src.face(), false);
        EarthSoundCues.play(level, Vec3.atCenterOf(src.pos()), familyPath(), "windup", 0.9f, 1.0f);
        EarthBlockConstruct rock = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                Vec3.atBottomCenterOf(src.pos()), take.state(), id(), 100);
        // Loose ground is flicked as a round boulder, solid rock as a rough faceted chunk (show: both).
        rock.look(RockShapes.lookForSource(net.minecraft.core.registries.BuiltInRegistries.BLOCK
                .getKey(take.state().getBlock()).getPath()));
        rock.damage(EarthRules.scaled(PUNCH_DAMAGE, release), PUNCH_KNOCKBACK * release)
                .aimAt(aimed(player))
                .rise(LIFT_TICKS, PUNCH_SPEED, src.face(), LIFT_HEIGHT);
        if (take.phantom()) rock.phantom();
        punchAt(level, rock, LIFT_TICKS, 1.0f, false);
        for (int t = 0; t < LIFT_TICKS - 1; t += 2) {
            EarthScheduler.schedule(level, t, () -> {
                if (!rock.isRemoved()) EarthFistsVfx.riseJets(level, rock.position(), rock.carried());
            });
        }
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
        rock.boulder().damage(damage, COMPRESSED_KNOCKBACK * release)
                .squeeze(SQUEEZE_FROM)
                .rise(GATHER_TICKS, COMPRESSED_SPEED, Direction.UP, GATHER_RISE);
        if (phantom) rock.phantom();
        EarthFistsVfx.gather(level, heart, first);
        EarthSoundCues.play(level, heart, familyPath(), "loop", 1.0f, 0.8f);
        punchAt(level, rock, GATHER_TICKS, 0.7f, true);
    }

    /**
     * The release of a real hold: the rock {@link EarthFistsHold} gathered and squeezed at the
     * chest is punched away on the release clip's strike beat.
     */
    private void throwHeld(ServerPlayer player, ServerLevel level, EarthFistsHold.Gathered held, float charge,
                           float release) {
        float damage = EarthRules.compressedDamage(COMPRESSED_MIN, COMPRESSED_MAX, charge, held.taken(),
                held.planned(), release);
        held.rock().damage(damage, COMPRESSED_KNOCKBACK * release)
                .aimAt(aimed(player))
                .launchAfter(LIFT_TICKS, COMPRESSED_SPEED, 120);
        EarthSoundCues.play(level, held.rock().position(), familyPath(), "windup", 0.7f, 0.7f);
        punchAt(level, held.rock(), LIFT_TICKS, 0.7f, false);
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
