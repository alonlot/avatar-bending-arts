package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterLook;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.core.water.SpiritTendrilRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The Ocean Spirit's tendril (round-2 item 16, show p4_2 4:18-4:33): a world event, raised by
 * {@code SpiritOasisRite.onKoiHarmed} from the nearest water within {@link SpiritTendrilRules#RANGE} blocks of the
 * offender. It rises out of the water ({@link SpiritTendrilRules#RISE_TICKS}), winds round the offender and holds
 * them for 1.5 s (slowed and kept where they stand), then pulls them 4 to 6 blocks toward the water over
 * {@link SpiritTendrilRules#PULL_TICKS} (the same grip pull the snare ring uses) and lets go. The offender owns it
 * (so the base class's owner reads work) but it is the spirits' doing: stripping their bending does not collapse it
 * ({@link #spiritBorn}). Creative and spectator players are never raised against.
 * The client draws the tube from the synced vector to the offender and its own tick count
 * ({@code WaterBodyRenderer.spiritTendril}).
 */
public class SpiritTendrilConstruct extends WaterConstruct {
    private static final EntityDataAccessor<Float> DATA_DX = SynchedEntityData.defineId(SpiritTendrilConstruct.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_DY = SynchedEntityData.defineId(SpiritTendrilConstruct.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_DZ = SynchedEntityData.defineId(SpiritTendrilConstruct.class, EntityDataSerializers.FLOAT);

    private static final ResourceLocation SPIRIT_ID = new ResourceLocation("avatarbending", "spirit_oasis");

    @Nullable private UUID targetId;
    @Nullable private LivingEntity targetRef;
    /** Where the wrap took hold, and where the pull began (set on the first tick of each phase). */
    @Nullable private Vec3 anchor;
    @Nullable private Vec3 pullFrom;
    private double pullTotal;
    private double pullDx;
    private double pullDz;
    private boolean splashedRise;
    private boolean splashedLetGo;

    public SpiritTendrilConstruct(EntityType<? extends SpiritTendrilConstruct> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_DX, 0f);
        this.entityData.define(DATA_DY, 0f);
        this.entityData.define(DATA_DZ, 0f);
    }

    /**
     * Raises the tendril against {@code offender} from the nearest water within range; null (nothing spawned) when there
     * is no such water, or the offender is a creative or spectator player.
     */
    @Nullable
    public static SpiritTendrilConstruct raise(ServerLevel level, ServerPlayer offender) {
        if (!SpiritTendrilRules.draggable(offender.isCreative(), offender.isSpectator())) return null;
        Vec3 water = findWater(level, offender.position());
        if (water == null) return null;
        SpiritTendrilConstruct t = WaterConstruct.spawnFor(level, WaterEntities.SPIRIT_TENDRIL.get(), offender, SPIRIT_ID,
                water, SpiritTendrilRules.lifeTicks() + 2, WaterPhase.LIQUID, 1f);
        t.setup(offender, water);
        return t;
    }

    /**
     * The nearest water surface within {@link SpiritTendrilRules#RANGE} blocks (horizontal) of {@code from}: the top of
     * the closest source block with no water above it, searched from {@link SpiritTendrilRules#SEARCH_BELOW} under to
     * {@link SpiritTendrilRules#SEARCH_ABOVE} over the feet. Null when there is none (or the chunks are not loaded).
     */
    @Nullable
    public static Vec3 findWater(ServerLevel level, Vec3 from) {
        int r = (int) Math.ceil(SpiritTendrilRules.RANGE);
        int cx = (int) Math.floor(from.x), cy = (int) Math.floor(from.y), cz = (int) Math.floor(from.z);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos above = new BlockPos.MutableBlockPos();
        double best = Double.MAX_VALUE;
        Vec3 found = null;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double hx = cx + dx + 0.5 - from.x, hz = cz + dz + 0.5 - from.z;
                double dist = Math.hypot(hx, hz);
                if (!SpiritTendrilRules.inRange(dist) || dist >= best) continue;
                if (!level.isLoaded(p.set(cx + dx, cy, cz + dz))) continue;
                for (int dy = SpiritTendrilRules.SEARCH_ABOVE; dy >= -SpiritTendrilRules.SEARCH_BELOW; dy--) {
                    p.set(cx + dx, cy + dy, cz + dz);
                    var fluid = level.getFluidState(p);
                    if (!fluid.is(FluidTags.WATER) || !fluid.isSource()) continue;
                    if (level.getFluidState(above.set(p).move(0, 1, 0)).is(FluidTags.WATER)) continue;
                    best = dist;
                    found = new Vec3(cx + dx + 0.5, p.getY() + fluid.getHeight(level, p), cz + dz + 0.5);
                    break;
                }
            }
        }
        return found;
    }

    /** Binds the tendril to {@code target} and works out the pull toward {@code water}. */
    public void setup(LivingEntity target, Vec3 water) {
        this.targetRef = target;
        this.targetId = target.getUUID();
        double dx = water.x - target.getX(), dz = water.z - target.getZ();
        double[] dir = SpiritTendrilRules.pullDirection(dx, dz);
        this.pullDx = dir[0];
        this.pullDz = dir[1];
        this.pullTotal = SpiritTendrilRules.pullDistance(Math.hypot(dx, dz));
        syncVector(target);
    }

    @Nullable
    public LivingEntity target() {
        if (targetRef != null && targetRef.isAlive() && targetRef.level() == level()) return targetRef;
        if (targetId == null || !(level() instanceof ServerLevel server)) return null;
        Entity e = server.getEntity(targetId);
        return e instanceof LivingEntity living && living.isAlive() ? (targetRef = living) : null;
    }

    /** Vector from the water the tendril rises from to the offender's feet (synced). */
    public Vec3 toTarget() {
        return new Vec3(this.entityData.get(DATA_DX), this.entityData.get(DATA_DY), this.entityData.get(DATA_DZ));
    }

    /** How far the offender is pulled in all, blocks (server). */
    public double pullTotal() { return pullTotal; }

    private void syncVector(LivingEntity target) {
        this.entityData.set(DATA_DX, (float) (target.getX() - getX()));
        this.entityData.set(DATA_DY, (float) (target.getY() - getY()));
        this.entityData.set(DATA_DZ, (float) (target.getZ() - getZ()));
    }

    @Override public boolean rendersAsBlock() { return false; }

    @Override protected boolean usesConstructVfx() { return false; }

    @Override protected boolean spiritBorn() { return true; }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        LivingEntity target = target();
        if (target == null || (target instanceof ServerPlayer p
                && !SpiritTendrilRules.draggable(p.isCreative(), p.isSpectator()))) {
            discard();
            return;
        }
        ServerLevel level = (ServerLevel) level();
        int age = tickCount;
        SpiritTendrilRules.Phase phase = SpiritTendrilRules.phaseAt(age);
        if (!splashedRise) {
            splashedRise = true;
            splash(level, position());
            WaterSoundCues.play(level, position(), WaterSoundCues.Cue.IMPACT, 0.9f);
        }
        switch (phase) {
            case WRAP -> {
                if (anchor == null) {
                    anchor = target.position();
                    WaterSoundCues.play(level, target.position(), WaterSoundCues.Cue.RELEASE, 0.8f);
                }
                // FIGHTFEEL-CORE TODO: a hit reaction (a stagger as the coils close) beyond the grip and the pull.
                hold(target, anchor.x, anchor.z);
                if (age % 5 == 0) target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 3, false, false));
            }
            case PULL -> {
                if (pullFrom == null) pullFrom = target.position();
                double t = (age - (SpiritTendrilRules.RISE_TICKS + SpiritTendrilRules.WRAP_TICKS) + 1.0) / SpiritTendrilRules.PULL_TICKS;
                double along = pullTotal * Math.min(1.0, Math.max(0.0, t));
                double x = pullFrom.x + pullDx * along, z = pullFrom.z + pullDz * along;
                var moved = target.getBoundingBox().move(x - target.getX(), 0, z - target.getZ());
                if (level.noCollision(target, moved)) WaterSnareConstruct.pull(target, x, z);
            }
            case WITHDRAW -> {
                if (!splashedLetGo) {
                    splashedLetGo = true;
                    splash(level, target.position());
                    WaterSoundCues.play(level, target.position(), WaterSoundCues.Cue.IMPACT, 1.0f);
                }
            }
            default -> { }
        }
        syncVector(target);
    }

    /** The grip: puts the creature back where the wrap took hold when it has moved. */
    private static void hold(LivingEntity target, double x, double z) {
        if (Math.hypot(target.getX() - x, target.getZ() - z) > 0.15) WaterSnareConstruct.pull(target, x, z);
    }

    /** A clean splash (WaterLook.cleanSplash): a flat ring and a few big blobs, gone within 14 ticks. */
    private void splash(ServerLevel level, Vec3 at) {
        vfx().play(WaterLook.cleanSplash(VfxSpec.builder(), at.add(0, 0.1, 0), new Vec3(0, 1, 0), 0.8f, false).build());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Target")) targetId = tag.getUUID("Target");
        pullTotal = tag.getDouble("PullTotal");
        pullDx = tag.getDouble("PullDx");
        pullDz = tag.getDouble("PullDz");
        if (tag.contains("PullFromX")) pullFrom = new Vec3(tag.getDouble("PullFromX"), tag.getDouble("PullFromY"), tag.getDouble("PullFromZ"));
        if (tag.contains("AnchorX")) anchor = new Vec3(tag.getDouble("AnchorX"), tag.getDouble("AnchorY"), tag.getDouble("AnchorZ"));
        splashedRise = tickCount > 0;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (targetId != null) tag.putUUID("Target", targetId);
        tag.putDouble("PullTotal", pullTotal);
        tag.putDouble("PullDx", pullDx);
        tag.putDouble("PullDz", pullDz);
        if (pullFrom != null) {
            tag.putDouble("PullFromX", pullFrom.x);
            tag.putDouble("PullFromY", pullFrom.y);
            tag.putDouble("PullFromZ", pullFrom.z);
        }
        if (anchor != null) {
            tag.putDouble("AnchorX", anchor.x);
            tag.putDouble("AnchorY", anchor.y);
            tag.putDouble("AnchorZ", anchor.z);
        }
    }
}
