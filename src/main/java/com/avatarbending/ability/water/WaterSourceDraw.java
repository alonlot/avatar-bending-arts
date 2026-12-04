package com.avatarbending.ability.water;

import com.avatarbending.core.water.SourceDrawRules;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.core.water.WaterSourceRules.SourceKind;
import com.avatarbending.core.water.WaterSourceScanner;
import com.avatarbending.network.Net;
import com.avatarbending.network.water.SWaterSourceDrawPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The one source-draw call every water ability makes: "this is where my water comes from". It sends
 * the source position and {@link SourceKind} to every client that sees the caster, and the client
 * draws the water travelling from there to the caster's hands (a ribbon lifting out of the pond, a
 * pouch pouring, droplets pulled out of plants, rain bending in, mist gathering). See
 * {@link SourceDrawRules} for the timing: the draw runs inside the ability's existing windup and
 * reaches the hands on the release tick; nothing here delays a cast.
 *
 * <p>The source is the one the server chose: {@link #resolve} reads the same sources the abilities
 * take their water from ({@link WaterSources#nearestDrawable}) and, when no block is there, the
 * water skin ({@link #noteSkinUsed}), the rain, the plants or the air.
 */
public final class WaterSourceDraw {
    /** The kinds that stand at a position in the world (the rest follow the caster). */
    public record Source(SourceKind kind, Vec3 pos, List<Vec3> extra) {
        public Source {
            extra = extra == null ? List.of() : List.copyOf(extra);
        }

        public static Source at(SourceKind kind, Vec3 pos) {
            return new Source(kind, pos, List.of());
        }

        /** The block centre of a block source. */
        public static Source block(SourceKind kind, BlockPos pos) {
            return at(kind, Vec3.atCenterOf(pos));
        }
    }

    /** One message that was sent (the GameTest seam). */
    public record Sent(UUID caster, Source source, int travelTicks, int delayTicks, long gameTime) {}

    private static final int MAX_RECENT = 64;
    private static final List<Sent> RECENT = new ArrayList<>();
    private record HeldDraw(long gameTime, String abilityId, int travel) {}
    private static final Map<UUID, HeldDraw> HELD_DRAWN = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> SKIN_USED = new ConcurrentHashMap<>();
    /** How far from the caster plants are looked for (matches the drain ring). */
    private static final int PLANT_RADIUS = 5;

    private WaterSourceDraw() {}

    // ------------------------------------------------------------------ the call

    /**
     * Draws the water of {@code ability} from where the server takes it: resolves the source, sends it
     * and returns it (null when the world offers none, and nothing is drawn).
     */
    public static Source playFor(WaterAbility ability, ServerPlayer caster) {
        Source source = resolve(caster, ability.familyName());
        if (source == null) return null;
        play(caster, source, WaterStrikes.strikeTicks(ability.id()));
        return source;
    }

    /**
     * The held draw: the hold of a charge ability has begun, so the stream runs now from where the water
     * is taken to the hands ({@link SourceDrawRules#chargeTravelTicks}), long before the release. Returns
     * the source, or null when there is none or the caster already holds a mass.
     */
    public static Source playHeld(WaterAbility ability, ServerPlayer caster) {
        Source source = resolve(caster, ability.familyName());
        if (source == null) return null;
        Vec3 hands = caster.position().add(0, caster.getBbHeight() * 0.65, 0);
        double distance = isFollowing(source.kind()) ? 0.0 : source.pos().distanceTo(hands);
        int travel = SourceDrawRules.chargeTravelTicks(distance);
        send(caster, source, travel, 0);
        HELD_DRAWN.put(caster.getUUID(), new HeldDraw(caster.serverLevel().getGameTime(), ability.id(), travel));
        return source;
    }

    /**
     * True once per hold: a held draw of this very ability ran for this caster in the last 30 s, so the release
     * need not draw again.
     */
    public static boolean takeHeldDrawn(WaterAbility ability, ServerPlayer caster) {
        HeldDraw at = HELD_DRAWN.remove(caster.getUUID());
        return at != null && at.abilityId().equals(ability.id()) && caster.serverLevel().getGameTime() - at.gameTime() <= 600;
    }

    /** Travel ticks of the held draw now running for this caster and ability, or 0 when none ran (the draw stays recorded until the release). */
    public static int heldDrawTravel(WaterAbility ability, ServerPlayer caster) {
        HeldDraw at = HELD_DRAWN.get(caster.getUUID());
        return at != null && at.abilityId().equals(ability.id()) ? at.travel() : 0;
    }

    /** Whether a hold of {@code ability} has a source to show: not when a held mass, a ring platform or a toppling curtain is the water. */
    public static boolean wantsHeldDraw(WaterAbility ability, ServerPlayer caster) {
        if (WaterConstructs.heldMass(caster) != null) return false;
        return switch (ability.familyName()) {
            case "water_bullet", "water_rings" -> !WaterRings.isFiringPlatform(caster, ability.name(), 0f);
            case "water_shield" -> !WaterShield.toppling(caster);
            default -> true;
        };
    }

    /**
     * Draws {@code blocks} source blocks (a hold of Stream the Water takes up to three) as separate
     * ribbons, each from the block the ability will take, nearest first.
     */
    public static List<Source> playBlocks(WaterAbility ability, ServerPlayer caster, int blocks) {
        List<Source> out = new ArrayList<>();
        Set<BlockPos> taken = new HashSet<>();
        int release = WaterStrikes.strikeTicks(ability.id());
        for (int i = 0; i < blocks; i++) {
            BlockPos pos = WaterSources.nearestDrawable(caster, WaterSources.DRAW_RADIUS, taken);
            if (pos == null) break;
            taken.add(pos);
            Source s = Source.block(kindOf(caster.serverLevel().getBlockState(pos)), pos);
            out.add(s);
            play(caster, s, release);
        }
        if (out.isEmpty()) {
            Source s = resolve(caster, ability.familyName());
            if (s != null) {
                out.add(s);
                play(caster, s, release);
            }
        }
        return out;
    }

    /**
     * Sends {@code source} to the clients. {@code releaseTicks} is how long until the ability's
     * release tick (its strike beat; 0 when it acts at once): the draw starts so that it arrives on
     * that tick, or at once, compressed, when the windup is shorter than the draw.
     */
    public static void play(ServerPlayer caster, Source source, int releaseTicks) {
        Vec3 hands = caster.position().add(0, caster.getBbHeight() * 0.65, 0);
        double distance = isFollowing(source.kind()) ? 0.0 : source.pos().distanceTo(hands);
        int travel = SourceDrawRules.effectiveTravel(SourceDrawRules.travelTicks(distance), releaseTicks);
        int delay = SourceDrawRules.startDelay(SourceDrawRules.travelTicks(distance), releaseTicks);
        send(caster, source, travel, delay);
    }

    private static void send(ServerPlayer caster, Source source, int travel, int delay) {
        synchronized (RECENT) {
            RECENT.add(new Sent(caster.getUUID(), source, travel, delay, caster.serverLevel().getGameTime()));
            while (RECENT.size() > MAX_RECENT) RECENT.remove(0);
        }
        if (caster.connection == null) return;
        List<Vec3> extra = source.extra().size() > SourceDrawRules.MAX_EXTRA_POINTS
                ? source.extra().subList(0, SourceDrawRules.MAX_EXTRA_POINTS) : source.extra();
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> caster),
                new SWaterSourceDrawPacket(caster.getId(), source.kind(), source.pos(), travel, delay, extra));
    }

    /** The kinds whose origin is the caster (the pouch at the hip, the air and rain round the caster). */
    public static boolean isFollowing(SourceKind kind) {
        return kind == SourceKind.WATER_SKIN || kind == SourceKind.RAIN || kind == SourceKind.CONDENSATION;
    }

    // ------------------------------------------------------------------ choosing the source

    /**
     * The source this cast takes its water from: the block the abilities draw from (the one looked
     * at, else the nearest in sight within the draw radius), else flowing water, the water skin, the
     * rain, plants and last the air itself. Plantbending prefers plants. Null when there is nothing
     * (a dimension without air moisture and no water).
     */
    public static Source resolve(ServerPlayer player, String family) {
        ServerLevel level = player.serverLevel();
        boolean plantFirst = "plantbending".equals(family);
        if (plantFirst) {
            Source plants = plants(player, level);
            if (plants != null) return plants;
        }
        BlockPos block = WaterSources.nearestDrawable(player, WaterSources.DRAW_RADIUS);
        if (block != null) return Source.block(kindOf(level.getBlockState(block)), block);
        BlockPos flowing = nearestFlowing(player, level);
        if (flowing != null) return Source.block(SourceKind.FLOWING_WATER, flowing);
        Vec3 chest = player.position().add(0, player.getBbHeight() * 0.65, 0);
        if (skinUsed(player)) return Source.at(SourceKind.WATER_SKIN, hip(player));
        if (WaterSourceScanner.precipitationAt(level, player.blockPosition().above()) != Biome.Precipitation.NONE) {
            return Source.at(SourceKind.RAIN, player.position().add(0, player.getBbHeight() + 1.5, 0));
        }
        if (!plantFirst && ("water_rings".equals(family) || "water_whip".equals(family) || "water_bullet".equals(family))) {
            Source plants = plants(player, level);
            if (plants != null) return plants;
        }
        if (!level.dimensionType().ultraWarm()) return Source.at(SourceKind.CONDENSATION, chest);
        return null;
    }

    /** Foliage round the caster (the drain's own list, nearest first); the nearest is the position. */
    public static Source plants(ServerPlayer player, ServerLevel level) {
        List<BlockPos> plants = Plantbending.plantsNear(level, player.blockPosition(), PLANT_RADIUS);
        if (plants.isEmpty()) return null;
        int n = Math.min(plants.size(), SourceDrawRules.MAX_EXTRA_POINTS);
        List<Vec3> extra = new ArrayList<>();
        for (int i = 0; i < n; i++) extra.add(Vec3.atCenterOf(plants.get(i)));
        return new Source(SourceKind.PLANT, extra.get(0), extra);
    }

    /** The source kind a drawable block gives. */
    public static SourceKind kindOf(BlockState state) {
        SourceKind k = WaterSourceScanner.classify(state, state.getFluidState());
        return k == null || k == SourceKind.PLANT ? SourceKind.WATER_SOURCE : k;
    }

    /** The pouch at the caster's right hip. */
    public static Vec3 hip(ServerPlayer player) {
        return MasterBody.at(player, -0.3, 0.45, 0.0);
    }

    private static BlockPos nearestFlowing(ServerPlayer player, ServerLevel level) {
        int r = WaterSources.DRAW_RADIUS;
        Vec3 eye = player.getEyePosition();
        BlockPos centre = player.blockPosition();
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-r, -r, -r), centre.offset(r, r, r))) {
            double d = pos.distSqr(centre);
            if (d > (double) r * r || d >= bestD || !level.isLoaded(pos)) continue;
            BlockState s = level.getBlockState(pos);
            if (!s.getFluidState().is(net.minecraft.tags.FluidTags.WATER) || s.getFluidState().isSource()) continue;
            if (!WaterSources.inSight(level, player, eye, pos)) continue;
            bestD = d;
            best = pos.immutable();
        }
        return best;
    }

    // ------------------------------------------------------------------ the water skin

    /** The cast gate took a skin charge for this player now: the draw comes out of the pouch. */
    public static void noteSkinUsed(ServerPlayer player) {
        SKIN_USED.put(player.getUUID(), player.serverLevel().getGameTime());
    }

    private static boolean skinUsed(ServerPlayer player) {
        Long at = SKIN_USED.get(player.getUUID());
        return at != null && player.serverLevel().getGameTime() - at <= 2;
    }

    // ------------------------------------------------------------------ test seam

    /** The newest message sent for {@code caster}, or null. */
    public static Sent lastSent(UUID caster) {
        synchronized (RECENT) {
            for (int i = RECENT.size() - 1; i >= 0; i--) if (RECENT.get(i).caster().equals(caster)) return RECENT.get(i);
        }
        return null;
    }

    /** Every message sent for {@code caster}, oldest first. */
    public static List<Sent> allSent(UUID caster) {
        List<Sent> out = new ArrayList<>();
        synchronized (RECENT) {
            for (Sent s : RECENT) if (s.caster().equals(caster)) out.add(s);
        }
        return out;
    }
}
