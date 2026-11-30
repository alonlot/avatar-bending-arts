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

    public Vec3 eye() { return player().getEyePosition(); }
    public Vec3 look() { return player().getLookAngle(); }

    /** The look direction flattened; the body yaw when looking straight up or down. */
    public Vec3 horizontalLook() {
        Vec3 l = look();
        Vec3 h = new Vec3(l.x, 0, l.z);
        return h.lengthSqr() < 1e-6 ? Vec3.directionFromRotation(0f, player().getYRot()) : h.normalize();
    }

    /** The striking hand: half a block ahead of the eye, a little below it. */
    public Vec3 hand() { return eye().add(look().scale(0.5)).add(0, -0.35, 0); }

    /** The kicking foot: half a block ahead at knee height. */
    public Vec3 foot() { return player().position().add(horizontalLook().scale(0.6)).add(0, 0.5, 0); }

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
    public void castPuff(Vec3 at, Vec3 dir) { ctx.vfx().play(AirVfx.puff(at, dir, charge())); }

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
