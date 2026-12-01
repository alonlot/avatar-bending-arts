package com.avatarbending.entity.creatures;

import com.avatarbending.AvatarBending;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Populates settlements with their creatures: when a player first comes within 48 blocks of a
 * structure start listed in {@link #SETTLEMENTS}, its entries spawn through {@link CreatureSpawns}
 * on the surface near the start's bounding-box centre, and the start is remembered (in this class's
 * own saved data, separate from the NPC roster flags) so it is never populated twice.
 *
 * <p>Other lanes add rows to {@link #SETTLEMENTS} for their own structures (a static initializer or
 * a setup call is fine); the row's key is the structure id.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class CreatureSettlements {
    /** One spawn group, placed {@code (dx, dy, dz)} from the bounding-box centre, on the surface. */
    public record Entry(ResourceLocation entityId, int count, CompoundTag options, int dx, int dy, int dz) {}

    /** Structure id -> what spawns there. Append-friendly: other lanes add their own rows. */
    public static final Map<ResourceLocation, List<Entry>> SETTLEMENTS = new LinkedHashMap<>();

    static {
        ResourceLocation rhino = new ResourceLocation(AvatarBending.MODID, "komodo_rhino");
        CompoundTag saddled = new CompoundTag();
        saddled.putBoolean("Saddled", true);
        // Caldera town's stables: three rhinos, one saddled.
        SETTLEMENTS.put(new ResourceLocation(AvatarBending.MODID, "caldera_town"), List.of(
                new Entry(rhino, 2, new CompoundTag(), -3, 0, 3),
                new Entry(rhino, 1, saddled, 3, 0, 3)));
    }

    private CreatureSettlements() {}

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        if (level.getGameTime() % 40 != 23 || level.players().isEmpty()) return;
        CreatureMarkers.tick(level);
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (ResourceLocation id : SETTLEMENTS.keySet()) {
            Structure structure = registry.get(id);
            if (structure == null) continue;
            for (ServerPlayer player : level.players()) {
                StructureStart start = level.structureManager().getStructureWithPieceAt(player.blockPosition(), structure);
                if (!start.isValid()) start = nearbyStart(level, structure, player.blockPosition());
                if (start == null || !start.isValid()) continue;
                populate(level, start, id);
            }
        }
    }

    static StructureStart nearbyStart(ServerLevel level, Structure structure, BlockPos pos) {
        for (BlockPos probe : List.of(pos.offset(48, 0, 0), pos.offset(-48, 0, 0), pos.offset(0, 0, 48), pos.offset(0, 0, -48))) {
            if (!level.isLoaded(probe)) continue;
            StructureStart s = level.structureManager().getStructureWithPieceAt(probe, structure);
            if (s.isValid()) return s;
        }
        return null;
    }

    /**
     * Spawns the row for {@code structureId} at {@code start}, once: a start already populated
     * returns an empty list. Returns what it spawned.
     */
    public static List<Mob> populate(ServerLevel level, StructureStart start, ResourceLocation structureId) {
        return populate(level, start.getChunkPos().toLong(), start.getBoundingBox(), structureId);
    }

    /** The seam under {@link #populate(ServerLevel, StructureStart, ResourceLocation)}: a start key and its box. */
    public static List<Mob> populate(ServerLevel level, long startKey, BoundingBox box, ResourceLocation structureId) {
        List<Entry> entries = SETTLEMENTS.get(structureId);
        List<Mob> out = new ArrayList<>();
        if (entries == null) return out;
        Data data = Data.get(level);
        String key = structureId + "@" + startKey;
        if (!data.populated.add(key)) return out;
        data.setDirty();
        BlockPos centre = box.getCenter();
        for (Entry e : entries) {
            int x = centre.getX() + e.dx();
            int z = centre.getZ() + e.dz();
            int y = surface(level, box, x, z) + e.dy();
            out.addAll(CreatureSpawns.spawn(level, new BlockPos(x, y, z), e.entityId(), e.count(), e.options()));
        }
        return out;
    }

    /**
     * The first free block above the surface at x, z. Normally the heightmap; a structure buried
     * under terrain (the heightmap lies far above its box) is searched downward from its roof instead.
     */
    private static int surface(ServerLevel level, BoundingBox box, int x, int z) {
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (top <= box.maxY() + 4) return top;
        for (int y = box.maxY(); y > box.minY(); y--) {
            BlockPos p = new BlockPos(x, y, z);
            if (level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                    && !level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty()) return y;
        }
        return box.minY();
    }

    /** Forgets a populated key (GameTests reuse them; a marker key is {@link CreatureMarkers#onceKey}). */
    public static void forgetKey(ServerLevel level, String key) {
        Data data = Data.get(level);
        if (data.populated.remove(key)) data.setDirty();
    }

    /** Forgets a populated start (GameTests reuse start keys). */
    public static void forget(ServerLevel level, long startKey, ResourceLocation structureId) {
        Data data = Data.get(level);
        if (data.populated.remove(structureId + "@" + startKey)) data.setDirty();
    }

    /** Which structure starts (structure id and chunk) have been populated, per level. */
    public static final class Data extends SavedData {
        final Set<String> populated = new HashSet<>();

        static Data get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(Data::load, Data::new, "avatarbending_settlement_creatures");
        }

        static Data load(CompoundTag tag) {
            Data d = new Data();
            for (var t : tag.getList("Populated", 8)) d.populated.add(t.getAsString());
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag list = new ListTag();
            for (String s : populated) list.add(StringTag.valueOf(s));
            tag.put("Populated", list);
            return tag;
        }
    }
}
