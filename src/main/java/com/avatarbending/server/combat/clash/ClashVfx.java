package com.avatarbending.server.combat.clash;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.Element;
import com.avatarbending.core.combat.CleanVfx;
import com.avatarbending.core.combat.ImpactFlash;
import com.avatarbending.core.combat.clash.ClashBody;
import com.avatarbending.core.combat.clash.ClashOutcome;
import com.avatarbending.network.Net;
import com.avatarbending.network.SPlayVfxPacket;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.server.combat.ScreenFlashes;
import com.avatarbending.sound.FireCues;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;

/**
 * The look and sound of a clash (SPEC 1.5 and 1.7), sent to every player near the meeting point through the
 * ordinary {@link VfxSpec} path. One solid shape per effect (nested starbursts in the two element colours),
 * 3-8 bold sparks, flat steam puffs; no grey smoke and no clouds of tiny particles. Lifetimes come from the
 * outcome, never longer than the SPEC allows.
 */
public final class ClashVfx {
    /** The ability id the clash effects are stamped with. */
    public static final ResourceLocation ID = new ResourceLocation(AvatarBending.MODID, "clash");
    /** Players this far from the meeting point see it. */
    public static final double AUDIENCE = 64.0;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private ClashVfx() {}

    // ------------------------------------------------------------------------------ colours

    /** The colour ramp an element's side of a clash is drawn in. */
    public static VfxRamp rampOf(ClashBody body) {
        Element e = body.element();
        if (e == Element.FIRE) return body.blueFire() ? VfxRamp.BLUE_FIRE : VfxRamp.FIRE;
        if (e == Element.WATER) return body.ice() ? VfxRamp.ICE : VfxRamp.WATER;
        if (e == Element.EARTH) return VfxRamp.EARTH_STONE;
        if (e == Element.AIR) return VfxRamp.AIR_CYAN;
        return VfxRamp.CLASH_FLASH;
    }

    // ------------------------------------------------------------------------------ specs

    /** Two nested starbursts (one per colour) with a white core and bold sparks; {@code ticks} 10-20. */
    public static VfxSpec starburst(Vec3 at, ClashBody a, ClashBody b, int ticks) {
        double avg = (a.strength() + b.strength()) / 2.0;
        float r = (float) Math.max(0.9, Math.min(1.8, 0.9 + 0.25 * avg));
        int life = Math.max(1, Math.min(20, ticks));
        VfxRamp ra = rampOf(a), rb = rampOf(b);
        int sparks = CleanVfx.sparkCount((int) Math.round(3 + avg * 2));
        VfxSpec.Builder spec = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(r).lifetime(life).ramp(ra).intensity(1.4f))
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(r * 0.62f).lifetime(life).ramp(rb).intensity(1.6f))
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(r * 0.3f).lifetime(ImpactFlash.SCREEN_MIN_TICKS + 2)
                        .ramp(VfxRamp.CLASH_FLASH).intensity(2f));
        spec.emitter(sparks(at, ra, (sparks + 1) / 2, 0.09f));
        spec.emitter(sparks(at, rb, sparks / 2 > 0 ? sparks / 2 : 1, 0.07f));
        return spec.build();
    }

    /** The mid-struggle effect: a small two-colour burst at the meeting point (sent every few ticks). */
    public static VfxSpec struggle(Vec3 at, ClashBody a, ClashBody b) {
        VfxRamp ra = rampOf(a), rb = rampOf(b);
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(0.7f).lifetime(6).ramp(ra).intensity(1.3f))
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(0.4f).lifetime(6).ramp(rb).intensity(1.5f))
                .emitter(sparks(at, ra, 2, 0.08f))
                .emitter(sparks(at, rb, 2, 0.06f))
                .build();
    }

    /** A flat white-grey puff, head size, 7 ticks, with a few orange sparks. */
    public static VfxSpec steamPuff(Vec3 at) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.point(at).radius(0.15f).sprite(VfxSprite.DUST.id()).ramp(VfxRamp.STEAM)
                        .count(2).lifetime(7).scale(1.0f).speed(0.02f).turbulence(0f).emissive(0.15f))
                .emitter(sparks(at, VfxRamp.FIRE, CleanVfx.sparkCount(3), 0.07f))
                .build();
    }

    /** A soft white steam cloud that stands 30 ticks. */
    public static VfxSpec steamCloud(Vec3 at) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.point(at).radius(0.7f).sprite(VfxSprite.DUST.id()).ramp(VfxRamp.STEAM)
                        .count(3).lifetime(30).scale(2.2f).speed(0.012f).turbulence(0f).emissive(0.15f))
                .emitter(VfxSpec.Emitter.point(at.add(0, 0.3, 0)).radius(0.5f).sprite(VfxSprite.DUST.id())
                        .ramp(VfxRamp.STEAM).count(2).lifetime(24).scale(1.6f).speed(0.015f).turbulence(0f)
                        .emissive(0.15f))
                .build();
    }

    /** 3-8 bold ember sparks where a fire breaks up. */
    public static VfxSpec embers(Vec3 at, int count) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(at, 0.4f).ramp(VfxRamp.FIRE).count(CleanVfx.sparkCount(count))
                        .lifetime(14).scale(0.55f).speed(0.06f).turbulence(0.05f).emissive(1f))
                .build();
    }

    /**
     * The shot parting round its defender: two streaks curl away to the left and right of the line of flight
     * {@code dir}, in the shot's colour, plus a small spark pair.
     */
    public static VfxSpec split(Vec3 at, Vec3 dir, ClashBody shot) {
        Vec3 d = dir.lengthSqr() > 1e-9 ? dir.normalize() : new Vec3(0, 0, 1);
        Vec3 side = d.cross(UP);
        side = side.lengthSqr() > 1e-9 ? side.normalize() : new Vec3(1, 0, 0);
        VfxRamp ramp = rampOf(shot);
        VfxSpec.Builder spec = VfxSpec.builder();
        for (int s = -1; s <= 1; s += 2) {
            Vec3 end = at.add(side.scale(1.3 * s)).add(d.scale(0.8));
            spec.ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(at, end, 0.15, 4), 0.35f, 8, ramp, 1.3f));
        }
        spec.emitter(sparks(at, ramp, 3, 0.08f));
        return spec.build();
    }

    private static VfxSpec.Emitter.Builder sparks(Vec3 at, VfxRamp ramp, int count, float speed) {
        return VfxSpec.Emitter.sphere(at, 0.25f).ramp(ramp).count(CleanVfx.sparkCount(count)).lifetime(12)
                .scale(0.7f).speed(speed).turbulence(0.03f).emissive(1f);
    }

    // ------------------------------------------------------------------------------ sending

    /** Sends {@code spec} to everyone near {@code at}. */
    public static void play(ServerLevel level, Vec3 at, VfxSpec spec) {
        Net.CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                at.x, at.y, at.z, AUDIENCE, level.dimension())), new SPlayVfxPacket(-1, ID, spec, false));
    }

    /** The screen flash of a clash for players within {@link ImpactFlash#SCREEN_RANGE} blocks. */
    public static void flash(ServerLevel level, Vec3 at, int ticks, boolean white) {
        if (ticks <= 0) return;
        ScreenFlashes.sendNear(level, at, ImpactFlash.SCREEN_RANGE, ImpactFlash.WHITE, ticks, white ? 1.0f : 0.6f);
    }

    /** The existing fire impact cue for a burst; the existing water steam cue for steam. */
    public static void sound(ServerLevel level, Vec3 at, ClashOutcome.Kind kind, float pitch) {
        if (kind == ClashOutcome.Kind.STEAM_PUFF || kind == ClashOutcome.Kind.STEAM_CLOUD
                || kind == ClashOutcome.Kind.EMBERS) {
            WaterSoundCues.play(level, at, WaterSoundCues.Cue.STEAM, 0.7f);
            return;
        }
        SoundEvent event = FireCues.resolve("avatarbending:fire.fireball_impact").orElse(null);
        if (event == null) {
            WaterSoundCues.play(level, at, WaterSoundCues.Cue.IMPACT, 0.8f);
            return;
        }
        level.playSound(null, at.x, at.y, at.z, event, SoundSource.PLAYERS, 0.8f, pitch);
    }

    /** All the effects of an outcome at the meeting point, in one call. */
    public static void playOutcome(ServerLevel level, Vec3 at, ClashOutcome o, ClashBody a, ClashBody b, Vec3 shotDir,
                                   ClashBody shot) {
        switch (o.kind()) {
            case BOTH_DESTROYED -> play(level, at, starburst(at, a, b, o.effectTicks()));
            case SWALLOW -> play(level, at, starburst(at, a, b, Math.max(10, o.effectTicks())));
            case STRUGGLE -> play(level, at, struggle(at, a, b));
            case SPLIT, BLOCK, CATCH -> play(level, at, split(at, shotDir, shot));
            case STEAM_PUFF -> play(level, at, steamPuff(at));
            case STEAM_CLOUD -> play(level, at, steamCloud(at));
            case EMBERS -> play(level, at, embers(at, 4));
            case NONE -> { }
        }
        flash(level, at, o.flashTicks(), o.whiteFlash());
        sound(level, at, o.kind(), 1.0f);
    }

    /** Package-private: the list of ramps used, for tests. */
    static List<VfxRamp> ramps(ClashBody a, ClashBody b) { return List.of(rampOf(a), rampOf(b)); }
}
