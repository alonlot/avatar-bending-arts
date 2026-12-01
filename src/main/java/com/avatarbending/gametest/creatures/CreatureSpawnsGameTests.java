package com.avatarbending.gametest.creatures;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.creatures.CreatureMount;
import com.avatarbending.entity.creatures.CreatureSettlements;
import com.avatarbending.entity.creatures.CreatureSpawns;
import com.avatarbending.entity.creatures.EelHoundEntity;
import com.avatarbending.entity.creatures.FlyingBisonEntity;
import com.avatarbending.entity.creatures.KoiEntity;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** {@link CreatureSpawns} and {@link CreatureSettlements}: counts, ages, saddles, water, JSON markers, populate-once. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class CreatureSpawnsGameTests {
    private static final String BATCH = "creatures_spawns";

    private CreatureSpawnsGameTests() {}

    private static ResourceLocation id(String path) {
        return new ResourceLocation(AvatarBending.MODID, path);
    }

    /** Stone floor at y 0 and clear air above it (y 1..8) over the whole plot. */
    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 12; z++) {
            helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            for (int y = 1; y <= 8; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        }
    }

    /** The floor with a stone-rimmed pool, water y 1..3, x 4..11, z 3..8. */
    private static void pool(GameTestHelper helper) {
        floor(helper);
        for (int x = 3; x <= 12; x++) for (int z = 2; z <= 9; z++) for (int y = 1; y <= 3; y++) {
            boolean rim = x == 3 || x == 12 || z == 2 || z == 9;
            helper.setBlock(new BlockPos(x, y, z), rim ? Blocks.STONE : Blocks.WATER);
        }
    }

    private static void discard(List<Mob> mobs) {
        for (Mob m : mobs) m.discard();
    }

    private static boolean within(GameTestHelper helper, Mob m, BlockPos rel, int radius) {
        BlockPos abs = helper.absolutePos(rel);
        return Math.abs(m.getX() - (abs.getX() + 0.5)) <= radius + 1 && Math.abs(m.getZ() - (abs.getZ() + 0.5)) <= radius + 1;
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void fourBisonWithOneBabyAreFourPersistentBisonAndOneCalf(GameTestHelper helper) {
        floor(helper);
        CompoundTag opts = new CompoundTag();
        opts.putInt("Babies", 1);
        opts.putInt("Radius", 3);
        List<Mob> mobs = CreatureSpawns.spawn(helper.getLevel(), helper.absolutePos(new BlockPos(8, 1, 6)), id("flying_bison"), 4, opts);
        helper.assertTrue(mobs.size() == 4, "four bison (" + mobs.size() + ")");
        long calves = mobs.stream().filter(m -> m instanceof FlyingBisonEntity b && b.isBaby()).count();
        helper.assertTrue(mobs.stream().allMatch(m -> m instanceof FlyingBisonEntity), "all are bison");
        helper.assertTrue(calves == 1, "exactly one calf (" + calves + ")");
        helper.assertTrue(mobs.stream().allMatch(Mob::isPersistenceRequired), "all persistent");
        helper.assertTrue(mobs.stream().allMatch(m -> within(helper, m, new BlockPos(8, 1, 6), 3)), "all inside the radius");
        discard(mobs);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void koiSpawnIntoWaterWithTheRequestedPattern(GameTestHelper helper) {
        pool(helper);
        CompoundTag opts = new CompoundTag();
        opts.putString("KoiPattern", "white_crown");
        opts.putBoolean("Circle", true);
        opts.putDouble("CircleRadius", 2.0);
        List<Mob> mobs = CreatureSpawns.spawn(helper.getLevel(), helper.absolutePos(new BlockPos(8, 2, 6)), id("koi"), 3, opts);
        helper.assertTrue(mobs.size() == 3, "three koi (" + mobs.size() + ")");
        for (Mob m : mobs) {
            helper.assertTrue(m instanceof KoiEntity, "a koi");
            KoiEntity k = (KoiEntity) m;
            helper.assertTrue(k.level().getFluidState(k.blockPosition()).is(FluidTags.WATER), "in water at " + k.blockPosition());
            helper.assertTrue(k.pattern() == KoiEntity.Pattern.WHITE_CROWN, "the requested pattern");
            helper.assertTrue(k.isCircling(), "circles its anchor");
        }
        discard(mobs);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void saddledWorksForARhinoAndAnEelHound(GameTestHelper helper) {
        pool(helper);
        CompoundTag opts = new CompoundTag();
        opts.putBoolean("Saddled", true);
        List<Mob> rhino = CreatureSpawns.spawn(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)), id("komodo_rhino"), 1, opts);
        List<Mob> eel = CreatureSpawns.spawn(helper.getLevel(), helper.absolutePos(new BlockPos(8, 2, 6)), id("eel_hound"), 1, opts);
        helper.assertTrue(rhino.size() == 1 && rhino.get(0) instanceof CreatureMount, "a rhino");
        CreatureMount mount = (CreatureMount) rhino.get(0);
        helper.assertTrue(mount.isSaddled(), "the rhino is saddled");
        helper.assertFalse(mount.isTamed(), "the rhino stays wild");
        helper.assertTrue(eel.size() == 1 && eel.get(0) instanceof EelHoundEntity, "an eel hound");
        EelHoundEntity hound = (EelHoundEntity) eel.get(0);
        helper.assertTrue(hound.isSaddled(), "the eel hound is saddled");
        helper.assertTrue(hound.level().getFluidState(hound.blockPosition()).is(FluidTags.WATER), "the eel hound is in water");
        discard(rhino);
        discard(eel);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void anUnknownIdSpawnsNothing(GameTestHelper helper) {
        floor(helper);
        BlockPos at = helper.absolutePos(new BlockPos(8, 1, 6));
        helper.assertTrue(CreatureSpawns.spawn(helper.getLevel(), at, new ResourceLocation("minecraft", "cow"), 2, new CompoundTag()).isEmpty(),
                "a cow is not a creature species");
        helper.assertTrue(CreatureSpawns.spawn(helper.getLevel(), at, id("no_such_beast"), 2, new CompoundTag()).isEmpty(),
                "an unregistered id spawns nothing");
        helper.assertTrue(CreatureSpawns.species().contains(id("flying_bison")) && CreatureSpawns.species().contains(id("koi")),
                "the species set lists the registered creatures");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aJsonMarkerSpawnsWithItsOptions(GameTestHelper helper) {
        pool(helper);
        List<Mob> koi = CreatureSpawns.spawnFromJson(helper.getLevel(), helper.absolutePos(new BlockPos(8, 2, 6)),
                JsonParser.parseString("{\"id\":\"avatarbending:koi\",\"count\":2,\"koi_pattern\":\"gold\",\"Circle\":true,\"circle_radius\":1.5}").getAsJsonObject());
        helper.assertTrue(koi.size() == 2, "two koi (" + koi.size() + ")");
        helper.assertTrue(koi.stream().allMatch(m -> m instanceof KoiEntity k && k.pattern() == KoiEntity.Pattern.GOLD && k.isCircling()),
                "gold, circling");
        List<Mob> dogs = CreatureSpawns.spawnFromJson(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)),
                JsonParser.parseString("{\"id\":\"polar_bear_dog\",\"count\":2,\"Babies\":1,\"saddled\":true,\"persistent\":false}").getAsJsonObject());
        helper.assertTrue(dogs.size() == 2, "two polar bear dogs (" + dogs.size() + ")");
        helper.assertTrue(dogs.stream().filter(Mob::isBaby).count() == 1, "one is a pup");
        helper.assertTrue(dogs.stream().noneMatch(Mob::isPersistenceRequired), "persistent false is honoured");
        helper.assertTrue(dogs.stream().allMatch(m -> m instanceof CreatureMount c && c.isSaddled()), "saddled");
        discard(koi);
        discard(dogs);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void calderaTownGetsThreeRhinosOnceOnly(GameTestHelper helper) {
        floor(helper);
        ResourceLocation caldera = id("caldera_town");
        long key = 0x7A11E5L; // a start key no real structure uses
        CreatureSettlements.forget(helper.getLevel(), key, caldera);
        BlockPos min = helper.absolutePos(new BlockPos(0, 0, 0));
        BlockPos max = helper.absolutePos(new BlockPos(15, 6, 11));
        BoundingBox box = BoundingBox.fromCorners(min, max);
        List<Mob> first = CreatureSettlements.populate(helper.getLevel(), key, box, caldera);
        helper.assertTrue(first.size() == 3, "three rhinos (" + first.size() + ")");
        helper.assertTrue(first.stream().allMatch(m -> m.getType() == com.avatarbending.registry.CreatureEntities.KOMODO_RHINO.get()), "all komodo rhinos");
        helper.assertTrue(first.stream().filter(m -> m instanceof CreatureMount c && c.isSaddled()).count() == 1, "one is saddled");
        helper.assertTrue(first.stream().allMatch(m -> m.getY() < max.getY() + 1 && m.getY() >= min.getY()), "on the plot's surface");
        helper.assertTrue(CreatureSettlements.populate(helper.getLevel(), key, box, caldera).isEmpty(), "a second call spawns none");
        discard(first);
        CreatureSettlements.forget(helper.getLevel(), key, caldera);
        helper.succeed();
    }
}
