package com.avatarbending.npc;

import com.avatarbending.registry.NpcEntities;

import com.avatarbending.AvatarBending;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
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
 * Populates nation settlements with their NPC roster (spec 2.1): when a player first comes within
 * 48 blocks of an unpopulated structure start, the start's roster spawns on the surface inside its
 * bounding box, persistent, and the start is marked populated for good. Other nations add a
 * {@link #ROSTERS} row once their settlement's structure id exists.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class SettlementPopulator {
    public record Slot(NpcRank rank, NpcRole role, int count, String masterName) {}

    public record Roster(NpcNation nation, List<Slot> slots) {}

    public static final Map<ResourceLocation, Roster> ROSTERS = new LinkedHashMap<>();

    static {
        ROSTERS.put(new ResourceLocation(AvatarBending.MODID, "caldera_town"), new Roster(NpcNation.FIRE_NATION, List.of(
                new Slot(NpcRank.SOLDIER, NpcRole.WARRIOR, 4, ""),
                new Slot(NpcRank.RECRUIT, NpcRole.WARRIOR, 2, ""),
                new Slot(NpcRank.VETERAN, NpcRole.WARRIOR, 2, ""),
                new Slot(NpcRank.MASTER, NpcRole.WARRIOR, 1, ""),
                new Slot(NpcRank.NAMED_MASTER, NpcRole.WARRIOR, 1, "npc.avatarbending.name.master_hoshin"),
                new Slot(NpcRank.MASTER, NpcRole.SAGE, 1, "npc.avatarbending.name.sage_renshu"),
                new Slot(NpcRank.NAMED_MASTER, NpcRole.WARRIOR, 1, NpcBenderEntity.COMBUSTION_MASTER_NAME))));
    }

    private SettlementPopulator() {}

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        if (level.getGameTime() % 40 != 7) return;
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (var entry : registry.entrySet()) {
            if (!entry.getKey().location().getNamespace().equals(AvatarBending.MODID)) continue;
            Structure structure = entry.getValue();
            for (ServerPlayer player : level.players()) {
                StructureStart start = level.structureManager().getStructureWithPieceAt(player.blockPosition(), structure);
                if (!start.isValid()) start = nearbyStart(level, structure, player.blockPosition());
                if (start == null || !start.isValid()) continue;
                Data data = Data.get(level);
                long key = start.getChunkPos().toLong();
                if (data.populated.contains(key)) continue;
                // Marker files (the world lanes' documented spawn points) first; else a roster row.
                int placed = populateFromMarkers(level, start);
                Roster roster = ROSTERS.get(entry.getKey().location());
                if (placed == 0 && roster != null) populate(level, start.getBoundingBox(), roster);
                data.populated.add(key);
                data.setDirty();
            }
        }
    }

    private static StructureStart nearbyStart(ServerLevel level, Structure structure, BlockPos pos) {
        for (BlockPos probe : List.of(pos.offset(48, 0, 0), pos.offset(-48, 0, 0), pos.offset(0, 0, 48), pos.offset(0, 0, -48))) {
            if (!level.isLoaded(probe)) continue;
            StructureStart s = level.structureManager().getStructureWithPieceAt(probe, structure);
            if (s.isValid()) return s;
        }
        return null;
    }

    private static final java.util.regex.Pattern TEMPLATE = java.util.regex.Pattern.compile("Left\\[([a-z0-9_.:/-]+)\\]");

    /** Places every marked NPC of every jigsaw piece of {@code start}; returns how many. */
    public static int populateFromMarkers(ServerLevel level, StructureStart start) {
        int placed = 0;
        for (var piece : start.getPieces()) {
            if (!(piece instanceof net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece pool)) continue;
            var m = TEMPLATE.matcher(String.valueOf(pool.getElement()));
            if (!m.find()) continue;
            var markers = SettlementMarkers.forTemplate(m.group(1));
            if (markers.isEmpty()) continue;
            placed += placeMarkers(level, pool.getPosition(), pool.getRotation(), markers.get()).size();
        }
        return placed;
    }

    /**
     * Spawns the template's marked NPCs for a piece placed at {@code origin} with {@code rotation}
     * (the same transform the template's blocks get). Each NPC stays near its post.
     */
    public static List<NpcBenderEntity> placeMarkers(ServerLevel level, BlockPos origin,
                                                     net.minecraft.world.level.block.Rotation rotation,
                                                     SettlementMarkers.Template t) {
        List<NpcBenderEntity> out = new ArrayList<>();
        var settings = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings().setRotation(rotation);
        EntityType<NpcBenderEntity> type = NpcEntities.TYPES.get(t.nation()).get();
        for (SettlementMarkers.Point p : t.points()) {
            BlockPos at = net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate
                    .calculateRelativePosition(settings, new BlockPos(p.x(), p.y(), p.z())).offset(origin);
            net.minecraft.core.Direction facing = rotation.rotate(net.minecraft.core.Direction.byName(p.facing()) == null
                    ? net.minecraft.core.Direction.SOUTH : net.minecraft.core.Direction.byName(p.facing()));
            NpcBenderEntity npc = type.create(level);
            if (npc == null) continue;
            npc.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, facing.toYRot(), 0f);
            npc.setYHeadRot(facing.toYRot());
            npc.setYBodyRot(facing.toYRot());
            npc.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.STRUCTURE, null, null);
            npc.configure(p.rank(), p.role());
            npc.setSkin(level.random.nextInt(2));
            npc.setMasterName(p.name());
            if (!p.name().isEmpty()) npc.setCustomName(net.minecraft.network.chat.Component.translatable(p.name()));
            if (NpcBenderEntity.LAVA_MASTER_NAME.equals(p.name())) npc.becomeLavabendingMaster();
            if (NpcBenderEntity.COMBUSTION_MASTER_NAME.equals(p.name())) npc.becomeCombustionMaster();
            npc.setPersistenceRequired();
            npc.restrictTo(at, p.role().aggressive() ? 16 : 6); // stays near its post
            level.addFreshEntity(npc);
            out.add(npc);
        }
        return out;
    }

    /** Spawns the roster on walkable surface inside {@code box}. Returns what it spawned (for tests). */
    public static List<NpcBenderEntity> populate(ServerLevel level, BoundingBox box, Roster roster) {
        List<NpcBenderEntity> out = new ArrayList<>();
        EntityType<NpcBenderEntity> type = NpcEntities.TYPES.get(roster.nation()).get();
        var random = level.random;
        BlockPos center = box.getCenter();
        for (Slot slot : roster.slots()) {
            for (int i = 0; i < slot.count(); i++) {
                boolean central = slot.rank() == NpcRank.NAMED_MASTER || slot.role() == NpcRole.SAGE;
                int x = central ? center.getX() + random.nextInt(5) - 2 : box.minX() + random.nextInt(Math.max(1, box.getXSpan()));
                int z = central ? center.getZ() + random.nextInt(5) - 2 : box.minZ() + random.nextInt(Math.max(1, box.getZSpan()));
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                NpcBenderEntity npc = type.create(level);
                if (npc == null) continue;
                npc.moveTo(x + 0.5, y, z + 0.5, random.nextFloat() * 360f, 0f);
                npc.finalizeSpawn(level, level.getCurrentDifficultyAt(npc.blockPosition()), MobSpawnType.STRUCTURE, null, null);
                npc.configure(slot.rank(), slot.role());
                npc.setSkin(random.nextInt(2));
                npc.setMasterName(slot.masterName());
                if (!slot.masterName().isEmpty()) npc.setCustomName(net.minecraft.network.chat.Component.translatable(slot.masterName()));
                if (NpcBenderEntity.COMBUSTION_MASTER_NAME.equals(slot.masterName())) npc.becomeCombustionMaster();
                npc.setPersistenceRequired();
                level.addFreshEntity(npc);
                out.add(npc);
            }
        }
        return out;
    }

    /** Which structure starts (by chunk) have been populated, per level. */
    public static final class Data extends SavedData {
        final Set<Long> populated = new HashSet<>();

        static Data get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(Data::load, Data::new, "avatarbending_settlement_npcs");
        }

        static Data load(CompoundTag tag) {
            Data d = new Data();
            for (var t : tag.getList("Populated", 4)) d.populated.add(((LongTag) t).getAsLong());
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag list = new ListTag();
            for (long l : populated) list.add(LongTag.valueOf(l));
            tag.put("Populated", list);
            return tag;
        }
    }

    @SuppressWarnings("unused")
    private static ResourceKey<Structure> key(ResourceLocation id) { return ResourceKey.create(Registries.STRUCTURE, id); }
}
