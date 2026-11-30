package com.avatarbending.entity.creatures;

import com.avatarbending.core.creatures.FlightModel;
import com.avatarbending.item.air.BisonWhistleItem;
import com.avatarbending.registry.AirItems;
import com.avatarbending.registry.CreatureEntities;
import com.avatarbending.registry.CreatureItems;
import com.avatarbending.registry.CreatureSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The flying bison (creatures spec 3.1; air spec sections 7-8): a six-legged, ten-ton, shaggy
 * white flying mount with a brown arrow from tail to forehead.
 *
 * <ul>
 *   <li><b>Bonding Day.</b> Feeding fruit builds trust (a calf needs {@value #CALF_TRUST}, a wild
 *       adult {@value #ADULT_TRUST}); at full trust it bonds to the feeder, who may hold only one
 *       living bond ({@link BisonBond}); the feeder's bison whistle is keyed to it (or one is
 *       given).</li>
 *   <li><b>Riding.</b> The owner drives from the head; a saddle adds three passenger seats. Ridden
 *       flight is simulated by the driver's client through {@link FlightModel} (ruling C-3); the
 *       server derives the synced flying flag from the motion it receives.</li>
 *   <li><b>The whistle call</b> ({@link BisonCall}): the keyed bison flies to the caller.</li>
 *   <li><b>Wild life.</b> Herds, grazing, resting, daytime circling flights, naturally shed fur,
 *       and a tail-slam shockwave that defends a bonded owner.</li>
 * </ul>
 */
public class FlyingBisonEntity extends TamableAnimal {
    public static final int CALF_TRUST = 3;
    public static final int ADULT_TRUST = 10;
    /** A calf born or spawned grows up in two in-game days (spec 3.1). */
    public static final int CALF_AGE = -48000;
    public static final int MAX_RIDERS_SADDLED = 4;
    /** Degrees per tick the bison turns toward its driver's look. */
    public static final float TURN_RATE = 4.5f;
    /** Beyond this distance a called bison is first brought near the caller (spec 3.1). */
    public static final double FAR_CALL_DISTANCE = 112.0;
    public static final double ARRIVAL_DISTANCE = 40.0;
    public static final int TAIL_SLAM_COOLDOWN = 200;

    public static final TagKey<net.minecraft.world.item.Item> FOOD = TagKey.create(Registries.ITEM,
            ResourceLocation.tryBuild("avatarbending", "flying_bison_food"));

    public static final byte EVENT_TAIL_SLAM = 60;
    public static final byte EVENT_GRAZE = 61;
    public static final byte EVENT_GROAN = 62;
    public static final byte EVENT_TAKEOFF = 63;
    public static final byte EVENT_LAND = 64;
    public static final byte EVENT_TRUST = 65;

    private static final EntityDataAccessor<Boolean> SADDLED =
            SynchedEntityData.defineId(FlyingBisonEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FLYING =
            SynchedEntityData.defineId(FlyingBisonEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> RESTING =
            SynchedEntityData.defineId(FlyingBisonEntity.class, EntityDataSerializers.BOOLEAN);

    // client animation states (read by the model)
    public final AnimationState idleState = new AnimationState();
    public final AnimationState flyState = new AnimationState();
    public final AnimationState glideState = new AnimationState();
    public final AnimationState restState = new AnimationState();
    public final AnimationState takeoffState = new AnimationState();
    public final AnimationState landState = new AnimationState();
    public final AnimationState tailSlamState = new AnimationState();
    public final AnimationState grazeState = new AnimationState();
    public final AnimationState groanState = new AnimationState();

    private int trust;
    private int furTime;
    private int airborneTicks;
    private int tailSlamCooldown;
    private int tailBeatTicks;
    /** Local flight latch of the steering side (the driver's client, or a GameTest). */
    private boolean steeringAirborne;
    @Nullable private UUID callTarget;
    /** The caller itself while a call lasts (players a GameTest builds are not in the level's player list). */
    @Nullable private Player caller;
    private int callTicks;
    @Nullable private BlockPos home;

    // GameTest seam: lets a test steer the bison on the server as a driver's client would.
    private boolean testDriven;
    private FlightModel.Input testInput = FlightModel.Input.NONE;

    public FlyingBisonEntity(EntityType<? extends FlyingBisonEntity> type, Level level) {
        super(type, level);
        this.furTime = nextFurTime(this.random);
        this.setMaxUpStep(1.5f);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 80.0)
                .add(Attributes.MOVEMENT_SPEED, 0.18)
                .add(Attributes.FLYING_SPEED, 0.62)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    private static int nextFurTime(RandomSource random) {
        return 7200 + random.nextInt(4800); // 6 to 10 in-game minutes
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SADDLED, false);
        this.entityData.define(FLYING, false);
        this.entityData.define(RESTING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new BisonGoals.Called(this));
        this.goalSelector.addGoal(1, new BisonGoals.DefendOwner(this));
        this.goalSelector.addGoal(2, new BisonGoals.Land(this));
        this.goalSelector.addGoal(2, new PanicGoal(this, 1.4) {
            @Override public boolean canUse() { return FlyingBisonEntity.this.isBaby() && super.canUse(); }
        });
        this.goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        this.goalSelector.addGoal(4, new TemptGoal(this, 1.1, Ingredient.of(FOOD), false));
        this.goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
        this.goalSelector.addGoal(5, new BisonGoals.SkyFlight(this));
        this.goalSelector.addGoal(6, new BisonGoals.Rest(this));
        this.goalSelector.addGoal(6, new BisonGoals.Herd(this));
        this.goalSelector.addGoal(7, new BisonGoals.Graze(this));
        this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.7));
        this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 10f));
        this.goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    // ------------------------------------------------------------------ state

    public boolean isSaddled() { return this.entityData.get(SADDLED); }

    public void setSaddled(boolean saddled) { this.entityData.set(SADDLED, saddled); }

    public boolean isFlying() { return this.entityData.get(FLYING); }

    public void setFlying(boolean flying) {
        if (flying != isFlying() && !level().isClientSide) {
            level().broadcastEntityEvent(this, flying ? EVENT_TAKEOFF : EVENT_LAND);
            if (flying) playSound(CreatureSounds.get("creature.flying_bison.takeoff"), 2.0f, 1.0f);
        }
        this.entityData.set(FLYING, flying);
        if (!level().isClientSide) setNoGravity(flying);
    }

    public boolean isResting() { return this.entityData.get(RESTING); }

    public void setResting(boolean resting) { this.entityData.set(RESTING, resting); }

    public int trust() { return trust; }

    @Nullable public UUID callTarget() { return callTarget; }

    /** The player who called, while the call lasts. */
    @Nullable
    public Player caller() {
        if (callTarget == null) return null;
        if (caller != null && caller.isAlive() && caller.level() == level()) return caller;
        return level().getPlayerByUUID(callTarget);
    }

    public int tailSlamCooldown() { return tailSlamCooldown; }

    void setTailSlamCooldown(int ticks) { this.tailSlamCooldown = ticks; }

    @Nullable public BlockPos home() { return home; }

    // ------------------------------------------------------------------ ticking

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (tailSlamCooldown > 0) tailSlamCooldown--;
        if (home == null) home = blockPosition();
        // Ridden: the driver's client moves the bison; derive "flying" from what arrives.
        if (getControllingPassenger() != null && !testDriven) {
            airborneTicks = onGround() || isInWater() ? 0 : airborneTicks + 1;
            boolean flying = airborneTicks > 3;
            if (flying != isFlying()) setFlying(flying);
        } else if (testDriven) {
            if (isFlying() != steeringAirborne) setFlying(steeringAirborne);
        } else if (isFlying()) {
            setNoGravity(true);
        }
        if (isFlying()) {
            resetFallDistance();
            if (--tailBeatTicks <= 0) {
                tailBeatTicks = 48;
                playSound(CreatureSounds.get("creature.flying_bison.tail_beat"), 1.6f, 0.9f + random.nextFloat() * 0.2f);
            }
            if (isResting()) setResting(false);
        }
        // Naturally shed fur (spec 3.1), like a chicken's egg.
        if (isAlive() && !isBaby() && --furTime <= 0) {
            spawnAtLocation(new ItemStack(CreatureItems.BISON_FUR.get()));
            playSound(SoundEvents.WOOL_BREAK, 0.6f, 0.8f);
            furTime = nextFurTime(random);
        }
        if (callTarget != null && --callTicks <= 0) clearCall();
        if (isTame() && tickCount % 100 == 0 && level() instanceof ServerLevel server) {
            BisonBond.get(server.getServer()).update(getUUID(), server.dimension(), blockPosition());
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) tickAnimationStates();
    }

    private void tickAnimationStates() {
        boolean flying = isFlying();
        boolean resting = isResting() && !flying;
        idleState.animateWhen(!flying && !resting, tickCount);
        restState.animateWhen(resting, tickCount);
        double dy = getY() - yo;
        boolean gliding = flying && dy < -0.04;
        flyState.animateWhen(flying && !gliding, tickCount);
        glideState.animateWhen(gliding, tickCount);
    }

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case EVENT_TAIL_SLAM -> tailSlamState.start(tickCount);
            case EVENT_GRAZE -> grazeState.start(tickCount);
            case EVENT_GROAN -> groanState.start(tickCount);
            case EVENT_TAKEOFF -> { landState.stop(); takeoffState.start(tickCount); }
            case EVENT_LAND -> { takeoffState.stop(); landState.start(tickCount); }
            case EVENT_TRUST -> {
                for (int i = 0; i < 5; i++) {
                    level().addParticle(ParticleTypes.HEART, getRandomX(1.0), getRandomY() + 0.5, getRandomZ(1.0),
                            0, 0.05, 0);
                }
            }
            default -> super.handleEntityEvent(id);
        }
    }

    // ------------------------------------------------------------------ interaction

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean owner = isTame() && isOwnedBy(player);
        if (stack.is(Items.SADDLE) && owner && !isBaby() && !isSaddled()) {
            if (!level().isClientSide) {
                setSaddled(true);
                if (!player.getAbilities().instabuild) stack.shrink(1);
                level().playSound(null, this, SoundEvents.HORSE_SADDLE, SoundSource.NEUTRAL, 1.0f, 0.8f);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (isFood(stack)) {
            if (!isTame()) {
                if (!level().isClientSide) feedTrust(player, stack);
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
            if (getHealth() < getMaxHealth()) {
                if (!level().isClientSide) {
                    heal(10f);
                    if (!player.getAbilities().instabuild) stack.shrink(1);
                    gameEvent(GameEvent.EAT, this);
                }
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
            return super.mobInteract(player, hand); // breeding
        }
        if (isTame() && !isBaby() && !player.isSecondaryUseActive() && (owner || isSaddled())
                && canAddPassenger(player)) {
            if (!level().isClientSide) {
                setResting(false);
                player.setYRot(getYRot());
                player.setXRot(getXRot());
                player.startRiding(this);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    /** One fruit of trust; at full trust the bison bonds with the feeder. Server side. */
    public void feedTrust(Player player, ItemStack stack) {
        if (!player.getAbilities().instabuild) stack.shrink(1);
        gameEvent(GameEvent.EAT, this);
        playSound(SoundEvents.GENERIC_EAT, 1.0f, 0.6f);
        trust++;
        level().broadcastEntityEvent(this, EVENT_TRUST);
        if (trust >= (isBaby() ? CALF_TRUST : ADULT_TRUST)) tryBond(player);
    }

    /** Bonds with {@code player} unless they already have a living bonded bison. */
    public boolean tryBond(Player player) {
        if (!(level() instanceof ServerLevel server) || isTame()) return false;
        BisonBond bonds = BisonBond.get(server.getServer());
        if (bonds.forOwner(player.getUUID()).isPresent()) {
            player.displayClientMessage(Component.translatable("message.avatarbending.flying_bison.already_bonded"), true);
            return false;
        }
        tame(player);
        setOrderedToSit(false);
        home = blockPosition();
        bonds.bond(player.getUUID(), getUUID(), server.dimension(), blockPosition());
        keyWhistle(player);
        level().broadcastEntityEvent(this, (byte) 7); // vanilla taming hearts
        level().broadcastEntityEvent(this, EVENT_GROAN);
        playSound(CreatureSounds.get("creature.flying_bison.bond"), 2.0f, 1.0f);
        player.displayClientMessage(Component.translatable("message.avatarbending.flying_bison.bonded"), true);
        return true;
    }

    /** Keys a bison whistle in the player's inventory to this bison, or gives them a keyed one. */
    private void keyWhistle(Player player) {
        ItemStack target = ItemStack.EMPTY;
        for (ItemStack s : player.getInventory().items) {
            if (s.is(AirItems.BISON_WHISTLE.get()) && BisonWhistleItem.bondedBison(s).isEmpty()) {
                target = s;
                break;
            }
        }
        if (target.isEmpty()) {
            for (ItemStack s : player.getInventory().items) {
                if (s.is(AirItems.BISON_WHISTLE.get())) { target = s; break; }
            }
        }
        if (target.isEmpty()) {
            target = new ItemStack(AirItems.BISON_WHISTLE.get());
            target.getOrCreateTag().putUUID(BisonWhistleItem.BONDED_BISON_TAG, getUUID());
            if (!player.getInventory().add(target)) player.drop(target, false);
            return;
        }
        target.getOrCreateTag().putUUID(BisonWhistleItem.BONDED_BISON_TAG, getUUID());
    }

    // ------------------------------------------------------------------ the call

    /** Answers a whistle blown by {@code caller} (same level): brings the bison near if far, then flies in. */
    public void answerCall(ServerPlayer caller) {
        if (isVehicle() && getControllingPassenger() == caller) return;
        double dist = distanceTo(caller);
        if (dist > FAR_CALL_DISTANCE) {
            Vec3 from = position().subtract(caller.position());
            Vec3 dir = new Vec3(from.x, 0, from.z);
            dir = dir.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : dir.normalize();
            double x = caller.getX() + dir.x * ARRIVAL_DISTANCE;
            double z = caller.getZ() + dir.z * ARRIVAL_DISTANCE;
            int surface = level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
            double y = Math.max(caller.getY() + 18, surface + 14);
            ejectPassengers();
            teleportTo(x, y, z);
        }
        setResting(false);
        setOrderedToSit(false);
        callTarget = caller.getUUID();
        this.caller = caller;
        callTicks = 1200;
        if (!onGround() || dist > 12) setFlying(true);
        level().broadcastEntityEvent(this, EVENT_GROAN);
        level().playSound(null, getX(), getY(), getZ(), CreatureSounds.get("creature.flying_bison.answer"),
                SoundSource.NEUTRAL, 4.0f, 1.0f);
    }

    void clearCall() {
        callTarget = null;
        caller = null;
        callTicks = 0;
    }

    // ------------------------------------------------------------------ flight helpers (AI)

    /** Steers an unridden flying bison toward {@code target} at {@code speed} blocks/tick. */
    public void flyToward(Vec3 target, double speed) {
        Vec3 to = target.subtract(position());
        double len = to.length();
        Vec3 desired = len < 1e-4 ? Vec3.ZERO : to.scale(Math.min(speed, len * 0.25) / len);
        desired = new Vec3(desired.x, Mth.clamp(desired.y, -0.35, 0.35), desired.z);
        Vec3 v = getDeltaMovement();
        Vec3 nv = v.add(desired.subtract(v).scale(0.09));
        if (horizontalCollision) nv = new Vec3(nv.x * 0.6, Math.max(nv.y, 0.25), nv.z * 0.6);
        setDeltaMovement(nv);
        if (nv.horizontalDistanceSqr() > 1e-4) {
            float yaw = (float) (Mth.atan2(nv.z, nv.x) * Mth.RAD_TO_DEG) - 90f;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 4f));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
        }
        getNavigation().stop();
    }

    /** The ground height under the bison (top of the first motion-blocking block). */
    public int groundY() {
        return level().getHeight(Heightmap.Types.MOTION_BLOCKING, getBlockX(), getBlockZ());
    }

    // ------------------------------------------------------------------ riding

    @Override
    @Nullable
    public LivingEntity getControllingPassenger() {
        if (!isTame() || isBaby()) return null;
        for (Entity e : getPassengers()) {
            if (e instanceof Player p && isOwnedBy(p)) return p;
        }
        return null;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        if (isSaddled()) return getPassengers().size() < MAX_RIDERS_SADDLED;
        // bareback: only the owner, alone, on the head
        return getPassengers().isEmpty() && isTame() && passenger instanceof LivingEntity l && isOwnedBy(l);
    }

    /** By UUID, so an owner who is offline-listed (or a GameTest player) still counts. */
    @Override
    public boolean isOwnedBy(LivingEntity entity) {
        UUID owner = getOwnerUUID();
        return owner != null && entity != null && owner.equals(entity.getUUID());
    }

    @Override
    public boolean isControlledByLocalInstance() {
        return testDriven || super.isControlledByLocalInstance();
    }

    /** Seats in the bison's frame (left, up, forward), blocks: the driver on the head, three in the saddle. */
    static final double[][] SEATS = {
            {0.0, 2.35, 2.45},
            {0.55, 2.55, 0.45},
            {-0.55, 2.55, 0.45},
            {0.0, 2.55, -0.55},
    };

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        if (!hasPassenger(passenger)) return;
        int seat = seatOf(passenger);
        double[] s = SEATS[Math.min(seat, SEATS.length - 1)];
        float yaw = yBodyRot * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(yaw), fz = Mth.cos(yaw);
        double lx = Mth.cos(yaw), lz = Mth.sin(yaw);
        double scale = isBaby() ? 0.42 : 1.0;
        double x = getX() + (lx * s[0] + fx * s[2]) * scale;
        double z = getZ() + (lz * s[0] + fz * s[2]) * scale;
        double y = getY() + s[1] * scale + passenger.getMyRidingOffset();
        move.accept(passenger, x, y, z);
    }

    /** Seat index: the owner always takes the head; everyone else fills the saddle in order. */
    int seatOf(Entity passenger) {
        LivingEntity driver = getControllingPassenger();
        if (passenger == driver) return 0;
        List<Entity> others = new ArrayList<>(getPassengers());
        if (driver != null) others.remove(driver);
        return 1 + Math.max(0, others.indexOf(passenger));
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        super.tickRidden(player, input);
        float diff = Mth.wrapDegrees(player.getYRot() - getYRot());
        setYRot(getYRot() + Mth.clamp(diff, -TURN_RATE, TURN_RATE));
        yRotO = getYRot();
        setXRot(0);
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 input) {
        float forward = player.zza < 0 ? player.zza * 0.4f : player.zza;
        return new Vec3(player.xxa * 0.3f, 0, forward);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    @Override
    public void travel(Vec3 input) {
        LivingEntity controller = getControllingPassenger();
        if (controller instanceof Player rider && isAlive() && isControlledByLocalInstance()) {
            FlightModel.Input in = testDriven ? testInput : new FlightModel.Input(rider.zza, rider.xxa,
                    RiderInput.ascend(rider), RiderInput.descend(rider));
            boolean airborne = !onGround() && !isInWater();
            if (!steeringAirborne && airborne && getDeltaMovement().y < -0.15) steeringAirborne = true; // walked off a cliff
            if (!steeringAirborne && in.ascend() && (onGround() || isInWater())) {
                steeringAirborne = true;
                Vec3 v = getDeltaMovement();
                setDeltaMovement(v.x, 0.55, v.z);
            }
            if (steeringAirborne) {
                Vec3 v = getDeltaMovement();
                double[] n = FlightModel.step(v.x, v.y, v.z, in, getYRot(), rider.getXRot(),
                        FlightModel.Params.FLYING_BISON);
                setDeltaMovement(n[0], n[1], n[2]);
                move(MoverType.SELF, getDeltaMovement());
                if (horizontalCollision) {
                    Vec3 c = getDeltaMovement();
                    setDeltaMovement(c.x * 0.5, Math.max(c.y, 0.12), c.z * 0.5);
                }
                resetFallDistance();
                if (FlightModel.shouldLand(onGround(), getDeltaMovement().y, in)) steeringAirborne = false;
                calculateEntityAnimation(true);
                return;
            }
        } else {
            steeringAirborne = false;
        }
        super.travel(input);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!level().isClientSide && getControllingPassenger() == null && isFlying()) setNoGravity(true);
    }

    // ------------------------------------------------------------------ GameTest seam

    /** Steers the bison on the server as a driver's client would (GameTests only). */
    public void setTestDriven(boolean driven, FlightModel.Input input) {
        this.testDriven = driven;
        this.testInput = input == null ? FlightModel.Input.NONE : input;
    }

    public boolean steeringAirborne() { return steeringAirborne; }

    /** Sets the ticks until the next shed tuft of fur (GameTests). */
    public void setFurTime(int ticks) {
        this.furTime = ticks;
    }

    /** The tail-slam shockwave without its windup; returns how many were knocked back. */
    public int tailSlam(LivingEntity attacker) {
        return BisonGoals.slamNow(this, attacker);
    }

    // ------------------------------------------------------------------ life, death, data

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && level() instanceof ServerLevel server) {
            BisonBond.get(server.getServer()).release(getUUID());
            if (isSaddled()) spawnAtLocation(Items.SADDLE);
        }
        super.die(source);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason == RemovalReason.UNLOADED_TO_CHUNK && level() instanceof ServerLevel server && isTame()) {
            BisonBond.get(server.getServer()).update(getUUID(), server.dimension(), blockPosition());
        }
        super.remove(reason);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        FlyingBisonEntity calf = CreatureEntities.FLYING_BISON.get().create(level);
        if (calf != null) calf.setAge(CALF_AGE);
        return calf;
    }

    @Override
    public void setBaby(boolean baby) {
        setAge(baby ? CALF_AGE : 0);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        if (data == null) data = new AgeableMobGroupData(0.3f);
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, data, tag);
        if (isBaby()) setAge(CALF_AGE);
        home = blockPosition();
        return out;
    }

    /** Spawn rule: high, open ground with sky above (mountain peaks, spec section 2). */
    public static boolean checkSpawnRules(EntityType<FlyingBisonEntity> type, LevelAccessor level, MobSpawnType reason,
                                          BlockPos pos, RandomSource random) {
        if (reason == MobSpawnType.SPAWN_EGG || reason == MobSpawnType.COMMAND) return true;
        return pos.getY() >= 90 && level.canSeeSky(pos) && level.getBlockState(pos.below()).isSolid()
                && level.getRawBrightness(pos, 0) > 8;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Saddled", isSaddled());
        tag.putBoolean("Flying", isFlying());
        tag.putInt("Trust", trust);
        tag.putInt("FurTime", furTime);
        if (home != null) tag.putLong("Home", home.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setSaddled(tag.getBoolean("Saddled"));
        this.entityData.set(FLYING, tag.getBoolean("Flying"));
        setNoGravity(tag.getBoolean("Flying"));
        trust = tag.getInt("Trust");
        if (tag.contains("FurTime")) furTime = tag.getInt("FurTime");
        if (tag.contains("Home")) home = BlockPos.of(tag.getLong("Home"));
    }

    // ------------------------------------------------------------------ sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return CreatureSounds.get(isBaby() ? "creature.flying_bison.calf_ambient" : "creature.flying_bison.ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return CreatureSounds.get("creature.flying_bison.hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return CreatureSounds.get("creature.flying_bison.death");
    }

    @Override
    protected float getSoundVolume() {
        return isBaby() ? 1.0f : 2.0f;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    public void playAmbientSound() {
        super.playAmbientSound();
        if (!level().isClientSide) level().broadcastEntityEvent(this, EVENT_GROAN);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(2.0, 0.5, 2.0);
    }
}
