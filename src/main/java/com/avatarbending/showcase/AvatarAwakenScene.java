package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.avatar.AvatarState;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.AvatarItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * {@code scene:avatar_awaken}: a fire master holds the Avatar relic, uses it (the light of the Avatar
 * gathers), and then the elements open one after another round them: air pale, water blue, earth
 * green-brown, fire red-orange, each a burst, a rising spiral and a ring that stays. About 3.5 s.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AvatarAwakenScene {
    public static final String NAME = "avatar_awaken";
    private static final ResourceLocation ID = new ResourceLocation(AvatarBending.MODID, "avatar_awaken");
    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** Ticks after staging: the relic is used, then one element opens every 12 ticks. */
    private static final int START_DELAY = 30, GLOW_END = 20, USE_AT = 22, FIRST_OPEN = 34, STEP = 12;
    private static final Element[] ORDER = {Element.AIR, Element.WATER, Element.EARTH, Element.FIRE};

    private record Run(ServerPlayer player, long start) {}
    private static final List<Run> RUNS = new ArrayList<>();

    private AvatarAwakenScene() {}

    /** Close front camera at about 4 blocks on the player (caster frame: right, up, forward, look r/u/f, vfov). */
    static double[] camera() { return new double[]{0.9, 1.7, 3.9, 0.0, 1.35, 0.0, 54.0}; }

    static void apply(ServerPlayer player, ShowcaseStage.Placement at) {
        var level = player.serverLevel();
        ShowcaseStage.dressTrailerMonk(player);
        BenderData.of(player).ifPresent(d -> {
            var s = d.state();
            s.forceElement(Element.FIRE);
            s.setTier(MasteryTier.MASTER);
            s.restoreLearned(Set.of());
            s.avatar().setAvatar(false);
        });
        AvatarState.broadcast(player, BenderData.of(player).orElseThrow(IllegalStateException::new).state());
        BenderCapability.sync(player);
        level.getEntitiesOfClass(Mob.class, new AABB(at.x(), at.y(), at.z(), at.x(), at.y(), at.z()).inflate(30),
                m -> !(m instanceof NpcBenderEntity)).forEach(Mob::discard);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AvatarItems.AVATAR_RELIC.get()));
        // The take's capture starts about START_DELAY ticks after staging: the relic beat (arm raised, glow) falls inside it.
        RUNS.add(new Run(player, level.getGameTime() + START_DELAY));
    }

    private static int colourIndex(Element e) { return e == Element.AIR ? 0 : e == Element.WATER ? 1 : e == Element.EARTH ? 2 : 3; }

    private static VfxRamp ramp(Element e) {
        return switch (e) { case AIR -> VfxRamp.AIR; case WATER -> VfxRamp.WATER; case EARTH -> VfxRamp.EARTH_DARK; default -> VfxRamp.WHIP_BODY; };
    }

    /** The relic held aloft: the right arm raised (the energy pose clip) and a pale light gathering at the hand. */
    private static void glow(ServerPlayer p, long t) {
        if (t == 0 && p.connection != null) com.avatarbending.network.Net.CHANNEL.send(
                net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p),
                new com.avatarbending.avatar.SEnergyPosePacket(p.getId(), true));
        if (t % 3 != 0) return;
        Vec3 look = new Vec3(p.getLookAngle().x, 0, p.getLookAngle().z).normalize();
        Vec3 right = new Vec3(-look.z, 0, look.x);
        Vec3 hand = p.position().add(look.scale(0.45)).add(right.scale(-0.3)).add(0, 1.95, 0);
        float k = 0.5f + 0.5f * t / GLOW_END;
        new ServerVfxEmitter(p, ID).play(VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, hand).radius(0.35f * k + 0.15f).lifetime(7).ramp(VfxRamp.ENERGY_BLUE).intensity(1.6f * k))
                .build());
        if (p.level() instanceof net.minecraft.server.level.ServerLevel sl)
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, hand.x, hand.y, hand.z, 2, 0.12, 0.12, 0.12, 0.02);
    }

    private static void use(ServerPlayer p) {
        if (p.connection != null) com.avatarbending.network.Net.CHANNEL.send(
                net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p),
                new com.avatarbending.avatar.SEnergyPosePacket(p.getId(), false));
        p.swing(InteractionHand.MAIN_HAND, true);
        p.getMainHandItem().shrink(1);
        BenderData.of(p).ifPresent(d -> d.state().avatar().setAvatar(true));
        AvatarState.broadcast(p, BenderData.of(p).orElseThrow(IllegalStateException::new).state());
        BenderCapability.sync(p);
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 0.8f);
        Vec3 c = p.position();
        new ServerVfxEmitter(p, ID).play(VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, c.add(0, 1.2, 0)).radius(1.8f).lifetime(10).ramp(VfxRamp.ENERGY_BLUE).intensity(2f))
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, c.add(0, 0.1, 0)).axis(UP).radius(1.2f).lifetime(14).ramp(VfxRamp.ENERGY_BLUE).intensity(1.4f))
                .build());
    }

    private static void burst(ServerPlayer p, Element e, int index) {
        Vec3 c = p.position();
        VfxRamp r = ramp(e);
        double h = 0.35 + index * 0.55;
        VfxSpec.Builder b = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, c.add(0, 1.1, 0)).radius(2.0f).lifetime(8).ramp(r).intensity(2f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, c.add(0, 0.1, 0)).axis(UP).radius(3.2f).lifetime(14).ramp(r).intensity(1.3f))
                // The opened element's ring stays, stacked up the body, to the end of the beat.
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, c.add(0, h, 0)).axis(UP).radius(1.0f).spin(index % 2 == 0 ? 0.8f : -0.8f)
                        .lifetime(60 - index * STEP).ramp(r).intensity(1.5f));
        for (int k = 0; k < 3; k++) {
            double a0 = k * Math.PI * 2 / 3 + index * 0.9;
            List<Vec3> pts = new ArrayList<>();
            for (int i = 0; i <= 14; i++) {
                double a = a0 + i * 0.4;
                double rad = 1.15 - i * 0.02;
                pts.add(c.add(Math.cos(a) * rad, 0.1 + i * 0.16, Math.sin(a) * rad));
            }
            b.ribbon(new VfxSpec.Ribbon(pts, 0.2f, 18, r, 1.4f));
        }
        b.shake(c.add(0, 1, 0), 0.25f, 12f, VfxSpec.ShakeKind.EXPLOSION);
        new ServerVfxEmitter(p, ID).play(b.build());
        if (e != Element.FIRE) BenderData.of(p).ifPresent(d -> d.state().avatar().openElement(e));
        BenderCapability.sync(p);
        p.level().playSound(null, p.blockPosition(), e == Element.FIRE ? SoundEvents.FIRECHARGE_USE : e == Element.WATER ? SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT
                : e == Element.EARTH ? SoundEvents.ROOTED_DIRT_BREAK : SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 1f, 1f);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || RUNS.isEmpty()) return;
        RUNS.removeIf(run -> {
            long t = run.player().level().getGameTime() - run.start();
            if (t >= 0 && t < GLOW_END) glow(run.player(), t);
            if (t == USE_AT) use(run.player());
            for (int i = 0; i < ORDER.length; i++) if (t == FIRST_OPEN + (long) i * STEP) burst(run.player(), ORDER[i], i);
            return t > FIRST_OPEN + ORDER.length * STEP;
        });
    }
}
