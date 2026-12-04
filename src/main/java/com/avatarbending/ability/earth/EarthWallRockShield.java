package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.combat.HitReaction;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Earth Wall's R modifier - canon <i>rock shield</i>: a slab torn out of the ground (or out of the
 * wall you aim at) is lifted and caught in front of the bender, where it hovers, tracks the look
 * direction and stops projectiles ({@link EarthBlockConstruct.Mode#SHIELD}). Casting Rock Shield
 * again while the slab is up hurls it for retaliation; a shield that is never thrown falls and
 * becomes a block again when it expires.
 *
 * <p>Animation (Hung Gar): the lift is a low scoop into a bow stance ending with one palm up and
 * forward holding the slab, the other cocked at the hip to throw ({@link #SHIELD_CLIP}); the hurl
 * drives the cocked palm through ({@link #HURL_CLIP}, the binding's modifier slot, sent a tick after
 * the cast so it replaces the release clip the caster's fallback starts).
 */
public class EarthWallRockShield extends EarthAbility {
    public static final String SHIELD_CLIP = "avatarbending:earth_wall_rock_shield";
    public static final String HURL_CLIP = "avatarbending:earth_wall_rock_shield_hurl";
    /** Ticks the slab is lifted before it is caught in front of the bender: the clip's catch beat. */
    public static final int LIFT_TICKS = 9;
    /** Knee raise and stomp before the slab moves (the slab sits in its hole), then it is out of the ground in 2 ticks (the catch beat stays at LIFT_TICKS). */
    public static final int STOMP_TICKS = 7;
    public static final int OUT_TICKS = LIFT_TICKS - STOMP_TICKS;
    public static final float STRIKE_SECONDS = LIFT_TICKS / 20f;

    static final double SOURCE_REACH = 5.0;
    /**
     * The torn-up slab climbs this far: its 1.9-block plate is drawn centred on the 0.98 box, so a 1.5 lift
     * leaves its foot just above the floor and its top about head height, stood beside the shoulder.
     */
    static final double LIFT_HEIGHT = 1.5;
    static final double SEARCH = 6.0;
    static final float HURL_DAMAGE = 6f;
    static final double HURL_SPEED = 1.6;
    static final int HURL_LIFE = 100;
    static final int SHIELD_LIFE = 400;
    /** The slab is a thin upright plate (show: about 1.8 m tall, 1.0 m wide, 0.3 m thick): blocks wide, tall, thick. */
    static final float SLAB_WIDTH = 1.1f, SLAB_HEIGHT = 1.9f, SLAB_THICKNESS = 0.35f;

    public EarthWallRockShield() {
        super("earth_wall_rock_shield", "earth_wall", AbilityVariant.MODIFIER, MasteryTier.NOVICE, 8f, 10);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        EarthBlockConstruct held = heldShield(player);
        if (held != null) {
            hurl(player, level, held, release);
            return;
        }
        lift(player, level, id(), EarthCastContext.range(player, SOURCE_REACH));
    }

    /** The bender's own shield that is up (or still being lifted), or null. */
    @Nullable
    public static EarthBlockConstruct heldShield(ServerPlayer player) {
        String id = EarthAbility.NS + "earth_wall_rock_shield";
        return player.serverLevel().getEntitiesOfClass(EarthBlockConstruct.class,
                        player.getBoundingBox().inflate(SEARCH),
                        c -> c.ownedBy(player) && id.equals(c.earthAbilityId())
                                && (c.mode() == EarthBlockConstruct.Mode.SHIELD || c.mode() == EarthBlockConstruct.Mode.RISE))
                .stream().findFirst().orElse(null);
    }

    private void hurl(ServerPlayer player, ServerLevel level, EarthBlockConstruct held, float release) {
        Vec3 centre = held.position().add(0, held.getBbHeight() / 2.0, 0);
        held.reaction(HitReaction.SKID).hurl(player.getLookAngle().scale(HURL_SPEED), EarthRules.scaled(HURL_DAMAGE, release),
                0, HURL_LIFE);
        EarthWallVfx.hurl(level, centre, held.carried());
        EarthSoundCues.play(level, centre, familyPath(), "release", 1.0f, 1.15f);
        String id = id();
        EarthScheduler.schedule(level, 1, () -> AnimationSync.broadcastPhase(player, id, AnimationPhase.MODIFIER));
    }

    /**
     * Tears a slab out of the ground ahead (or the aimed wall), lifts it and catches it as a shield
     * on the beat. Public so the recorder's staging can raise a shield the same way.
     *
     * @return the slab, or null when there is nothing bendable in reach
     */
    @Nullable
    public static EarthBlockConstruct lift(ServerPlayer player, ServerLevel level, String abilityId, double reach) {
        EarthBlockConstruct slab;
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, abilityId, 1)) {
            EarthTargets.Source src = EarthTargets.bendableSourceHit(player, s, reach);
            if (src == null) {
                EarthWallVfx.fizzle(level, player.position(), EarthWall.groundState(player));
                EarthSoundCues.play(level, player.position(), "earth_wall", "windup", 0.4f, 0.6f);
                return null;
            }
            EarthEditSession.Take take = s.take(src.pos(), src.face());
            if (!take.construct()) {
                EarthWallVfx.fizzle(level, player.position(), EarthWall.groundState(player));
                return null;
            }
            final BlockPos srcPos = src.pos();
            final Direction srcFace = src.face();
            final BlockState srcState = take.state();
            slab = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                    Vec3.atBottomCenterOf(src.pos()), take.state(), abilityId, SHIELD_LIFE);
            slab.drawScale(SLAB_WIDTH, SLAB_HEIGHT, SLAB_THICKNESS).facing(player.getYRot())
                    .rise(OUT_TICKS, 0.0, src.face(), LIFT_HEIGHT).delayRise(STOMP_TICKS);
            if (take.phantom()) slab.phantom();
            final EarthBlockConstruct tearing = slab;
            // the stomp: the ground tears and the slab is out of it in 3 ticks
            EarthScheduler.schedule(level, STOMP_TICKS, () -> {
                if (tearing.isRemoved()) return;
                EarthWallVfx.shieldTearOut(level, srcPos, srcFace, srcState);
                EarthSoundCues.play(level, Vec3.atCenterOf(srcPos), "earth_wall", "windup", 0.9f, 1.05f);
            });
        }
        // Caught one tick before the lift would end (a rise with no launch speed drops the rock).
        EarthScheduler.schedule(level, LIFT_TICKS - 1, () -> {
            if (slab.isRemoved() || slab.mode() == EarthBlockConstruct.Mode.FLY) return;
            slab.shield();
            EarthWallVfx.shieldCaught(level, slab.position().add(0, slab.getBbHeight() / 2.0, 0), slab.carried());
            EarthSoundCues.play(level, slab.position(), "earth_wall", "impact", 0.6f, 1.2f);
        });
        return slab;
    }
}
