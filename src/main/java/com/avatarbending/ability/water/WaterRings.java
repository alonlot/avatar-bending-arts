package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.SuspendedRainConstruct;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import com.avatarbending.entity.water.WaterWardConstruct;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * #12 Water Rings (Adept). Canon: <i>water ring</i>; <i>rings of water</i>; <i>razor rings</i>;
 * <i>suspending rain</i>.
 * <ul>
 *   <li>L: one, two or three rings (by the hold) orbiting the body at waist, chest and overhead -
 *       defensive (they turn projectiles like the shield and open push-and-pull) and a firing
 *       platform: with rings up, a tap of L launches one ring as a water projectile
 *       ({@link WaterBullet#fire} under this ability's id) and Water Bullet spends a ring instead of
 *       drawing a source. A hold with rings up adds rings to the same ward (up to three).</li>
 *   <li>R: razor rings - the rings sharpen to ice and cut whoever is inside their reach (a launched
 *       razor ring is a spinning ice disc).</li>
 *   <li>shift: suspending rain (D7) - during rain every droplet nearby freezes in place and
 *       projectiles through the field stop dead; refused without rain (the cast gate).</li>
 * </ul>
 * Every effect lands on the animation's strike beat ({@link WaterStrikes}).
 *
 * <p>Animation reference (spec): arms sweep in horizontal circles at three heights - waist, chest,
 * overhead - the torso spiralling between them so no ring ever stops (WA-3 -> WA-6, partial).
 * Pakku's ring against Katara; Kya against Zaheer on Air Temple Island; Katara's razor rings
 * against the swamp monster; the suspended rain in front of Yon Rha. Clips in {@link WaterAnimations}.
 */
public final class WaterRings extends WaterAbility {
    public static final Spec RINGS = new Spec("water_rings", AbilityVariant.PRIMARY, 10f, 20, WaterPhase.LIQUID);
    public static final Spec RAZOR = new Spec("water_rings_razor", AbilityVariant.MODIFIER, 12f, 60, WaterPhase.ICE);
    public static final Spec SUSPEND_RAIN = new Spec("water_rings_suspend_rain", AbilityVariant.SHIFT, 16f, 200, WaterPhase.ICE);
    static final String FAMILY = "water_rings";
    public static final int RING_TICKS = 200;

    public WaterRings(Spec spec) { super(spec); }

    /** The family's three registered instances (L, R, shift), root first (ruling T8-1: not {@code family()}). */
    public static List<WaterAbility> variants() {
        return List.of(new WaterRings(RINGS), new WaterRings(RAZOR), new WaterRings(SUSPEND_RAIN));
    }

    /** Only L reads the hold (how many rings); R and shift are presses. */
    @Override
    public boolean usesCharge() { return variant() == AbilityVariant.PRIMARY; }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "windup", 0.7f);
        // R and shift freeze: the cold is audible on every press (spec 7).
        if (variant() != AbilityVariant.PRIMARY) {
            WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_FREEZE, 0.9f);
        }
        if (variant() == AbilityVariant.PRIMARY && onGrass(level, player.blockPosition())) drawFromGrass(ctx, player, level, id());
        WaterStrikes.onStrike(player, id(), () -> {
            switch (variant()) {
                case PRIMARY -> raiseOrFire(ctx, power);
                case MODIFIER -> razor(ctx, power);
                case SHIFT -> suspendRain(ctx);
            }
        });
    }

    /** True when the bender stands on grass (or in plants): the ring is drawn from it, not from a pool. */
    static boolean onGrass(ServerLevel level, net.minecraft.core.BlockPos feet) {
        var below = level.getBlockState(feet.below());
        var at = level.getBlockState(feet);
        return below.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)
                || at.is(net.minecraft.tags.BlockTags.REPLACEABLE_BY_TREES) || at.is(net.minecraft.tags.BlockTags.FLOWERS)
                || at.is(net.minecraft.world.level.block.Blocks.GRASS) || at.is(net.minecraft.world.level.block.Blocks.TALL_GRASS);
    }

    /** The streaks rise out of the grass for {@link WaterWardVfx#GRASS_DRAW_TICKS} ticks just before the ring forms. */
    private static void drawFromGrass(AbilityContext ctx, ServerPlayer player, ServerLevel level, String id) {
        int lead = Math.max(0, WaterStrikes.strikeTicks(id) - WaterWardVfx.GRASS_DRAW_TICKS);
        for (int stage = 0; stage < WaterWardVfx.GRASS_DRAW_TICKS; stage++) {
            final int st = stage;
            com.avatarbending.world.earth.EarthScheduler.schedule(level, lead + stage, () -> {
                if (!player.isRemoved()) ctx.vfx().play(WaterWardVfx.grassDraw(player.position(), st));
            });
        }
    }

    /**
     * #12 "a firing platform": with rings up, Water Bullet and a tap of Water Rings use a ring as
     * their water, so those casts need no source nearby.
     */
    public static boolean isFiringPlatform(ServerPlayer player, String abilityName, float charge) {
        boolean tap = RINGS.name().equals(abilityName) && charge < WaterCast.HOLD_THRESHOLD;
        if (!tap && !"water_bullet".equals(abilityName)) return false;
        WaterWardConstruct rings = ringsOf(player);
        return rings != null && rings.rings() > 0;
    }

    @Nullable
    static WaterWardConstruct ringsOf(ServerPlayer player) {
        for (WaterWardConstruct w : WaterConstructs.ownedBy(player, WaterWardConstruct.class)) {
            if (w.kind() == WaterWardConstruct.Kind.RINGS) return w;
        }
        return null;
    }

    private static void raiseOrFire(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterWardConstruct rings = ringsOf(player);
        // A tap with rings up launches one: the firing platform. A hold re-forms them.
        if (rings != null && !held(ctx)) {
            fireOne(ctx, power, rings);
            return;
        }
        int count = 1 + Math.round(2 * charge(ctx));
        if (rings != null) {
            // A hold with rings already up adds rings to the same ward (up to 3) instead of replacing it.
            rings.addRings(count, RING_TICKS);
            ctx.vfx().play(WaterWardVfx.forming(rings.position(), rings.radius(), rings.phase()));
            WaterSoundCues.playFamily(level, rings.position(), FAMILY, "release", 0.8f);
            return;
        }
        WaterWardConstruct w = spawnRings(ctx, player, level, power, count);
        ctx.vfx().play(WaterWardVfx.forming(w.position(), w.radius(), WaterPhase.LIQUID));
        WaterSoundCues.playFamily(level, w.position(), FAMILY, "release", 0.8f);
    }

    private static void fireOne(AbilityContext ctx, WaterCast.Power power, WaterWardConstruct rings) {
        ServerPlayer player = ctx.player();
        boolean razor = rings.isRazor();
        if (!rings.spendRing()) return;
        WaterProjectileConstruct.Kind kind = razor ? WaterProjectileConstruct.Kind.ICE_DISC : WaterProjectileConstruct.Kind.BLAST;
        WaterPhase phase = razor ? WaterPhase.ICE : WaterPhase.LIQUID;
        float size = razor ? 0.9f * power.scale() : 0.6f * power.scale();
        WaterProjectileConstruct shot = WaterBullet.fire(player, ctx.abilityId(), kind, phase, size, power);
        ctx.vfx().play(WaterProjectileVfx.muzzle(WaterProjectileConstruct.muzzle(player, player.getLookAngle()),
                shot.velocity(), phase, size));
    }

    private static void razor(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterWardConstruct rings = ringsOf(player);
        if (rings == null) rings = spawnRings(ctx, player, level, power, 1);
        rings.sharpen();
        rings.requestPhase(WaterPhase.ICE, power.freeze().setTicks()); // D1: Novice sets slowly
        ctx.vfx().play(WaterWardVfx.forming(rings.position(), rings.radius(), WaterPhase.ICE));
        WaterSoundCues.playFamily(level, rings.position(), FAMILY, "release", 1f);
    }

    private static void suspendRain(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        for (SuspendedRainConstruct old : WaterConstructs.ownedBy(player, SuspendedRainConstruct.class)) old.discard();
        SuspendedRainConstruct field = WaterConstruct.spawnFor(level, WaterEntities.SUSPENDED_RAIN.get(), player,
                ctx.abilityId(), player.position().add(0, 1, 0), SuspendedRainConstruct.LIFE_TICKS, WaterPhase.ICE, 1f);
        WaterSoundCues.playFamily(level, field.position(), FAMILY, "release", 1f);
    }

    private static WaterWardConstruct spawnRings(AbilityContext ctx, ServerPlayer player, ServerLevel level,
                                                 WaterCast.Power power, int count) {
        WaterWardConstruct w = WaterConstruct.spawnFor(level, WaterEntities.WATER_WARD.get(), player,
                ctx.abilityId(), player.position().add(0, 1.1, 0), RING_TICKS, WaterPhase.LIQUID, power.scale());
        w.setup(WaterWardConstruct.Kind.RINGS, 1f, count);
        return w;
    }
}
