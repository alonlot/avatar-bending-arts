package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import com.avatarbending.primitive.ProjectileMath;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Canon: "fire streams / pressurized fire blast / fire missiles" - Iroh's steady open-palm
 * pressure. Fire spec (docs/superpowers/specs/2026-09-17-fire-nation-design.md), ability 2:
 * "L hold: continuous stream - charge: pressurized torrent - R: streams that track the target".
 * The R variant is {@link FireStreamTrack}; both belong to the {@code fire_stream} family
 * (learning the root teaches both, ruling R-F).
 *
 * <p><b>The held-charge convention (Plan 1D task 6).</b> {@link AbilityContext} carries no held
 * duration - an ability resolves once, at release, with an accumulated {@code charge} - so the
 * spec's "continuous stream / pressurized torrent" is one resolved jet whose reach, width, damage
 * and number of targets all grow with the charge ({@link FireStreamCurve}). Labelled deviation
 * from the spec: it is an instantaneous jet, not a stream that keeps flowing while the key is held.
 *
 * <p><b>What one cast does</b> (server side, the only place any of it happens):
 * <ol>
 *   <li>The jet runs from the eye along the look vector to {@link FireStreamCurve#range} or the
 *       first solid block, whichever is nearer ({@link Targeting#raycastBlock}: cover stops it).</li>
 *   <li>Every living creature whose box, inflated by the jet's half-width, the jet crosses is a
 *       candidate ({@link ProjectileMath#segmentBoxEntry}, the same swept test the fireball uses).
 *       The nearest {@link FireStreamCurve#maxTargets} are hurt - once each, with fire damage
 *       ({@code FireDamage.source(level, bender, bender)}, amount through {@code FireDamage.scale})
 *       - and a creature is set alight only when its hit LANDED (a refused hit must not ignite).
 *       If the jet is full of targets it stops at the last one and does not reach the wall.</li>
 *   <li>Blocks: when it reaches a wall or floor it lights the position in front of the hit face
 *       ({@code hit.getBlockPos().relative(hit.getDirection())}, never {@code BlockPos.containing}),
 *       then tries each point along the path in turn, all through {@link FireWorldEdit} (vetoable,
 *       no block entities, no drops) under one {@link BlockEditBudget} of
 *       {@link FireStreamCurve#blockCap}: 3 for a tap, the plan's 6 at full charge.</li>
 * </ol>
 * Chi, cooldown and tier are enforced by {@code AbilityCaster} before this runs. The visuals are one
 * {@link FireStreamVfx} spec through {@code ctx.vfx()}; at Master the blue ramp is used
 * ({@link FirePassives#blueFireUnlocked}). Sound is layered vanilla (spec section 7: a low
 * {@code entity.ghast.shoot} under {@code block.fire.ambient}); no custom audio.
 *
 * <p>Animation clips (registered in {@link #register}): pose reference
 * {@code docs/superpowers/specs/2026-10-02-animation-pose-reference.md} section 5.2 row 2 -
 * windup and hold = FA-15 (low wide lunge, lead palm open and extended); release = the DD-4 / DD-7
 * arm line (lead arm forward, rear arm out along the shoulder line), FA-3 for the leg. The spec's
 * "rear hand supporting at the elbow" needs an elbow bend the rig lacks, so the rear arm is swept
 * back instead (the pose doc rates this row "partial"). Fire = Northern Shaolin (master spec 7.1).
 */
public class FireStream implements ServerAbility {
    public static final String ID = "avatarbending:fire_stream";

    /** Animation clip ids (assets/avatarbending/player_animation/). */
    public static final String WINDUP_CLIP = "avatarbending:fire_stream_windup";
    public static final String LOOP_CLIP = "avatarbending:fire_stream_charge_loop";
    public static final String RELEASE_CLIP = "avatarbending:fire_stream_release";

    /** Where the jet leaves the lead palm, relative to the eye: a little ahead and below. */
    private static final double MUZZLE_AHEAD = 0.8;
    private static final double MUZZLE_BELOW = 0.3;

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 8f; }
    @Override public int cooldownTicks() { return 15; }
    /** The reach/size/damage grow with the held charge, so chi is billed for it too. */
    @Override public boolean usesCharge() { return true; }

    /**
     * Registers the family root, its tracking variant and the animation clip set (ruling R-MS: one
     * call from {@code FireAbilities.bootstrap}).
     *
     * <p>Clips: windup, charge-hold loop, release. {@code strikeSeconds} is 0: the jet is resolved
     * on the server in the cast tick and its effect is shown at once; the server never waits for an
     * animation beat. No modifier clip: the tracking variant uses the same release pose (it emits
     * no player-emitter spec, so the server's fallback RELEASE phase plays this root's clip).
     */
    public static void register(AbilityRegistry registry, AnimationBinding animations) {
        FireStream root = new FireStream();
        registry.register(root);
        registry.register(new FireStreamTrack());
        animations.register(root.id(), new AnimationClipSet(WINDUP_CLIP, LOOP_CLIP, RELEASE_CLIP, null), 0f);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float charge = FireStreamCurve.clamp(ctx.charge());
        VfxRamp ramp = FirePassives.blueFireUnlocked(ctx.state().getTier()) ? VfxRamp.BLUE_FIRE : VfxRamp.FIRE;

        double range = FireStreamCurve.range(charge);
        Vec3 eye = player.getEyePosition();
        BlockHitResult block = Targeting.raycastBlock(player, range);
        boolean hitBlock = block.getType() == HitResult.Type.BLOCK;
        Vec3 reach = block.getLocation(); // the block face, or the range end on a miss
        Vec3 look = player.getLookAngle();

        // --- creatures: swept test of the jet against every candidate's inflated box. The sweep
        // starts at the muzzle, not the eye, and skips creatures behind the caster (see
        // FireStreamCurve.SWEEP_START): a torrent's wide box must not strike what is behind you. ---
        Vec3 sweepFrom = eye.add(look.scale(FireStreamCurve.sweepStart(eye.distanceTo(reach))));
        List<Hit> hits = struckCreatures(level, player, eye, look, sweepFrom, reach, FireStreamCurve.radius(charge));
        double[] entries = new double[hits.size()];
        for (int i = 0; i < entries.length; i++) entries[i] = hits.get(i).t;
        int[] chosen = FireStreamCurve.nearestHits(entries, FireStreamCurve.maxTargets(charge));

        float base = FireStreamCurve.damage(charge);
        int igniteSeconds = FireStreamCurve.igniteSeconds(charge);
        double stopT = 1.0;
        for (int index : chosen) {
            Hit hit = hits.get(index);
            // One scale per hit (planted form, blue fire, sun); fire damage delivered by the bender.
            float amount = FireDamage.scale(player, ctx.state().getTier(), base);
            if (hit.target.hurt(FireDamage.source(level, player, player), amount)) {
                hit.target.setSecondsOnFire(igniteSeconds);
            }
        }
        boolean full = chosen.length >= FireStreamCurve.maxTargets(charge);
        boolean struckCreature = chosen.length > 0;
        if (full) stopT = hits.get(chosen[chosen.length - 1]).t; // the jet stops at its last target

        Vec3 end = sweepFrom.add(reach.subtract(sweepFrom).scale(stopT)); // stopT is along sweepFrom -> reach
        boolean reachedBlock = hitBlock && stopT >= 1.0;

        // --- blocks: the impact first (so the cap never starves it), then the path ---
        BlockEditBudget budget = new BlockEditBudget(FireStreamCurve.blockCap(charge));
        if (reachedBlock) {
            Direction face = block.getDirection();
            FireWorldEdit.affect(level, player, block.getBlockPos(), face, budget); // spec 5.4: ice, snow, foliage, candles
            FireWorldEdit.ignite(level, player, block.getBlockPos().relative(face), face, budget);
        }
        igniteAlongPath(level, player, eye, end, reachedBlock ? block.getDirection() : Direction.UP, budget);

        // --- effects ---
        Vec3 muzzle = eye.add(look.scale(MUZZLE_AHEAD)).add(0, -MUZZLE_BELOW, 0);
        ctx.vfx().play(FireStreamVfx.beam(muzzle, end, ramp, charge, reachedBlock || struckCreature));
        playCue(level, player, charge);
    }

    /** A creature the jet crosses, and how far along the jet (fraction of the path). */
    private record Hit(LivingEntity target, double t) {}

    /**
     * Every living creature the segment {@code from -> to} crosses once each box is inflated by
     * {@code radius}. Same exclusions as the fireball: the caster (and what they ride), the dead,
     * spectators, other constructs and anything that cannot be picked; a multi-part creature (the
     * Ender Dragon) counts once, through its nearest part. A creature whose centre is behind the
     * caster ({@link FireStreamCurve#isAhead}, relative to {@code eye} and {@code look}) is skipped.
     */
    private static List<Hit> struckCreatures(ServerLevel level, ServerPlayer player, Vec3 eye, Vec3 look,
                                             Vec3 from, Vec3 to, float radius) {
        Map<Entity, Double> nearest = new LinkedHashMap<>();
        AABB search = new AABB(from, to).inflate(radius + 0.5);
        for (Entity candidate : level.getEntities(player, search, e -> true)) {
            Entity root = candidate instanceof PartEntity<?> part ? part.getParent() : candidate;
            if (!(root instanceof LivingEntity) || root instanceof BendingConstruct) continue;
            if (!root.isAlive() || root.isSpectator() || root == player) continue;
            if (!(candidate instanceof PartEntity<?>) && !candidate.isPickable()) continue;
            if (root == player.getRootVehicle() || player.isPassengerOfSameVehicle(root)) continue;
            Vec3 centre = candidate.getBoundingBox().getCenter();
            if (!FireStreamCurve.isAhead(centre.x - eye.x, centre.y - eye.y, centre.z - eye.z,
                    look.x, look.y, look.z)) continue;
            AABB box = candidate.getBoundingBox().inflate(radius);
            double t = ProjectileMath.segmentBoxEntry(from.x, from.y, from.z, to.x, to.y, to.z,
                    box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
            if (t < 0) continue;
            nearest.merge(root, t, Math::min);
        }
        List<Hit> out = new ArrayList<>(nearest.size());
        nearest.forEach((e, t) -> out.add(new Hit((LivingEntity) e, t)));
        return out;
    }

    /**
     * Tries to light each point along the jet, nearest first, until the budget is spent. A point
     * lights only if it really can burn there (air with support: the ground the jet skims, or a
     * flammable neighbour such as leaves or wool it passes - {@code FireWorldEdit.ignite} decides).
     * These positions are points ON the path, not derived from a hit, so
     * {@code BlockPos.containing} is correct for them; the face reported to the place event is
     * where the fire actually rests ({@link FireProjectileConstruct#supportFace}).
     */
    private static void igniteAlongPath(ServerLevel level, ServerPlayer player, Vec3 from, Vec3 to,
                                        Direction fallbackFace, BlockEditBudget budget) {
        Vec3 axis = to.subtract(from);
        double length = axis.length();
        if (length < 1e-6) return;
        Vec3 dir = axis.scale(1.0 / length);
        for (double d : FireStreamCurve.igniteDistances(length, FireStreamCurve.IGNITE_SPACING)) {
            if (budget.exhausted()) return;
            BlockPos pos = BlockPos.containing(from.add(dir.scale(d)));
            if (!level.hasChunkAt(pos) || level.isOutsideBuildHeight(pos)) continue;
            if (FireWorldEdit.affect(level, player, pos, fallbackFace, budget)) continue;
            FireWorldEdit.ignite(level, player, pos,
                    FireProjectileConstruct.supportFace(level, pos, fallbackFace), budget);
        }
    }

    /** The layered vanilla cue (spec section 7): a low ghast shot under a fire crackle. */
    private static void playCue(ServerLevel level, ServerPlayer player, float charge) {
        play(level, player, SoundEvents.GHAST_SHOOT, 0.9f, 0.7f - charge * 0.2f);
        play(level, player, SoundEvents.FIRE_AMBIENT, 1.0f, 1.0f - charge * 0.2f);
    }

    private static void play(ServerLevel level, ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, volume, pitch);
    }
}
