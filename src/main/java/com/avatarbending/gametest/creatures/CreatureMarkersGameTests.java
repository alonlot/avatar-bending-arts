package com.avatarbending.gametest.creatures;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.creatures.CreatureMarkers;
import com.avatarbending.entity.creatures.CreatureSettlements;
import com.avatarbending.entity.creatures.FlyingBisonEntity;
import com.avatarbending.entity.creatures.KoiEntity;
import com.avatarbending.entity.creatures.OstrichHorseEntity;
import com.avatarbending.entity.earth.BadgermoleEntity;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** Creature spawn markers: a fake template's markers populate once, with ages, water, circling koi and rotation. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class CreatureMarkersGameTests {
    private static final String BATCH = "creatures_markers";

    private CreatureMarkersGameTests() {}

    /** Stone floor at y 0, clear air above (y 1..8) and a stone-rimmed pool, water y 1..3, x 4..11, z 3..8. */
    private static void pool(GameTestHelper helper) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 12; z++) {
            helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            for (int y = 1; y <= 8; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        }
        for (int x = 3; x <= 12; x++) for (int z = 2; z <= 9; z++) for (int y = 1; y <= 3; y++) {
            boolean rim = x == 3 || x == 12 || z == 2 || z == 9;
            helper.setBlock(new BlockPos(x, y, z), rim ? Blocks.STONE : Blocks.WATER);
        }
    }

    private static CreatureMarkers.Template template(String name, String markersJson) {
        JsonObject o = JsonParser.parseString("{\"template\":\"avatarbending:gametest/" + name + "\",\"markers\":" + markersJson + "}").getAsJsonObject();
        return CreatureMarkers.parse(o);
    }

    private static void discard(List<Mob> mobs) {
        for (Mob m : mobs) m.discard();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aPopulatedPieceSpawnsItsMarkersOnce(GameTestHelper helper) {
        pool(helper);
        // origin at the plot's (2, 1, 2); markers are template-local
        CreatureMarkers.Template t = template("mixed", """
                [{"id":"avatarbending:flying_bison","x":12,"y":0,"z":8,"count":3,"babies":1,"radius":1},
                 {"id":"avatarbending:koi","x":6,"y":1,"z":4,"count":3,"circle":true,"circle_radius":3},
                 {"id":"avatarbending:ostrich_horse","x":12,"y":0,"z":2,"count":2,"radius":1},
                 {"id":"avatarbending:badgermole","x":10,"y":0,"z":8,"count":1,"radius":0}]""");
        BlockPos origin = helper.absolutePos(new BlockPos(2, 1, 2));
        var level = helper.getLevel();
        String key = "gametest:markers_once@" + origin.asLong();
        CreatureSettlements.forgetKey(level, key);
        List<Mob> mobs = CreatureMarkers.populate(level, key, List.of(new CreatureMarkers.Piece(origin, Rotation.NONE, Mirror.NONE, t)));
        List<Mob> second = CreatureMarkers.populate(level, key, List.of(new CreatureMarkers.Piece(origin, Rotation.NONE, Mirror.NONE, t)));
        CreatureSettlements.forgetKey(level, key);

        long bison = mobs.stream().filter(m -> m instanceof FlyingBisonEntity).count();
        long calves = mobs.stream().filter(m -> m instanceof FlyingBisonEntity b && b.isBaby()).count();
        List<KoiEntity> koi = new ArrayList<>();
        for (Mob m : mobs) if (m instanceof KoiEntity k) koi.add(k);
        long horses = mobs.stream().filter(m -> m instanceof OstrichHorseEntity).count();
        long moles = mobs.stream().filter(m -> m instanceof BadgermoleEntity).count();
        boolean koiOk = koi.size() == 3 && koi.stream().allMatch(k -> k.isCircling() && k.level().getFluidState(k.blockPosition()).is(FluidTags.WATER));
        boolean persistent = mobs.stream().allMatch(Mob::isPersistenceRequired);
        discard(mobs);
        helper.assertTrue(second.isEmpty(), "a second populate with the same key spawns nothing (" + second.size() + ")");
        helper.assertTrue(bison == 3 && calves == 1, "three bison, one calf (" + bison + ", " + calves + ")");
        helper.assertTrue(koiOk, "three koi, circling, in water (" + koi.size() + ")");
        helper.assertTrue(horses == 2, "two ostrich horses (" + horses + ")");
        helper.assertTrue(moles == 1, "a badgermole spawned with defaults (" + moles + ")");
        helper.assertTrue(persistent, "all persistent");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void rotatedPiecesPlaceMarkersWhereTheirBlocksWould(GameTestHelper helper) {
        pool(helper);
        CreatureMarkers.Template t = template("rot", "[{\"id\":\"avatarbending:ostrich_horse\",\"x\":2,\"y\":0,\"z\":1,\"count\":1,\"radius\":0}]");
        BlockPos target = helper.absolutePos(new BlockPos(14, 1, 10));
        var level = helper.getLevel();
        for (Rotation rot : Rotation.values()) {
            int[] d = CreatureMarkers.transform(2, 0, 1, rot, Mirror.NONE);
            BlockPos origin = target.offset(-d[0], 0, -d[2]);
            String key = "gametest:markers_rot_" + rot + "@" + origin.asLong();
            CreatureSettlements.forgetKey(level, key);
            List<Mob> mobs = CreatureMarkers.populate(level, key, List.of(new CreatureMarkers.Piece(origin, rot, Mirror.NONE, t)));
            CreatureSettlements.forgetKey(level, key);
            boolean ok = mobs.size() == 1
                    && Math.abs(mobs.get(0).getX() - (target.getX() + 0.5)) <= 1.0
                    && Math.abs(mobs.get(0).getZ() - (target.getZ() + 0.5)) <= 1.0;
            discard(mobs);
            helper.assertTrue(ok, "marker for rotation " + rot + " lands on the transformed spot");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aPieceWithNoMarkersOrAnUnknownSpeciesSpawnsNothingHarmful(GameTestHelper helper) {
        pool(helper);
        CreatureMarkers.Template t = template("odd", "[{\"id\":\"minecraft:cow\",\"x\":1,\"y\":0,\"z\":1,\"count\":2},{\"id\":\"avatarbending:no_such_beast\",\"x\":1,\"y\":0,\"z\":1}]");
        BlockPos origin = helper.absolutePos(new BlockPos(13, 1, 10));
        var level = helper.getLevel();
        String key = "gametest:markers_odd@" + origin.asLong();
        CreatureSettlements.forgetKey(level, key);
        List<Mob> mobs = CreatureMarkers.populate(level, key, List.of(new CreatureMarkers.Piece(origin, Rotation.NONE, Mirror.NONE, t)));
        CreatureSettlements.forgetKey(level, key);
        helper.assertTrue(mobs.isEmpty(), "unknown and foreign ids spawn nothing");
        helper.succeed();
    }
}
