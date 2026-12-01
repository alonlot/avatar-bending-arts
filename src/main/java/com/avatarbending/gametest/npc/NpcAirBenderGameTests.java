package com.avatarbending.gametest.npc;

import com.avatarbending.AvatarBending;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.npc.NpcCastLog;
import com.avatarbending.npc.NpcRank;
import com.avatarbending.npc.NpcRole;
import com.avatarbending.npc.NpcNation;
import com.avatarbending.registry.NpcEntities;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;

/** Air NPCs (Baguazhang): they fight through the real air cast path and, being pacifist, never kill. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class NpcAirBenderGameTests {
    private static final String BATCH = "npcair";
    private static final String P = "avatarbending:";

    private static NpcBenderEntity spawnAir(GameTestHelper helper, NpcRank rank, NpcRole role, int x, int z) {
        NpcBenderEntity npc = NpcEntities.AIR_NOMAD_BENDER.get().create(helper.getLevel());
        npc.moveTo(helper.absoluteVec(new Vec3(x + 0.5, 1, z + 0.5)));
        npc.configure(rank, role);
        helper.getLevel().addFreshEntity(npc);
        return npc;
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void airMonkHurtsAPigButNeverKillsIt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        NpcBenderEntity npc = spawnAir(helper, NpcRank.SOLDIER, NpcRole.MONK, 2, 2);
        helper.assertTrue(npc.nation() == NpcNation.AIR_NOMADS, "not an Air Nomad");
        helper.assertTrue(!npc.state().getLearned().isEmpty(), "air soldier learned nothing");
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, 2, 1, 8);
        pig.setInvulnerable(false);
        npc.setTarget(pig);
        float start = pig.getHealth();
        helper.onEachTick(() -> {
            helper.assertTrue(pig.isAlive(), "an Air Nomad's bending killed the pig");
            if (npc.getTarget() != pig) npc.setTarget(pig);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(npc.castLog().entries().stream().anyMatch(NpcCastLog.Entry::fired),
                    "no air cast fired: " + npc.castLog().entries());
            helper.assertTrue(pig.isAlive() && pig.getHealth() < start, "target not hurt yet: " + pig.getHealth());
        });
    }
}
