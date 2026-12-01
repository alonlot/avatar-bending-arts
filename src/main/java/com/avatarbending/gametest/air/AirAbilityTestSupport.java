package com.avatarbending.gametest.air;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.air.AirChannels;
import com.avatarbending.ability.air.AirTechnique;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.gametest.AbilityGameTestSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Plan 4B GameTest helpers on top of AbilityGameTestSupport (real AbilityCaster.tryCast, contained
 * players: every caster built here has its air currents culled outside its own test footprint, drift
 * E28). Detached players are never ticked by the level, so channel tests drive the per-tick channel
 * logic themselves.
 */
public final class AirAbilityTestSupport {
    private AirAbilityTestSupport() {}

    /** An AIR bender at {@code tier} who has learned the given families; the first is equipped. */
    public static BenderState freshAirState(MasteryTier tier, String... families) {
        Abilities.bootstrap();
        BenderState state = new BenderState();
        state.forceElement(Element.AIR);
        state.setTier(MasteryTier.MASTER); // let learn() through; the real tier is set below
        for (String id : families) {
            var root = Abilities.REGISTRY.familyRoot(id).orElseThrow(() -> new IllegalArgumentException("not registered: " + id));
            BenderState.LearnResult r = state.learn(root.id(), root.element(), MasteryTier.NOVICE);
            if (r != BenderState.LearnResult.LEARNED) {
                throw new IllegalStateException("setup: could not learn " + id + ": " + r);
            }
        }
        if (families.length > 0) state.equip(Abilities.REGISTRY.familyRoot(families[0]).orElseThrow().id());
        state.setTier(tier);
        return state;
    }

    /** A contained, detached caster standing at a relative block, facing yaw/pitch. */
    public static ServerPlayer caster(GameTestHelper helper, int x, int y, int z, float yaw, float pitch) {
        return AbilityGameTestSupport.spawnCaster(helper, x, y, z, yaw, pitch);
    }

    /** Casts through the real AbilityCaster with every spiritual-awareness roll fixed at 0.5 (deterministic). */
    public static boolean cast(ServerPlayer player, BenderState state, String id, float charge) {
        return AirTechnique.withFixedRoll(0.5f, () -> AbilityGameTestSupport.cast(player, state, id, charge));
    }

    /** Runs the per-tick channel logic {@code n} times, as PlayerTickEvent would (plan deviation 16). */
    public static void tickChannels(ServerPlayer player, BenderState state, int n) {
        for (int i = 0; i < n; i++) AirChannels.tickPlayer(player, state);
    }

    /** Constructs of {@code type} owned by {@code owner} near this test's volume. */
    public static <T extends BendingConstruct> List<T> constructsOf(GameTestHelper helper, ServerPlayer owner, Class<T> type) {
        AABB box = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(40);
        return helper.getLevel().getEntitiesOfClass(type, box, c -> owner.getUUID().equals(c.ownerId()));
    }

    /** A networked player whose OWN capability state is the air state (the temple hooks read it through AirAccess). */
    public static ServerPlayer networkedAirCaster(GameTestHelper helper, int x, int y, int z, float yaw, float pitch) {
        ServerPlayer p = AbilityGameTestSupport.newNetworkedServerPlayer(helper);
        BlockPos abs = helper.absolutePos(new BlockPos(x, y, z));
        p.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, yaw, pitch);
        p.setYHeadRot(yaw);
        return p;
    }

    /** Configures {@code player}'s capability state like {@link #freshAirState} and returns it. */
    public static BenderState capabilityAirState(ServerPlayer player, MasteryTier tier, String... families) {
        BenderState s = com.avatarbending.core.BenderData.of(player).resolve().orElseThrow().state();
        BenderState fresh = freshAirState(tier, families);
        s.forceElement(Element.AIR);
        s.setTier(MasteryTier.MASTER); // let learn() through; the real tier is set below
        for (String id : fresh.getLearned()) s.learn(id, Element.AIR, MasteryTier.NOVICE);
        if (!fresh.getEquipped().isEmpty()) s.equip(fresh.getEquipped());
        s.setTier(tier);
        return s;
    }
}
