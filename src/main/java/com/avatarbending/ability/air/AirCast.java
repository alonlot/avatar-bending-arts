package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.air.bending.AirLinks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Everything a technique body needs about its cast. Server side only. */
public final class AirCast {
    private final AbilityContext ctx;
    private final AirTuning.Entry entry;
    private final int strikeTicks;

    AirCast(AbilityContext ctx, AirTuning.Entry entry, int strikeTicks) {
        this.ctx = ctx;
        this.entry = entry;
        this.strikeTicks = strikeTicks;
    }

    public AbilityContext ctx() { return ctx; }
    public AirTuning.Entry entry() { return entry; }
    public ServerPlayer player() { return ctx.player(); }
    public ServerLevel level() { return ctx.player().serverLevel(); }
    public BenderState state() { return ctx.state(); }
    public float charge() { return ctx.charge(); }
    public String id() { return entry.id(); }
    public String family() { return entry.family(); }
    public ResourceLocation abilityId() { return ctx.abilityId(); }

    /**
     * Ticks from the cast packet to the release clip's strike keyframe (ruling R-AIR-STRIKE). The
     * client already holds the cast VFX this long; a body that spawns something the client sees
     * on its own (a construct, a knockback) delays it by this much to land on the same beat.
     */
    public int strikeTicks() { return strikeTicks; }

    /**
     * Runs {@code strike} on the server at the release clip's strike keyframe ({@link #strikeTicks},
     * ruling R-AIR-STRIKE), if the bender is still alive and in this level then. Read the look,
     * fist and foot INSIDE {@code strike}: the bender keeps aiming through the anticipation.
     */
    public void atStrike(Runnable strike) { AirStrikes.schedule(player(), strikeTicks, strike); }

    public Vec3 eye() { return player().getEyePosition(); }
    public Vec3 look() { return player().getLookAngle(); }

    /** The look direction flattened; the body yaw when looking straight up or down. */
    public Vec3 horizontalLook() {
        Vec3 l = look();
        Vec3 h = new Vec3(l.x, 0, l.z);
        return h.lengthSqr() < 1e-6 ? Vec3.directionFromRotation(0f, player().getYRot()) : h.normalize();
    }

    /**
     * The striking hand at the strike keyframe: the release clips lunge and extend the arm, so it is
     * most of a block ahead of the eye and a little below it (recorder-verified: at half a block the
     * release puff sat on the bender's head).
     */
    public Vec3 hand() { return eye().add(look().scale(0.95)).add(0, -0.32, 0); }

    /**
     * The punching (right) fist at full extension: the release clips punch with the right arm, so a
     * current leaves a little right of the eye line, not out of the bender's face.
     */
    public Vec3 fist() { return hand().add(right().scale(0.25)); }

    /** The bender's right, level with the ground (from the look; the body yaw when looking straight up/down). */
    public Vec3 right() {
        Vec3 h = horizontalLook();
        return new Vec3(-h.z, 0, h.x);
    }

    /** Where the feet meet the ground (dust kicked up on a release). */
    public Vec3 feet() { return player().position().add(0, 0.1, 0); }

    /** The kicking foot at the strike: the front snap kick ends most of a block ahead at hip height (recorder-verified). */
    public Vec3 foot() { return player().position().add(horizontalLook().scale(0.8)).add(0, 0.85, 0); }

    /** The ankle-high point ahead of the body where a ground sweep (the air kick) leaves: {@link #ANKLE_HEIGHT} above the feet. */
    public Vec3 ankle() { return player().position().add(horizontalLook().scale(0.8)).add(0, ANKLE_HEIGHT, 0); }

    /** CONSTANT: how far above the ground the kick's packet travels (blocks). */
    public static final double ANKLE_HEIGHT = 0.3;

    /** The mouth (Breath of Wind). */
    public Vec3 mouth() { return eye().add(look().scale(0.3)).add(0, -0.1, 0); }

    // Staff / fan focus (spec 3: "every ability's radius, range or damage gets a staff multiplier").
    public float range(float base) { return base * AirLinks.focus(player(), AirLinks.FocusStat.RANGE); }
    public float radius(float base) { return base * AirLinks.focus(player(), AirLinks.FocusStat.RADIUS); }
    public float damage(float base) { return base * AirLinks.focus(player(), AirLinks.FocusStat.DAMAGE); }

    /** This technique's cue for {@code phase} (its own, else its family's, else a vanilla stand-in), at the caster. */
    public void cue(AirLinks.Phase phase) { cueAt(player().position(), phase); }

    /** As {@link #cue} at a point (an impact). */
    public void cueAt(Vec3 at, AirLinks.Phase phase) { AirLinks.playCue(level(), at, id(), family(), phase); }

    /**
     * The cast-moment effect (ruling R4B-ANIM). At least one per cast, LAST in the body (after any
     * channel start, whose replaced predecessor broadcasts RECOVER first): played while the cast
     * window is open, its packet carries THIS id, which is what makes the client play this id's
     * release clip. Further cast-moment specs are de-duplicated by 1C's ReleaseDedupe.
     */
    public void castPuff(Vec3 at, Vec3 dir) { castLook(AirVfx.puff(at, dir, charge())); }

    /**
     * As {@link #castPuff} with a technique's own composed release look (an {@link AirVfx} spec);
     * the same rules: at least one cast-moment effect per cast, LAST in the body. The client holds
     * it until the strike keyframe.
     */
    public void castLook(com.avatarbending.ability.VfxSpec spec) { ctx.vfx().play(spec); }

    /** Starts this family's channel with this row's drain and this id's LOOP cue (ruling R4B-CHANNEL). */
    public void startChannel(AirChannel channel, int maxTicks) {
        AirChannels.start(player(), state(), family(), id(), channel, maxTicks, entry.drainPerTick());
    }

    /** A misfire (R-SPIRIT): a dying puff, the breath cue, a short action-bar line. */
    void misfire() {
        ctx.vfx().play(AirVfx.fizzle(hand()));
        cue(AirLinks.Phase.WINDUP);
        if (player().connection != null) {
            player().displayClientMessage(Component.translatable("message.avatarbending.air.misfire"), true);
        }
    }
}
