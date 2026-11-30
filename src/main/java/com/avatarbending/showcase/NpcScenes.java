package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.avatar.AvatarState;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.npc.NpcRank;
import com.avatarbending.npc.NpcRole;
import com.avatarbending.registry.NpcEntities;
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

/**
 * NPC/Avatar lane scenes for the recorder ({@code /bending showcase scene:<name>}): the arena and
 * dummies are staged as for any take, then the scene adds its actors.
 * <ul>
 *   <li>{@code npc_fight}: a Fire Nation named master stands on the caster's mark and fights the
 *       dummies through the real cast path; the recording player is moved aside and invisible.</li>
 *   <li>{@code avatar_state}: the caster is a fire master Avatar with air opened; the Avatar State
 *       awakens just after capture starts, and the take's bend key casts Fire Fists inside it.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class NpcScenes {
    public static final String PREFIX = "scene:";
    public static final Set<String> NAMES = Set.of("npc_fight", "avatar_state");
    /** Ticks a scene records after the take's release (the recorder's default follow is for one cast). */
    public static final int SCENE_TICKS = 180;

    private record Pending(ServerPlayer player, long dueTick) {}

    private static final List<Pending> AVATAR_STATE = new ArrayList<>();

    private NpcScenes() {}

    static void apply(ServerPlayer player, ShowcaseRoster.Take take, ShowcaseStage.Placement at) {
        String scene = take.profile().substring(PREFIX.length());
        var level = player.serverLevel();
        switch (scene) {
            case "npc_fight" -> {
                NpcBenderEntity npc = NpcEntities.FIRE_NATION_BENDER.get().create(level);
                if (npc == null) return;
                npc.moveTo(at.x(), at.y(), at.z(), at.yaw(), 0f);
                npc.setYHeadRot(at.yaw());
                npc.setYBodyRot(at.yaw());
                npc.configure(NpcRank.NAMED_MASTER, NpcRole.WARRIOR);
                npc.setPersistenceRequired();
                level.addFreshEntity(npc);
                Mob target = level.getEntitiesOfClass(Mob.class, new AABB(at.x(), at.y(), at.z(), at.x(), at.y(), at.z()).inflate(30),
                        m -> !(m instanceof NpcBenderEntity)).stream().min((a, b) -> Double.compare(a.distanceTo(npc), b.distanceTo(npc))).orElse(null);
                if (target != null) npc.setTarget(target);
                // The recording player steps aside, invisible, and cannot cast.
                player.teleportTo(level, at.x() - 3, at.y(), at.z() - 3, at.yaw(), at.pitch());
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20 * 60, 0, false, false));
                BenderData.of(player).ifPresent(d -> d.state().restoreLearned(Set.of()));
                BenderCapability.sync(player);
            }
            case "avatar_state" -> {
                BenderData.of(player).ifPresent(d -> {
                    var s = d.state();
                    s.forceElement(Element.FIRE);
                    s.setTier(MasteryTier.MASTER);
                    s.restoreLearned(Set.of("avatarbending:fire_fists"));
                    s.equip("avatarbending:fire_fists");
                    s.avatar().setAvatar(true);
                    s.avatar().openElement(Element.AIR);
                    s.avatar().setStateTicks(0);
                    s.avatar().setStateReadyAt(0);
                });
                BenderCapability.sync(player);
                // Face the camera (which sits behind the caster's mark) so the eyes and chest show.
                player.teleportTo(level, at.x(), at.y(), at.z(), at.yaw() + 150f, 0f);
                player.setYHeadRot(at.yaw() + 150f);
                // Settle (20 client ticks) then pre-roll: awaken a few ticks into capture.
                AVATAR_STATE.add(new Pending(player, level.getGameTime() + 24));
            }
            default -> AvatarBending.LOGGER.warn("unknown showcase scene {}", scene);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || AVATAR_STATE.isEmpty()) return;
        AVATAR_STATE.removeIf(p -> {
            if (p.player().level().getGameTime() < p.dueTick()) return false;
            AvatarBending.LOGGER.info("[showcase] scene avatar_state: entering the Avatar State -> {}",
                    AvatarState.tryEnter(p.player(), false));
            return true;
        });
    }
}
