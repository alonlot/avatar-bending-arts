package com.avatarbending.showcase;

import com.avatarbending.avatar.AvatarState;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.npc.NpcAnimations;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.npc.NpcNation;
import com.avatarbending.npc.NpcRank;
import com.avatarbending.npc.NpcRole;
import com.avatarbending.registry.NpcEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * Scene {@code npc_clips}: one named master per nation (fire, earth, water, air) in a row facing a close
 * camera; the guard loop, the hit stagger and the bark gesture play on all four together with a short
 * neutral gap between them, so one contact sheet shows each clip per nation.
 */
@Mod.EventBusSubscriber(modid = com.avatarbending.AvatarBending.MODID)
final class NpcClipScenes {
    /** Ticks after staging at which each clip starts ("" fades back to neutral). */
    private static final int GUARD_AT = 40, NEUTRAL_1 = 70, HIT_AT = 80, NEUTRAL_2 = 106, BARK_AT = 116, NEUTRAL_3 = 142;

    private record Show(List<NpcBenderEntity> npcs, long startTick) {}
    private static final List<Show> SHOWS = new ArrayList<>();

    private NpcClipScenes() {}

    static void apply(ServerPlayer player, ShowcaseStage.Placement at) {
        ServerLevel level = player.serverLevel();
        BenderData.of(player).ifPresent(d -> AvatarState.clearForShowcase(player, d.state()));
        level.getEntitiesOfClass(Mob.class, new AABB(at.x(), at.y(), at.z(), at.x(), at.y(), at.z()).inflate(30),
                m -> !(m instanceof NpcBenderEntity)).forEach(Mob::discard);
        NpcScenes.clearProps(level, at, true);
        double yaw = Math.toRadians(at.yaw());
        double fx = -Math.sin(yaw), fz = Math.cos(yaw), rx = Math.cos(yaw), rz = Math.sin(yaw);
        var kinds = List.<Function<Void, NpcBenderEntity>>of(
                v -> NpcEntities.FIRE_NATION_BENDER.get().create(level), v -> NpcEntities.EARTH_KINGDOM_BENDER.get().create(level),
                v -> NpcEntities.WATER_TRIBE_BENDER.get().create(level), v -> NpcEntities.AIR_NOMAD_BENDER.get().create(level));
        List<NpcBenderEntity> row = new ArrayList<>();
        for (int i = 0; i < kinds.size(); i++) {
            NpcBenderEntity npc = kinds.get(i).apply(null);
            if (npc == null) continue;
            double side = (i - 1.5) * 1.6;
            double x = at.x() + fx * 6.0 + rx * side, z = at.z() + fz * 6.0 + rz * side;
            float face = at.yaw() + 180f; // toward the camera
            npc.moveTo(x, at.y(), z, face, 0f);
            npc.setYHeadRot(face);
            npc.setYBodyRot(face);
            npc.configure(NpcRank.NAMED_MASTER, npc.nation() == NpcNation.AIR_NOMADS ? NpcRole.MONK : NpcRole.WARRIOR);
            npc.setPersistenceRequired();
            npc.goalSelector.removeAllGoals(g -> true);
            npc.targetSelector.removeAllGoals(g -> true);
            level.addFreshEntity(npc);
            row.add(npc);
        }
        // The player stays on its mark (the camera frame is the player's), invisible.
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20 * 60, 0, false, false));
        BenderData.of(player).ifPresent(d -> d.state().restoreLearned(Set.of()));
        BenderCapability.sync(player);
        SHOWS.add(new Show(row, level.getGameTime()));
    }

    /** Camera in the staged frame: 5 blocks from the row (which stands 6 blocks ahead), all four full-body. */
    static double[] camera() { return new double[]{0.0, 1.35, 1.0, 0.0, 1.0, 6.0, 48.0}; }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || SHOWS.isEmpty()) return;
        SHOWS.removeIf(s -> {
            if (s.npcs().isEmpty() || s.npcs().get(0).isRemoved()) return true;
            long t = s.npcs().get(0).level().getGameTime() - s.startTick();
            for (NpcBenderEntity npc : s.npcs()) {
                NpcNation n = npc.nation();
                if (t == GUARD_AT) NpcAnimations.send(npc, NpcAnimations.guardClip(n));
                else if (t == HIT_AT) NpcAnimations.send(npc, NpcAnimations.hitClip(n));
                else if (t == BARK_AT) NpcAnimations.send(npc, NpcAnimations.barkClip(n));
                else if (t == NEUTRAL_1 || t == NEUTRAL_2 || t == NEUTRAL_3) NpcAnimations.send(npc, "");
            }
            return t > NEUTRAL_3;
        });
    }
}
