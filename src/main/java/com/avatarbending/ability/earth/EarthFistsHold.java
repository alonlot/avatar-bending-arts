package com.avatarbending.ability.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.server.CastGates;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStates;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Earth Fists' compression made visible WHILE the key is held (earth spec #1: "Charge holds the
 * rock at chest height, both palms pressing inward, elbows wide, visibly squeezing it smaller";
 * canon: Haru, Tyro compressing coal). The engine only casts at the release; during the hold the
 * shared earth hook {@link EarthAbility#chargingTick} (driven by {@link EarthChargeTicker} from the
 * charge start the server itself stamped) calls {@link #charging} every tick. Once the hold has
 * lasted long enough to count as a hold ({@link #GATHER_FROM}, the tick at which
 * {@link EarthRules#held} turns true) it:
 * <ol>
 *   <li>tears up to {@link #CHUNKS} surface chunks out of the ground in front of the bender, one
 *       every {@link #CHUNK_EVERY} ticks (real takes through {@link EarthWorldEdit}, journalled),
 *       each gliding into a point in front of the chest;</li>
 *   <li>holds ONE rock there ({@link EarthBlockConstruct.Mode#HELD}) that swells as the chunks
 *       merge, then is squeezed smaller until it fuses into its denser block at a full charge
 *       ({@link #FUSE_AT}), and keeps breathing in the palms after that.</li>
 * </ol>
 * The release ({@link EarthFists}) {@linkplain #claim claims} the held rock and punches it on the
 * release clip's strike beat. A hold that ends any other way (abandoned, refused, the bender can no
 * longer act, logged out) stops refreshing the rock, which then drops on its own
 * ({@code EarthBlockConstruct.HELD_DROP_TICKS}): it falls and lands as a real block, nothing hovers on.
 *
 * <p>Nothing is spent during the hold: chi, cooldown and the earth cast gate's jing are the cast's.
 * The gate's canon conditions (metal enclosure, surveyors' chains) and the chi the cast will need
 * are checked once before the first chunk moves, so a hold that could not be cast moves nothing.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthFistsHold {
    static final String ID = "avatarbending:earth_fists";
    /** Hold ticks before the gather starts: the first tick a release would count as a hold. */
    public static final int GATHER_FROM = (int) Math.ceil(EarthRules.HOLD_THRESHOLD * ChargeClock.MAX_CHARGE_TICKS);
    public static final int CHUNKS = 3;
    static final int CHUNK_EVERY = 3;
    static final int CONVERGE_TICKS = 6;
    /** The rock fuses dense at a full charge. */
    public static final int FUSE_AT = ChargeClock.MAX_CHARGE_TICKS;
    static final float FIRST_SCALE = 0.85f;
    static final float LOOSE_SCALE = 1.15f;
    static final float DENSE_SCALE = 0.72f;
    static final float CHUNK_SCALE = 0.6f;
    /** Rock centre above the feet (the sunk horse stance's chest). */
    static final double CHEST = 0.95;
    /** Where the palms are, ahead of the body's centre; the rock sits just beyond them. */
    static final double PALMS = 0.42;
    static final int SEARCH_RADIUS = 3;

    private static final Map<UUID, Hold> HOLDS = new HashMap<>();

    private EarthFistsHold() {}

    /** What a release takes over from the hold. */
    public record Gathered(EarthBlockConstruct rock, int taken, int planned) {}

    private static final class Hold {
        final List<BlockPos> sources;
        int lastHeld = -1;
        int lastServerTick;
        boolean refused;
        int next;
        int taken;
        int firstTakenAt = -1;
        boolean phantom;
        @Nullable BlockState first;
        @Nullable EarthBlockConstruct rock;
        boolean fused;
        boolean squeezeCue;

        Hold(List<BlockPos> sources, boolean refused) {
            this.sources = sources;
            this.refused = refused;
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Hold h = HOLDS.remove(event.getEntity().getUUID());
        if (h != null) drop(h);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        HOLDS.clear();
    }

    /**
     * One tick of an active hold of Earth Fists ({@link EarthFists#chargingTick}, driven by
     * {@link EarthChargeTicker}). {@code ticksHeld} counts from the server's own charge start. A
     * new hold (the count went back, or a tick was skipped) drops whatever the last one held.
     */
    static void charging(ServerPlayer player, int ticksHeld) {
        UUID id = player.getUUID();
        int now = player.server.getTickCount();
        Hold hold = HOLDS.get(id);
        if (hold != null && (ticksHeld <= hold.lastHeld || now - hold.lastServerTick > 1)) {
            HOLDS.remove(id);
            drop(hold);
            hold = null;
        }
        if (ticksHeld < GATHER_FROM) return;
        if (hold == null) {
            BenderState state = BenderData.of(player).resolve().map(BenderData::state).orElse(null);
            if (state == null) return;
            hold = open(player, state);
            HOLDS.put(id, hold);
        }
        hold.lastHeld = ticksHeld;
        hold.lastServerTick = now;
        if (!hold.refused) advance(player, hold, ticksHeld);
    }

    /**
     * The release takes the held rock (fused now if the hold was cut short); null when the hold
     * gathered nothing, and then the cast compresses on the spot as before.
     */
    @Nullable
    public static Gathered claim(ServerPlayer player) {
        Hold h = HOLDS.remove(player.getUUID());
        if (h == null) return null;
        // Only the hold this release ends: one still being charged on the tick before.
        if (player.server.getTickCount() - h.lastServerTick > 2) {
            drop(h);
            return null;
        }
        if (h.refused || h.taken == 0 || h.first == null) return null;
        ServerLevel level = player.serverLevel();
        if (h.rock == null || h.rock.isRemoved()) {
            h.rock = spawnRock(level, player, h, LOOSE_SCALE);
        }
        if (!h.fused) fuse(level, h);
        return new Gathered(h.rock, h.taken, Math.max(h.taken, h.sources.size()));
    }

    // ------------------------------------------------------------------------------------------

    private static Hold open(ServerPlayer player, BenderState state) {
        ServerAbility ability = Abilities.REGISTRY.get(ID).filter(a -> a instanceof ServerAbility)
                .map(a -> (ServerAbility) a).orElse(null);
        if (ability == null) return new Hold(List.of(), true);
        // The cast's own canon conditions and chi, checked before anything moves (nothing is spent).
        if (!CastGates.check(player, state, ability, 1f).allowed()) return new Hold(List.of(), true);
        if (!player.getAbilities().instabuild && state.chi().get() < ability.chiCost()) {
            return new Hold(List.of(), true);
        }
        List<BlockPos> sources;
        try (EarthEditSession s = EarthWorldEdit.begin(player.serverLevel(), player, ID, CHUNKS)) {
            sources = inFront(player, s);
        }
        return new Hold(sources, sources.isEmpty());
    }

    /** Bendable surface blocks near the feet, the ones in front first (the bender scoops what is before it). */
    private static List<BlockPos> inFront(ServerPlayer player, EarthEditSession s) {
        List<BlockPos> around = EarthTargets.bendableSurfaceAround(player, s, SEARCH_RADIUS, 48);
        Vec3 look = EarthTargets.horizontalLook(player);
        Vec3 spot = player.position().add(look.scale(1.6));
        List<BlockPos> sorted = new ArrayList<>(around);
        sorted.sort(Comparator.comparingDouble(p -> {
            double dx = p.getX() + 0.5 - spot.x;
            double dz = p.getZ() + 0.5 - spot.z;
            return dx * dx + dz * dz;
        }));
        return sorted.size() > CHUNKS ? new ArrayList<>(sorted.subList(0, CHUNKS)) : sorted;
    }

    private static void advance(ServerPlayer player, Hold h, int e) {
        ServerLevel level = player.serverLevel();
        while (h.next < h.sources.size() && e >= GATHER_FROM + h.next * CHUNK_EVERY) {
            tearOut(level, player, h, h.sources.get(h.next), e);
            h.next++;
        }
        if (h.taken == 0) {
            if (h.next >= h.sources.size()) h.refused = true;
            return;
        }
        int firstArrival = h.firstTakenAt + CONVERGE_TICKS;
        if (e < firstArrival) return;
        int growEnd = Math.max(firstArrival + 1, GATHER_FROM + (h.sources.size() - 1) * CHUNK_EVERY + CONVERGE_TICKS);
        float scale;
        if (e <= growEnd) {
            float t = (e - firstArrival) / (float) (growEnd - firstArrival);
            scale = FIRST_SCALE + (LOOSE_SCALE - FIRST_SCALE) * t;
        } else if (e < FUSE_AT) {
            if (!h.squeezeCue) {
                h.squeezeCue = true;
                EarthSoundCues.play(level, centre(player, LOOSE_SCALE), EarthFistsVfx.FAMILY, "loop", 1.0f, 0.75f);
            }
            float t = (e - growEnd) / (float) Math.max(1, FUSE_AT - growEnd);
            float eased = t * t * (3f - 2f * t);
            scale = LOOSE_SCALE + (DENSE_SCALE - LOOSE_SCALE) * eased + 0.03f * (float) Math.sin(e * 2.3);
        } else {
            scale = DENSE_SCALE + 0.025f * (float) Math.sin(e * 0.55);
        }
        if (h.rock == null || h.rock.isRemoved()) h.rock = spawnRock(level, player, h, scale);
        if (e >= FUSE_AT && !h.fused) fuse(level, h);
        h.rock.hold(bottom(player, scale), scale);
        Vec3 c = centre(player, scale);
        if (e > growEnd && !h.fused && (e & 1) == 0) EarthFistsVfx.squeezing(level, c, h.rock.carried(), scale);
        if (h.fused && e % 6 == 0) EarthFistsVfx.breathing(level, c, h.rock.carried());
    }

    private static void tearOut(ServerLevel level, ServerPlayer player, Hold h, BlockPos p, int e) {
        EarthEditSession.Take t;
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, ID, 1)) {
            if (!s.canBend(p)) return;
            t = s.take(p, Direction.UP);
        }
        if (!t.construct()) return;
        if (h.first == null) {
            h.first = t.state();
            h.firstTakenAt = e;
        }
        h.taken++;
        h.phantom |= t.phantom();
        EarthFistsVfx.tearOut(level, p, t.state(), Direction.UP, true);
        EarthSoundCues.play(level, Vec3.atCenterOf(p), EarthFistsVfx.FAMILY, "windup", 0.9f, 0.85f + 0.1f * h.taken);
        EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                        Vec3.atBottomCenterOf(p), t.state(), ID, CONVERGE_TICKS + 20)
                .converge(centre(player, LOOSE_SCALE), CONVERGE_TICKS, CHUNK_SCALE);
    }

    private static EarthBlockConstruct spawnRock(ServerLevel level, ServerPlayer player, Hold h, float scale) {
        EarthBlockConstruct rock = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                bottom(player, scale), h.first, ID, 20 * 60);
        if (h.phantom) rock.phantom();
        EarthFistsVfx.gather(level, centre(player, scale), h.first);
        return rock.boulder().hold(bottom(player, scale), scale);
    }

    private static void fuse(ServerLevel level, Hold h) {
        h.fused = true;
        if (h.rock == null || h.first == null) return;
        BlockState dense = EarthStates.compressed(h.first);
        h.rock.fuse(dense);
        Vec3 c = h.rock.position().add(0, h.rock.getBbHeight() / 2.0, 0);
        EarthFistsVfx.fused(level, c, dense);
        EarthSoundCues.play(level, c, EarthFistsVfx.FAMILY, "impact", 0.8f, 0.6f);
    }

    private static void drop(Hold h) {
        if (h.rock != null && !h.rock.isRemoved() && h.rock.heldUnreleased()) h.rock.fall();
    }

    /** The held rock's centre: chest height, just beyond the palms (a bigger rock sits further out). */
    static Vec3 centre(ServerPlayer player, float scale) {
        Vec3 look = EarthTargets.horizontalLook(player);
        double out = PALMS + 0.49 * scale;
        return player.position().add(look.x * out, CHEST, look.z * out);
    }

    private static Vec3 bottom(ServerPlayer player, float scale) {
        return centre(player, scale).subtract(0, EarthFists.ROCK_HALF, 0);
    }
}
