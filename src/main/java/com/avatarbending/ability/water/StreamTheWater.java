package com.avatarbending.ability.water;

import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.sound.water.WaterSoundPlayer;
import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.core.water.WaterEditRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.core.water.WaterStreamRules;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * #1 Stream the Water (Novice). Canon: <i>stream the water</i>; <i>water manipulation</i>;
 * <i>condensation</i>; <i>water skin</i>.
 * <ul>
 *   <li>L: draw a REAL mass from a source - one source block (water, ice, snow, a cauldron level)
 *       is taken out of the world - and hold it orbiting the lead hand ({@link WaterMassConstruct});
 *       hold L: a larger mass, up to {@value WaterStreamRules#MAX_DRAW_BLOCKS} blocks, at a higher
 *       chi drain (the cast costs {@code chiCost * (1 + charge)}). The moon scales the mass's size,
 *       never the blocks taken (master 5.4: water is moved, not made).</li>
 *   <li>R: freeze the held mass solid - a carried ice bolus (D1: a Novice freeze sets over 20
 *       ticks and lives at most the freeze lifetime; Phase Change makes it instant). With nothing
 *       held, R freezes the water source looked at. The freeze cue plays on every press.</li>
 *   <li>shift: return the water to the very blocks it came from (liquid as water sources, a
 *       frozen bolus as melting ice, a cauldron level back into its cauldron); what has nowhere to
 *       go - drawn from the skin, rain or condensation - fills the water skin.</li>
 * </ul>
 * Animation (spec): <b>Beginning Posture (Ch'i Shih)</b> - feet shoulder-width, knees soft, both arms
 * float up from the thighs to chest height palms down, then palms turn over and draw back toward
 * the belly as the water lifts with them; weight centred. Pakku. Keyed from the scroll WS-1 figs
 * 1-3 / fig 3 hold / fig 4 (R-T1-9), clips in {@link WaterAnimations}.
 */
public final class StreamTheWater extends WaterAbility {
    public static final Spec DRAW = new Spec("stream_the_water", AbilityVariant.PRIMARY, 6f, 10, WaterPhase.LIQUID);
    public static final Spec FREEZE = new Spec("stream_the_water_freeze", AbilityVariant.MODIFIER, 4f, 10, WaterPhase.ICE);
    public static final Spec RETURN = new Spec("stream_the_water_return", AbilityVariant.SHIFT, 1f, 10, WaterPhase.LIQUID);
    public static final int MAX_DRAW_BLOCKS = WaterStreamRules.MAX_DRAW_BLOCKS;
    /** R with nothing held freezes the water looked at within this reach. */
    public static final double FREEZE_REACH = 8;
    static final String FAMILY = "stream_the_water";
    private static final ResourceLocation DRAW_ID = new ResourceLocation(WaterAbilityIds.id(DRAW.name()));

    public StreamTheWater(Spec spec) { super(spec); }

    /**
     * The family's three registered instances (L, R, shift), root first. Named {@code variants()}
     * because {@code family()} is {@code Ability}'s instance method (the family root id).
     */
    public static List<WaterAbility> variants() {
        return List.of(new StreamTheWater(DRAW), new StreamTheWater(FREEZE), new StreamTheWater(RETURN));
    }

    /** Only the draw reads the hold; R and shift are presses (no charge billing). */
    @Override
    public boolean usesCharge() { return variant() == AbilityVariant.PRIMARY; }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        switch (variant()) {
            case PRIMARY -> {
                // The arms float up and draw the water in: it leaves the source on the clip's strike
                // beat, not the instant the key goes down (ruling T9-5 applied to the draw).
                ServerPlayer player = ctx.player();
                WaterSoundCues.playFamily(player.serverLevel(), player.position(), FAMILY, "windup", 0.8f);
                // The source draw runs through the windup and reaches the hands on the strike beat.
                if (!WaterSourceDraw.takeHeldDrawn(this, player)) {
                    WaterSourceDraw.playBlocks(this, player, WaterStreamRules.blocksToDraw(charge(ctx)));
                }
                WaterStrikes.onStrike(player, id(), () -> draw(ctx, power), refundOnDrop(ctx));
            }
            case MODIFIER -> freeze(ctx, power);
            // The water arcs back on the clip's strike beat: the held mass stays at the hand until the stream leaves it.
            case SHIFT -> WaterStrikes.onStrike(ctx.player(), id(), () -> giveBack(ctx), refundOnDrop(ctx));
        }
    }

    private static void draw(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        WaterMassConstruct before = WaterConstructs.heldMass(player);
        int known = before == null ? 0 : before.origins().size();
        WaterMassConstruct mass = drawMass(player, ctx.abilityId(), charge(ctx), power);
        Vec3 hand = mass.position().add(0, mass.size() * 0.5, 0);
        List<BlockPos> origins = mass.origins();
        // The ribbon from each source block was drawn during the windup (WaterSourceDraw).
        if (origins.size() > known) {
            WaterSoundPlayer.play(player.serverLevel(), hand.x, hand.y, hand.z, WaterSoundCatalog.STREAM_LOOP, 0.5f, 1f);
        }
    }

    /** {@link #drawMass(ServerPlayer, ResourceLocation, float, WaterCast.Power)} as Stream the Water's own draw. */
    public static WaterMassConstruct drawMass(ServerPlayer player, float charge, WaterCast.Power power) {
        return drawMass(player, DRAW_ID, charge, power);
    }

    /**
     * Draws {@link WaterStreamRules#blocksToDraw} real source blocks (a tap takes exactly one, a
     * full hold three) into the bender's held mass, creating it if needed, and remembers each
     * block so shift can put it back. A cast the gate allowed from the skin, rain or condensation
     * still lifts one block's worth with no world block taken. Used by Stream (L) and, later,
     * Plantbending's bend-liquids.
     *
     * @param abilityId the casting ability (a new mass is spawned under it)
     */
    public static WaterMassConstruct drawMass(ServerPlayer player, ResourceLocation abilityId, float charge,
                                              WaterCast.Power power) {
        ServerLevel level = player.serverLevel();
        int wanted = WaterStreamRules.blocksToDraw(charge);
        BlockEditBudget budget = WaterWorldEdit.budget(wanted);
        List<BlockPos> taken = new ArrayList<>();
        while (taken.size() < wanted) {
            BlockPos source = WaterSources.nearestDrawable(player, WaterSources.DRAW_RADIUS);
            if (source == null || !WaterWorldEdit.drawSource(level, player, source, faceToward(player, source), budget)) {
                break;
            }
            taken.add(source);
        }
        WaterMassConstruct mass = WaterConstructs.heldMass(player);
        if (mass == null) {
            mass = WaterConstruct.spawnFor(level, WaterEntities.WATER_MASS.get(), player, abilityId,
                    WaterMassConstruct.hoverPosition(player, player.position(), player.getYRot(), 0, 1f),
                    WaterMassConstruct.LIFE_TICKS, WaterPhase.LIQUID, 1f);
            mass.setVolume(WaterStreamRules.volumeAfterDraw(0, taken.size(), WaterMassConstruct.MAX_VOLUME));
        } else {
            mass.setVolume(WaterStreamRules.volumeAfterDraw(mass.volume(), taken.size(), WaterMassConstruct.MAX_VOLUME));
        }
        for (BlockPos p : taken) mass.addOrigin(p);
        // Lunar attunement: "construct mass roughly doubles" at a full moon (spec 2.1).
        mass.setSize(WaterStreamRules.lunarSize(mass.size(), power.scale()));
        return mass;
    }

    /** The face of {@code pos} that looks toward the bender (the place / break event's face). */
    static Direction faceToward(ServerPlayer player, BlockPos pos) {
        Vec3 d = player.getEyePosition().subtract(Vec3.atCenterOf(pos));
        return Direction.getNearest(d.x, d.y, d.z);
    }

    private static void freeze(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterMassConstruct mass = WaterConstructs.heldMass(player);
        // Spec 7: the freeze is audible on every R press.
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_FREEZE, 0.8f);
        if (mass != null) {
            if (mass.phase() != WaterPhase.ICE) mass.requestPhase(WaterPhase.ICE, power.freeze().setTicks());
            ctx.vfx().play(StreamTheWaterVfx.freeze(mass.position().add(0, mass.size() * 0.5, 0), mass.size()));
            return;
        }
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(FREEZE_REACH)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, player));
        if (hit.getType() == HitResult.Type.BLOCK && level.getBlockState(hit.getBlockPos()).is(Blocks.WATER)) {
            if (WaterWorldEdit.freeze(level, player, hit.getBlockPos(), hit.getDirection(), WaterWorldEdit.budget(1),
                    power.freeze())) {
                ctx.vfx().play(StreamTheWaterVfx.freeze(Vec3.atCenterOf(hit.getBlockPos()), 1f));
            }
        }
    }

    private static void giveBack(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterMassConstruct mass = WaterConstructs.heldMass(player);
        if (mass == null) return;
        Vec3 from = mass.position().add(0, mass.size() * 0.5, 0);
        WaterPhase phase = mass.phase();
        List<BlockPos> origins = mass.origins();
        BlockEditBudget budget = WaterWorldEdit.budget(Math.max(1, origins.size()));
        int returned = 0;
        for (BlockPos origin : origins) {
            if (putBack(level, player, origin, phase, budget)) {
                returned++;
                ctx.vfx().play(StreamTheWaterVfx.giveBack(from, Vec3.atCenterOf(origin), phase, mass.size()));
                WaterSoundCues.playFamily(level, Vec3.atCenterOf(origin), FAMILY, "impact", 0.5f);
            }
        }
        int leftover = WaterStreamRules.leftoverAfterReturn(mass.volume(), returned);
        if (leftover > 0) WaterSources.fillSkin(player, leftover);
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "release", 0.6f);
        mass.discard();
    }

    /**
     * One drawn block back where it was: liquid as a water source (into air or flowing water), a
     * frozen bolus as bent ice on the D2 melt timer, a cauldron level back into its cauldron.
     * False when the spot is now taken by something else.
     */
    private static boolean putBack(ServerLevel level, ServerPlayer player, BlockPos origin, WaterPhase phase,
                                   BlockEditBudget budget) {
        BlockState s = level.getBlockState(origin);
        Direction face = faceToward(player, origin);
        if (s.is(Blocks.CAULDRON)) {
            return FireWorldEdit.place(level, player, origin, face,
                    Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 1), budget);
        }
        if (s.is(Blocks.WATER_CAULDRON)) {
            int lvl = s.getValue(LayeredCauldronBlock.LEVEL);
            if (lvl >= LayeredCauldronBlock.MAX_FILL_LEVEL) return false;
            return FireWorldEdit.place(level, player, origin, face, s.setValue(LayeredCauldronBlock.LEVEL, lvl + 1), budget);
        }
        boolean flowing = s.is(Blocks.WATER) && !s.getFluidState().isSource();
        if (phase == WaterPhase.ICE) {
            if (!s.isAir() && !flowing) return false;
            return WaterWorldEdit.placeIce(level, player, origin, face, budget, WaterCast.freezeOf(player), false,
                    WaterWorldEdit.NO_CAP);
        }
        if (s.isAir()) return WaterWorldEdit.placeWater(level, player, origin, face, budget);
        if (flowing && WaterEditRules.mayPlaceWaterSource(WaterWorldEdit.ultraWarm(level))) {
            return FireWorldEdit.place(level, player, origin, face, Blocks.WATER.defaultBlockState(), budget);
        }
        return false;
    }
}
