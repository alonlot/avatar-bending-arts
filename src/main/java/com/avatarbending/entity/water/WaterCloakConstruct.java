package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterCloakVfx;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.core.water.WaterCloakRules;
import com.avatarbending.core.water.WaterCloakRules.Point;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.primitive.Targeting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * #6 Water Cloak: water climbs the back and settles across the shoulder blades, and tendrils grow
 * out of it over the shoulders. Canon: <i>water cloak</i>, <i>octopus form</i>, <i>multiple water
 * whips</i>, <i>water rope</i>, <i>crushing grip of seas</i>.
 * <ul>
 *   <li><b>Cloak</b>: two tentacle arms. Each one swats an incoming projectile out of the air
 *       (auto-parry: vanilla projectiles are batted back, another bender's water or fire projectile
 *       is broken up) and lashes out at a hostile in reach, GRABBING it (water rope): the creature
 *       is held {@value WaterCloakRules#GRAB_DISTANCE} blocks in front of the bender for a moment.</li>
 *   <li><b>Octopus form</b> ({@link #becomeOctopus}): six tendrils, each with its own timer and its
 *       own target, striking and intercepting independently.</li>
 *   <li><b>Ice spear tips</b> ({@link #freezeTips}): the tips freeze mid-swing - longer reach, harder
 *       (D1-brittle) hits, no grab - and thaw back after {@value WaterCloakRules#ICE_TIP_TICKS} ticks.</li>
 * </ul>
 * Targets: hostiles (monsters), a mob that targets the bender, and whoever last hurt the bender;
 * never the bender, a construct or another tendril's grabbed creature. The tendrils are drawn as
 * held ribbons that bend with every strike ({@link WaterCloakVfx}); geometry from the pure
 * {@link WaterCloakRules}.
 */
public class WaterCloakConstruct extends WaterConstruct {
    private static final String FAMILY = "water_cloak";
    private static final int LOOP_PERIOD_TICKS = 40;
    private static final int MAX = WaterCloakRules.OCTOPUS_TENDRILS;

    private boolean octopus;
    private float damageScale = 1f;
    private int strikes;
    private int iceTicksLeft;
    /** Per tendril: ticks since its last strike began, the creature it is striking, its tip (body frame) at full extension. */
    private final int[] since = new int[MAX];
    private final UUID[] target = new UUID[MAX];
    private final Point[] aim = new Point[MAX];
    @Nullable private UUID grabbed;
    private int grabTicks;
    private int grabTendril = -1;
    private final Set<UUID> parried = new HashSet<>();
    /** The frozen tips' ice spikes for the client renderer: base, direction and length per tendril (see {@link #spikes}). */
    private static final EntityDataAccessor<CompoundTag> DATA_SPIKES =
            SynchedEntityData.defineId(WaterCloakConstruct.class, EntityDataSerializers.COMPOUND_TAG);
    /** The liquid arms for the client renderer: owner frame (forward x/z, feet offset) then each tendril's tip, body frame. */
    private static final EntityDataAccessor<CompoundTag> DATA_ARMS =
            SynchedEntityData.defineId(WaterCloakConstruct.class, EntityDataSerializers.COMPOUND_TAG);
    /** How long a frozen tip's spike is, in blocks. */
    public static final float SPIKE_LENGTH = 2.3f;

    public WaterCloakConstruct(EntityType<? extends WaterCloakConstruct> type, Level level) {
        super(type, level);
        resetTimers();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_SPIKES, new CompoundTag());
        this.entityData.define(DATA_ARMS, new CompoundTag());
    }

    /**
     * Client side: {@code {forwardX, forwardZ, feetX, feetY, feetZ}} (feet relative to this entity) followed by
     * {@code {right, up, forward}} of every tendril's tip in the body frame; empty without an owner.
     */
    public float[] arms() {
        int[] bits = this.entityData.get(DATA_ARMS).getIntArray("a");
        float[] out = new float[bits.length];
        for (int i = 0; i < bits.length; i++) out[i] = Float.intBitsToFloat(bits[i]);
        return out;
    }

    private void syncArms(ServerPlayer owner) {
        CompoundTag tag = new CompoundTag();
        int n = tendrilCount();
        Vec3 f = forward(owner), feet = owner.position().subtract(position());
        float[] v = new float[5 + 3 * n];
        v[0] = (float) f.x; v[1] = (float) f.z; v[2] = (float) feet.x; v[3] = (float) feet.y; v[4] = (float) feet.z;
        for (int i = 0; i < n; i++) {
            Point t = tip(i, owner);
            v[5 + 3 * i] = (float) t.right(); v[6 + 3 * i] = (float) t.up(); v[7 + 3 * i] = (float) t.forward();
        }
        int[] bits = new int[v.length];
        for (int i = 0; i < v.length; i++) bits[i] = Float.floatToIntBits(v[i]);
        tag.putIntArray("a", bits);
        this.entityData.set(DATA_ARMS, tag);
    }

    /**
     * Client side: the ice spikes of the frozen tips as {@code {baseX, baseY, baseZ, dirX, dirY, dirZ, length}} per
     * spike (base relative to this entity), or an empty array while the tips are water.
     */
    public float[] spikes() {
        int[] bits = this.entityData.get(DATA_SPIKES).getIntArray("s");
        float[] out = new float[bits.length];
        for (int i = 0; i < bits.length; i++) out[i] = Float.intBitsToFloat(bits[i]);
        return out;
    }

    /** Where tendril {@code i}'s spike starts and points, world space: it grows from the tip along root to tip. */
    private void syncSpikes(ServerPlayer owner) {
        CompoundTag tag = new CompoundTag();
        if (ice()) {
            int n = tendrilCount();
            int[] bits = new int[n * 7];
            Vec3 here = position();
            for (int i = 0; i < n; i++) {
                Vec3 root = toWorld(owner, WaterCloakRules.root(i));
                Vec3 tip = toWorld(owner, tip(i, owner));
                Vec3 dir = tip.subtract(root);
                dir = dir.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : dir.normalize();
                Vec3 base = tip.subtract(dir.scale(0.25)).subtract(here);
                float[] f = {(float) base.x, (float) base.y, (float) base.z, (float) dir.x, (float) dir.y, (float) dir.z,
                        SPIKE_LENGTH};
                for (int k = 0; k < 7; k++) bits[i * 7 + k] = Float.floatToIntBits(f[k]);
            }
            tag.putIntArray("s", bits);
        }
        this.entityData.set(DATA_SPIKES, tag);
    }

    private void resetTimers() {
        for (int i = 0; i < MAX; i++) {
            since[i] = WaterCloakRules.period(octopus) + WaterCloakRules.stagger(i, octopus);
            target[i] = null;
            aim[i] = null;
        }
    }

    public void setup(boolean octopus, float damageScale) {
        this.octopus = octopus;
        this.damageScale = Float.isFinite(damageScale) ? Math.max(0f, Math.min(4f, damageScale)) : 1f;
        resetTimers();
    }

    /** R on a live cloak: six arms. */
    public void becomeOctopus() {
        if (octopus) return;
        octopus = true;
        releaseGrab();
        resetTimers();
    }

    /** Shift: "freeze the tendril tips into ice spears mid-swing" - an instant phase change of the live cloak. */
    public void freezeTips() {
        releaseGrab();
        iceTicksLeft = WaterCloakRules.ICE_TIP_TICKS;
        if (phase() != WaterPhase.ICE) setPhaseNow(WaterPhase.ICE);
    }

    public boolean isOctopus() { return octopus; }

    public int strikeCount() { return strikes; }

    public int tendrilCount() { return WaterCloakRules.tendrils(octopus); }

    @Nullable public UUID grabbedId() { return grabbed; }

    @Override public boolean holdsWater() { return true; }

    /** Frozen tips are ice ribbons and frost, never a block on the bender's back. */
    @Override public boolean rendersAsBlock() { return false; }

    // ------------------------------------------------------------------ body frame

    private static Vec3 forward(ServerPlayer owner) { return Vec3.directionFromRotation(0, owner.getYRot()); }

    public static Vec3 toWorld(ServerPlayer owner, Point p) {
        Vec3 f = forward(owner);
        Vec3 r = new Vec3(-f.z, 0, f.x);
        return owner.position().add(r.scale(p.right())).add(0, p.up(), 0).add(f.scale(p.forward()));
    }

    static Point toBody(ServerPlayer owner, Vec3 world) {
        Vec3 f = forward(owner);
        Vec3 r = new Vec3(-f.z, 0, f.x);
        Vec3 d = world.subtract(owner.position());
        return new Point(d.dot(r), d.y, d.dot(f));
    }

    /** Tendril {@code i}'s tip right now, body frame. */
    Point tip(int i, @Nullable ServerPlayer owner) {
        Point idle = WaterCloakRules.idleTip(i, tickCount, octopus);
        if (i == grabTendril && grabbed != null && aim[i] != null) return aim[i];
        double e = WaterCloakRules.extension(since[i]);
        if (e <= 0 || aim[i] == null) return idle;
        return idle.lerp(aim[i], e);
    }

    // ------------------------------------------------------------------ tick

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        if (owner == null || owner.level() != level() || !owner.isAlive()) {
            collapse();
            return;
        }
        ServerLevel level = (ServerLevel) level();
        Vec3 back = toWorld(owner, new Point(0, 1.15, -0.3));
        setPos(back.x, back.y - size() * 0.5, back.z);
        if (tickCount % LOOP_PERIOD_TICKS == 1) WaterSoundCues.playFamily(level, position(), FAMILY, "loop", 0.4f);
        if (iceTicksLeft > 0 && --iceTicksLeft == 0 && phase() == WaterPhase.ICE) setPhaseNow(WaterPhase.LIQUID);

        int n = tendrilCount();
        for (int i = 0; i < n; i++) since[i]++;
        holdGrab(level, owner);
        parryProjectiles(level, owner, n);
        strike(level, owner, n);
        syncSpikes(owner);
        syncArms(owner);
    }

    private boolean ice() { return phase() == WaterPhase.ICE; }

    private Vec3 chest(ServerPlayer owner) { return owner.position().add(0, 1.1, 0); }

    private void parryProjectiles(ServerLevel level, ServerPlayer owner, int n) {
        Vec3 chest = chest(owner);
        AABB box = new AABB(chest, chest).inflate(WaterCloakRules.PARRY_RADIUS);
        List<Entity> incoming = new ArrayList<>();
        for (Projectile p : level.getEntitiesOfClass(Projectile.class, box,
                p -> p.isAlive() && p.getOwner() != owner && !parried.contains(p.getUUID()))) {
            Vec3 v = p.getDeltaMovement();
            if (v.lengthSqr() > 0.0025 && v.dot(chest.subtract(p.position())) > 0) incoming.add(p);
        }
        for (BendingConstruct c : level.getEntitiesOfClass(BendingConstruct.class, box,
                c -> c.isAlive() && (c instanceof WaterProjectileConstruct || c instanceof FireProjectileConstruct)
                        && !owner.getUUID().equals(c.ownerId()))) {
            incoming.add(c);
        }
        for (Entity p : incoming) {
            int t = freeTendril(n, p.position(), owner);
            if (t < 0) return;
            aim[t] = toBody(owner, p.position());
            since[t] = WaterCloakRules.STRIKE_OUT_TICKS; // the swat is instant: the tip is already there
            target[t] = null;
            parried.add(p.getUUID());
            Vec3 at = p.position();
            if (p instanceof Projectile proj) {
                proj.setDeltaMovement(proj.getDeltaMovement().scale(-0.6));
                proj.setOwner(owner);
                proj.hurtMarked = true;
            } else if (p instanceof WaterConstruct w) {
                w.collapse();
            } else {
                p.discard(); // fire meets the water cloak: it goes out in a hiss of steam
                WaterSoundCues.play(level, at, WaterSoundCues.Cue.STEAM, 0.8f);
            }
            vfx().play(WaterCloakVfx.swat(at, ice()));
            WaterSoundCues.playFamily(level, at, FAMILY, "impact", 0.7f);
        }
    }

    /** The ready tendril nearest to {@code at} (on its side of the body), or -1. */
    private int freeTendril(int n, Vec3 at, ServerPlayer owner) {
        Point local = toBody(owner, at);
        int best = -1;
        double bestD = Double.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            if (i == grabTendril && grabbed != null) continue;
            if (since[i] < WaterCloakRules.STRIKE_TICKS) continue;
            if (!WaterCloakRules.reaches(i, local)) continue;
            Point root = WaterCloakRules.root(i);
            double dr = root.right() - local.right(), df = root.forward() - local.forward();
            double d = dr * dr + df * df;
            if (d < bestD) {
                bestD = d;
                best = i;
            }
        }
        return best;
    }

    private void strike(ServerLevel level, ServerPlayer owner, int n) {
        boolean ice = ice();
        double reach = WaterCloakRules.reach(octopus, ice);
        Vec3 chest = chest(owner);
        // Landings first: a strike that reaches its target this tick.
        for (int i = 0; i < n; i++) {
            if (!WaterCloakRules.landsAt(since[i]) || target[i] == null) continue;
            Entity e = level.getEntity(target[i]);
            if (e instanceof LivingEntity living && living.isAlive() && living.distanceToSqr(chest) <= (reach + 1) * (reach + 1)) {
                land(level, owner, i, living, ice);
            }
            target[i] = null;
        }
        // New strikes: each ready tendril takes the nearest target no other tendril is striking.
        List<LivingEntity> targets = targets(level, owner, chest, reach);
        if (targets.isEmpty()) return;
        Set<UUID> busy = new HashSet<>();
        for (int i = 0; i < n; i++) if (target[i] != null) busy.add(target[i]);
        if (grabbed != null) busy.add(grabbed);
        for (int i = 0; i < n; i++) {
            if (i == grabTendril && grabbed != null) continue;
            if (!WaterCloakRules.ready(since[i], octopus)) continue;
            LivingEntity pick = null;
            for (LivingEntity e : targets) {
                if (!busy.contains(e.getUUID()) && reachable(owner, i, e)) {
                    pick = e;
                    break;
                }
            }
            if (pick == null) { // more arms than foes: they gang up, staggered (on a foe this side can reach)
                for (int k = 0; k < targets.size() && pick == null; k++) {
                    LivingEntity e = targets.get((i + k) % targets.size());
                    if (reachable(owner, i, e)) pick = e;
                }
            }
            if (pick == null) continue;
            if (pick.getUUID().equals(grabbed)) continue;
            busy.add(pick.getUUID());
            target[i] = pick.getUUID();
            aim[i] = toBody(owner, pick.getBoundingBox().getCenter());
            since[i] = 0;
            if (i % 2 == 0) WaterSoundCues.play(level, toWorld(owner, WaterCloakRules.root(i)), WaterSoundCues.Cue.WHIP, 0.5f);
        }
    }

    private boolean reachable(ServerPlayer owner, int i, LivingEntity e) {
        return WaterCloakRules.reaches(i, toBody(owner, e.getBoundingBox().getCenter()));
    }

    private void land(ServerLevel level, ServerPlayer owner, int i, LivingEntity victim, boolean ice) {
        float base = WaterCloakRules.damage(octopus, ice);
        float amount = (ice ? iceDamage(base) : base) * damageScale;
        if (!victim.hurt(damageSource(), amount)) return;
        strikes++;
        Vec3 at = victim.getBoundingBox().getCenter();
        Vec3 away = at.subtract(chest(owner)).multiply(1, 0, 1);
        if (WaterCloakRules.grabs(octopus, ice) && grabbed == null) {
            grabbed = victim.getUUID();
            grabTicks = WaterCloakRules.GRAB_TICKS;
            grabTendril = i;
        } else if (away.lengthSqr() > 1e-6) {
            victim.knockback(ice ? 0.6 : 0.4, -away.x, -away.z);
        }
        if (!ice) victim.clearFire();
        vfx().play(WaterCloakVfx.lash(at, ice));
        WaterSoundCues.playFamily(level, at, FAMILY, "impact", 0.8f);
        if (ice) WaterSoundCues.play(level, at, WaterSoundCues.Cue.ICE_SHATTER, 0.5f);
    }

    /** The water rope: the grabbed creature is hauled to and held in front of the bender. */
    private void holdGrab(ServerLevel level, ServerPlayer owner) {
        if (grabbed == null) return;
        Entity e = level.getEntity(grabbed);
        if (--grabTicks <= 0 || !(e instanceof LivingEntity living) || !living.isAlive()) {
            releaseGrab();
            return;
        }
        Vec3 hold = toWorld(owner, new Point(0, 0.4, WaterCloakRules.GRAB_DISTANCE));
        Vec3 pull = hold.subtract(living.position()).scale(0.35);
        living.setDeltaMovement(pull);
        living.hurtMarked = true;
        living.fallDistance = 0;
        aim[grabTendril] = toBody(owner, living.getBoundingBox().getCenter());
    }

    private void releaseGrab() {
        if (grabTendril >= 0) since[grabTendril] = WaterCloakRules.STRIKE_OUT_TICKS + 1;
        grabbed = null;
        grabTicks = 0;
        grabTendril = -1;
    }

    private List<LivingEntity> targets(ServerLevel level, ServerPlayer owner, Vec3 chest, double reach) {
        LivingEntity attacker = owner.getLastHurtByMob();
        return Targeting.sphere(level, chest, reach, owner).stream()
                .filter(e -> !isOwnedBy(e))
                .filter(e -> e instanceof Enemy || e == attacker || (e instanceof Mob m && m.getTarget() == owner))
                .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(chest)))
                .toList();
    }

    // ------------------------------------------------------------------ visuals

    @Override
    protected VfxSpec vfxSpec() {
        ServerPlayer owner = waterOwner();
        if (owner == null) return WaterCloakVfx.reservoir(position().add(0, size() * 0.5, 0), size(), ice());
        int n = tendrilCount();
        List<List<Vec3>> arms = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            List<Vec3> pts = new ArrayList<>();
            for (Point p : WaterCloakRules.tendrilPath(i, tip(i, owner), !ice()).points()) pts.add(toWorld(owner, p));
            arms.add(pts);
        }
        return WaterCloakVfx.cloak(position().add(0, size() * 0.5, 0), size(), arms, octopus, ice());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        octopus = tag.getBoolean("Octopus");
        float d = tag.getFloat("DamageScale");
        damageScale = tag.contains("DamageScale") && Float.isFinite(d) ? Math.max(0f, Math.min(4f, d)) : 1f;
        iceTicksLeft = Math.max(0, Math.min(WaterCloakRules.ICE_TIP_TICKS, tag.getInt("IceTicks")));
        Arrays.fill(target, null);
        resetTimers();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Octopus", octopus);
        tag.putFloat("DamageScale", damageScale);
        tag.putInt("IceTicks", iceTicksLeft);
    }
}
