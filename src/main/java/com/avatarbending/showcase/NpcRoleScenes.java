package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterVfx;
import com.avatarbending.npc.NpcAnimations;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.world.earth.EarthLook;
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

    /** Heal scene: the healer stands this far ahead of its mark, right behind the ally (1.2 ahead). */
    static final double HEALER_BEHIND = 0.6;
    /** Ticks after staging: the ally is hurt and kneels; the hands go on its back; the gloves glow; it stands up. */
    static final int HURT_AT = 40, HANDS_AT = 70, GLOVES_FROM = 62, RECOVER_AT = 140, HEAL_END = 160;

    private record Heal(NpcBenderEntity healer, NpcBenderEntity ally, long start) {}

    private static final List<Heal> HEALS = new ArrayList<>();

    private NpcRoleScenes() {}

    /** The scene's camera (right, up, forward, look r/u/f, vfov) in the staged frame, or null if this is not one. */
    public static double[] camera(String scene) {
        // Frame of the recording player, 1.2 blocks behind the actor; the other body is ahead of the actor. Camera on the actor's right, ~4.5 blocks out.
        return switch (scene) {
            case "npc_dai_li" -> new double[]{5.0, 2.4, 1.0, 0.0, 1.2, 2.7, 58.0};
            // Side profile, 4 blocks out, centred on the kneeling ally (1.2 ahead of the healer) and the healer behind it.
            case "npc_heal" -> new double[]{4.0, 1.25, 2.1, 0.0, 0.85, 2.1, 56.0};
            default -> null;
        };
    }

    static void apply(ServerPlayer player, String scene, ShowcaseStage.Placement at) {
        ServerLevel level = player.serverLevel();
        boolean dai = scene.equals("npc_dai_li");
        level.getEntitiesOfClass(Mob.class, new AABB(at.x(), at.y(), at.z(), at.x(), at.y(), at.z()).inflate(30),
                m -> !(m instanceof NpcBenderEntity)).forEach(Mob::discard);
        double yaw = Math.toRadians(at.yaw());
        double dist = dai ? 3.4 : 1.2;
        NpcBenderEntity actor = (dai ? NpcEntities.EARTH_KINGDOM_BENDER : NpcEntities.WATER_TRIBE_BENDER).get().create(level);
        NpcBenderEntity other = (dai ? NpcEntities.FIRE_NATION_BENDER : NpcEntities.WATER_TRIBE_BENDER).get().create(level);
        if (actor == null || other == null) return;
        place(actor, at.x(), at.y(), at.z(), at.yaw());
        // Dai Li: the target faces the agent. Heal: the ally kneels facing away, the healer stands right behind it, both side-on to the camera.
        place(other, at.x() - Math.sin(yaw) * dist, at.y(), at.z() + Math.cos(yaw) * dist, dai ? at.yaw() + 180f : at.yaw());
        if (!dai) place(actor, at.x() - Math.sin(yaw) * HEALER_BEHIND, at.y(), at.z() + Math.cos(yaw) * HEALER_BEHIND, at.yaw());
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
            NpcScenes.clearProps(level, at, false);
        }
        level.addFreshEntity(actor);
        level.addFreshEntity(other);
        // The recording player stands invisible 1.2 blocks behind the actor on its line (the camera follows the
        // player, so camera() is written for that spot), and cannot cast.
        player.teleportTo(level, at.x() + Math.sin(yaw) * BEHIND, at.y(), at.z() - Math.cos(yaw) * BEHIND, at.yaw(), at.pitch());
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20 * 60, 0, false, false));
        BenderData.of(player).ifPresent(d -> d.state().restoreLearned(Set.of()));
        BenderCapability.sync(player);
        if (dai) ACTS.add(new Act(player, actor, other, scene, level.getGameTime() + FIRST_CAST, 0));
        else HEALS.add(new Heal(actor, other, level.getGameTime()));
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
        if (event.phase != TickEvent.Phase.END) return;
        tickHeals();
        if (ACTS.isEmpty()) return;
        List<Act> next = new ArrayList<>();
        ACTS.removeIf(a -> {
            long now = a.player().level().getGameTime();
            if (now < a.due()) return false;
            if (!a.actor().isAlive() || !a.other().isAlive()) return true;
            aimAt(a.actor(), a.other());
            String id = a.step() == 0 ? "avatarbending:rock_gloves" : "avatarbending:slab_shackles_slab_shackles";
            var result = NpcCaster.cast(a.actor(), id, 0.5f);
            AvatarBending.LOGGER.info("[showcase] scene npc_dai_li: {} -> {} at tick {}", id, result.fired() ? "fired" : result.refusal(), now);
            if (a.step() == 0) next.add(new Act(a.player(), a.actor(), a.other(), a.scene(), now + (SECOND_CAST - FIRST_CAST), 1));
            return true;
        });
        ACTS.addAll(next);
    }

    private static void tickHeals() {
        HEALS.removeIf(h -> {
            if (!h.healer().isAlive() || !h.ally().isAlive() || !(h.healer().level() instanceof ServerLevel level)) return true;
            long t = level.getGameTime() - h.start();
            NpcBenderEntity ally = h.ally(), healer = h.healer();
            if (t == HURT_AT) {
                ally.setHealth(ally.getMaxHealth() * 0.15f);
                NpcAnimations.send(ally, "avatarbending:energy_slump"); // the held slump: it drops to the ground, hunched
                AvatarBending.LOGGER.info("[showcase] scene npc_heal: ally hurt to {} hp, kneels", ally.getHealth());
            }
            if (t == HANDS_AT) NpcAnimations.send(healer, "avatarbending:npc_water_heal_hands");
            if (t >= GLOVES_FROM && t < RECOVER_AT) glow(level, healer, ally, (int) (t - GLOVES_FROM));
            if (t == RECOVER_AT) {
                if (ally.getHealth() < ally.getMaxHealth() * 0.6f) ally.setHealth(ally.getMaxHealth() * 0.8f);
                NpcAnimations.send(ally, "");
                NpcAnimations.send(healer, "");
                Vec3 c = ally.position().add(0, 1.0, 0);
                EarthLook.play(level, c, VfxSpec.builder()
                        .emitter(VfxSpec.Emitter.sphere(c, 0.5f).ramp(VfxRamp.HEALING).count(30).lifetime(24).scale(0.6f).speed(0.07f).emissive(1f))
                        .emitter(VfxSpec.Emitter.sphere(c, 0.4f).sprite(WaterVfx.SPRITE).ramp(VfxRamp.WATER).count(16).lifetime(16).scale(1f).speed(0.08f).emissive(0f))
                        .build());
                AvatarBending.LOGGER.info("[showcase] scene npc_heal: ally recovers to {} hp and stands", ally.getHealth());
            }
            return t >= HEAL_END;
        });
    }

    /**
     * One tick of the laying on of hands: a dense bright water glove on each palm (the player healing look: the
     * lit water droplet plus the emissive HEALING glow), a soft glow pulsing on the ally's back where the hands are,
     * and sparkles rising off it. Sent every other tick near the ally; the cast's own stream ribbon runs on top.
     */
    private static void glow(ServerLevel level, NpcBenderEntity healer, NpcBenderEntity ally, int age) {
        if (age % 2 != 0) return;
        double yaw = Math.toRadians(healer.yBodyRot);
        Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        Vec3 palmMid = healer.position().add(fwd.scale(0.62)).add(0, 0.92, 0);
        Vec3 back = ally.position().add(fwd.scale(0.1)).add(0, 0.85, 0);
        VfxSpec.Builder b = VfxSpec.builder();
        for (int i = -1; i <= 1; i += 2) {
            Vec3 hand = palmMid.add(side.scale(0.2 * i));
            b.emitter(VfxSpec.Emitter.sphere(hand, 0.14f).sprite(WaterVfx.SPRITE).ramp(VfxRamp.WATER)
                    .count(5).lifetime(8).scale(0.9f).speed(0.004f).turbulence(0.008f).emissive(0f));
            b.emitter(VfxSpec.Emitter.sphere(hand, 0.1f).ramp(VfxRamp.HEALING)
                    .count(3).lifetime(8).scale(0.6f).speed(0.004f).emissive(1f));
        }
        double pulse = 0.5 + 0.5 * Math.sin(age * 0.35);
        b.emitter(VfxSpec.Emitter.sphere(back, (float) (0.2 + 0.08 * pulse)).ramp(VfxRamp.HEALING)
                .count(1 + (int) (3 * pulse)).lifetime(12).scale(0.8f).speed(0.006f).emissive(1f));
        b.emitter(VfxSpec.Emitter.line(back.add(0, -0.3, 0), back.add(0, 1.1, 0)).ramp(VfxRamp.HEALING)
                .count(3).lifetime(18).scale(0.35f).speed(0.025f).emissive(1f));
        b.emitter(VfxSpec.Emitter.line(back.add(side.scale(-0.2)).add(0, -0.3, 0), back.add(side.scale(0.2)).add(0, 1.2, 0)).sprite(WaterVfx.SPRITE).ramp(VfxRamp.HEALING)
                .count(2).lifetime(18).scale(0.4f).speed(0.025f).emissive(0f));
        EarthLook.play(level, back, b.build());
    }
}
