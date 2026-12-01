package com.avatarbending.npc;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.CastResult;
import com.avatarbending.ability.CastRules;
import com.avatarbending.primitive.AnimationPhase;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.EnumSet;

/**
 * A healer's second job (spec 1.2): when a nation ally NPC, or a player the healer is not hostile
 * to, within {@value #RANGE} blocks is below 60% health, face it and cast {@code healing_ally}
 * through {@link NpcCaster}. That variant heals whatever the caster's gaze rests on (Healing.allyInSight
 * raycasts the look direction), so the body is turned at the ally's chest before the cast. Cooldown,
 * chi, tier and the water gate are all honoured: the id is only started when it is castable now.
 * Only {@link NpcRole#HEALER} acts; a healer's own wounds are healed by the combat scorer's HEAL role.
 */
public class NpcHealAllyGoal extends Goal {
    public static final String ABILITY = "avatarbending:healing_ally";
    public static final double RANGE = 6.0;
    public static final float HURT_BELOW = 0.6f;
    private static final int CHECK_PERIOD = 10;
    private static final int FAIL_BACKOFF = 40;

    private final NpcBenderEntity npc;
    @Nullable private LivingEntity ally;
    private int windupLeft;
    private long backoffUntil;
    private long nextCheck;

    public NpcHealAllyGoal(NpcBenderEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (npc.getRole() != NpcRole.HEALER || npc.isStaggered() || !npc.isAlive()) return false;
        long now = npc.level().getGameTime();
        if (now < backoffUntil || now < nextCheck) return false;
        nextCheck = now + CHECK_PERIOD;
        if (!castable()) return false;
        ally = findAlly();
        return ally != null;
    }

    @Override
    public boolean canContinueToUse() {
        return ally != null && ally.isAlive() && npc.distanceTo(ally) <= RANGE + 2 && !npc.isStaggered();
    }

    @Override
    public void start() {
        windupLeft = npc.getRank() == NpcRank.RECRUIT ? 20 : 14;
        npc.getNavigation().stop();
        Abilities.ANIMATIONS.clipFor(ABILITY, AnimationPhase.WINDUP).ifPresent(clip -> NpcAnimations.send(npc, clip));
    }

    @Override
    public void stop() {
        ally = null;
        windupLeft = 0;
    }

    @Override
    public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void tick() {
        if (ally == null) return;
        npc.getLookControl().setLookAt(ally, 60f, 60f);
        npc.getNavigation().stop();
        if (--windupLeft > 0) return;
        aimAt(ally);
        CastResult result = NpcCaster.cast(npc, ABILITY, 0.5f);
        if (result.fired()) {
            Abilities.ANIMATIONS.clipFor(ABILITY, AnimationPhase.RELEASE).ifPresent(clip -> NpcAnimations.send(npc, clip));
        } else {
            backoffUntil = npc.level().getGameTime() + FAIL_BACKOFF;
        }
        ally = null; // one cast per start; the cooldown spaces the next
    }

    /** Learned, tier, cooldown and chi: the same checks {@link NpcBendGoal#options()} makes. */
    private boolean castable() {
        Ability a = Abilities.REGISTRY.get(ABILITY).orElse(null);
        if (a == null || !npc.state().hasLearned(a.family())) return false;
        if (!npc.state().getTier().allows(a.requiredTier()) || !npc.state().cooldowns().isReady(a.id())) return false;
        return npc.state().chi().get() >= CastRules.chiCost(a, CastRules.effectiveCharge(a, 0.5f));
    }

    @Nullable
    private LivingEntity findAlly() {
        return npc.level().getEntitiesOfClass(LivingEntity.class, npc.getBoundingBox().inflate(RANGE), this::needsHealing)
                .stream().min(Comparator.comparingDouble(e -> e.getHealth() / e.getMaxHealth())).orElse(null);
    }

    private boolean needsHealing(LivingEntity e) {
        if (e == npc || !e.isAlive() || npc.distanceTo(e) > RANGE) return false;
        if (e.getHealth() >= e.getMaxHealth() * HURT_BELOW) return false;
        if (e instanceof NpcBenderEntity other) return other.nation() == npc.nation();
        if (e instanceof Player p) {
            return !p.isSpectator() && !p.isCreative() && npc.getTarget() != p && npc.getLastHurtByMob() != p;
        }
        return false;
    }

    private void aimAt(LivingEntity target) {
        Vec3 aim = target.position().add(0, target.getBbHeight() * 0.6, 0).subtract(npc.getEyePosition());
        double horiz = Math.sqrt(aim.x * aim.x + aim.z * aim.z);
        npc.setYRot((float) Math.toDegrees(Math.atan2(-aim.x, aim.z)));
        npc.setYHeadRot(npc.getYRot());
        npc.yBodyRot = npc.getYRot();
        npc.setXRot((float) -Math.toDegrees(Math.atan2(aim.y, horiz)));
    }
}
