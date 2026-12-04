package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.entity.fire.FlameShieldConstruct;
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
 * Staging for the Flame Shield's blocked-fireball take ({@link ShowcaseRoster#PROFILE_FIREBALL_INCOMING}): a Fire
 * Nation master stands a few blocks ahead of the caster and, a few ticks after the caster's shield disc is up,
 * hurls a REAL fireball ({@link FireProjectileConstruct}, owned by a staged fake player so it is another
 * bender's) at the shield. The shield absorbs it through its real intercept path, so the take shows the attack
 * splitting round the caster's shoulders. The parry take looses it while the shield is still new, so the shield
 * catches it, swings it round the body and punches it back at the dummies.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class FireballStage {
    /** Lateral (caster's left) and forward distance of the hurler from the caster, blocks. */
    private static final double SIDE = 0.6, FORWARD = 4.2;
    /** Ticks after the shield is up that the fireball is loosed. */
    private static final int LOOSE_AFTER = 26;
    /** The parry take looses it while the shield is still inside its parry window (FireRedirectMath). */
    private static final int LOOSE_AFTER_PARRY = 3;
    /** Flight speed of the staged fireball, blocks per tick (slow enough to follow). */
    private static final double SPEED = 0.55;
    private static final int GIVE_UP_TICKS = 600;

    private static final class Pending {
        final ServerPlayer caster;
        final Vec3 from;
        long activeSince = -1;
        final long giveUpAt;
        final int looseAfter;

        Pending(ServerPlayer caster, Vec3 from, long now, int looseAfter) {
            this.caster = caster;
            this.from = from;
            this.looseAfter = looseAfter;
            this.giveUpAt = now + GIVE_UP_TICKS;
        }
    }

    private static final List<Pending> PENDING = new ArrayList<>();

    private FireballStage() {}

    static void stage(ServerPlayer caster, ServerLevel level, ShowcaseStage.Placement at, boolean parry) {
        PENDING.clear();
        double yaw = Math.toRadians(at.yaw());
        Vec3 left = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 pos = new Vec3(at.x(), at.y(), at.z()).add(left.scale(SIDE)).add(fwd.scale(FORWARD));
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
        PENDING.add(new Pending(caster, pos.add(0, 1.4, 0), level.getGameTime(), parry ? LOOSE_AFTER_PARRY : LOOSE_AFTER));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PENDING.isEmpty()) return;
        PENDING.removeIf(p -> {
            ServerLevel level = p.caster.serverLevel();
            long now = level.getGameTime();
            if (p.activeSince < 0) {
                if (now > p.giveUpAt) return true;
                boolean up = !level.getEntitiesOfClass(FlameShieldConstruct.class,
                        p.caster.getBoundingBox().inflate(4),
                        s -> s.isAlive() && p.caster.getUUID().equals(s.ownerId())).isEmpty();
                if (up) p.activeSince = now;
                return false;
            }
            if (now - p.activeSince < p.looseAfter) return false;
            hurl(level, p);
            return true;
        });
    }

    private static void hurl(ServerLevel level, Pending p) {
        var fake = FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(
                UUID.nameUUIDFromBytes("showcase-fireballer".getBytes()), "fireballer"));
        Vec3 target = p.caster.getEyePosition().add(p.caster.getLookAngle().scale(1.4)); // the shield's centre
        Vec3 dir = target.subtract(p.from).normalize();
        Vec3 muzzle = p.from.add(dir.scale(0.6));
        fake.moveTo(muzzle.x, muzzle.y - fake.getEyeHeight(), muzzle.z, 0f, 0f);
        double range = p.from.distanceTo(target) + 4.0;
        var params = new FireProjectileConstruct.Params(dir, SPEED, range, 0.4f, 2f, 0, 0, 1, VfxRamp.FIRE, 1f);
        FireProjectileConstruct.launch(fake, new ResourceLocation(AvatarBending.MODID, "fire_fists"), params,
                ProjectileMath.lifeTicksFor(range, SPEED, 10));
    }
}
