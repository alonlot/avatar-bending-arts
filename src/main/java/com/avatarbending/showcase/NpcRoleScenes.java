package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.npc.NpcCaster;
import com.avatarbending.npc.NpcRank;
import com.avatarbending.npc.NpcRole;
import com.avatarbending.registry.NpcEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Role scenes of the NPC lane (recorder {@code scene:<name>}): {@code npc_dai_li}, an Earth Kingdom
 * agent fires rock gloves at a Fire Nation soldier and then closes slab shackles on the held target;
 * {@code npc_heal}, a Water Tribe healer heals a badly hurt ally through its own heal goal. Both go through
 * the real NPC cast path; the scene only places the actors and picks the moment.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class NpcRoleScenes {
    public static final Set<String> NAMES = Set.of("npc_dai_li", "npc_heal");
    /** Ticks after staging: the first cast / the moment the ally is hurt. */
    static final int FIRST_CAST = 40;
    static final int SECOND_CAST = 100;
    /** Blocks the invisible recording player stands behind the actor. */
    static final double BEHIND = 1.2;

    private record Act(ServerPlayer player, NpcBenderEntity actor, NpcBenderEntity other, String scene, long due, int step) {}

    private static final List<Act> ACTS = new ArrayList<>();

    private NpcRoleScenes() {}

    /** The scene's camera (right, up, forward, look r/u/f, vfov) in the staged frame, or null if this is not one. */
    public static double[] camera(String scene) {
        // Frame of the recording player, 1.2 blocks behind the actor; the other body is ahead of the actor. Camera on the actor's right, ~4.5 blocks out.
        return switch (scene) {
            case "npc_dai_li" -> new double[]{5.0, 2.4, 1.0, 0.0, 1.2, 2.7, 58.0};
            case "npc_heal" -> new double[]{3.4, 1.6, 2.2, 0.0, 1.05, 2.2, 54.0};
            default -> null;
        };
    }

    static void apply(ServerPlayer player, String scene, ShowcaseStage.Placement at) {
        ServerLevel level = player.serverLevel();
        boolean dai = scene.equals("npc_dai_li");
        level.getEntitiesOfClass(Mob.class, new AABB(at.x(), at.y(), at.z(), at.x(), at.y(), at.z()).inflate(30),
                m -> !(m instanceof NpcBenderEntity)).forEach(Mob::discard);
        double yaw = Math.toRadians(at.yaw());
        double dist = dai ? 3.4 : 2.0;
        NpcBenderEntity actor = (dai ? NpcEntities.EARTH_KINGDOM_BENDER : NpcEntities.WATER_TRIBE_BENDER).get().create(level);
        NpcBenderEntity other = (dai ? NpcEntities.FIRE_NATION_BENDER : NpcEntities.WATER_TRIBE_BENDER).get().create(level);
        if (actor == null || other == null) return;
        place(actor, at.x(), at.y(), at.z(), at.yaw());
        place(other, at.x() - Math.sin(yaw) * dist, at.y(), at.z() + Math.cos(yaw) * dist, at.yaw() + 180f);
        // A veteran rank keeps the agent / healer skin (masters wear the master skin).
        actor.configure(NpcRank.VETERAN, dai ? NpcRole.AGENT : NpcRole.HEALER);
        other.configure(NpcRank.SOLDIER, NpcRole.WARRIOR);
        for (NpcBenderEntity n : new NpcBenderEntity[]{actor, other}) {
            n.setPersistenceRequired();
            n.targetSelector.removeAllGoals(g -> true);
        }
        other.goalSelector.removeAllGoals(g -> true);
        other.setNoAi(true);
        var kb = other.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
        if (kb != null) kb.setBaseValue(1.0);
        if (dai) {
            actor.goalSelector.removeAllGoals(g -> true);
            actor.state().setTier(MasteryTier.MASTER);
            for (String id : new String[]{"avatarbending:rock_gloves", "avatarbending:slab_shackles_slab_shackles"}) {
                Abilities.REGISTRY.get(id).ifPresent(a -> actor.state().learn(a.family(), Element.EARTH, MasteryTier.ADEPT));
            }
            actor.state().chi().setAbsolute(actor.state().chi().getMax());
        } else {
            // Only the healer's own goal acts; it fires once the ally is below 60% health.
            actor.goalSelector.removeAllGoals(g -> !(g instanceof com.avatarbending.npc.NpcHealAllyGoal));
            other.setHealth(other.getMaxHealth());
        }
        level.addFreshEntity(actor);
        level.addFreshEntity(other);
        // The recording player stands invisible 1.2 blocks behind the actor on its line (the camera follows the
        // player, so camera() is written for that spot), and cannot cast.
        player.teleportTo(level, at.x() + Math.sin(yaw) * BEHIND, at.y(), at.z() - Math.cos(yaw) * BEHIND, at.yaw(), at.pitch());
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20 * 60, 0, false, false));
        BenderData.of(player).ifPresent(d -> d.state().restoreLearned(Set.of()));
        BenderCapability.sync(player);
        ACTS.add(new Act(player, actor, other, scene, level.getGameTime() + FIRST_CAST, 0));
    }

    private static void place(NpcBenderEntity n, double x, double y, double z, float yaw) {
        n.moveTo(x, y, z, yaw, 0f);
        n.setYHeadRot(yaw);
        n.setYBodyRot(yaw);
    }

    private static void aimAt(NpcBenderEntity npc, LivingEntity target) {
        Vec3 aim = target.position().add(0, target.getBbHeight() * 0.6, 0).subtract(npc.getEyePosition());
        double horiz = Math.sqrt(aim.x * aim.x + aim.z * aim.z);
        npc.setYRot((float) Math.toDegrees(Math.atan2(-aim.x, aim.z)));
        npc.setYHeadRot(npc.getYRot());
        npc.yBodyRot = npc.getYRot();
        npc.setXRot((float) -Math.toDegrees(Math.atan2(aim.y, horiz)));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTS.isEmpty()) return;
        List<Act> next = new ArrayList<>();
        ACTS.removeIf(a -> {
            long now = a.player().level().getGameTime();
            if (now < a.due()) return false;
            if (!a.actor().isAlive() || !a.other().isAlive()) return true;
            if (a.scene().equals("npc_heal")) {
                a.other().setHealth(a.other().getMaxHealth() * 0.15f);
                AvatarBending.LOGGER.info("[showcase] scene npc_heal: ally hurt to {} hp", a.other().getHealth());
                return true;
            }
            aimAt(a.actor(), a.other());
            String id = a.step() == 0 ? "avatarbending:rock_gloves" : "avatarbending:slab_shackles_slab_shackles";
            var result = NpcCaster.cast(a.actor(), id, 0.5f);
            AvatarBending.LOGGER.info("[showcase] scene npc_dai_li: {} -> {} at tick {}", id, result.fired() ? "fired" : result.refusal(), now);
            if (a.step() == 0) next.add(new Act(a.player(), a.actor(), a.other(), a.scene(), now + (SECOND_CAST - FIRST_CAST), 1));
            return true;
        });
        ACTS.addAll(next);
    }
}
