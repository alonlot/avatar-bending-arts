package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.ConeMath;
import com.avatarbending.core.water.PhaseChangeRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.core.water.WaterBulletRules;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import com.avatarbending.entity.water.WaterWardConstruct;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * #13 Phase Change (Master, taught only by the full-moon rite). Canon: <i>phase change</i>;
 * <i>water pinwheel</i>; <i>partial ice whip</i>; <i>ice tunneling</i>. The wiki names the ability
 * to swiftly change from one state of water to another as the mark of a master.
 * <ul>
 *   <li>L: instantly re-phase every construct you own (liquid, ice, vapor, liquid), no re-cast. A mass
 *       you are holding is then pushed out along your look as a projectile of its new phase.</li>
 *   <li>R: counter-phase. The nearest enemy water construct in front of you (10 blocks, 35 degrees)
 *       is seized the moment you cast: it is yours and is carried once round you (Tai Chi's circular
 *       receive, {@link WaterProjectileConstruct#hold}). On the strike beat the palm changes its state
 *       and pushes it back out along your look: a projectile is redirected, a held mass is spent into a
 *       projectile of its new phase (ice slug or water bullet) fired along your look. Other constructs
 *       (wards, clouds, anything that cannot move) are only re-phased, never thrown. The mass is not
 *       carried round the bender first (it just hovers at the new owner's hand until the strike). When the Spirit Oasis rite is armed for you, the
 *       counter completes it through {@link WaterPlanHooks#rite()}.</li>
 *   <li>shift: ice tunneling, the ice ahead is boiled away into a two-high open passage (6 deep); while a
 *       shield or rings are raised, the water pinwheel instead.</li>
 * </ul>
 * Every state change lands on the animation's strike beat ({@link WaterStrikes}); only the counter's
 * seizing is immediate, because an incoming construct will not wait. The unlearned counter (ruling
 * R-D2) is reachable only through a direct {@code tryCast}, never from a real client.
 *
 * <p>Animation reference (spec): Pakku's counter in three beats, WS-2 Ward-off, WS-4 Squatting Whip,
 * WS-5 slide. Clips in {@link WaterAnimations}; the look in {@link PhaseChangeVfx}.
 */
public final class PhaseChange extends WaterAbility {
    public static final Spec REPHASE = new Spec("phase_change", AbilityVariant.PRIMARY, 8f, 20, WaterPhase.ICE);
    public static final Spec COUNTER = new Spec("phase_change_counter", AbilityVariant.MODIFIER, 10f, 40, WaterPhase.ICE);
    public static final Spec TUNNEL = new Spec("phase_change_tunnel", AbilityVariant.SHIFT, 10f, 40, WaterPhase.LIQUID);
    static final String FAMILY = "phase_change";
    public static final double COUNTER_RANGE = 10;
    public static final double COUNTER_HALF_ANGLE = 35;
    public static final int TUNNEL_DEPTH = 6;
    /** The most constructs one L draws an effect for (every one still changes). */
    static final int MAX_EFFECTS = 16;

    public PhaseChange(Spec spec) { super(spec); }

    /** The family's three registered instances (L, R, shift), root first. */
    public static List<WaterAbility> variants() {
        return List.of(new PhaseChange(REPHASE), new PhaseChange(COUNTER), new PhaseChange(TUNNEL));
    }

    /** Presses, not holds. */
    @Override
    public boolean usesCharge() { return false; }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "windup", 0.7f);
        // Phase Change re-phases water the bender already holds; it only draws from a source when it holds none.
        if (WaterConstructs.ownedBy(player, WaterConstruct.class).isEmpty()) WaterSourceDraw.playFor(this, player);
        switch (variant()) {
            case PRIMARY -> WaterStrikes.onStrike(player, id(), () -> rephaseAll(ctx, power), refundOnDrop(ctx));
            case MODIFIER -> {
                WaterConstruct seized = counter(player, power);
                WaterStrikes.onStrike(player, id(), () -> finishCounter(ctx, power, seized), refundOnDrop(ctx));
            }
            case SHIFT -> WaterStrikes.onStrike(player, id(), () -> tunnelOrPinwheel(ctx, power), refundOnDrop(ctx));
        }
    }

    // ------------------------------------------------------------------ L: re-phase

    /**
     * The strike beat: every construct the bender owns changes phase in place, except a mass held at
     * the hand, which changes phase and is then spent into a projectile of its new phase pushed out
     * along the look (ice an ice slug, liquid a water bullet), as the counter sends a seized mass back.
     * A mass that turns to vapor has no projectile form and stays a vapor mass.
     */
    private static void rephaseAll(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        int shown = 0;
        for (WaterConstruct c : WaterConstructs.ownedBy(player, WaterConstruct.class)) {
            WaterPhase from = c.phase();
            WaterPhase to = from.next();
            Vec3 at = c.position().add(0, c.size() * 0.5, 0);
            float size = c.size();
            c.setPhaseNow(to); // instant (D1): no set time; a vapor projectile fizzles out in its own hook
            if (shown++ < MAX_EFFECTS) ctx.vfx().play(PhaseChangeVfx.transition(at, from, to, size));
            if (c instanceof WaterMassConstruct mass && c.isAlive() && to != WaterPhase.VAPOR) launchMass(ctx, power, mass);
        }
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "release", 0.8f);
    }

    // ------------------------------------------------------------------ R: counter-phase

    /**
     * Seizes the nearest water construct in front of the bender that someone ELSE owns: it changes
     * owner now and, when it is a projectile, is held and carried round the bender. Its state change
     * and the send-back come on the strike beat ({@link #finishCounter}). Returns the seized
     * construct, or null.
     */
    @Nullable
    public static WaterConstruct counter(ServerPlayer player, WaterCast.Power power) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        WaterConstruct seized = level.getEntitiesOfClass(WaterConstruct.class,
                        new AABB(eye, eye).inflate(COUNTER_RANGE),
                        c -> c.isAlive() && !c.isOwnedBy(player)
                                && !(c instanceof WaterProjectileConstruct p && p.isHeld())
                                && ConeMath.inCone(eye.x, eye.y, eye.z, look.x, look.y, look.z,
                                c.getX(), c.getY(), c.getZ(), COUNTER_RANGE, COUNTER_HALF_ANGLE))
                .stream().min(Comparator.comparingDouble(c -> c.distanceToSqr(eye))).orElse(null);
        if (seized == null) return null;
        Vec3 from = seized.position().add(0, seized.size() * 0.5, 0);
        seized.transferTo(player);
        WaterPhase phase = seized.phase();
        if (seized instanceof WaterProjectileConstruct projectile && projectile.kind() != null) {
            projectile.hold();
            WaterVfx.emitterFor(seized, player).play(PhaseChangeVfx.seize(from, player.position(), phase));
        }
        WaterSoundCues.playFamily(level, seized.position(), FAMILY, "windup", 1f);
        return seized;
    }

    /** The strike beat: the palm changes the seized construct's state (if learned) and pushes it back. */
    private static void finishCounter(AbilityContext ctx, WaterCast.Power power, @Nullable WaterConstruct seized) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        if (seized != null && seized.isAlive() && seized.isOwnedBy(player)) {
            WaterPhase from = seized.phase();
            if (PhaseChangeRules.canCounterPhase(power.phaseChangeLearned())) {
                seized.setPhaseNow(from == WaterPhase.LIQUID ? WaterPhase.ICE : WaterPhase.LIQUID);
            }
            Vec3 at = seized.position().add(0, seized.size() * 0.5, 0);
            ctx.vfx().play(PhaseChangeVfx.transition(at, from, seized.phase(), seized.size()));
            if (seized.isAlive() && seized instanceof WaterProjectileConstruct projectile) {
                Vec3 look = player.getLookAngle();
                projectile.redirect(look);
                ctx.vfx().play(PhaseChangeVfx.sendBack(at, look, projectile.phase()));
            } else if (seized.isAlive() && seized instanceof WaterMassConstruct mass) {
                launchMass(ctx, power, mass);
            }
            WaterSoundCues.playFamily(level, seized.position(), FAMILY, "release", 1.1f);
        }
        WaterPlanHooks.Rite rite = WaterPlanHooks.rite();
        if (rite.isRiteArmed(level, player)) rite.completeCounter(level, player);
    }

    /**
     * A seized held mass is spent into a projectile of its (new) phase, fired from the counter-caster's
     * hands along their look: ice becomes an ice slug, liquid a water bullet, at the mass's size.
     */
    private static void launchMass(AbilityContext ctx, WaterCast.Power power, WaterMassConstruct mass) {
        ServerPlayer player = ctx.player();
        WaterPhase phase = mass.phase() == WaterPhase.ICE ? WaterPhase.ICE : WaterPhase.LIQUID;
        WaterProjectileConstruct.Kind kind = phase == WaterPhase.ICE
                ? WaterProjectileConstruct.Kind.ICE_SLUG : WaterProjectileConstruct.Kind.BULLET;
        float size = Math.min(mass.size(), 1.2f);
        Vec3 at = mass.position().add(0, mass.size() * 0.5, 0);
        mass.discard();
        Vec3 look = player.getLookAngle();
        WaterProjectileConstruct p = WaterConstruct.spawnFor(player.serverLevel(), WaterEntities.WATER_PROJECTILE.get(),
                player, ctx.abilityId(), WaterProjectileConstruct.muzzle(player, look),
                WaterProjectileConstruct.LIFE_TICKS, phase, size);
        p.launch(kind, look, power.damage(kind.baseDamage()) * WaterBulletRules.massFactor(size));
        ctx.vfx().play(PhaseChangeVfx.sendBack(at, look, phase));
    }

    // ------------------------------------------------------------------ shift: tunnel / pinwheel

    private static void tunnelOrPinwheel(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        List<WaterWardConstruct> wards = WaterConstructs.ownedBy(player, WaterWardConstruct.class);
        if (!wards.isEmpty()) {
            for (WaterWardConstruct w : wards) {
                w.spin();
                ctx.vfx().play(PhaseChangeVfx.pinwheel(w.position(), w.radius(), w.phase()));
            }
            WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.WHIP, 1f);
            return;
        }
        tunnel(ctx, level, player, power);
    }

    private static void tunnel(AbilityContext ctx, ServerLevel level, ServerPlayer player, WaterCast.Power power) {
        BlockHitResult hit = Targeting.lookBlock(player, 8);
        if (hit.getType() != HitResult.Type.BLOCK || !level.getBlockState(hit.getBlockPos()).is(BlockTags.ICE)) return;
        Direction inward = hit.getDirection().getOpposite();
        // Look down the bore first: the steam jet streams along its whole length while the melt advances.
        int reach = 0;
        while (reach < TUNNEL_DEPTH && isIce(level, hit.getBlockPos().relative(inward, reach))) reach++;
        if (reach == 0) return;
        Vec3 from = Vec3.atCenterOf(hit.getBlockPos());
        Vec3 to = from.add(Vec3.atLowerCornerOf(inward.getNormal()).scale(reach - 1));
        ctx.vfx().play(PhaseChangeVfx.tunnel(from, to));
        ctx.vfx().play(PhaseChangeVfx.mouthPuff(hit.getLocation(), Vec3.atLowerCornerOf(hit.getDirection().getNormal())));
        WaterSoundCues.play(level, hit.getLocation(), WaterSoundCues.Cue.IMPACT, 1f);
        WaterSoundCues.play(level, hit.getLocation(), WaterSoundCues.Cue.STEAM, 0.6f);
        tunnelStep(ctx, level, player, power, hit.getBlockPos(), hit.getDirection(), 0, TUNNEL_STEP_TICKS);
    }

    private static boolean isIce(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).is(BlockTags.ICE) || level.getBlockState(p.below()).is(BlockTags.ICE);
    }

    /** Ticks between one block-deep step of the bore and the next (the melt advances from the mouth inward). */
    public static final int TUNNEL_STEP_TICKS = 2;

    /** Vaporises the passage at depth {@code d} (the hit block and the one below) and schedules the next depth. */
    private static void tunnelStep(AbilityContext ctx, ServerLevel level, ServerPlayer player, WaterCast.Power power,
                                   BlockPos mouth, Direction face, int d, int gap) {
        if (d >= TUNNEL_DEPTH || player.isRemoved() || player.serverLevel() != level) return;
        Direction inward = face.getOpposite();
        BlockEditBudget budget = WaterWorldEdit.budget(2);
        BlockPos p = mouth.relative(inward, d);
        boolean any = false;
        for (BlockPos q : new BlockPos[]{p, p.below()}) {
            if (level.getBlockState(q).is(BlockTags.ICE)) {
                any |= WaterWorldEdit.vaporiseIce(level, player, q, budget);
            }
        }
        if (!any) return;
        ctx.vfx().play(PhaseChangeVfx.meltFront(Vec3.atCenterOf(p), Vec3.atLowerCornerOf(face.getNormal())));
        // The mouth keeps venting while the bore is young, so the opening reads as a steaming hole.
        if (d % 2 == 1 && d <= 5) {
            Vec3 normal = Vec3.atLowerCornerOf(face.getNormal());
            ctx.vfx().play(PhaseChangeVfx.mouthPuff(Vec3.atCenterOf(mouth).add(normal.scale(0.5)), normal));
        }
        StrikeTimer.schedule(level, gap, () -> tunnelStep(ctx, level, player, power, mouth, face, d + 1, gap));
    }
}
