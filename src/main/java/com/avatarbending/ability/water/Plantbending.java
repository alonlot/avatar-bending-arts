package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.PlantbendingRules;
import com.avatarbending.core.water.WaterDamage;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.HuuVineGolem;
import com.avatarbending.entity.water.VineBindConstruct;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * #15 Plantbending (Master; D4 - any waterbender who trains with the swamp village; sold by the
 * banyan elder, D11). Canon: <i>plantbending</i>; <i>water extraction from plants</i>;
 * <i>solutions</i>.
 * <ul>
 *   <li>L (tap): seize the vines, leaves, kelp and roots around the target and bind it - rooted,
 *       slowed (harder in a thicket, {@link PlantbendingRules#bindAmplifier}) and arm-bound; the
 *       crops there grow a stage as the water moves through them.</li>
 *   <li>hold L: Huu's vine construct - a hulking plant body that heaves up where the bender looks
 *       and fights alongside them for 15 to 30 seconds (ruling P-8).</li>
 *   <li>R: drain the plants around the bender - real plants wither (dead bushes, crops back to
 *       seedlings, leaves and vines gone) and their water fills the water skin, or gathers as a
 *       held mass when the bender carries no skin.</li>
 *   <li>shift: bend the water-bearing liquid held in the main hand (potion, stew - Kirima's wine)
 *       out of its container into a held mass; the bottle or bowl is left empty.</li>
 * </ul>
 * Animation reference: Foggy Swamp style, deliberately not Tai Chi - rigid straight back, stiff
 * propeller-like arm rotations, pronounced audible foot placement; step-and-shield with both
 * forearms, then step forward into a single punch (clips {@code water_plantbending_*}). Huu, Tho
 * and Due on the Day of Black Sun.
 */
public final class Plantbending extends WaterAbility {
    public static final Spec SEIZE = new Spec("plantbending", AbilityVariant.PRIMARY, 12f, 40, WaterPhase.LIQUID);
    public static final Spec DRAIN = new Spec("plantbending_drain", AbilityVariant.MODIFIER, 6f, 60, WaterPhase.LIQUID);
    public static final Spec LIQUIDS = new Spec("plantbending_liquids", AbilityVariant.SHIFT, 4f, 20, WaterPhase.LIQUID);
    /** Where the vine construct may rise: the block looked at within this reach. */
    public static final double VINE_REACH = 8;

    public Plantbending(Spec spec) { super(spec); }

    public static List<WaterAbility> variants() {
        return List.of(new Plantbending(SEIZE), new Plantbending(DRAIN), new Plantbending(LIQUIDS));
    }

    /** Living foliage: what drain can wither and what seize grips. */
    public static boolean isPlant(BlockState s) {
        return s.is(BlockTags.LEAVES) || s.is(Blocks.VINE) || s.is(Blocks.GRASS) || s.is(Blocks.FERN)
                || s.is(Blocks.TALL_GRASS) || s.is(Blocks.LARGE_FERN) || s.is(BlockTags.SMALL_FLOWERS)
                || s.is(BlockTags.SAPLINGS) || s.is(Blocks.KELP) || s.is(Blocks.KELP_PLANT)
                || s.is(Blocks.SEAGRASS) || s.is(Blocks.TALL_SEAGRASS) || s.is(Blocks.HANGING_ROOTS)
                || s.is(Blocks.MANGROVE_ROOTS) || s.is(Blocks.LILY_PAD) || s.is(Blocks.SUGAR_CANE)
                || s.is(Blocks.MOSS_CARPET) || s.getBlock() instanceof CropBlock;
    }

    /** Seize also grips roots: the grass, moss, mud and rooted dirt under a target ("roots", spec row 15). */
    public static boolean isRooted(BlockState s) {
        return s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.MOSS_BLOCK) || s.is(Blocks.ROOTED_DIRT)
                || s.is(Blocks.MUD) || s.is(Blocks.MUDDY_MANGROVE_ROOTS) || s.is(Blocks.PODZOL);
    }

    /** Foliage within a sphere of {@code radius}, nearest first. */
    public static List<BlockPos> plantsNear(ServerLevel level, BlockPos centre, int radius) {
        return near(level, centre, radius, false);
    }

    private static List<BlockPos> near(ServerLevel level, BlockPos centre, int radius, boolean withRoots) {
        List<BlockPos> out = new ArrayList<>();
        double maxSq = (double) radius * radius;
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-radius, -radius, -radius), centre.offset(radius, radius, radius))) {
            if (p.distSqr(centre) > maxSq || !level.isLoaded(p)) continue;
            BlockState s = level.getBlockState(p);
            boolean root = withRoots && isRooted(s) && level.getBlockState(p.above()).isAir();
            if (isPlant(s) || root) out.add(p.immutable());
        }
        out.sort(Comparator.comparingDouble(p -> p.distSqr(centre)));
        return out;
    }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        // Swamp style: the stamp of the lead foot is part of the technique (spec: "audible foot placement").
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ROOTED_DIRT_STEP,
                SoundSource.PLAYERS, 1.2f, 0.7f);
        WaterSoundCues.playFamily(level, player.position(), "plantbending", "windup", 0.8f);
        switch (variant()) {
            case PRIMARY -> {
                if (held(ctx)) vine(ctx, level, player);
                else seize(ctx, level, player, power);
            }
            case MODIFIER -> drain(ctx, level, player);
            case SHIFT -> liquids(ctx, level, player);
        }
    }

    private static void seize(AbilityContext ctx, ServerLevel level, ServerPlayer player, WaterCast.Power power) {
        LivingEntity target = Targeting.raycastEntity(player, PlantbendingRules.SEIZE_REACH);
        if (target == null) return;
        List<BlockPos> plants = near(level, target.blockPosition(), PlantbendingRules.SEIZE_RADIUS, true);
        int amplifier = PlantbendingRules.bindAmplifier(plants.size());
        if (amplifier < 0) return;
        int bindTicks = PlantbendingRules.bindTicks(ctx.charge());
        List<BlockPos> vines = plants.subList(0, Math.min(VineBindConstruct.MAX_PLANTS, plants.size()));
        VineBindConstruct bind = WaterConstruct.spawnFor(level, WaterEntities.VINE_BIND.get(), player, ctx.abilityId(),
                target.position(), bindTicks, WaterPhase.LIQUID, 1f);
        bind.setup(target, vines, amplifier);
        bind.setDormant(StrikeTimer.strikeTicks(SEIZE.name()));
        // The squeeze lands when the vines arrive (the strike beat), not on the cast.
        float squeeze = power.damage(2f);
        StrikeTimer.schedule(level, StrikeTimer.strikeTicks(SEIZE.name()), () -> {
            if (target.isAlive() && !bind.isRemoved()) target.hurt(WaterDamage.source(player), squeeze);
        });
        for (BlockPos p : vines) PlantbendingVfx.debrisAt(level, p, 8);
        BlockEditBudget budget = WaterWorldEdit.budget(3);
        List<Vec3> grown = new ArrayList<>();
        for (BlockPos p : plants) {
            if (budget.exhausted()) break;
            if (WaterWorldEdit.grow(level, player, p, Direction.UP, budget)) grown.add(Vec3.atCenterOf(p));
        }
        if (!grown.isEmpty()) ctx.vfx().play(PlantbendingVfx.growth(grown));
        WaterSoundCues.playFamily(level, target.position(), "plantbending", "release", 1f);
        WaterSoundCues.play(level, target.position(), WaterSoundCues.Cue.PLANT, 0.9f);
    }

    private static void vine(AbilityContext ctx, ServerLevel level, ServerPlayer player) {
        Vec3 at = risePoint(player);
        float charge = ctx.charge();
        ctx.vfx().play(PlantbendingVfx.rise(at, 2.7));
        // The construct heaves up on the punch, with the rise effect the client delays to the same beat.
        StrikeTimer.schedule(level, StrikeTimer.strikeTicks(SEIZE.name()), () -> raiseVine(level, player, at, charge));
    }

    private static void raiseVine(ServerLevel level, ServerPlayer player, Vec3 at, float charge) {
        if (player.isRemoved()) return;
        HuuVineGolem vine = WaterEntities.HUU_VINE.get().create(level);
        if (vine == null) return;
        vine.moveTo(at.x, at.y, at.z, player.getYRot(), 0f);
        vine.setYHeadRot(player.getYRot());
        vine.setYBodyRot(player.getYRot());
        vine.bind(player, PlantbendingRules.vineLifeTicks(charge));
        level.addFreshEntity(vine);
        PlantbendingVfx.debris(level, at.add(0, 0.4, 0), Blocks.MUD.defaultBlockState(), 90, 1.4);
        PlantbendingVfx.debris(level, at.add(0, 0.5, 0), level.getBlockState(BlockPos.containing(at).below()), 60, 1.2);
        PlantbendingVfx.debris(level, at.add(0, 2.5, 0), Blocks.OAK_LEAVES.defaultBlockState(), 60, 1.2);
        WaterSoundCues.playFamily(level, at, "plantbending", "release", 1.2f);
        WaterSoundCues.play(level, at, WaterSoundCues.Cue.PLANT, 1.2f);
    }

    /** The ground in front of the bender where the construct heaves up: the floor looked at, else 3 blocks ahead. */
    static Vec3 risePoint(ServerPlayer player) {
        BlockHitResult hit = Targeting.lookBlock(player, VINE_REACH);
        Vec3 at;
        if (hit.getType() == HitResult.Type.BLOCK) {
            BlockPos ground = hit.getBlockPos();
            at = Vec3.atBottomCenterOf(ground.relative(hit.getDirection()));
        } else {
            Vec3 look = player.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0, look.z).normalize().scale(3);
            at = player.position().add(flat);
        }
        // Do not rise inside the bender: at least 2.2 blocks away.
        Vec3 off = at.subtract(player.position());
        Vec3 flatOff = new Vec3(off.x, 0, off.z);
        if (flatOff.length() < 2.2) {
            Vec3 look = player.getLookAngle();
            Vec3 dir = new Vec3(look.x, 0, look.z);
            dir = dir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : dir.normalize();
            at = new Vec3(player.getX() + dir.x * 2.5, at.y, player.getZ() + dir.z * 2.5);
        }
        return at;
    }

    private static void drain(AbilityContext ctx, ServerLevel level, ServerPlayer player) {
        List<BlockPos> plants = plantsNear(level, player.blockPosition(), PlantbendingRules.DRAIN_RADIUS);
        if (plants.size() > PlantbendingRules.DRAIN_CAP) plants = plants.subList(0, PlantbendingRules.DRAIN_CAP);
        if (plants.isEmpty()) return;
        List<Vec3> streams = new ArrayList<>();
        for (BlockPos p : plants) streams.add(Vec3.atCenterOf(p));
        // The water first seeps out as one band round the bender and sweeps in (0.5 s), then the arcs run to the hands.
        Vec3 feet = player.position();
        int step = PlantbendingVfx.RING_TICKS / (PlantbendingVfx.RING_FRAMES - 1);
        for (int f = 0; f < PlantbendingVfx.RING_FRAMES; f++) {
            final int frame = f;
            if (f == 0) ctx.vfx().play(PlantbendingVfx.drainRing(feet, PlantbendingRules.DRAIN_RADIUS, 0));
            else StrikeTimer.schedule(level, f * step, () -> ctx.vfx().play(
                    PlantbendingVfx.drainRing(player.position(), PlantbendingRules.DRAIN_RADIUS, frame)));
        }
        // The water then runs from the plants to the hands: the shared source draw (droplet streaks merging
        // into a ribbon), arriving on the drain's strike beat. The ring above is its seep band.
        WaterSourceDraw.play(player, new WaterSourceDraw.Source(com.avatarbending.core.water.WaterSourceRules.SourceKind.PLANT,
                streams.get(0), streams), StrikeTimer.strikeTicks(DRAIN.name()));
        List<BlockPos> chosen = List.copyOf(plants);
        // The plants give up their water on the drain's pull (its strike), with the streams.
        StrikeTimer.schedule(level, StrikeTimer.strikeTicks(DRAIN.name()), () -> witherAndGather(ctx, level, player, chosen));
    }

    private static void witherAndGather(AbilityContext ctx, ServerLevel level, ServerPlayer player, List<BlockPos> plants) {
        BlockEditBudget budget = WaterWorldEdit.budget(PlantbendingRules.DRAIN_CAP);
        List<Vec3> drained = new ArrayList<>();
        for (BlockPos p : plants) {
            if (budget.exhausted()) break;
            BlockState before = level.getBlockState(p);
            if (isPlant(before) && WaterWorldEdit.wither(level, player, p, Direction.UP, budget)) {
                drained.add(Vec3.atCenterOf(p));
                PlantbendingVfx.debris(level, Vec3.atCenterOf(p), before, 6, 0.25);
            }
        }
        if (drained.isEmpty()) return;
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                WaterSoundCues.resolveOr(new net.minecraft.resources.ResourceLocation("avatarbending", "water.plant_wither"),
                        SoundEvents.CROP_BREAK), SoundSource.PLAYERS, 1f, 1f);
        int water = PlantbendingRules.waterFromPlants(drained.size());
        if (WaterSources.fillSkin(player, water) == 0) gatherMass(ctx, level, player, water, 1f);
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.DRAW, 0.9f);
    }

    private static void liquids(AbilityContext ctx, ServerLevel level, ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        ItemStack empty = WaterSources.emptiedContainer(held);
        if (empty.isEmpty()) return;
        int tint = WaterSources.liquidTint(held);
        player.setItemInHand(InteractionHand.MAIN_HAND, empty);
        WaterMassConstruct mass = gatherMass(ctx, level, player, 1, 0.6f);
        mass.setTint(tint);
        Vec3 hand = MasterBody.hands(player)[1];
        ctx.vfx().play(PlantbendingVfx.liquid(hand, mass.position().add(0, mass.size() * 0.5, 0)));
        WaterSoundCues.playFamily(level, player.position(), "plantbending", "release", 0.7f);
    }

    /** Adds {@code volume} to the bender's held mass, raising one in front of the palms if there is none. */
    private static WaterMassConstruct gatherMass(AbilityContext ctx, ServerLevel level, ServerPlayer player,
                                                 int volume, float size) {
        WaterMassConstruct mass = WaterConstructs.heldMass(player);
        if (mass == null) {
            mass = WaterConstruct.spawnFor(level, WaterEntities.WATER_MASS.get(), player, ctx.abilityId(),
                    player.getEyePosition().add(player.getLookAngle().scale(1.6)), WaterMassConstruct.LIFE_TICKS,
                    WaterPhase.LIQUID, size);
            mass.setVolume(volume);
        } else {
            mass.setVolume(mass.volume() + volume);
        }
        return mass;
    }
}
