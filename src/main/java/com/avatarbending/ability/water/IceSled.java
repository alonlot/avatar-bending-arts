package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.IceSledRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.IceSledConstruct;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * #9 Ice Sled (Adept). Canon: <i>ice sled</i>; <i>ice ramp</i>; <i>ice ladder</i>; <i>ice hook</i>;
 * <i>slip over ice</i>; <i>mist-stepping</i>; <i>water gliding</i>. "The lower body can bend": the
 * whole family survives arm binding ({@code WaterPassives.allowedWhileArmsBound}).
 * <ul>
 *   <li>L: form a sled / surfboard of ice and ride it at speed where you look; it freezes the water
 *       ahead into a lane and slips faster over ice ({@link IceSledConstruct}). Cast while riding a vanilla
 *       boat it pushes the boat at sled speed with a white wake jet behind it instead.</li>
 *   <li>R: an <b>ice ramp</b> (stepped ice columns, a ladder) up the wall aimed at, as high as the wall
 *       or {@value IceSledRules#MAX_STEPS} steps; where the wall is sheer above that, <b>ice hooks</b>
 *       every second block up the face. The freeze is audible (spec 7).</li>
 *   <li>shift: <b>mist-stepping</b> - for a while, a short-lived ice pillar forms under each footfall
 *       over air or water (the waterbending derivative of the Flying Opera Company's dust-stepping).</li>
 * </ul>
 * All three are presses. Animation (spec): <b>Squatting Whip (Tan Pien Hsia Shih)</b> - the body
 * drops low along the rear leg with the lead hand skimming just above the ground, laying a surface
 * and then riding it. Katara's ice surfboard at the Serpent's Pass; Ming-Hua's hooks up P'Li's prison
 * wall. Scroll WS-4 fig 11; clips in {@link WaterAnimations}.
 */
public final class IceSled extends WaterAbility {
    public static final Spec SLED = new Spec("ice_sled", AbilityVariant.PRIMARY, 10f, 60, WaterPhase.ICE);
    public static final Spec RAMP = new Spec("ice_sled_ramp", AbilityVariant.MODIFIER, 12f, 60, WaterPhase.ICE);
    public static final Spec MIST_STEP = new Spec("ice_sled_mist_step", AbilityVariant.SHIFT, 8f, 80, WaterPhase.VAPOR);
    static final String FAMILY = "ice_sled";
    /** The tallest wall a ramp measures. */
    private static final int MAX_WALL = 16;

    public IceSled(Spec spec) { super(spec); }

    /** The family's three registered instances (L, R, shift), root first. */
    public static List<WaterAbility> variants() {
        return List.of(new IceSled(SLED), new IceSled(RAMP), new IceSled(MIST_STEP));
    }

    @Override
    public boolean usesCharge() { return false; }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "windup", 0.8f);
        WaterSourceDraw.playFor(this, player);
        switch (variant()) {
            case PRIMARY -> sled(ctx);
            case MODIFIER -> ramp(ctx, power);
            case SHIFT -> mistStep(ctx);
        }
    }

    private static void sled(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        if (player.getVehicle() instanceof Boat boat) {
            boatJet(ctx, boat);
            return;
        }
        for (IceSledConstruct old : WaterConstructs.ownedBy(player, IceSledConstruct.class)) {
            if (old.kind() == IceSledConstruct.Kind.SLED) {
                old.ejectPassengers();
                old.discard();
            }
        }
        if (player.isPassenger()) player.stopRiding();
        Vec3 feet = player.position();
        IceSledConstruct sled = WaterConstruct.spawnFor(level, WaterEntities.ICE_SLED.get(), player, ctx.abilityId(),
                feet, IceSledRules.SLED_TICKS, WaterPhase.ICE, 0.8f);
        sled.setup(IceSledConstruct.Kind.SLED);
        sled.setYRot(player.getYRot());
        player.startRiding(sled, true);
        ctx.vfx().play(IceSledVfx.form(feet, Vec3.directionFromRotation(0, player.getYRot())));
        WaterSoundCues.play(level, feet, WaterSoundCues.Cue.SLED, 0.9f);
        WaterSoundCues.playFamily(level, feet, FAMILY, "release", 0.9f);
    }

    /**
     * Water-jet propulsion (show: submarines surging on long white wakes): cast while riding a vanilla boat, the sled does
     * not form a board; the boat is pushed along the caster's heading at sled speed
     * ({@link IceSledConstruct.Kind#BOAT_JET}) with a white wake jet behind it.
     */
    private static void boatJet(AbilityContext ctx, Boat boat) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        for (IceSledConstruct old : WaterConstructs.ownedBy(player, IceSledConstruct.class)) {
            if (old.kind() == IceSledConstruct.Kind.BOAT_JET) old.discard();
        }
        IceSledConstruct jet = WaterConstruct.spawnFor(level, WaterEntities.ICE_SLED.get(), player, ctx.abilityId(),
                boat.position(), IceSledRules.BOAT_JET_TICKS, WaterPhase.LIQUID, 0.8f);
        jet.setup(IceSledConstruct.Kind.BOAT_JET);
        Vec3 heading = Vec3.directionFromRotation(0, player.getYRot());
        ctx.vfx().play(IceSledVfx.boatBurst(boat.position().subtract(heading.scale(IceSledRules.BOAT_STERN)).add(0, 0.2, 0),
                heading.reverse().add(0, 0.6, 0), 0.6f));
        WaterSoundCues.play(level, boat.position(), WaterSoundCues.Cue.SLED, 0.9f);
        WaterSoundCues.playFamily(level, boat.position(), FAMILY, "release", 0.9f);
    }

    /**
     * Builds a stepped ice ramp (and hooks above it on a sheer wall) up the wall face aimed at.
     * Returns the blocks placed (0 if nothing aimed at is a wall).
     */
    public static int ramp(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_FREEZE, 0.8f); // spec 7: every R press
        Targeting.SurfacePick pick = Targeting.surfacePick(player, IceSledRules.RAMP_REACH);
        if (pick == null || !pick.face().getAxis().isHorizontal()) return 0;
        Direction out = pick.face();                       // from the wall toward the bender
        int baseY = player.blockPosition().getY();
        BlockPos wall = new BlockPos(pick.surface().getX(), baseY, pick.surface().getZ());
        int height = 0;
        while (height < MAX_WALL && !passable(level, wall.above(height))) height++;
        if (height == 0) return 0;
        BlockPos feet = player.blockPosition();
        int gap = Math.abs((feet.getX() - wall.getX()) * out.getStepX() + (feet.getZ() - wall.getZ()) * out.getStepZ());
        int steps = IceSledRules.steps(height, Math.max(1, gap - 1));
        int hooks = IceSledRules.hooks(height, steps);
        BlockEditBudget budget = WaterWorldEdit.budget(steps * (steps + 1) / 2 + hooks);
        List<Vec3> placed = new ArrayList<>();
        for (int d = 1; d <= steps; d++) {
            BlockPos column = wall.relative(out, d);
            for (int y = 0; y <= steps - d; y++) {
                BlockPos p = column.above(y);
                if (place(level, player, p, out, budget, power)) placed.add(Vec3.atCenterOf(p));
            }
        }
        BlockPos face = wall.relative(out, 1);
        for (int k = 0; k < hooks; k++) {
            BlockPos p = face.above(steps + 1 + 2 * k);
            if (place(level, player, p, out, budget, power)) placed.add(Vec3.atCenterOf(p));
        }
        if (!placed.isEmpty()) {
            ctx.vfx().play(IceSledVfx.ramp(placed.get(steps > 0 ? steps - 1 : 0), placed.get(placed.size() - 1), placed));
            WaterSoundCues.playFamily(level, placed.get(placed.size() - 1), FAMILY, "impact", 0.9f);
        }
        return placed.size();
    }

    private static boolean place(ServerLevel level, ServerPlayer player, BlockPos p, Direction face, BlockEditBudget budget,
                                 WaterCast.Power power) {
        BlockState s = level.getBlockState(p);
        if (!s.isAir() && !s.is(Blocks.WATER)) return false;
        if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(p), LivingEntity::isAlive).isEmpty()) return false;
        return WaterWorldEdit.placeIce(level, player, p, face, budget, power.freeze(), false, WaterWorldEdit.NO_CAP);
    }

    private static boolean passable(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).getCollisionShape(level, p).isEmpty();
    }

    private static void mistStep(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        for (IceSledConstruct old : WaterConstructs.ownedBy(player, IceSledConstruct.class)) {
            if (old.kind() == IceSledConstruct.Kind.MIST_STEP) old.discard();
        }
        IceSledConstruct mist = WaterConstruct.spawnFor(level, WaterEntities.ICE_SLED.get(), player, ctx.abilityId(),
                player.position(), IceSledRules.MIST_STEP_TICKS, WaterPhase.VAPOR, 0.5f);
        mist.setup(IceSledConstruct.Kind.MIST_STEP);
        ctx.vfx().play(IceSledVfx.mist(player.position()));
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "release", 0.6f);
    }
}
