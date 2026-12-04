package com.avatarbending.entity.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.fire.LightningCurve;
import com.avatarbending.ability.fire.LightningVfx;
import com.avatarbending.core.fire.LightningRedirectHandler;
import com.avatarbending.core.fire.LightningRedirectLedger;
import com.avatarbending.core.sound.Beat;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.FireEntities;
import com.avatarbending.sound.FireCues;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The travelling bolt of Lightning - canon "lightning generation" (Fire spec, ability 13, Master
 * tier) - and of its redirection stance's return bolt ("lightning redirection": Iroh's path, in
 * through one arm, out the other). It is a {@link FireProjectileConstruct} (ruling R-PROJ: no
 * hand-rolled bolts), so everything that matters is inherited and already reviewed: swept
 * collision (a 4 blocks-per-tick bolt cannot tunnel through a thin target), owner immunity,
 * first-entity-or-first-block, fire damage {@code FireDamage.source(level, bolt, owner)} scaled
 * once at launch, ignition only of a hit that LANDED, block ignition only through
 * {@code FireWorldEdit} seeded from the REAL hit face, owner gone = no damage and no edit.
 *
 * <p>What this adds, all through the base class's hooks:
 * <ul>
 *   <li>its own look: {@link LightningVfx} (a white-hot core and a spark trail in flight, a jagged
 *       stroke falling out of the sky at the impact) and thunder sounds;</li>
 *   <li>a {@linkplain #generation() generation}: 0 for a bolt cast by a bender, 1 for one sent back
 *       out by a redirection stance; saved with the entity;</li>
 *   <li>the redirection hook: before damaging a player, {@link #interceptedBy} asks
 *       {@link LightningRedirectHandler} whether that player is in the redirection stance; if so
 *       the strike is turned away (no damage, no ignition - {@code damageOnce} reports a refused
 *       hit) and a new generation-1 bolt leaves the defender along their look. A generation-1 bolt
 *       is never redirected again, which bounds ping-pong between two redirecting benders to
 *       exactly one reflection.</li>
 * </ul>
 * No vanilla {@code LightningBolt} entity is ever spawned - see {@link LightningVfx} for why.
 */
public class LightningBoltConstruct extends FireProjectileConstruct {

    /** Highest generation a save may carry (a decoder-style bound). */
    public static final int MAX_SAVED_GENERATION = 8;

    /** 0 = cast by a bender; 1 = sent back out by a redirection stance. */
    private int generation;
    /** Set when a redirection stance turned this bolt away: its end is then not a ground strike. */
    private boolean turnedAway;
    /** The stance user who seized the caster's wrist: this bolt never hits (or is redirected by) them. Not saved. */
    private java.util.UUID grabber;
    /** Where the bolt left the hand (set on its first tick; not saved: a reloaded bolt just has no channel). */
    private Vec3 origin;
    /** Where the drawn channel starts: the hand; for a redirected bolt, the out-hand's fingertips. */
    private Vec3 channelStart;
    /** Where the stance's catching hand held this bolt's end (set when a stance turned it away). */
    private Vec3 catchPoint;
    /** The muzzle is at the eye; the fingers are a little lower. */
    private static final double HAND_DROP = -0.25;

    public LightningBoltConstruct(EntityType<? extends LightningBoltConstruct> type, Level level) {
        super(type, level);
    }

    /**
     * Sends a bolt out for {@code owner}: same muzzle and wall rules as {@link #launch}.
     *
     * @param params fully configured by the caller (speed, range, radius, damage already through
     *               {@code FireDamage.scale}, ignition, block cap, ramp {@code LIGHTNING})
     */
    public static LightningBoltConstruct strike(ServerPlayer owner, ResourceLocation abilityId,
                                                Params params, int lifeTicks) {
        // A bender in the redirection stance within reach grabs the caster's wrist: the bolt leaves upward.
        LightningRedirectHandler.Grab grab = LightningRedirectHandler.wristGrab(owner, params);
        LightningBoltConstruct bolt = launchAs(FireEntities.LIGHTNING_BOLT_CONSTRUCT.get(), owner, abilityId,
                grab.params(), lifeTicks);
        // The seized wrist's bolt passes the stance user by: it can neither hurt them nor be caught and returned.
        if (bolt != null) bolt.grabber = grab.grabber();
        return bolt;
    }

    /**
     * The bolt a redirection stance sends back out: leaves {@code defender} along their look,
     * stamped as generation {@code incomingGeneration + 1} so it cannot be redirected again.
     *
     * @param scaledDamage the stance's damage, already through {@code FireDamage.scale}
     */
    public static LightningBoltConstruct reflect(ServerPlayer defender, ResourceLocation abilityId,
                                                 float scaledDamage, int incomingGeneration) {
        Params params = new Params(defender.getLookAngle(), LightningCurve.SPEED, LightningCurve.REDIRECT_RANGE,
                LightningCurve.REDIRECT_HIT_RADIUS, scaledDamage, LightningCurve.REDIRECT_IGNITE_SECONDS,
                0, 1, VfxRamp.LIGHTNING, 1f);
        LightningBoltConstruct bolt = launchAs(FireEntities.LIGHTNING_BOLT_CONSTRUCT.get(), defender, abilityId,
                params, LightningCurve.lifeTicksForRange(LightningCurve.REDIRECT_RANGE));
        bolt.generation = LightningRedirectLedger.nextGeneration(incomingGeneration);
        return bolt;
    }

    /** 0 for a bolt a bender cast, 1 for one a redirection stance sent back. */
    public int generation() { return generation; }

    /**
     * Whether {@code target} is a player whose redirection stance turns this bolt away (and, as a
     * side effect, sends the return bolt). Called once per entity hit, before any damage; a
     * generation-1 bolt, a target that is not a player, or a player not in the stance all answer
     * false and the bolt hits as normal. Public so a GameTest can ask the decision directly (the
     * ping-pong bound); the production path "a cast bolt flies into a bender in the stance" runs
     * through {@link #damageOnce} and is covered by the in-level GameTest in {@code LightningGameTests}.
     */
    public boolean interceptedBy(LivingEntity target) {
        if (target instanceof ServerPlayer defender
                && LightningRedirectHandler.redirect(defender, getUUID(), generation, getDeltaMovement())) {
            catchPoint = LightningVfx.catchTip(defender.position(), defender.getYRot());
            return true;
        }
        return false;
    }

    @Override
    protected boolean isHitExempt(Entity root) {
        return false && grabber != null && grabber.equals(root.getUUID());
    }

    @Override
    protected boolean damageOnce(LivingEntity target, Entity struck, float damage, DamageSource source) {
        // A turned-away strike is a refused hit: no damage, so FireProjectileConstruct.hitEntity
        // also skips the ignition; the bolt still ends in its impact burst.
        if (interceptedBy(target)) {
            turnedAway = true;
            return false;
        }
        return super.damageOnce(target, struck, damage, source);
    }

    @Override
    protected VfxSpec flightSpec() {
        // First called on the tick the bolt leaves the hand: where the channel is anchored.
        if (origin == null) {
            origin = position();
            ServerPlayer owner = owner();
            channelStart = generation > 0 && owner != null
                    ? LightningVfx.outTip(owner.position(), owner.getYRot())
                    : origin.add(0, HAND_DROP, 0);
        }
        return LightningVfx.flight(params().power(), generation > 0 ? 0.35f : 1f);
    }

    @Override
    protected VfxSpec impactSpec(Vec3 at) {
        // A strike the stance caught ends in the body arc (LightningVfx.absorb), not in a stroke from
        // the sky and a blinding flash on top of the bender.
        if (turnedAway) {
            // The channel ends at the catching hand's fingertips and stays up while the charge runs through the body.
            Vec3 end = catchPoint != null ? catchPoint : at;
            return withChannel(LightningVfx.fizzle(end, params().power()), end);
        }
        return origin == null ? LightningVfx.impact(at, params().power())
                : withChannel(LightningVfx.impactAtEnd(at, params().power()), at);
    }

    @Override
    protected VfxSpec fizzleSpec() {
        return withChannel(LightningVfx.fizzle(position(), params().power()), position());
    }

    /** The whole channel from the hand to where the bolt ended (visual only), held on screen about 1.8 s. */
    private VfxSpec withChannel(VfxSpec spec, Vec3 end) {
        if (origin == null || params() == null) return spec;
        return spec.and(LightningVfx.channel(channelStart != null ? channelStart : origin.add(0, HAND_DROP, 0), end,
                params().power(), generation > 0 ? 0.4f : 1f));
    }

    @Override
    protected void playImpactSound(ServerLevel level, Vec3 at) {
        // The thunder roll under a dry crack; a redirected bolt has its own (lightning_redirect.impact).
        FireCues.playBeatOr(level, at, abilityId().toString(), Beat.IMPACT, "lightning.impact");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Generation", generation);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int saved = tag.getInt("Generation");
        this.generation = saved < 0 ? 0 : Math.min(saved, MAX_SAVED_GENERATION);
    }
}
