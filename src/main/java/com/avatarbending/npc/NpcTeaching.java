package com.avatarbending.npc;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.LavabendingLesson;
import com.avatarbending.core.fire.CombustionLesson;
import com.avatarbending.core.fire.CombustionRules;
import com.avatarbending.core.earth.LavabendingRules;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/**
 * Teaching at a master NPC (spec 4): the first family the master knows that the student lacks and
 * whose tier the student's tier in that element allows. Novice lessons cost 4 emeralds, adept 12,
 * master lessons are free (the tier gate is the price). The master demonstrates with a real cast
 * aimed at the sky, then the student learns the family.
 */
public final class NpcTeaching {
    private NpcTeaching() {}

    /** Ticks between the teaching gesture's start and the demonstration cast (the gesture's length). */
    public static final int DEMONSTRATION_DELAY = 26;

    public static int fee(MasteryTier tier) {
        return switch (tier) {
            case NOVICE -> 4;
            case ADEPT -> 12;
            case MASTER -> 0;
        };
    }

    /** The next family this master would teach this student; null when there is none. */
    @Nullable
    public static Ability nextLesson(NpcBenderEntity master, BenderState student) {
        Element e = master.nation().element();
        if (!student.bends(e)) return null;
        if (master.isLavabendingMaster()) {
            // The lavabending master teaches lavabending and nothing else.
            Ability lava = Abilities.REGISTRY.get(LavabendingRules.FAMILY).orElse(null);
            if (lava == null || !master.state().hasLearned(lava.id())) return null;
            return lavaVerdict(student) == LavabendingLesson.Verdict.TEACH ? lava : null;
        }
        if (master.isCombustionMaster()) {
            // The combustion master teaches combustion and nothing else.
            Ability comb = Abilities.REGISTRY.get(CombustionRules.FAMILY).orElse(null);
            if (comb == null || !master.state().hasLearned(comb.id())) return null;
            return combustionVerdict(student) == CombustionLesson.Verdict.TEACH ? comb : null;
        }
        for (Ability root : Abilities.REGISTRY.familyRoots(e)) {
            if (CombustionRules.FAMILY.equals(root.id())) continue; // only the combustion master teaches it
            if (master.state().hasLearned(root.id()) && !student.hasLearned(root.id())
                    && student.tierFor(e).allows(root.requiredTier())
                    && (!LavabendingRules.FAMILY.equals(root.id())
                    || lavaVerdict(student) == LavabendingLesson.Verdict.TEACH)) return root;
        }
        return null;
    }

    /** The third gate (ruling L-2) applied to a student's state. */
    public static LavabendingLesson.Verdict lavaVerdict(BenderState student) {
        return LavabendingLesson.verdict(student.tierFor(Element.EARTH).allows(MasteryTier.MASTER),
                student.hasLearned(LavabendingRules.GATE_FAMILIES.get(0)),
                student.hasLearned(LavabendingRules.GATE_FAMILIES.get(1)),
                student.hasLearned(LavabendingRules.FAMILY));
    }

    /** The combustion lesson applied to a student's state. */
    public static CombustionLesson.Verdict combustionVerdict(BenderState student) {
        return CombustionLesson.verdict(student.tierFor(Element.FIRE).allows(MasteryTier.MASTER),
                student.hasLearned(CombustionRules.FAMILY));
    }

    public static boolean handle(NpcBenderEntity npc, Player player) {
        if (!npc.getRank().teaches() || !(player instanceof ServerPlayer sp)) return false;
        BenderState s = BenderData.of(sp).map(BenderData::state).orElse(null);
        if (s == null || !s.bends(npc.nation().element())) return false;
        Ability lesson = nextLesson(npc, s);
        if (lesson == null) {
            npc.bark(NpcBarks.Situation.REFUSE, 1f);
            String key = npc.isLavabendingMaster() ? LavabendingLesson.refusalKey(lavaVerdict(s))
                    : npc.isCombustionMaster() ? CombustionLesson.refusalKey(combustionVerdict(s))
                    : LavabendingLesson.NOTHING_TO_TEACH_KEY;
            sp.displayClientMessage(Component.translatable(key == null ? LavabendingLesson.NOTHING_TO_TEACH_KEY : key), true);
            return true;
        }
        int fee = fee(lesson.requiredTier());
        if (!sp.getAbilities().instabuild && countEmeralds(sp) < fee) {
            sp.displayClientMessage(Component.translatable("message.avatarbending.npc.fee", fee,
                    Component.translatable("ability.avatarbending." + lesson.translationKey())), true);
            return true;
        }
        if (!sp.getAbilities().instabuild) takeEmeralds(sp, fee);
        // Face the student, present the technique, and demonstrate it once the gesture is done.
        npc.getLookControl().setLookAt(sp);
        npc.setYRot((float) Math.toDegrees(Math.atan2(-(sp.getX() - npc.getX()), sp.getZ() - npc.getZ())));
        npc.setYBodyRot(npc.getYRot());
        npc.setYHeadRot(npc.getYRot());
        NpcAnimations.send(npc, NpcAnimations.teachClip(npc.nation()));
        npc.scheduleDemonstration(lesson.id(), DEMONSTRATION_DELAY);
        s.learn(lesson.id(), lesson.element(), lesson.requiredTier());
        npc.bark(NpcBarks.Situation.TEACH, 1f);
        sp.displayClientMessage(Component.translatable("message.avatarbending.learned",
                Component.translatable("ability.avatarbending." + lesson.translationKey())), true);
        if (sp.connection != null) BenderCapability.sync(sp);
        return true;
    }

    /** A real cast through the cast path, aimed to the side of the student. Skipped when it cannot fire. */
    public static void demonstrate(NpcBenderEntity npc, Ability lesson) {
        if (!npc.state().cooldowns().isReady(lesson.id())) return;
        // Turn about 72 degrees to the student's side and cast slightly up into open air: visible, never at anyone, never into a wall.
        float pitch = npc.getXRot();
        float yaw = npc.getYRot();
        npc.setYRot(yaw - 72f);
        npc.setYHeadRot(yaw - 72f);
        npc.setYBodyRot(yaw - 72f);
        npc.setXRot(-6f);
        NpcCaster.cast(npc, lesson.id(), 0.5f);
        npc.setXRot(pitch);
    }

    private static int countEmeralds(ServerPlayer p) {
        int n = 0;
        for (var stack : p.getInventory().items) if (stack.is(Items.EMERALD)) n += stack.getCount();
        return n;
    }

    private static void takeEmeralds(ServerPlayer p, int fee) {
        for (var stack : p.getInventory().items) {
            if (fee <= 0) return;
            if (!stack.is(Items.EMERALD)) continue;
            int take = Math.min(fee, stack.getCount());
            stack.shrink(take);
            fee -= take;
        }
    }
}
