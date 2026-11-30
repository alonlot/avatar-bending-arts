package com.avatarbending.npc;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Recruits break and run at 25% health (spec 1.1); everyone else fights on. */
public class NpcFleeGoal extends Goal {
    private final NpcBenderEntity npc;
    private Vec3 to;

    public NpcFleeGoal(NpcBenderEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = npc.getTarget();
        if (target == null || npc.getRank() != NpcRank.RECRUIT) return false;
        if (npc.getHealth() > npc.getMaxHealth() * 0.25f) return false;
        to = DefaultRandomPos.getPosAway(npc, 16, 7, target.position());
        return to != null;
    }

    @Override
    public void start() {
        npc.bark(NpcBarks.Situation.FLEE, 1f);
        npc.getNavigation().moveTo(to.x, to.y, to.z, 1.3);
    }

    @Override
    public boolean canContinueToUse() { return !npc.getNavigation().isDone(); }
}
