package com.avatarbending.server.combat.clash;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.fire.FireBreathCurve;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.combat.clash.ClashBody;
import com.avatarbending.core.combat.clash.ClashProfiles;
import com.avatarbending.core.combat.clash.ClashShape;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.entity.fire.FireBreathConstruct;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.entity.fire.FlameShieldConstruct;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import com.avatarbending.entity.water.WaterWardConstruct;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Optional;
import java.util.UUID;

/**
 * Auto-registration of bending constructs as clash bodies, with no edit in any element file: a construct that
 * joins a server level and whose ability id has a {@link ClashProfiles} entry registers itself; it drops out
 * when it is removed. Strength scales with the construct's own charge where it exposes one (fire and air power,
 * water size); blue fire and ice are read from its ramp and phase.
 *
 * <p>Not registered, because their own code already settles every meeting with a shot: the flame shield and the
 * water ward (they swallow incoming fire and water themselves), and an air current that deflects.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class ClashSources {
    /** A charge of this value leaves the profile's strength unchanged (the scale is 0.75 + 0.75 * charge). */
    private static final double NEUTRAL_CHARGE = 1.0 / 3.0;

    private ClashSources() {}

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getLevel() instanceof ServerLevel level)) return;
        if (event.getEntity() instanceof BendingConstruct construct) attach(level, construct);
    }

    /** True if this construct class takes part (see the class comment for the exceptions). */
    static boolean eligible(BendingConstruct c) {
        if (c instanceof FlameShieldConstruct || c instanceof WaterWardConstruct) return false;
        if (c instanceof AirProjectileConstruct air) return air.params() != null && !air.params().deflects();
        return true;
    }

    /** Registers {@code construct} if it has a profile; returns whether it did. */
    public static boolean attach(ServerLevel level, BendingConstruct construct) {
        ResourceLocation id = construct.abilityId();
        if (id == null || !eligible(construct)) return false;
        Optional<ClashProfiles.Profile> profile = ClashProfiles.get(id.toString());
        if (profile.isEmpty()) return false;
        ClashProfiles.Profile p = profile.get();
        if (construct instanceof AirProjectileConstruct && p.shape() != ClashShape.SHOT) {
            // A current of any air ability flies, even under the id of a shield (its return blast).
            p = new ClashProfiles.Profile(Element.AIR, 1.0, ClashShape.SHOT, false, false, 0.7);
        }
        ClashProfiles.Profile fixed = p;
        double radius = Math.max(p.radius(), 0.5 * Math.max(construct.getBbWidth(), construct.getBbHeight()));
        ClashRegistry.Callbacks callbacks = callbacks(construct);
        UUID owner = construct.ownerId();
        if (construct instanceof FireBreathConstruct breath && p.shape() == ClashShape.STREAM) {
            ClashRegistry.register(level, owner, () -> bodyOf(level, construct, fixed),
                    () -> breathTip(breath), breath::position, radius, callbacks);
        } else {
            ClashRegistry.register(level, owner, () -> bodyOf(level, construct, fixed),
                    () -> center(construct), null, radius, callbacks);
        }
        return true;
    }

    private static Vec3 center(Entity e) { return e.getBoundingBox().getCenter(); }

    private static Vec3 breathTip(FireBreathConstruct breath) {
        double length = breath.mode() != null ? breath.mode().length() : 4.0;
        double reach = FireBreathCurve.reach(length, breath.age(), length);
        return breath.position().add(breath.axis().normalize().scale(Math.max(0.5, reach)));
    }

    /** The body of {@code c} now: the profile scaled by what the construct exposes. */
    static ClashBody bodyOf(ServerLevel level, BendingConstruct c, ClashProfiles.Profile p) {
        double charge = NEUTRAL_CHARGE;
        boolean blue = false, ice = false;
        if (c instanceof FireProjectileConstruct fire && fire.params() != null) {
            charge = fire.params().power();
            blue = fire.params().ramp() == VfxRamp.BLUE_FIRE;
        } else if (c instanceof FireBreathConstruct breath) {
            charge = breath.power();
            blue = breath.ramp() == VfxRamp.BLUE_FIRE;
        } else if (c instanceof AirProjectileConstruct air) {
            charge = air.lookPower();
        } else if (c instanceof WaterConstruct water) {
            charge = Math.max(0.0, Math.min(1.0, (water.size() - 0.5) / 1.5));
            ice = water.phase() == com.avatarbending.core.water.WaterPhase.ICE;
        }
        ClashBody base = ClashProfiles.scaled(p, charge, blue, ice);
        return base.withMaster(masterOf(level, c, base.element()));
    }

    private static boolean masterOf(ServerLevel level, BendingConstruct c, Element element) {
        if (element != Element.WATER || c.ownerId() == null || level.getServer() == null) return false;
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(c.ownerId());
        if (owner == null) return false;
        return BenderData.of(owner).resolve().map(d -> d.state().tierFor(Element.WATER) == MasteryTier.MASTER).orElse(false);
    }

    private static ClashRegistry.Callbacks callbacks(BendingConstruct c) {
        return new ClashRegistry.Callbacks() {
            @Override public void destroy() {
                if (c instanceof FireProjectileConstruct fire) fire.discardQuietly(); // the clash burst is its only effect: no fizzle smoke
                else c.discard();
            }

            @Override public void weaken(double fraction) { c.trimLife(fraction); }

            @Override public void hold(int ticks) { c.extendLife(ticks); }

            @Override public boolean live() { return !c.isRemoved() && c.isAlive(); }

            @Override public boolean catchBy(ServerPlayer newOwner) {
                if (newOwner == null || !(c instanceof WaterConstruct water)) return false;
                Vec3 back = c instanceof WaterProjectileConstruct wp ? wp.velocity().scale(-1) : null;
                water.transferTo(newOwner);
                if (c instanceof WaterProjectileConstruct wp && back != null) wp.redirect(back);
                return true;
            }
        };
    }
}
