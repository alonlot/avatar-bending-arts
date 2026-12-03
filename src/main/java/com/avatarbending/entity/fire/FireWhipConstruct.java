package com.avatarbending.entity.fire;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.fire.FireWhipCurve;
import com.avatarbending.ability.fire.FireWhipGeometry;
import com.avatarbending.ability.fire.FireWhipVfx;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.sound.Beat;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.FireEntities;
import com.avatarbending.sound.FireCues;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Fire Whip's lash(es) - canon "fire whip / fire lashes / fire ribbon" (Fire spec, ability 6;
 * Zuko countering Katara's water whip). One construct per CAST: it carries one lash for the L
 * variant ({@code FireWhip}) or the whole fan for the R barrage ({@code FireWhipBarrage}), so a
 * creature that several overlapping lashes cross is hurt once, not once per lash (labelled
 * deviation from the plan, which spawned one construct per lash).
 *
 * <p><b>Life of a lash</b> (server side, one {@link #constructTick()} per tick, built on
 * {@link BendingConstruct}):
 * <ol>
 *   <li><b>Unfurl</b> ({@link FireWhipCurve#EXTEND_TICKS} ticks): the lash grows from the shoulder
 *       to full length. Each tick every lash's CURRENT curve ({@link FireWhipGeometry#arc}) is
 *       swept against the creatures' boxes inflated by {@link FireWhipCurve#HIT_RADIUS}
 *       ({@link FireWhipGeometry#arcTouchesBox}: what is drawn is what hurts). On the last unfurl
 *       tick the "crack" burst plays.</li>
 *   <li><b>Hold</b> ({@link FireWhipCurve#HOLD_TICKS} ticks): fully extended, still striking.</li>
 *   <li><b>Pull</b> (L only, up to {@link FireWhipCurve#PULL_TICKS} more ticks): the FIRST creature
 *       a lash hurts is grabbed and dragged toward the caster with {@code Targeting.tether}. The pull
 *       ends when it arrives (within arm's reach), when the tether snaps, when the creature dies or
 *       a block comes between it and the caster, or when the ticks run out. The barrage never
 *       pulls: several simultaneous grapples would fight each other.</li>
 * </ol>
 *
 * <p><b>Rules followed.</b> Damage is {@code FireDamage.source(level, this, owner)} (direct = the
 * whip, causing = the caster), amount fixed at cast through {@code FireDamage.scale}, and delivered
 * through {@link #damageOnce}: a refused hit (PvP off, a claim mod, Fire Resistance, a fire-immune
 * mob) does nothing more - in particular it does NOT grab, so a protected creature cannot be
 * dragged around. Creatures behind a block (a collider clip from the caster's eye to the creature)
 * are never touched, and the lash tip stops at the first wall ({@link #reachPoint}). Excluded:
 * the owner and everything the owner rides or shares a vehicle with, spectators, the dead,
 * non-pickable entities, other constructs. The lash ignites nothing and edits no blocks (the plan
 * gives it neither).
 *
 * <p><b>Visuals</b> go through the construct emitter only (R-C): one ANCHORED sustained effect
 * (the ribbon(s) as offsets from this entity, which stays at the shoulder point it was cast from -
 * so a caster who runs during the ~0.25 s lash sees its root stay behind, labelled limitation),
 * re-sent every tick while the lash unfurls and while it drags a creature, stopped before the
 * entity is discarded. <b>Persistence:</b> tips, damage, pull state and age are saved; a lash with
 * no readable tips discards itself.
 */
public class FireWhipConstruct extends BendingConstruct {

    /** At most this many lashes per construct (a decoder-style bound for save data). */
    public static final int MAX_LASHES = 8;

    private Vec3[] tips = new Vec3[0];
    /** Where each lash leaves from (a hand's shoulder); null means every lash leaves from the construct. */
    @Nullable private Vec3[] roots;
    /** Ticks between one lash's start and the next (0: all together, as the L lash and old saves). */
    private int stagger;
    private boolean pulls;
    private float damage;
    private double maxTether;
    private VfxRamp ramp = VfxRamp.FIRE;
    private float power;
    private int age;
    private boolean hasGrabbed;
    @Nullable private UUID grabbed;
    private int pulledTicks;
    @Nullable private VfxHandle fx;

    public FireWhipConstruct(EntityType<? extends FireWhipConstruct> type, Level level) {
        super(type, level);
    }

    /**
     * Spawns the lash(es) of one cast at {@code base} (the shoulder) reaching to each of
     * {@code tips}; see {@link #reachPoint} for choosing a tip.
     *
     * @param pulls  grab the first creature hurt and drag it in (the L lash); false for the barrage
     * @param damage fire damage per hit, already through {@code FireDamage.scale}
     * @param reach  the lashes' nominal length, which bounds the tether ({@link FireWhipCurve#maxTether})
     * @param power  0-1 visual strength (the L lash's charge)
     */
    public static FireWhipConstruct lash(ServerPlayer owner, ResourceLocation abilityId, Vec3 base,
                                         List<Vec3> tips, boolean pulls, float damage, double reach,
                                         VfxRamp ramp, float power) {
        return lash(owner, abilityId, base, tips, null, 0, pulls, damage, reach, ramp, power);
    }

    /**
     * As above, with the lashes STAGGERED: lash {@code i} starts {@code i * stagger} ticks after
     * the construct spawns, from {@code roots[i]} (the hand it is thrown with; null: the construct's
     * own position). The construct is still one, so a creature crossed by several lashes is hurt once.
     */
    public static FireWhipConstruct lash(ServerPlayer owner, ResourceLocation abilityId, Vec3 base,
                                         List<Vec3> tips, @Nullable List<Vec3> roots, int stagger,
                                         boolean pulls, float damage, double reach,
                                         VfxRamp ramp, float power) {
        if (stagger < 0 || stagger > 20) throw new IllegalArgumentException("stagger " + stagger);
        if (roots != null && roots.size() != tips.size()) throw new IllegalArgumentException("roots " + roots.size());
        if (tips.isEmpty() || tips.size() > MAX_LASHES) {
            throw new IllegalArgumentException("lash count " + tips.size());
        }
        if (!(damage >= 0f && Float.isFinite(damage))) throw new IllegalArgumentException("damage " + damage);
        if (!(reach > 0.0 && Double.isFinite(reach))) throw new IllegalArgumentException("reach " + reach);
        return BendingConstruct.spawn(owner.serverLevel(), FireEntities.FIRE_WHIP.get(), owner, abilityId,
                base, FireWhipCurve.lifeTicks(pulls) + Math.max(0, tips.size() - 1) * stagger, e -> {
                    e.tips = tips.toArray(new Vec3[0]);
                    e.roots = roots == null ? null : roots.toArray(new Vec3[0]);
                    e.stagger = stagger;
                    e.pulls = pulls;
                    e.damage = damage;
                    e.maxTether = FireWhipCurve.maxTether(reach);
                    e.ramp = ramp;
                    e.power = Float.isNaN(power) ? 0f : Math.max(0f, Math.min(1f, power));
                });
    }

    /**
     * Where a lash cast along {@code dir} ends: {@code reach} blocks from the caster's eye, or the
     * first solid block on the way, whichever is nearer (a lash does not pass through walls). The
     * ray starts at the eye, like every aim in this mod, and never mixes in the shoulder offset.
     */
    public static Vec3 reachPoint(ServerPlayer owner, Vec3 dir, double reach) {
        Vec3 eye = owner.getEyePosition();
        Vec3 end = eye.add(dir.normalize().scale(reach));
        BlockHitResult hit = owner.serverLevel().clip(new ClipContext(eye, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
    }

    // ---- read-only state for GameTests ------------------------------------------------------

    public int lashCount() { return tips.length; }
    public boolean pulls() { return pulls; }
    public float damage() { return damage; }
    public int age() { return age; }
    @Nullable public UUID grabbedId() { return grabbed; }
    public Vec3 tip(int index) { return tips[index]; }
    public int stagger() { return stagger; }

    /** Ticks after the construct's first tick at which lash {@code index} starts. */
    public int startOffset(int index) { return index * stagger; }

    // ---- the tick ------------------------------------------------------------------------------

    @Override
    protected void constructTick() {
        if (tips.length == 0 || !(level() instanceof ServerLevel level)) {
            discard();
            return;
        }
        ServerPlayer owner = owner();
        if (owner == null || owner.level() != level) { // a lash is the caster's arm: no caster, no lash
            finish();
            return;
        }
        age++;
        boolean striking = age <= FireWhipCurve.LASH_TICKS + (tips.length - 1) * stagger;
        Vec3 base = position();

        if (striking) {
            // The sweep always uses the FREE lash: once a creature is grabbed the drawn lash goes
            // taut to it, but creatures further along the lash must still be hurt (gametest fix).
            List<double[][]> arcs = arcs(base, false);
            if (!arcs.isEmpty()) sweep(level, owner, arcs);
            // Each lash cracks on its own tick, as it reaches full length.
            for (int i = 0; i < tips.length; i++) {
                if (age - startOffset(i) == FireWhipCurve.EXTEND_TICKS) crack(level, i);
            }
        }
        boolean wasPulling = grabbed != null;
        if (wasPulling) pull(level, owner);

        if (!striking && grabbed == null) {
            finish();
            return;
        }
        // Draw: every tick while it unfurls or drags a creature (and on the tick the grab is
        // let go, so the ribbon stops being taut), nothing in between: the sustained ribbon is
        // held at full strength by the client.
        if (fx == null || age <= FireWhipCurve.EXTEND_TICKS + (tips.length - 1) * stagger || wasPulling || grabbed != null) {
            draw(base);
        }
    }

    /** Sends (starting it on the first call) the anchored lash effect for the current state. */
    private void draw(Vec3 base) {
        List<Integer> live = live();
        double[] fractions = new double[live.size()];
        for (int k = 0; k < fractions.length; k++) fractions[k] = FireWhipCurve.extendFraction(age - startOffset(live.get(k)));
        var spec = FireWhipVfx.lash(base, arcs(base, true), ramp, power, width(), fractions, tips.length > 1);
        if (fx == null) fx = vfx().startAnchored(spec);
        else fx.update(spec);
    }

    private float width() {
        return tips.length > 1 ? 0.22f : 0.3f;
    }

    /** Indices of the lashes in flight now: started, and not yet past their strike window. */
    private List<Integer> live() {
        List<Integer> out = new ArrayList<>(tips.length);
        for (int i = 0; i < tips.length; i++) {
            int local = age - startOffset(i);
            if (local >= 1 && local <= FireWhipCurve.LASH_TICKS) out.add(i);
        }
        return out;
    }

    /**
     * The current curve of every lash in flight, in world space: unfurled to its own fraction of its
     * length - or, while a creature is grabbed, the (only) lash drawn taut straight to it.
     */
    private List<double[][]> arcs(Vec3 base, boolean taut) {
        Entity held = taut && grabbed != null && level() instanceof ServerLevel server ? server.getEntity(grabbed) : null;
        List<double[][]> out = new ArrayList<>(tips.length);
        for (int i : live()) {
            Vec3 root = roots == null ? base : roots[i];
            double[] b = {root.x, root.y, root.z};
            double side = roots != null ? FireWhipGeometry.barrageSide(i) // each lash bows round the outside of its own hand
                    : (i % 2 == 0) ? 1.0 : -1.0; // neighbouring lashes bulge opposite ways
            if (i == 0 && held instanceof LivingEntity target && target.isAlive()) {
                Vec3 at = target.getBoundingBox().getCenter();
                out.add(FireWhipGeometry.arc(b, new double[] {at.x, at.y, at.z}, side,
                        FireWhipCurve.liftFraction(true), FireWhipCurve.ARC_POINTS));
                continue;
            }
            double fraction = FireWhipCurve.extendFraction(age - startOffset(i));
            double[] tip = FireWhipGeometry.lerp(b, new double[] {tips[i].x, tips[i].y, tips[i].z}, fraction);
            out.add(FireWhipGeometry.arc(b, tip, side, FireWhipCurve.liftFraction(false), FireWhipCurve.ARC_POINTS));
        }
        return out;
    }

    // ---- hits ------------------------------------------------------------------------------------

    /** A creature a lash crosses: the whole creature, the part that was in the way, and how far
     *  along the lash it is first touched (nearest to the caster first). */
    private record Struck(LivingEntity root, Entity part, double distance) {}

    private void sweep(ServerLevel level, ServerPlayer owner, List<double[][]> arcs) {
        AABB bounds = null;
        for (double[][] arc : arcs) {
            for (double[] p : arc) {
                AABB point = new AABB(p[0], p[1], p[2], p[0], p[1], p[2]);
                bounds = bounds == null ? point : bounds.minmax(point);
            }
        }
        if (bounds == null) return;
        bounds = bounds.inflate(FireWhipCurve.HIT_RADIUS + 0.5);

        Map<Entity, Struck> found = new LinkedHashMap<>();
        for (Entity candidate : level.getEntities(this, bounds, this::canHit)) {
            Entity root = resolve(candidate);
            AABB box = candidate.getBoundingBox();
            double[] min = {box.minX, box.minY, box.minZ};
            double[] max = {box.maxX, box.maxY, box.maxZ};
            double nearest = Double.POSITIVE_INFINITY;
            for (double[][] arc : arcs) {
                nearest = Math.min(nearest,
                        FireWhipGeometry.distanceToFirstTouch(arc, min, max, FireWhipCurve.HIT_RADIUS));
            }
            if (Double.isInfinite(nearest)) continue;
            if (!canSee(level, owner, root)) continue;
            Struck s = new Struck((LivingEntity) root, candidate, nearest);
            found.merge(root, s, (a, b) -> a.distance <= b.distance ? a : b);
        }
        if (found.isEmpty()) return;

        List<Struck> ordered = new ArrayList<>(found.values());
        ordered.sort(Comparator.comparingDouble(Struck::distance));
        DamageSource source = FireDamage.source(level, this, owner);
        for (Struck s : ordered) {
            boolean landed = damageOnce(s.root(), s.part(), damage, source);
            // Only a LANDED hit grabs: a creature that refused the damage is not dragged, and a
            // creature hit on an earlier tick is not re-grabbed (damageOnce is false for it).
            if (landed && pulls && !hasGrabbed) {
                hasGrabbed = true;
                grabbed = s.root().getUUID();
            }
        }
    }

    /** The creature a candidate belongs to: itself, or for a multi-part creature's part the whole creature. */
    private static Entity resolve(Entity candidate) {
        return candidate instanceof PartEntity<?> part ? part.getParent() : candidate;
    }

    /**
     * Whether a lash may touch {@code candidate}: a living creature (judged, for an Ender Dragon
     * part, by the creature it belongs to) that is alive, not a spectator, not the owner, not
     * something the owner rides or shares a vehicle with, not another construct, and pickable.
     * Same rule as {@code FireProjectileConstruct}.
     */
    private boolean canHit(Entity candidate) {
        Entity root = resolve(candidate);
        if (!(root instanceof LivingEntity) || root instanceof BendingConstruct) return false;
        if (!root.isAlive() || root.isSpectator() || isOwner(root)) return false;
        if (!(candidate instanceof PartEntity<?>) && !candidate.isPickable()) return false;
        ServerPlayer owner = owner();
        return owner == null || !(root == owner.getRootVehicle() || owner.isPassengerOfSameVehicle(root));
    }

    /** Whether the caster's eye can see the creature (to its centre or to its own eyes). */
    private static boolean canSee(ServerLevel level, ServerPlayer owner, Entity target) {
        Vec3 eye = owner.getEyePosition();
        return clear(level, owner, eye, target.getBoundingBox().getCenter())
                || (target instanceof LivingEntity living && clear(level, owner, eye, living.getEyePosition()));
    }

    private static boolean clear(ServerLevel level, ServerPlayer owner, Vec3 from, Vec3 to) {
        BlockHitResult hit = level.clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        return hit.getType() == HitResult.Type.MISS;
    }

    // ---- the grab-and-pull -------------------------------------------------------------------------

    private void pull(ServerLevel level, ServerPlayer owner) {
        Entity held = level.getEntity(grabbed);
        if (!(held instanceof LivingEntity target) || !target.isAlive() || target.isPassenger()) {
            grabbed = null;
            return;
        }
        double distance = owner.position().distanceTo(target.position());
        if (!FireWhipCurve.stillPulling(distance, maxTether)
                || !clear(level, owner, owner.getEyePosition(), target.getBoundingBox().getCenter())) {
            grabbed = null; // arrived, snapped, or a block came between them: let go
            return;
        }
        Vec3 v = Targeting.tether(owner, target, FireWhipCurve.PULL_SLACK, maxTether, FireWhipCurve.PULL_STRENGTH);
        double lift = pulledTicks == 0 ? FireWhipCurve.PULL_LIFT : 0.0;
        pulledTicks++;
        target.setDeltaMovement(target.getDeltaMovement().add(v.x, v.y + lift, v.z));
        target.hurtMarked = true; // a player target only receives velocity changed server-side with this set
    }

    // ---- effects ---------------------------------------------------------------------------------

    /** The crack: a burst at the lash's tip and a sharp sound, the instant that lash is fully extended (each lash of a barrage has its own). */
    private void crack(ServerLevel level, int index) {
        vfx().play(FireWhipVfx.crack(List.of(tips[index]), ramp, power, tips.length > 1));
        FireCues.playBeatOr(level, tips[index], abilityId().toString(), Beat.IMPACT, "fire_whip.impact");
    }

    /** Stops the drawn effect (while this entity still has viewers) and removes the construct. */
    private void finish() {
        if (fx != null) fx.stop();
        discard();
    }

    @Override
    protected void onExpire() {
        if (fx != null) fx.stop();
    }

    // ---- save / load ---------------------------------------------------------------------------------

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ListTag list = new ListTag();
        for (Vec3 tip : tips) {
            CompoundTag t = new CompoundTag();
            t.putDouble("X", tip.x);
            t.putDouble("Y", tip.y);
            t.putDouble("Z", tip.z);
            list.add(t);
        }
        tag.put("Tips", list);
        tag.putInt("Stagger", stagger);
        if (roots != null) {
            ListTag rl = new ListTag();
            for (Vec3 r : roots) {
                CompoundTag t = new CompoundTag();
                t.putDouble("X", r.x);
                t.putDouble("Y", r.y);
                t.putDouble("Z", r.z);
                rl.add(t);
            }
            tag.put("Roots", rl);
        }
        tag.putBoolean("Pulls", pulls);
        tag.putFloat("Damage", damage);
        tag.putDouble("MaxTether", maxTether);
        tag.putString("Ramp", ramp.name());
        tag.putFloat("Power", power);
        tag.putInt("Age", age);
        tag.putBoolean("HasGrabbed", hasGrabbed);
        tag.putInt("PulledTicks", pulledTicks);
        if (grabbed != null) tag.putUUID("Grabbed", grabbed);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.fx = null; // a reloaded lash restarts its effect on its next tick
        this.tips = new Vec3[0];
        ListTag list = tag.getList("Tips", Tag.TAG_COMPOUND);
        if (list.isEmpty() || list.size() > MAX_LASHES) return; // unreadable: discards itself on its first tick
        Vec3[] read = new Vec3[list.size()];
        for (int i = 0; i < read.length; i++) {
            CompoundTag t = list.getCompound(i);
            Vec3 tip = new Vec3(t.getDouble("X"), t.getDouble("Y"), t.getDouble("Z"));
            if (!Double.isFinite(tip.x) || !Double.isFinite(tip.y) || !Double.isFinite(tip.z)) return;
            read[i] = tip;
        }
        this.tips = read;
        this.stagger = Math.max(0, Math.min(20, tag.getInt("Stagger")));
        this.roots = null;
        ListTag rl = tag.getList("Roots", Tag.TAG_COMPOUND);
        if (rl.size() == read.length) {
            Vec3[] rr = new Vec3[read.length];
            boolean ok = true;
            for (int i = 0; i < rr.length && ok; i++) {
                CompoundTag t = rl.getCompound(i);
                rr[i] = new Vec3(t.getDouble("X"), t.getDouble("Y"), t.getDouble("Z"));
                ok = Double.isFinite(rr[i].x) && Double.isFinite(rr[i].y) && Double.isFinite(rr[i].z);
            }
            if (ok) this.roots = rr;
        }
        this.pulls = tag.getBoolean("Pulls");
        float d = tag.getFloat("Damage");
        this.damage = d >= 0f && Float.isFinite(d) ? d : 0f;
        double reach = tag.getDouble("MaxTether");
        this.maxTether = reach > 0.0 && Double.isFinite(reach) ? reach : FireWhipCurve.maxTether(FireWhipCurve.BASE_REACH);
        try {
            this.ramp = VfxRamp.valueOf(tag.getString("Ramp"));
        } catch (IllegalArgumentException e) {
            this.ramp = VfxRamp.FIRE;
        }
        float p = tag.getFloat("Power");
        this.power = Float.isNaN(p) ? 0f : Math.max(0f, Math.min(1f, p));
        this.age = Math.max(0, tag.getInt("Age"));
        this.hasGrabbed = tag.getBoolean("HasGrabbed");
        this.pulledTicks = Math.max(0, tag.getInt("PulledTicks"));
        this.grabbed = tag.hasUUID("Grabbed") ? tag.getUUID("Grabbed") : null;
    }
}
