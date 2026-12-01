package com.avatarbending.entity.creatures;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.CreatureEntities;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Spawns the creature lane's species for other lanes: structure templates, settlement populators and
 * world features all go through here, so every species is placed, aged, saddled and kept the same way.
 *
 * <p>Works while a structure is being placed (the level is a {@code WorldGenRegion}; mobs are added
 * with {@code addFreshEntityWithPassengers}, and only APIs a region supports are used) and at runtime
 * (any {@link ServerLevelAccessor}).
 *
 * <h2>Options</h2>
 * A {@link CompoundTag} with any of these optional keys:
 * <ul>
 *   <li>{@code Babies} (int): how many of the spawned mobs are young (vanilla baby age, a calf for
 *       the flying bison); the rest are always adults.</li>
 *   <li>{@code Saddled} (bool): mounts ({@link CreatureMount}), the flying bison and the eel hound
 *       wear a saddle but stay wild (not tamed).</li>
 *   <li>{@code Persistent} (bool, default true): persistence required, so they never despawn.</li>
 *   <li>{@code Radius} (int, default 2): mobs are scattered within this many blocks of the position.</li>
 *   <li>{@code KoiPattern} (string): a {@link KoiEntity.Pattern} id ({@code red_white}, {@code gold},
 *       {@code black_white}, {@code white_crown}); koi only.</li>
 *   <li>{@code Circle} (bool) and {@code CircleRadius} (double, default 2.5): koi swim a circle round
 *       the position ({@link KoiEntity#setCirclingAnchor}).</li>
 * </ul>
 *
 * <p>Besides {@link #species()}, any other registered {@code avatarbending:} entity type that is a mob
 * can be spawned (defaults only; options it does not understand are ignored). Other namespaces are refused.
 *
 * <p>Land species are put on a spot with a solid block below and two free blocks (a few tries, then
 * the given position); aquatic species (koi, eel hound) in a water block.
 */
public final class CreatureSpawns {
    private static final int BABY_AGE = -24000;

    private CreatureSpawns() {}

    /**
     * Every creature-lane entity type registered in {@link CreatureEntities}, by id. Read from the
     * registry deferred register, so species added later are included automatically.
     */
    public static Set<ResourceLocation> species() {
        Set<ResourceLocation> out = new LinkedHashSet<>();
        for (RegistryObject<EntityType<?>> o : CreatureEntities.ENTITIES.getEntries()) out.add(o.getId());
        return Collections.unmodifiableSet(out);
    }

    /**
     * Spawns {@code count} mobs of {@code entityId} around {@code pos}.
     *
     * @param level    the level or world generation region to spawn into
     * @param pos      the centre of the scatter; for land species the surface (first free block above ground)
     * @param entityId a member of {@link #species()}; anything else logs a warning and returns an empty list
     * @param count    how many to spawn
     * @param options  optional keys (see the class documentation); may be empty
     * @return the mobs that were added to the level (never null)
     */
    public static List<Mob> spawn(ServerLevelAccessor level, BlockPos pos, ResourceLocation entityId, int count, CompoundTag options) {
        List<Mob> out = new ArrayList<>();
        EntityType<?> type = resolve(entityId);
        if (type == null) {
            AvatarBending.LOGGER.warn("CreatureSpawns: {} is not a creature species, nothing spawned", entityId);
            return out;
        }
        CompoundTag opts = options == null ? new CompoundTag() : options;
        int babies = opts.getInt("Babies");
        boolean saddled = opts.getBoolean("Saddled");
        boolean persistent = !opts.contains("Persistent") || opts.getBoolean("Persistent");
        int radius = opts.contains("Radius") ? Math.max(0, opts.getInt("Radius")) : 2;
        boolean aquatic = isAquatic(type);
        KoiEntity.Pattern pattern = null;
        if (opts.contains("KoiPattern")) {
            pattern = patternById(opts.getString("KoiPattern"));
            if (pattern == null) AvatarBending.LOGGER.warn("CreatureSpawns: unknown koi pattern '{}'", opts.getString("KoiPattern"));
        }
        boolean circle = opts.getBoolean("Circle");
        double circleRadius = opts.contains("CircleRadius") ? opts.getDouble("CircleRadius") : 2.5;

        for (int i = 0; i < count; i++) {
            if (!(type.create(level.getLevel()) instanceof Mob mob)) continue;
            BlockPos at = aquatic ? waterSpot(level, pos, radius) : landSpot(level, pos, radius);
            mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.getRandom().nextFloat() * 360f, 0f);
            mob.finalizeSpawn(level, level.getLevel().getCurrentDifficultyAt(at), MobSpawnType.STRUCTURE, null, null);
            if (mob instanceof AgeableMob ageable) {
                // finalizeSpawn may roll a random baby; the options decide
                ageable.setAge(i < babies ? (mob instanceof FlyingBisonEntity ? FlyingBisonEntity.CALF_AGE : BABY_AGE) : 0);
            }
            if (saddled) {
                if (mob instanceof CreatureMount mount) mount.equipSaddle(null);
                else if (mob instanceof FlyingBisonEntity bison) bison.setSaddled(true);
                else if (mob instanceof EelHoundEntity eel) eel.setSaddled(true);
            }
            if (mob instanceof KoiEntity koi) {
                if (pattern != null) koi.setPattern(pattern);
                if (circle) koi.setCirclingAnchor(pos, circleRadius);
            }
            if (persistent) mob.setPersistenceRequired();
            level.addFreshEntityWithPassengers(mob);
            out.add(mob);
        }
        return out;
    }

    /**
     * Spawns from a marker object: {@code {"id": "avatarbending:koi", "count": 3, ...options}}.
     * {@code id} is required (a bare path gets the mod namespace); {@code count} defaults to 1. The
     * option keys of {@link #spawn} are read in snake_case ({@code koi_pattern}) or CamelCase
     * ({@code KoiPattern}), in any capitalisation.
     */
    public static List<Mob> spawnFromJson(ServerLevelAccessor level, BlockPos pos, JsonObject marker) {
        if (marker == null || !marker.has("id")) {
            AvatarBending.LOGGER.warn("CreatureSpawns: marker without an id");
            return new ArrayList<>();
        }
        String raw = marker.get("id").getAsString();
        ResourceLocation id = raw.contains(":") ? ResourceLocation.tryParse(raw) : ResourceLocation.tryBuild(AvatarBending.MODID, raw);
        int count = 1;
        CompoundTag opts = new CompoundTag();
        for (Map.Entry<String, JsonElement> e : marker.entrySet()) {
            String key = e.getKey().replace("_", "").toLowerCase(Locale.ROOT);
            JsonElement v = e.getValue();
            if (!v.isJsonPrimitive()) continue;
            switch (key) {
                case "count" -> count = v.getAsInt();
                case "babies" -> opts.putInt("Babies", v.getAsInt());
                case "saddled" -> opts.putBoolean("Saddled", v.getAsBoolean());
                case "persistent" -> opts.putBoolean("Persistent", v.getAsBoolean());
                case "radius" -> opts.putInt("Radius", v.getAsInt());
                case "koipattern" -> opts.putString("KoiPattern", v.getAsString());
                case "circle" -> opts.putBoolean("Circle", v.getAsBoolean());
                case "circleradius" -> opts.putDouble("CircleRadius", v.getAsDouble());
                default -> { }
            }
        }
        return spawn(level, pos, id, count, opts);
    }

    /**
     * The type for {@code id}: a {@link #species()} member, or any other registered {@code avatarbending:}
     * entity type that is a {@link Mob} (such as the badgermole, owned by the earth-gear lane; it is
     * spawned with defaults and the options it does not understand are ignored). Null otherwise.
     */
    private static EntityType<?> resolve(ResourceLocation id) {
        if (id == null) return null;
        for (RegistryObject<EntityType<?>> o : CreatureEntities.ENTITIES.getEntries()) {
            if (o.getId().equals(id)) return o.get();
        }
        if (!AvatarBending.MODID.equals(id.getNamespace()) || !ForgeRegistries.ENTITY_TYPES.containsKey(id)) return null;
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(id);
        return type != null && type.getCategory() != MobCategory.MISC ? type : null;
    }

    private static KoiEntity.Pattern patternById(String id) {
        for (KoiEntity.Pattern p : KoiEntity.Pattern.values()) if (p.id().equals(id)) return p;
        return null;
    }

    private static boolean isAquatic(EntityType<?> type) {
        MobCategory c = type.getCategory();
        return c == MobCategory.WATER_CREATURE || c == MobCategory.WATER_AMBIENT || c == MobCategory.UNDERGROUND_WATER_CREATURE;
    }

    private static BlockPos landSpot(ServerLevelAccessor level, BlockPos pos, int radius) {
        for (int tries = 0; tries < 12; tries++) {
            int x = pos.getX() + scatter(level, radius);
            int z = pos.getZ() + scatter(level, radius);
            for (int y = pos.getY() + 2; y >= pos.getY() - 3; y--) {
                BlockPos at = new BlockPos(x, y, z);
                if (solidBelow(level, at) && free(level, at) && free(level, at.above())) return at;
            }
        }
        return pos;
    }

    private static BlockPos waterSpot(ServerLevelAccessor level, BlockPos pos, int radius) {
        for (int tries = 0; tries < 12; tries++) {
            BlockPos at = pos.offset(scatter(level, radius), level.getRandom().nextInt(3) - 1, scatter(level, radius));
            if (level.getFluidState(at).is(FluidTags.WATER)) return at;
        }
        return pos;
    }

    private static int scatter(ServerLevelAccessor level, int radius) {
        return radius == 0 ? 0 : level.getRandom().nextInt(radius * 2 + 1) - radius;
    }

    private static boolean solidBelow(ServerLevelAccessor level, BlockPos at) {
        BlockPos below = at.below();
        BlockState s = level.getBlockState(below);
        return !s.getCollisionShape(level, below).isEmpty() && s.getFluidState().isEmpty();
    }

    private static boolean free(ServerLevelAccessor level, BlockPos at) {
        BlockState s = level.getBlockState(at);
        return s.getCollisionShape(level, at).isEmpty() && s.getFluidState().isEmpty();
    }
}
