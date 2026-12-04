package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.CombustionRules;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.server.DelayedCasts;
import com.avatarbending.sound.FireCues;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Combustion Bending, the rare firebending sub-family (a Master art taught only by Master Vessa Kaitan or
 * found as a scroll). Hold = charge at the forehead (glow and rings, {@link CombustionCharge}); release after
 * at least {@link CombustionRules#MIN_CHARGE_TICKS} ticks sends a thin streak from the forehead to the look
 * target (a creature or block within {@link CombustionRules#MAX_RANGE} blocks, else the end of the range) where
 * a very large explosion goes off ({@link CombustionBlast}: damage with falloff, knockback, fire; blocks only
 * with mobGriefing on). A shorter hold only fizzles. The weakness: a hit on the caster or water on the head
 * during the charge misfires it at the head ({@link CombustionCharge#misfire}).
 *
 * <p>The modifier {@link CombustionSpark} is the quick weak shot; both share {@link #fire}. Original design
 * from the lane brief; the look follows the show's description (third-eye glow, rings, streak, yellow blast).
 * Animation clips {@code combustion_charge} (wide stance, chest out, head forward) and {@code combustion_release}
 * (head snap, recoil); the strike beat is {@link CombustionRules#STRIKE_SECONDS}.
 */
public class Combustion implements ServerAbility {
    public static final String ID = CombustionRules.FAMILY;

    public static final String CHARGE_CLIP = "avatarbending:combustion_charge";
    public static final String LOOP_CLIP = "avatarbending:combustion_charge_loop";
    public static final String RELEASE_CLIP = "avatarbending:combustion_release";

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.MASTER; }
    @Override public float chiCost() { return CombustionRules.CHI_COST; }
    @Override public int cooldownTicks() { return CombustionRules.COOLDOWN_TICKS; }
    @Override public boolean usesCharge() { return true; }

    /** The ONE call {@code FireAbilities.bootstrap} makes: the root, the spark and the clips. */
    public static void register(AbilityRegistry registry, AnimationBinding animations) {
        Combustion root = new Combustion();
        CombustionSpark spark = new CombustionSpark();
        registry.register(root);
        registry.register(spark);
        animations.register(root.id(), new AnimationClipSet(CHARGE_CLIP, LOOP_CLIP, RELEASE_CLIP, null),
                CombustionRules.STRIKE_SECONDS);
        animations.register(spark.id(), new AnimationClipSet(CHARGE_CLIP, null, RELEASE_CLIP, null),
                CombustionRules.STRIKE_SECONDS);
    }

    @Override
    public void execute(AbilityContext ctx) {
        fire(ctx, false);
    }

    /** The shared cast of the main blast and the spark. */
    static void fire(AbilityContext ctx, boolean spark) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        int held = CombustionRules.ticksOf(ctx.charge(), ChargeClock.MAX_CHARGE_TICKS);
        boolean charged = spark ? CombustionRules.sparkCharged(held) : CombustionRules.mainCharged(held);
        Vec3 look = player.getLookAngle();
        Vec3 forehead = CombustionVfx.forehead(player.getEyePosition(), look);
        if (!charged) { // released too early: a fizzle, no blast
            ctx.vfx().play(CombustionVfx.fizzle(forehead));
            return;
        }
        float damage = FireDamage.scale(player, ctx.state(), spark ? CombustionRules.SPARK_DAMAGE : CombustionRules.DAMAGE);
        double radius = spark ? CombustionRules.SPARK_RADIUS : CombustionRules.RADIUS;
        // The head snap: a flash at the forehead (sent in the cast, so it carries the release clip to every viewer).
        ctx.vfx().play(CombustionVfx.release(forehead, look, spark));
        FireCues.play(level, player, spark ? "combustion_spark.cast" : "combustion.cast");

        ServerVfxEmitter emitter = new ServerVfxEmitter(player, new ResourceLocation(ctx.abilityId().toString()));
        DelayedCasts.schedule(player.server, CombustionRules.STRIKE_TICKS, player, () -> {
            if (player.isRemoved() || !player.isAlive() || player.serverLevel() != level) return;
            Vec3 from = CombustionVfx.forehead(player.getEyePosition(), player.getLookAngle());
            Vec3 at = aimPoint(player);
            emitter.play(CombustionVfx.streak(from, at));
            emitter.play(CombustionVfx.explosion(at, radius, true));
            FireCues.play(level, at, spark ? "combustion_spark.impact" : "combustion.impact");
            CombustionBlast.detonate(level, player, at, radius, damage,
                    spark ? CombustionRules.SPARK_KNOCKBACK : CombustionRules.KNOCKBACK,
                    spark ? CombustionRules.SPARK_FIRE_SECONDS : CombustionRules.FIRE_SECONDS, false,
                    spark ? CombustionRules.SPARK_BLOCK_BUDGET : CombustionRules.BLOCK_BUDGET);
        });
    }

    /** Where the streak ends: the first creature or block along the look within range, else the range end. */
    public static Vec3 aimPoint(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        BlockHitResult block = Targeting.raycastBlock(player, CombustionRules.MAX_RANGE);
        LivingEntity entity = Targeting.raycastEntity(player, CombustionRules.MAX_RANGE);
        if (entity != null) {
            Vec3 centre = entity.getBoundingBox().getCenter();
            if (block.getType() != HitResult.Type.BLOCK || eye.distanceToSqr(centre) <= eye.distanceToSqr(block.getLocation())) {
                return centre;
            }
        }
        if (block.getType() == HitResult.Type.BLOCK) {
            Vec3 back = eye.subtract(block.getLocation());
            return block.getLocation().add(back.lengthSqr() < 1e-9 ? Vec3.ZERO : back.normalize().scale(0.3));
        }
        return block.getLocation();
    }
}
