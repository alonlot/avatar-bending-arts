package com.avatarbending.server.combat.clash;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.Element;
import com.avatarbending.core.combat.HitReaction;
import com.avatarbending.core.combat.clash.ClashBody;
import com.avatarbending.core.combat.clash.ClashGeometry;
import com.avatarbending.core.combat.clash.ClashOutcome;
import com.avatarbending.core.combat.clash.ClashOutcome.Kind;
import com.avatarbending.core.combat.clash.ClashOutcome.Side;
import com.avatarbending.core.combat.clash.ClashResolver;
import com.avatarbending.core.combat.clash.ClashShape;
import com.avatarbending.server.combat.HitReactions;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The live clash bodies of every level and the tick handler that lets two of them meet (fight-feel SPEC 1.5).
 *
 * <p>Bending constructs register themselves (see {@link ClashSources}); anything that is not an entity can call
 * {@link #register} directly. Every server tick, after the entities moved, the handler finds pairs of bodies
 * of DIFFERENT owners whose swept shapes touch (a grid broad phase, then a segment test so two fast shots cannot
 * pass through each other in one tick), asks {@link ClashResolver} for the outcome and applies it. Each pair
 * resolves once. A moving SHOT only clashes while it actually moves, so a rock held at its caster's side is not
 * a projectile.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class ClashRegistry {

    /** What the registry may do to a body. Only {@link #destroy} is required. */
    public interface Callbacks {
        /** Removes the body from the world (an entity is discarded). */
        void destroy();

        /** The body swallowed another: it loses this fraction of its remaining life. */
        default void weaken(double fraction) {}

        /** A struggle holds the body: it must stay for at least this many more ticks. */
        default void hold(int ticks) {}

        /** False once the body is gone (a removed entity); the registry then drops it. */
        default boolean live() { return true; }

        /** A master caught this body: it now belongs to {@code newOwner} and is turned back. */
        default boolean catchBy(@Nullable ServerPlayer newOwner) { return false; }
    }

    /** A registered body; {@link #unregister} removes it early. */
    public static final class Handle {
        private final Entry entry;

        private Handle(Entry entry) { this.entry = entry; }

        public void unregister() { entry.live = false; }

        public boolean isLive() { return entry.live; }
    }

    private static final double MOVING_MIN = 0.1;
    private static final double CELL = 16.0;
    private static final int STRUGGLE_FX_PERIOD = 4;

    private static final class Entry {
        final int id;
        @Nullable final UUID owner;
        final Supplier<ClashBody> bodySource;
        final Supplier<Vec3> position;
        @Nullable final Supplier<Vec3> tail;
        final double radius;
        final Callbacks callbacks;
        ClashBody body;
        Vec3 prev, cur;
        boolean live = true;
        boolean busy; // in a struggle or breaking into embers: takes no new clash
        final Set<Integer> met = new HashSet<>();

        Entry(int id, @Nullable UUID owner, Supplier<ClashBody> bodySource, Supplier<Vec3> position,
              @Nullable Supplier<Vec3> tail, double radius, Callbacks callbacks) {
            this.id = id;
            this.owner = owner;
            this.bodySource = bodySource;
            this.position = position;
            this.tail = tail;
            this.radius = radius;
            this.callbacks = callbacks;
            this.body = bodySource.get();
            this.cur = position.get();
            this.prev = cur;
        }

        boolean moving() { return prev.distanceToSqr(cur) >= MOVING_MIN * MOVING_MIN; }

        /** A shot only counts while it flies; streams, walls, shields and spins stand. */
        boolean active() { return body.shape() != ClashShape.SHOT || moving(); }

        double[] from() { return arr(tail != null ? tail.get() : prev); }

        double[] to() { return arr(cur); }
    }

    private record Struggle(Entry a, Entry b, long endTick, ClashOutcome outcome, long[] nextFx) {}

    private record Doomed(Entry entry, long dueTick) {}

    private static final class LevelState {
        final List<Entry> entries = new ArrayList<>();
        final List<Struggle> struggles = new ArrayList<>();
        final List<Doomed> doomed = new ArrayList<>();
    }

    private static final Map<ResourceKey<Level>, LevelState> STATES = new HashMap<>();
    private static int nextId = 1;

    private ClashRegistry() {}

    // ------------------------------------------------------------------------------ registration

    /**
     * Registers a body for non-entity constructs and later element hooks. {@code position} is read every tick
     * (for a STREAM pass its tip and use {@link #registerStream}); {@code radius} is the contact radius in blocks.
     * Bodies of the same owner never clash. Returns a handle to unregister early.
     */
    public static Handle register(ServerLevel level, @Nullable UUID owner, ClashBody body, Supplier<Vec3> position,
                                  double radius, Callbacks callbacks) {
        return register(level, owner, () -> body, position, null, radius, callbacks);
    }

    /** {@link #register} for a body whose strength or flags change over its life. */
    public static Handle register(ServerLevel level, @Nullable UUID owner, Supplier<ClashBody> body,
                                  Supplier<Vec3> position, @Nullable Supplier<Vec3> tail, double radius,
                                  Callbacks callbacks) {
        Entry e = new Entry(nextId++, owner, body, position, tail, Math.max(0.05, radius), callbacks);
        STATES.computeIfAbsent(level.dimension(), k -> new LevelState()).entries.add(e);
        return new Handle(e);
    }

    /** A stream: it lies along the segment {@code tail} to {@code tip}. */
    public static Handle registerStream(ServerLevel level, @Nullable UUID owner, ClashBody body, Supplier<Vec3> tail,
                                        Supplier<Vec3> tip, double radius, Callbacks callbacks) {
        return register(level, owner, () -> body, tip, tail, radius, callbacks);
    }

    /** Live bodies registered in {@code level} (tests and diagnostics). */
    public static int liveCount(ServerLevel level) {
        LevelState s = STATES.get(level.dimension());
        if (s == null) return 0;
        int n = 0;
        for (Entry e : s.entries) if (e.live && e.callbacks.live()) n++;
        return n;
    }

    /** Live bodies in {@code level} registered by {@code owner} (tests and diagnostics; read-only). */
    public static int liveCountOwnedBy(ServerLevel level, UUID owner) {
        LevelState s = STATES.get(level.dimension());
        if (s == null) return 0;
        int n = 0;
        for (Entry e : s.entries) if (e.live && e.callbacks.live() && owner.equals(e.owner)) n++;
        return n;
    }

    public static void clearAll() { STATES.clear(); }

    // ------------------------------------------------------------------------------ tick

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || STATES.isEmpty()) return;
        MinecraftServer server = event.getServer();
        for (Iterator<Map.Entry<ResourceKey<Level>, LevelState>> it = STATES.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<ResourceKey<Level>, LevelState> me = it.next();
            ServerLevel level = server.getLevel(me.getKey());
            if (level == null) { it.remove(); continue; }
            tick(level, me.getValue());
            if (me.getValue().entries.isEmpty()) it.remove();
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) { clearAll(); }

    private static void tick(ServerLevel level, LevelState s) {
        long now = level.getGameTime();
        for (Iterator<Entry> it = s.entries.iterator(); it.hasNext(); ) {
            Entry e = it.next();
            if (!e.live || !e.callbacks.live()) { e.live = false; it.remove(); continue; }
            e.prev = e.cur;
            e.cur = e.position.get();
            e.body = e.bodySource.get();
        }
        tickStruggles(level, s, now);
        tickDoomed(level, s, now);
        if (s.entries.size() < 2) return;

        Map<Long, List<Entry>> grid = new HashMap<>();
        for (Entry e : s.entries) {
            if (e.busy || !e.active()) continue;
            grid.computeIfAbsent(cell(e.cur.x, e.cur.z), k -> new ArrayList<>()).add(e);
        }
        // Defences stand still and may be hit from anywhere, so they sit in the grid too (the loop above keeps
        // them: only a SHOT that does not move is skipped).
        List<Entry[]> pairs = new ArrayList<>();
        for (Entry a : s.entries) {
            if (a.busy || !a.active()) continue;
            int cx = (int) Math.floor(a.cur.x / CELL), cz = (int) Math.floor(a.cur.z / CELL);
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                List<Entry> near = grid.get(key(cx + dx, cz + dz));
                if (near == null) continue;
                for (Entry b : near) {
                    if (b.id <= a.id) continue; // each unordered pair once
                    if (a.met.contains(b.id)) continue;
                    if (a.owner != null && a.owner.equals(b.owner)) continue;
                    if (ClashGeometry.touch(a.from(), a.to(), a.radius, b.from(), b.to(), b.radius)) {
                        pairs.add(new Entry[]{a, b});
                    }
                }
            }
        }
        for (Entry[] p : pairs) {
            Entry a = p[0], b = p[1];
            // Earlier pairs of this tick may have consumed one of the two.
            if (!a.live || !b.live || a.busy || b.busy || a.met.contains(b.id)) continue;
            resolve(level, s, a, b, now);
        }
    }

    private static long cell(double x, double z) { return key((int) Math.floor(x / CELL), (int) Math.floor(z / CELL)); }

    private static long key(int cx, int cz) { return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL); }

    private static double[] arr(Vec3 v) { return new double[]{v.x, v.y, v.z}; }

    // ------------------------------------------------------------------------------ outcomes

    private static void resolve(ServerLevel level, LevelState s, Entry a, Entry b, long now) {
        a.met.add(b.id);
        b.met.add(a.id);
        ClashOutcome o = ClashResolver.resolve(a.body, b.body);
        if (!o.interacts()) return;
        Vec3 meet = meetingPoint(a, b);
        com.avatarbending.server.combat.CombatTrace.log("clash t={} {} {} {} vs {} {} {} -> {} winner={} at {}", now,
                a.body.element(), a.body.shape(), a.body.strength(), b.body.element(), b.body.shape(),
                b.body.strength(), o.kind(), o.winner(), meet);
        Vec3 shotDir = travel(a, b);
        ClashBody shot = o.winner() == Side.A ? b.body : o.winner() == Side.B ? a.body : a.body;

        ClashVfx.playOutcome(level, meet, o, a.body, b.body, shotDir, shot);

        switch (o.kind()) {
            case STRUGGLE -> startStruggle(level, s, a, b, o, now);
            case EMBERS -> {
                Entry fire = o.destroysA() ? a : b;
                fire.busy = true;
                s.doomed.add(new Doomed(fire, now + o.effectTicks()));
            }
            case CATCH -> {
                Entry defence = o.winner() == Side.A ? a : b;
                Entry incoming = defence == a ? b : a;
                ServerPlayer newOwner = defence.owner == null ? null
                        : level.getServer().getPlayerList().getPlayer(defence.owner);
                if (!incoming.callbacks.catchBy(newOwner)) destroy(incoming);
            }
            default -> {
                if (o.destroysA()) destroy(a);
                if (o.destroysB()) destroy(b);
                if (o.kind() == Kind.SWALLOW) {
                    Entry winner = o.winner() == Side.A ? a : b;
                    winner.callbacks.weaken(o.winnerWeaken());
                }
            }
        }
        if (o.kind() != Kind.STRUGGLE && o.kind() != Kind.CATCH) {
            pushCaster(level, a, meet, o.pushA(), o);
            pushCaster(level, b, meet, o.pushB(), o);
        }
    }

    private static void destroy(Entry e) {
        if (!e.live) return;
        e.live = false;
        e.callbacks.destroy();
    }

    private static Vec3 meetingPoint(Entry a, Entry b) {
        // A defence is big: the effect belongs where the other body touches it.
        if (a.body.shape().isDefence() && !b.body.shape().isDefence()) return b.cur;
        if (b.body.shape().isDefence() && !a.body.shape().isDefence()) return a.cur;
        double[] m = ClashGeometry.meetingPoint(arr(a.cur), arr(b.cur));
        return new Vec3(m[0], m[1], m[2]);
    }

    /** Direction the shot of a split was flying (its last step); the default is a toward-the-defence guess. */
    private static Vec3 travel(Entry a, Entry b) {
        Entry shot = a.body.shape().isDefence() ? b : a;
        Vec3 d = shot.cur.subtract(shot.prev);
        if (d.lengthSqr() > 1e-9) return d;
        Entry other = shot == a ? b : a;
        return other.cur.subtract(shot.cur);
    }

    // ------------------------------------------------------------------------------ pushes

    private static void pushCaster(ServerLevel level, Entry e, Vec3 meet, double blocks, ClashOutcome o) {
        if (blocks <= 0) return;
        push(level, e, meet, blocks, o);
    }

    /** Skids the owner of {@code e} away from {@code meet} when they stand within the push range. */
    private static void push(ServerLevel level, Entry e, Vec3 meet, double blocks, ClashOutcome o) {
        if (e.owner == null || blocks <= 0) return;
        Entity owner = level.getEntity(e.owner);
        if (!(owner instanceof LivingEntity living) || !living.isAlive()) return;
        if (living.position().distanceTo(meet) > ClashResolver.CASTER_PUSH_RANGE) return;
        skid(living, meet, blocks, e.body.element());
    }

    /**
     * The skid animation through {@link HitReactions}, then the push set to about {@code blocks} (a skid's own
     * minimum is 2 blocks, more than a split's 0.3-0.6 slide).
     */
    static void skid(LivingEntity target, Vec3 from, double blocks, Element element) {
        HitReactions.apply(target, HitReaction.SKID, from, element);
        Vec3 away = target.position().subtract(from);
        Vec3 flat = new Vec3(away.x, 0, away.z);
        if (flat.lengthSqr() < 1e-6) flat = target.getLookAngle().scale(-1).multiply(1, 0, 1);
        if (flat.lengthSqr() < 1e-6) return;
        // Ground friction sums a velocity v over about 2.2 ticks of travel.
        Vec3 v = flat.normalize().scale(blocks / 2.2);
        Vec3 old = target.getDeltaMovement();
        target.setDeltaMovement(v.x, old.y, v.z);
        target.hurtMarked = true;
    }

    // ------------------------------------------------------------------------------ struggle / embers

    private static void startStruggle(ServerLevel level, LevelState s, Entry a, Entry b, ClashOutcome o, long now) {
        a.busy = true;
        b.busy = true;
        int ticks = o.effectTicks();
        a.callbacks.hold(ticks + 5);
        b.callbacks.hold(ticks + 5);
        s.struggles.add(new Struggle(a, b, now + ticks, o, new long[]{now + STRUGGLE_FX_PERIOD}));
    }

    private static void tickStruggles(ServerLevel level, LevelState s, long now) {
        for (Iterator<Struggle> it = s.struggles.iterator(); it.hasNext(); ) {
            Struggle st = it.next();
            Entry a = st.a(), b = st.b();
            boolean gone = !a.live || !a.callbacks.live() || !b.live || !b.callbacks.live();
            if (!gone && now < st.endTick()) {
                a.callbacks.hold(Math.max(3, (int) (st.endTick() - now) + 2));
                b.callbacks.hold(Math.max(3, (int) (st.endTick() - now) + 2));
                if (now >= st.nextFx()[0]) {
                    st.nextFx()[0] = now + STRUGGLE_FX_PERIOD;
                    Vec3 at = a.cur.add(b.cur).scale(0.5);
                    ClashVfx.play(level, at, ClashVfx.struggle(at, a.body, b.body));
                }
                continue;
            }
            it.remove();
            a.busy = false;
            b.busy = false;
            if (gone) continue; // one side ended on its own: the other carries on
            ClashOutcome o = st.outcome();
            Vec3 at = a.cur.add(b.cur).scale(0.5);
            ClashVfx.play(level, at, ClashVfx.starburst(at, a.body, b.body, 12));
            ClashVfx.sound(level, at, Kind.BOTH_DESTROYED, 0.9f);
            if (o.destroysA()) { push(level, a, at, o.pushA(), o); destroy(a); }
            if (o.destroysB()) { push(level, b, at, o.pushB(), o); destroy(b); }
        }
    }

    private static void tickDoomed(ServerLevel level, LevelState s, long now) {
        for (Iterator<Doomed> it = s.doomed.iterator(); it.hasNext(); ) {
            Doomed d = it.next();
            Entry e = d.entry();
            if (!e.live || !e.callbacks.live()) { it.remove(); continue; }
            if (now < d.dueTick()) continue;
            it.remove();
            ClashVfx.play(level, e.cur, ClashVfx.embers(e.cur, 6));
            destroy(e);
        }
    }
}
