package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.fire.LightningCurve;
import com.avatarbending.core.fire.LightningRedirectHandler;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.entity.fire.LightningBoltConstruct;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.npc.NpcRank;
import com.avatarbending.npc.NpcRole;
import com.avatarbending.primitive.ProjectileMath;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.NpcEntities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Staging for the lightning redirection take ({@link ShowcaseRoster#PROFILE_LIGHTNING_INCOMING}): a
 * Fire Nation master stands to the caster's left, a little ahead (about 80 degrees off the look, so the incoming bolt and the one sent out along the look make a clear angle from the 3/4 front camera) and, a few ticks after the caster's stance goes
 * up, hurls a REAL lightning bolt ({@link LightningBoltConstruct}, owned by a staged fake player so it
 * is another bender's) at the caster. The bolt flies slowly enough to be followed (the recorder is
 * for looking, not for a duel), hits the caster inside the stance and so goes through the real
 * {@link LightningRedirectHandler} path: no damage, the body arc, and a new bolt out along the look
 * into the dummies.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class LightningStage {
    /** Lateral (caster's left; negative = right, the catch arm side) and forward distance of the hurler from the caster, blocks. */
    private static final double SIDE = -7.0, FORWARD = 0.8;
    /** The grab take: the hurler stands this close (inside WristGrabMath.REACH), a little to the caster's right, facing them. */
    private static final double GRAB_SIDE = -0.5, GRAB_FORWARD = 2.2;
    /** Ticks after the stance goes up that the bolt is loosed (the arms are up by then). */
    private static final int LOOSE_AFTER = 8;
    /** Flight speed of the staged bolt, blocks per tick (a real cast is 4). */
    private static final double SPEED = 0.8;
    private static final int GIVE_UP_TICKS = 600;

    private static final class Pending {
        final ServerPlayer caster;
        final Vec3 from;
        long activeSince = -1;
        final long giveUpAt;

        Pending(ServerPlayer caster, Vec3 from, long now) {
            this.caster = caster;
            this.from = from;
            this.giveUpAt = now + GIVE_UP_TICKS;
        }
    }

    private static final List<Pending> PENDING = new ArrayList<>();

    private LightningStage() {}

    static void stage(ServerPlayer caster, ServerLevel level, ShowcaseStage.Placement at) {
        stage(caster, level, at, SIDE, FORWARD);
    }

    /** The wrist-grab take: the same hurler two blocks away, so the stance grabs the wrist and the bolt goes up. */
    static void stageGrab(ServerPlayer caster, ServerLevel level, ShowcaseStage.Placement at) {
        stage(caster, level, at, GRAB_SIDE, GRAB_FORWARD);
    }

    private static void stage(ServerPlayer caster, ServerLevel level, ShowcaseStage.Placement at, double side, double forward) {
        PENDING.clear();
        double yaw = Math.toRadians(at.yaw());
        Vec3 left = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 pos = new Vec3(at.x(), at.y(), at.z()).add(left.scale(side)).add(fwd.scale(forward));
        NpcBenderEntity hurler = NpcEntities.FIRE_NATION_BENDER.get().create(level);
        if (hurler != null) {
            float face = (float) Math.toDegrees(Math.atan2(-(at.x() - pos.x), at.z() - pos.z));
            hurler.moveTo(pos.x, pos.y, pos.z, face, 0f);
            hurler.setYHeadRot(face);
            hurler.setYBodyRot(face);
            hurler.configure(NpcRank.NAMED_MASTER, NpcRole.WARRIOR);
            hurler.setPersistenceRequired();
            hurler.goalSelector.removeAllGoals(g -> true);
            hurler.targetSelector.removeAllGoals(g -> true);
            level.addFreshEntity(hurler);
        }
        PENDING.add(new Pending(caster, pos.add(0, 1.6, 0), level.getGameTime()));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PENDING.isEmpty()) return;
        PENDING.removeIf(p -> {
            ServerLevel level = p.caster.serverLevel();
            long now = level.getGameTime();
            if (p.activeSince < 0) {
                if (now > p.giveUpAt) return true;
                if (LightningRedirectHandler.isActive(p.caster)) p.activeSince = now;
                return false;
            }
            if (now - p.activeSince < LOOSE_AFTER) return false;
            hurl(level, p);
            return true;
        });
    }

    private static void hurl(ServerLevel level, Pending p) {
        var fake = FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(
                UUID.nameUUIDFromBytes("showcase-hurler".getBytes()), "hurler"));
        Vec3 target = p.caster.position().add(0, 1.2, 0);
        Vec3 dir = target.subtract(p.from).normalize();
        // The muzzle is 0.6 ahead of the fake's eye: start a block in front of the hurler so the bolt
        // does not begin inside its body (the bolt hits whatever it overlaps first).
        Vec3 muzzle = p.from.add(dir.scale(1.0));
        fake.moveTo(muzzle.x, muzzle.y - fake.getEyeHeight(), muzzle.z, 0f, 0f);
        double range = p.from.distanceTo(target) + 6.0;
        var params = new FireProjectileConstruct.Params(dir, SPEED, range, LightningCurve.REDIRECT_HIT_RADIUS,
                LightningCurve.REDIRECT_DAMAGE, 0, 0, 1, VfxRamp.LIGHTNING, 1f);
        LightningBoltConstruct.strike(fake, new ResourceLocation(AvatarBending.MODID, "lightning"), params,
                ProjectileMath.lifeTicksFor(range, SPEED, LightningCurve.LIFE_MARGIN_TICKS));
    }
}
