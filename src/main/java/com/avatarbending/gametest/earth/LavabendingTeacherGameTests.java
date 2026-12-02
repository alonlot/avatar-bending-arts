package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.LavabendingLesson;
import com.avatarbending.core.earth.LavabendingRules;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.npc.NpcNation;
import com.avatarbending.npc.NpcRank;
import com.avatarbending.npc.NpcRole;
import com.avatarbending.npc.NpcTeaching;
import com.avatarbending.npc.SettlementMarkers;
import com.avatarbending.npc.SettlementPopulator;
import com.avatarbending.registry.NpcEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * The lavabending master (earth spec, third gate): taught only at MASTER tier after seismic sense and
 * metalbending, never by an ordinary earth master, placed once per Earth Rumble arena. Every test builds its
 * own enclosed arena so it does not depend on where its plot lands.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class LavabendingTeacherGameTests {
    private static final String BATCH = "lavabending_teacher";

    private LavabendingTeacherGameTests() {}

    /** A sealed arena: stone floor (surface y = 5), cleared air above, barrier walls and roof, no strays. */
    private static void arena(GameTestHelper h) {
        h.getLevel().getEntitiesOfClass(Entity.class, EarthTestSupport.arena(h), e -> !(e instanceof Player))
                .forEach(Entity::discard);
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        int top = EarthTestSupport.SIZE_Y - 1;
        for (int x = 0; x < EarthTestSupport.SIZE_X; x++) {
            for (int z = 0; z < EarthTestSupport.SIZE_Z; z++) {
                boolean side = x == 0 || z == 0 || x == EarthTestSupport.SIZE_X - 1 || z == EarthTestSupport.SIZE_Z - 1;
                for (int y = 5; y <= top; y++) {
                    Block b = side || y == top ? Blocks.BARRIER : Blocks.AIR;
                    h.setBlock(x, y, z, b);
                }
            }
        }
    }

    private static NpcBenderEntity master(GameTestHelper h, boolean lava) {
        NpcBenderEntity npc = NpcEntities.EARTH_KINGDOM_BENDER.get().create(h.getLevel());
        npc.moveTo(h.absoluteVec(new Vec3(8.5, 5, 8.5)));
        npc.configure(NpcRank.MASTER, NpcRole.WARRIOR);
        if (lava) npc.becomeLavabendingMaster();
        npc.setNoAi(true);
        npc.setPersistenceRequired();
        h.getLevel().addFreshEntity(npc);
        return npc;
    }

    private static ServerPlayer student(GameTestHelper h, MasteryTier tier, String... families) {
        ServerPlayer p = EarthTestSupport.caster(h, 6.5, 5, 8.5, 0f, 0f);
        if (tier == MasteryTier.MASTER) {
            EarthTestSupport.earthbender(p, tier, families);
        } else {
            String[] ids = new String[families.length];
            for (int i = 0; i < ids.length; i++) ids[i] = "avatarbending:" + families[i];
            EarthTestSupport.learnRaw(p, tier, ids);
        }
        return p;
    }

    // Red if: a gated-in earth master (seismic sense and metalbending learned) is refused or not taught lavabending by the lavabending master.
    @GameTest(template = "empty", batch = BATCH)
    public static void masterTeachesAGatedInPlayer(GameTestHelper h) {
        arena(h);
        NpcBenderEntity npc = master(h, true);
        ServerPlayer p = student(h, MasteryTier.MASTER, "seismic_sense", "metalbending");
        BenderState s = EarthTestSupport.state(p);
        h.assertTrue(npc.isLavabendingMaster(), "the master carries its mark");
        h.assertTrue(npc.state().hasLearned(LavabendingRules.FAMILY), "the master knows lavabending");
        h.assertTrue(NpcTeaching.nextLesson(npc, s) != null, "a lesson is on offer");
        h.assertTrue(NpcTeaching.handle(npc, p), "the interaction is consumed");
        h.assertTrue(s.hasLearned(LavabendingRules.FAMILY), "lavabending learned");
        h.succeed();
    }

    // Red if: a master-tier earthbender without metalbending is taught lavabending, or is not given the unfinished-path refusal.
    @GameTest(template = "empty", batch = BATCH)
    public static void masterRefusesAPlayerMissingMetalbending(GameTestHelper h) {
        arena(h);
        NpcBenderEntity npc = master(h, true);
        ServerPlayer p = student(h, MasteryTier.MASTER, "seismic_sense");
        BenderState s = EarthTestSupport.state(p);
        h.assertTrue(NpcTeaching.nextLesson(npc, s) == null, "no lesson offered");
        h.assertTrue(NpcTeaching.lavaVerdict(s) == LavabendingLesson.Verdict.PATH_UNFINISHED,
                "the refusal is the unfinished-path one");
        h.assertTrue(NpcTeaching.handle(npc, p), "the interaction is consumed");
        h.assertTrue(!s.hasLearned(LavabendingRules.FAMILY), "not taught");
        h.succeed();
    }

    // Red if: an adept who passed both gate families is taught lavabending, or the refusal is not the not-a-master one.
    @GameTest(template = "empty", batch = BATCH)
    public static void masterRefusesAnAdept(GameTestHelper h) {
        arena(h);
        NpcBenderEntity npc = master(h, true);
        ServerPlayer p = student(h, MasteryTier.ADEPT, "seismic_sense", "metalbending");
        BenderState s = EarthTestSupport.state(p);
        h.assertTrue(NpcTeaching.nextLesson(npc, s) == null, "no lesson offered");
        h.assertTrue(NpcTeaching.lavaVerdict(s) == LavabendingLesson.Verdict.NOT_MASTER,
                "the refusal is the not-a-master one");
        NpcTeaching.handle(npc, p);
        h.assertTrue(!s.hasLearned(LavabendingRules.FAMILY), "not taught");
        h.succeed();
    }

    // Red if: an ordinary earth master knows lavabending or teaches it to a gated-in master-tier player.
    @GameTest(template = "empty", batch = BATCH)
    public static void ordinaryEarthMasterNeverTeachesLavabending(GameTestHelper h) {
        arena(h);
        NpcBenderEntity npc = master(h, false);
        ServerPlayer p = student(h, MasteryTier.MASTER, "seismic_sense", "metalbending");
        BenderState s = EarthTestSupport.state(p);
        h.assertTrue(!npc.isLavabendingMaster(), "not marked");
        h.assertTrue(!npc.state().hasLearned(LavabendingRules.FAMILY), "an ordinary master does not know lavabending");
        for (int i = 0; i < 20; i++) NpcTeaching.handle(npc, p);
        h.assertTrue(!s.hasLearned(LavabendingRules.FAMILY), "lavabending was taught by an ordinary master");
        h.succeed();
    }

    // Red if: the arena marker mechanism does not place the lavabending master (marked, MASTER rank, knowing all three families).
    @GameTest(template = "empty", batch = BATCH)
    public static void markerPlacesTheMaster(GameTestHelper h) {
        arena(h);
        SettlementMarkers.Template t = new SettlementMarkers.Template("avatarbending:earth/lava_teacher_test",
                NpcNation.EARTH_KINGDOM, List.of(new SettlementMarkers.Point("lava_master", 8, 5, 8, "south",
                NpcRank.MASTER, NpcRole.WARRIOR, NpcBenderEntity.LAVA_MASTER_NAME)));
        List<NpcBenderEntity> placed = SettlementPopulator.placeMarkers(h.getLevel(), h.absolutePos(BlockPos.ZERO),
                Rotation.NONE, t);
        h.assertTrue(placed.size() == 1, "one placed");
        NpcBenderEntity npc = placed.get(0);
        npc.setNoAi(true);
        h.assertTrue(npc.isLavabendingMaster() && npc.getRank() == NpcRank.MASTER, "marked master");
        for (String id : LavabendingRules.GATE_FAMILIES) h.assertTrue(npc.state().hasLearned(id), "knows " + id);
        h.assertTrue(npc.state().hasLearned(LavabendingRules.FAMILY), "knows lavabending");
        npc.discard();
        h.succeed();
    }
}
