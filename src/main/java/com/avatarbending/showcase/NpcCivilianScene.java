package com.avatarbending.showcase;

import com.avatarbending.avatar.AvatarState;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.npc.NpcRank;
import com.avatarbending.npc.NpcRole;
import com.avatarbending.registry.NpcEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Scene {@code npc_civilians}: six civilians in a centred row facing a camera 6 blocks away, idle: one adult per
 * nation (fire tunic, earth tunic, water parka with the fur hood, air robe) and the two children (fire, earth).
 * The entity has no scale, so the children are normal size; their skins paint the child proportions.
 */
final class NpcCivilianScene {
    static final String NAME = "npc_civilians";

    private NpcCivilianScene() {}

    static void apply(ServerPlayer player, ShowcaseStage.Placement at) {
        ServerLevel level = player.serverLevel();
        BenderData.of(player).ifPresent(d -> AvatarState.clearForShowcase(player, d.state()));
        level.getEntitiesOfClass(Mob.class, new AABB(at.x(), at.y(), at.z(), at.x(), at.y(), at.z()).inflate(30),
                m -> !(m instanceof NpcBenderEntity)).forEach(Mob::discard);
        NpcScenes.clearProps(level, at, true);
        double yaw = Math.toRadians(at.yaw());
        double fx = -Math.sin(yaw), fz = Math.cos(yaw), rx = Math.cos(yaw), rz = Math.sin(yaw);
        // {entity, civilian skin}: skin 0 plain tunic, 1 robe (water: hooded parka), 2 / 3 child.
        List<Supplier<NpcBenderEntity>> kinds = List.of(
                () -> NpcEntities.FIRE_NATION_BENDER.get().create(level), () -> NpcEntities.EARTH_KINGDOM_BENDER.get().create(level),
                () -> NpcEntities.WATER_TRIBE_BENDER.get().create(level), () -> NpcEntities.AIR_NOMAD_BENDER.get().create(level),
                () -> NpcEntities.FIRE_NATION_BENDER.get().create(level), () -> NpcEntities.EARTH_KINGDOM_BENDER.get().create(level));
        int[] skins = {0, 0, 1, 1, 2, 3};
        for (int i = 0; i < kinds.size(); i++) {
            NpcBenderEntity npc = kinds.get(i).get();
            if (npc == null) continue;
            double side = (i - 2.5) * 1.25;
            double x = at.x() + fx * 7.0 + rx * side, z = at.z() + fz * 7.0 + rz * side;
            float face = at.yaw() + 180f; // toward the camera
            npc.moveTo(x, at.y(), z, face, 0f);
            npc.setYHeadRot(face);
            npc.setYBodyRot(face);
            npc.configure(NpcRank.RECRUIT, NpcRole.CIVILIAN);
            npc.setSkin(skins[i]);
            npc.setPersistenceRequired();
            npc.goalSelector.removeAllGoals(g -> true);
            npc.targetSelector.removeAllGoals(g -> true);
            npc.setNoAi(true);
            level.addFreshEntity(npc);
        }
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20 * 60, 0, false, false));
        BenderData.of(player).ifPresent(d -> d.state().restoreLearned(Set.of()));
        BenderCapability.sync(player);
    }

    /** Camera in the staged frame: the row stands 7 blocks ahead, the camera 1 block ahead of the player, so 6 blocks away. */
    static double[] camera() { return new double[]{0.0, 1.5, 1.0, 0.0, 0.95, 7.0, 50.0}; }
}
