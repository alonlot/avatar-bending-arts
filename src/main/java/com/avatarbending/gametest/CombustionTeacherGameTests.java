package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.CombustionLesson;
import com.avatarbending.core.fire.CombustionRules;
import com.avatarbending.gametest.earth.EarthTestSupport;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.npc.NpcRank;
import com.avatarbending.npc.NpcRole;
import com.avatarbending.npc.NpcTeaching;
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
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The combustion master (Master Vessa Kaitan): taught only at fire MASTER tier, only combustion, never by an
 * ordinary fire master, placed once by the Caldera Town roster. Every test builds its own sealed cell.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class CombustionTeacherGameTests {
    private static final String BATCH = "combustion_teacher";

    private CombustionTeacherGameTests() {}

    private static void cell(GameTestHelper h) {
        h.getLevel().getEntitiesOfClass(Entity.class, EarthTestSupport.arena(h), e -> !(e instanceof Player))
                .forEach(Entity::discard);
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        int top = EarthTestSupport.SIZE_Y - 1;
        for (int x = 0; x < EarthTestSupport.SIZE_X; x++) {
            for (int z = 0; z < EarthTestSupport.SIZE_Z; z++) {
                boolean side = x == 0 || z == 0 || x == EarthTestSupport.SIZE_X - 1 || z == EarthTestSupport.SIZE_Z - 1;
                for (int y = 5; y <= top; y++) h.setBlock(x, y, z, side || y == top ? Blocks.BARRIER : Blocks.AIR);
            }
        }
    }

    private static NpcBenderEntity master(GameTestHelper h, NpcRank rank, boolean combustion) {
        NpcBenderEntity npc = NpcEntities.FIRE_NATION_BENDER.get().create(h.getLevel());
        npc.moveTo(h.absoluteVec(new Vec3(8.5, 5, 8.5)));
        npc.configure(rank, NpcRole.WARRIOR);
        if (combustion) npc.becomeCombustionMaster();
        npc.setNoAi(true);
        npc.setPersistenceRequired();
        h.getLevel().addFreshEntity(npc);
        return npc;
    }

    private static ServerPlayer student(GameTestHelper h, MasteryTier tier) {
        ServerPlayer p = EarthTestSupport.caster(h, 6.5, 5, 8.5, 0f, 0f);
        BenderState s = EarthTestSupport.state(p);
        s.forceElement(Element.FIRE);
        s.setTier(tier);
        return p;
    }

    // Red if: a fire master-tier student is refused, or is taught anything but combustion.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH)
    public static void theMasterTeachesCombustionAndNothingElse(GameTestHelper h) {
        cell(h);
        NpcBenderEntity npc = master(h, NpcRank.NAMED_MASTER, true);
        ServerPlayer p = student(h, MasteryTier.MASTER);
        BenderState s = EarthTestSupport.state(p);
        h.assertTrue(npc.isCombustionMaster(), "marked");
        h.assertTrue(npc.state().hasLearned(CombustionRules.FAMILY), "knows combustion");
        h.assertTrue(NpcTeaching.nextLesson(npc, s) != null, "a lesson is on offer");
        h.assertTrue(NpcTeaching.handle(npc, p), "the interaction is consumed");
        h.assertTrue(s.hasLearned(CombustionRules.FAMILY), "combustion learned");
        h.assertTrue(s.getLearned().size() == 1, "and nothing else: " + s.getLearned());
        h.assertTrue(NpcTeaching.nextLesson(npc, s) == null, "nothing more to teach");
        h.succeed();
    }

    // Red if: an adept is taught, or does not get the not-a-master refusal.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH)
    public static void theMasterRefusesAnAdept(GameTestHelper h) {
        cell(h);
        NpcBenderEntity npc = master(h, NpcRank.NAMED_MASTER, true);
        ServerPlayer p = student(h, MasteryTier.ADEPT);
        BenderState s = EarthTestSupport.state(p);
        h.assertTrue(NpcTeaching.nextLesson(npc, s) == null, "no lesson");
        h.assertTrue(NpcTeaching.combustionVerdict(s) == CombustionLesson.Verdict.NOT_MASTER, "the not-a-master verdict");
        NpcTeaching.handle(npc, p);
        h.assertTrue(!s.hasLearned(CombustionRules.FAMILY), "not taught");
        h.succeed();
    }

    // Red if: an ordinary fire master (even a named one who knows every fire family) knows or teaches combustion.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH)
    public static void anOrdinaryFireMasterNeverTeachesCombustion(GameTestHelper h) {
        cell(h);
        for (NpcRank rank : new NpcRank[]{NpcRank.MASTER, NpcRank.NAMED_MASTER}) {
            NpcBenderEntity npc = master(h, rank, false);
            ServerPlayer p = student(h, MasteryTier.MASTER);
            BenderState s = EarthTestSupport.state(p);
            h.assertTrue(!npc.isCombustionMaster(), "not marked");
            h.assertTrue(!npc.state().hasLearned(CombustionRules.FAMILY), rank + " must not know combustion");
            for (int i = 0; i < 20; i++) NpcTeaching.handle(npc, p);
            h.assertTrue(!s.hasLearned(CombustionRules.FAMILY), "combustion was taught by an ordinary " + rank);
            npc.discard();
        }
        h.succeed();
    }

    // Red if: even with combustion in an ordinary master's state, its teaching loop hands it out.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH)
    public static void evenAnOrdinaryMasterWhoKnowsItSkipsCombustion(GameTestHelper h) {
        cell(h);
        NpcBenderEntity npc = master(h, NpcRank.NAMED_MASTER, false);
        npc.state().learn(CombustionRules.FAMILY, Element.FIRE, MasteryTier.MASTER);
        ServerPlayer p = student(h, MasteryTier.MASTER);
        BenderState s = EarthTestSupport.state(p);
        for (int i = 0; i < 40; i++) NpcTeaching.handle(npc, p);
        h.assertTrue(!s.hasLearned(CombustionRules.FAMILY), "the teaching loop skips the combustion root");
        h.succeed();
    }

    // Red if: the Caldera Town roster does not place exactly one combustion master with combustion learned.
    @GameTest(template = EarthTestSupport.ARENA, batch = BATCH)
    public static void calderaTownPlacesTheMasterExactlyOnce(GameTestHelper h) {
        cell(h);
        var roster = SettlementPopulator.ROSTERS.get(new net.minecraft.resources.ResourceLocation(AvatarBending.MODID, "caldera_town"));
        BlockPos a = h.absolutePos(new BlockPos(1, 5, 1));
        BlockPos b = h.absolutePos(new BlockPos(14, 8, 14));
        var spawned = SettlementPopulator.populate(h.getLevel(), BoundingBox.fromCorners(a, b), roster);
        long masters = spawned.stream().filter(NpcBenderEntity::isCombustionMaster).count();
        h.assertTrue(masters == 1, "one combustion master, got " + masters);
        spawned.stream().filter(NpcBenderEntity::isCombustionMaster)
                .forEach(n -> h.assertTrue(n.state().hasLearned(CombustionRules.FAMILY), "she knows combustion"));
        long others = spawned.stream().filter(n -> !n.isCombustionMaster() && n.state().hasLearned(CombustionRules.FAMILY)).count();
        h.assertTrue(others == 0, "nobody else in the town knows combustion");
        spawned.forEach(Entity::discard);
        h.succeed();
    }
}
