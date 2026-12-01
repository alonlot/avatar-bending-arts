package com.avatarbending.entity.creatures;

import com.avatarbending.AvatarBending;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The creature spawn markers of each structure template ({@code data/avatarbending/creature_markers/*.json},
 * built by {@code build_scripts/creatures/build_creature_markers.py} from the world lanes' marker files).
 * A marker is {@code {"id": "avatarbending:koi", "x", "y", "z", "count": n, ...}} with the option keys of
 * {@link CreatureSpawns#spawnFromJson}; positions are template-local feet positions.
 *
 * <p>{@link CreatureSettlements} calls {@link #tick} on its player-proximity tick: each structure start
 * that has marked pieces is populated once (per start, remembered in {@link CreatureSettlements.Data}).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class CreatureMarkers extends SimpleJsonResourceReloadListener {
    public record Marker(String id, int x, int y, int z, JsonObject json) {}

    public record Template(String template, List<Marker> markers) {}

    /** One placed structure piece: its origin, rotation, mirror and template markers. */
    public record Piece(BlockPos origin, Rotation rotation, Mirror mirror, Template template) {}

    private static final Pattern TEMPLATE = Pattern.compile("Left\\[([a-z0-9_.:/-]+)\\]");

    private static volatile Map<String, Template> byTemplate = Map.of();

    private CreatureMarkers() { super(new Gson(), "creature_markers"); }

    @SubscribeEvent
    public static void register(AddReloadListenerEvent event) { event.addListener(new CreatureMarkers()); }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, Template> out = new HashMap<>();
        files.forEach((id, json) -> {
            try {
                Template t = parse(json.getAsJsonObject());
                out.put(t.template(), t);
            } catch (RuntimeException e) {
                AvatarBending.LOGGER.error("Bad creature marker file {}", id, e);
            }
        });
        byTemplate = Map.copyOf(out);
        AvatarBending.LOGGER.info("Loaded creature markers for {} structure templates", out.size());
    }

    public static Template parse(JsonObject o) {
        List<Marker> markers = new ArrayList<>();
        for (JsonElement e : o.getAsJsonArray("markers")) {
            JsonObject m = e.getAsJsonObject();
            markers.add(new Marker(m.get("id").getAsString(), m.get("x").getAsInt(), m.get("y").getAsInt(),
                    m.get("z").getAsInt(), m));
        }
        return new Template(o.get("template").getAsString(), List.copyOf(markers));
    }

    public static Optional<Template> forTemplate(String template) { return Optional.ofNullable(byTemplate.get(template)); }

    public static boolean any() { return !byTemplate.isEmpty(); }

    /** Test seam: install markers directly. */
    public static void install(Template t) {
        Map<String, Template> m = new HashMap<>(byTemplate);
        m.put(t.template(), t);
        byTemplate = Map.copyOf(m);
    }

    /** Test seam: remove a template's markers. */
    public static void uninstall(String template) {
        Map<String, Template> m = new HashMap<>(byTemplate);
        m.remove(template);
        byTemplate = Map.copyOf(m);
    }

    /**
     * Template-local offset {@code (x, y, z)} to its offset from the piece origin: the mirror first, then
     * the rotation about the template's (0, 0, 0) corner, exactly like the template's blocks.
     */
    public static int[] transform(int x, int y, int z, Rotation rotation, Mirror mirror) {
        if (mirror == Mirror.LEFT_RIGHT) z = -z;
        else if (mirror == Mirror.FRONT_BACK) x = -x;
        return switch (rotation) {
            case CLOCKWISE_90 -> new int[]{-z, y, x};
            case CLOCKWISE_180 -> new int[]{-x, y, -z};
            case COUNTERCLOCKWISE_90 -> new int[]{z, y, -x};
            default -> new int[]{x, y, z};
        };
    }

    /** Spawns every marker of {@code piece}; returns the mobs. */
    public static List<Mob> place(ServerLevel level, Piece piece) {
        List<Mob> out = new ArrayList<>();
        for (Marker m : piece.template().markers()) {
            int[] d = transform(m.x(), m.y(), m.z(), piece.rotation(), piece.mirror());
            out.addAll(CreatureSpawns.spawnFromJson(level, piece.origin().offset(d[0], d[1], d[2]), m.json()));
        }
        return out;
    }

    /**
     * Spawns the markers of all {@code pieces} once for {@code onceKey}: a key already used returns an
     * empty list. The GameTest seam under {@link #populate(ServerLevel, StructureStart, ResourceLocation)}.
     */
    public static List<Mob> populate(ServerLevel level, String onceKey, List<Piece> pieces) {
        List<Mob> out = new ArrayList<>();
        CreatureSettlements.Data data = CreatureSettlements.Data.get(level);
        if (!data.populated.add(onceKey)) return out;
        data.setDirty();
        for (Piece p : pieces) out.addAll(place(level, p));
        return out;
    }

    /** The marked pieces of {@code start}: its jigsaw pieces whose template has creature markers. */
    public static List<Piece> piecesOf(StructureStart start) {
        List<Piece> out = new ArrayList<>();
        for (var piece : start.getPieces()) {
            if (!(piece instanceof PoolElementStructurePiece pool)) continue;
            var m = TEMPLATE.matcher(String.valueOf(pool.getElement()));
            if (!m.find()) continue;
            forTemplate(m.group(1)).ifPresent(t -> out.add(new Piece(pool.getPosition(), pool.getRotation(), Mirror.NONE, t)));
        }
        return out;
    }

    public static String onceKey(ResourceLocation structureId, long startKey) { return "markers:" + structureId + "@" + startKey; }

    /** Populates {@code start} once (keyed per start); returns what spawned. */
    public static List<Mob> populate(ServerLevel level, StructureStart start, ResourceLocation structureId) {
        String key = onceKey(structureId, start.getChunkPos().toLong());
        if (CreatureSettlements.Data.get(level).populated.contains(key)) return new ArrayList<>();
        List<Piece> pieces = piecesOf(start);
        if (pieces.isEmpty()) return new ArrayList<>();
        return populate(level, key, pieces);
    }

    /** Called from {@link CreatureSettlements}'s tick: every mod structure near a player that has marked pieces. */
    static void tick(ServerLevel level) {
        if (!any()) return;
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (var entry : registry.entrySet()) {
            ResourceLocation id = entry.getKey().location();
            if (!id.getNamespace().equals(AvatarBending.MODID)) continue;
            Structure structure = entry.getValue();
            for (ServerPlayer player : level.players()) {
                StructureStart start = level.structureManager().getStructureWithPieceAt(player.blockPosition(), structure);
                if (!start.isValid()) start = CreatureSettlements.nearbyStart(level, structure, player.blockPosition());
                if (start == null || !start.isValid()) continue;
                populate(level, start, id);
            }
        }
    }
}
