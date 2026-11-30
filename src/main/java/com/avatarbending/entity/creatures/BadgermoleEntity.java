package com.avatarbending.entity.creatures;

import com.avatarbending.core.creatures.BadgermoleLesson;
import com.avatarbending.core.creatures.BadgermoleRules;
import com.avatarbending.core.creatures.BadgermoleRules.Mood;
import com.avatarbending.registry.CreatureSounds;
import com.avatarbending.world.earth.EarthBlockTags;
import com.avatarbending.core.earth.EarthMatter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The badgermole (creatures spec 3.3; earth spec "Badgermole", "Badgermoles and music" and the
 * master gate): an enormous, blind, tunnelling earthbender of the deep.
 *
 * <ul>
 *   <li><b>Blind, it hears vibration</b> ({@link BadgermoleVibrations}): walking, sprinting,
 *       jumping or bending within 12 blocks is heard; a crouching or still player is not.</li>
 *   <li><b>Temper</b> ({@link BadgermoleRules#next}): a wild badgermole that hears a player within
 *       6 blocks rears up and growls, then charges and claws. <b>Music</b> (a jukebox playing, a
 *       note block, a goat horn within 16 blocks) makes it tranquil for five minutes.</li>
 *   <li><b>Taming</b>: while tranquil, a root vegetable tames it 1 time in 4. Tame: follows its
 *       owner, saddle-rideable, <b>tunnels</b> 3 x 3 through earth matter ahead while ridden
 *       forward (never ores, block entities, bedrock or obsidian; no drops; mobGriefing),
 *       <b>paves</b> grass and dirt to path on the surface, and unridden <b>clears debris</b>.</li>
 *   <li><b>The lesson</b> (ruling C-4): it approaches and sniffs a still player; 60 s of stillness
 *       fires {@link BadgermoleLessonEvent}. Nothing is granted here.</li>
 *   <li><b>Wild tunnelling</b>: underground it now and then digs a short new passage and refills
 *       its previous one with stone.</li>
 * </ul>
 */
public class BadgermoleEntity extends TamableAnimal {
    public static final TagKey<Item> FOOD = TagKey.create(Registries.ITEM,
            ResourceLocation.tryBuild("avatarbending", "badgermole_food"));
    /** Item piles a tame badgermole pushes back into the ground. */
    public static final TagKey<Item> DEBRIS = TagKey.create(Registries.ITEM,
            ResourceLocation.tryBuild("avatarbending", "badgermole_debris"));

    public static final byte EVENT_WARN = 70;
    public static final byte EVENT_SWIPE = 71;
    public static final byte EVENT_PACIFY = 72;
    public static final byte EVENT_DIG = 73;

    /** Ticks between two tunnel slices of a ridden badgermole (rate limit). */
    public static final int TUNNEL_INTERVAL = 8;
    /** How far ahead of its centre a slice is bent (blocks). */
    public static final double TUNNEL_AHEAD = 1.75;
    public static final double DEBRIS_RANGE = 6.0;
    /** Riders sit on the hump. */
    static final double SEAT_HEIGHT = 1.72;

    private static final EntityDataAccessor<Boolean> SADDLED =
            SynchedEntityData.defineId(BadgermoleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> MOOD =
            SynchedEntityData.defineId(BadgermoleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SNIFFING =
            SynchedEntityData.defineId(BadgermoleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DIGGING =
            SynchedEntityData.defineId(BadgermoleEntity.class, EntityDataSerializers.BOOLEAN);

    // client animation states (read by the model)
    public final AnimationState idleState = new AnimationState();
    public final AnimationState sniffState = new AnimationState();
    public final AnimationState digState = new AnimationState();
    public final AnimationState tranquilState = new AnimationState();
    public final AnimationState warnState = new AnimationState();
    public final AnimationState swipeState = new AnimationState();

    private int tranquilTicks;
    private int moodTicks;
    private int unheardTicks;
    @Nullable private Player trespasser;
    private int tunnelCooldown;
    private int digTicks;
    private int wildDigCooldown;
    private int jukeboxCheck;
    private final List<BlockPos> lastPassage = new ArrayList<>();

    public BadgermoleEntity(EntityType<? extends BadgermoleEntity> type, Level level) {
        super(type, level);
        this.setMaxUpStep(1.0f);
        this.wildDigCooldown = nextWildDig(this.random);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 60.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    private static int nextWildDig(RandomSource random) {
        return 2400 + random.nextInt(3600); // every two to five minutes
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SADDLED, false);
        this.entityData.define(MOOD, Mood.CALM.ordinal());
        this.entityData.define(SNIFFING, false);
        this.entityData.define(DIGGING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new BadgermoleGoals.Warn(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.45, true) {
            @Override public boolean canUse() { return mood() == Mood.HOSTILE && super.canUse(); }

            @Override public boolean canContinueToUse() { return mood() == Mood.HOSTILE && super.canContinueToUse(); }
        });
        this.goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.1, 8f, 3f, false));
        this.goalSelector.addGoal(4, new BadgermoleGoals.ApproachStill(this));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6) {
            @Override public boolean canUse() { return !isSniffing() && super.canUse(); }
        });
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    // ------------------------------------------------------------------ state

    public boolean isSaddled() { return this.entityData.get(SADDLED); }

    public void setSaddled(boolean saddled) { this.entityData.set(SADDLED, saddled); }

    public Mood mood() {
        int i = this.entityData.get(MOOD);
        return Mood.values()[Mth.clamp(i, 0, Mood.values().length - 1)];
    }

    private void setMood(Mood m) {
        if (m != mood()) moodTicks = 0;
        this.entityData.set(MOOD, m.ordinal());
    }

    public boolean isTranquil() { return tranquilTicks > 0; }

    public int tranquilTicks() { return tranquilTicks; }

    public boolean isSniffing() { return this.entityData.get(SNIFFING); }

    public boolean isDigging() { return this.entityData.get(DIGGING); }

    @Nullable Player trespasser() { return trespasser; }

    /** Music reached it (spec 3.3): tranquil for five minutes, no aggression. Server side. */
    public void pacify() {
        if (level().isClientSide) return;
        boolean was = isTranquil();
        tranquilTicks = BadgermoleRules.TRANQUIL_TICKS;
        trespasser = null;
        setTarget(null);
        setMood(Mood.TRANQUIL);
        if (!was) {
            level().broadcastEntityEvent(this, EVENT_PACIFY);
            playSound(CreatureSounds.get("creature.badgermole.hum"), 1.6f, 1.0f);
        }
    }

    /** Whether this badgermole hears {@code player} now (spec 3.3; vibrations as tracked). */
    public boolean hears(Player player) {
        long now = level().getGameTime();
        for (BadgermoleVibrations.Listener l : BadgermoleVibrations.near(level(), position(), BadgermoleRules.HEARING_RANGE)) {
            if (l.player() == player) return l.heardFrom(position(), now);
        }
        return false;
    }

    // ------------------------------------------------------------------ ticking

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (tranquilTicks > 0) tranquilTicks--;
        moodTicks++;
        if (tunnelCooldown > 0) tunnelCooldown--;
        if (digTicks > 0 && --digTicks == 0) this.entityData.set(DIGGING, false);
        if (--jukeboxCheck <= 0) {
            jukeboxCheck = 40;
            if (jukeboxPlayingNearby()) pacify();
        }
        senseAndTemper();
        Player rider = getControllingPassenger() instanceof Player p ? p : null;
        if (rider != null) {
            if (rider.zza > 0 && tunnelCooldown <= 0 && tunnelStep() > 0) tunnelCooldown = TUNNEL_INTERVAL;
            if (getDeltaMovement().horizontalDistanceSqr() > 1e-4 || rider.zza > 0) pave();
        } else if (isTame()) {
            if (tickCount % 20 == 0) clearDebris();
        } else if (mood() == Mood.CALM && !isSniffing() && --wildDigCooldown <= 0) {
            wildDigCooldown = nextWildDig(random);
            if (!level().canSeeSky(blockPosition().above(2))) digWildPassage(Direction.from2DDataValue(random.nextInt(4)));
        }
    }

    /** Hearing, the lesson and the temper, once per tick. */
    private void senseAndTemper() {
        long now = level().getGameTime();
        Vec3 me = position();
        List<BadgermoleVibrations.Listener> near = BadgermoleVibrations.near(level(), me, BadgermoleRules.HEARING_RANGE);
        Player closestHeard = null;
        double best = Double.MAX_VALUE;
        boolean targetHeard = false;
        Mood mood = mood();
        boolean calm = mood == Mood.CALM || mood == Mood.TRANQUIL;
        boolean sniffing = false;
        for (BadgermoleVibrations.Listener l : near) {
            Player p = l.player();
            if (p == null) continue;
            double d = p.position().distanceTo(me);
            boolean heard = l.heardFrom(me, now);
            if (heard && p == (trespasser != null ? trespasser : getTarget())) targetHeard = true;
            if (heard && d <= BadgermoleRules.WARN_RANGE && !p.isCreative() && d < best) {
                best = d;
                closestHeard = p;
            }
            // the lesson: a still player beside a calm, sniffing badgermole
            if (calm && d <= BadgermoleLesson.RANGE && l.still(now)) {
                sniffing = true;
                getLookControl().setLookAt(p, 20f, 20f);
                if (l.lesson().countStill(now)) {
                    MinecraftForge.EVENT_BUS.post(new BadgermoleLessonEvent(p, this));
                }
            }
        }
        if (sniffing != isSniffing()) this.entityData.set(SNIFFING, sniffing);
        if (sniffing && tickCount % 50 == 0) playSound(CreatureSounds.get("creature.badgermole.sniff"), 1.0f, 0.9f + random.nextFloat() * 0.2f);

        unheardTicks = targetHeard ? 0 : unheardTicks + 1;
        LivingEntity target = mood == Mood.WARNING ? trespasser : getTarget();
        boolean targetValid = target != null && target.isAlive() && target.distanceTo(this) < 16
                && unheardTicks < BadgermoleRules.LOSE_TARGET_TICKS
                && !(target instanceof Player p && (p.isCreative() || p.isSpectator()));
        Mood next = BadgermoleRules.next(mood, moodTicks, isTranquil(), isTame(), closestHeard != null, targetValid);
        if (next == mood) return;
        switch (next) {
            case WARNING -> warn(closestHeard);
            case HOSTILE -> {
                LivingEntity t = trespasser != null && trespasser.isAlive() ? trespasser : closestHeard;
                setMood(Mood.HOSTILE);
                setTarget(t);
                unheardTicks = 0;
            }
            case CALM, TRANQUIL -> {
                setMood(next);
                trespasser = null;
                setTarget(null);
            }
        }
    }

    /** Rears up and growls at {@code at} (the warning before a charge). Server side. */
    public void warn(@Nullable LivingEntity at) {
        setMood(Mood.WARNING);
        trespasser = at instanceof Player p ? p : null;
        unheardTicks = 0;
        getNavigation().stop();
        level().broadcastEntityEvent(this, EVENT_WARN);
        playSound(CreatureSounds.get("creature.badgermole.growl"), 2.0f, 0.95f + random.nextFloat() * 0.1f);
    }

    /** True while a jukebox within the music range is playing a record. */
    private boolean jukeboxPlayingNearby() {
        int r = (int) BadgermoleRules.MUSIC_RANGE;
        BlockPos me = blockPosition();
        double r2 = BadgermoleRules.MUSIC_RANGE * BadgermoleRules.MUSIC_RANGE;
        for (int cx = (me.getX() - r) >> 4; cx <= (me.getX() + r) >> 4; cx++) {
            for (int cz = (me.getZ() - r) >> 4; cz <= (me.getZ() + r) >> 4; cz++) {
                if (!level().hasChunk(cx, cz)) continue;
                LevelChunk chunk = level().getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof JukeboxBlockEntity jb && jb.isRecordPlaying()
                            && be.getBlockPos().distSqr(me) <= r2) return true;
                }
            }
        }
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) tickAnimationStates();
    }

    private void tickAnimationStates() {
        boolean tranquil = mood() == Mood.TRANQUIL;
        boolean digging = isDigging();
        boolean sniffing = isSniffing() && !digging;
        tranquilState.animateWhen(tranquil && !digging && !sniffing, tickCount);
        digState.animateWhen(digging, tickCount);
        sniffState.animateWhen(sniffing, tickCount);
        idleState.animateWhen(!tranquil && !digging && !sniffing, tickCount);
    }

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case EVENT_WARN -> { swipeState.stop(); warnState.start(tickCount); }
            case EVENT_SWIPE -> swipeState.start(tickCount);
            case EVENT_PACIFY -> {
                warnState.stop();
                for (int i = 0; i < 6; i++) {
                    level().addParticle(ParticleTypes.NOTE, getRandomX(1.0), getY() + 2.2, getRandomZ(1.0),
                            random.nextInt(24) / 24.0, 0, 0);
                }
            }
            case EVENT_DIG -> {
                Vec3 f = Vec3.directionFromRotation(0, getYRot());
                BlockState dust = Blocks.DIRT.defaultBlockState();
                for (int i = 0; i < 12; i++) {
                    level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, dust),
                            getX() + f.x * 1.6 + (random.nextDouble() - 0.5) * 2, getY() + random.nextDouble() * 1.5,
                            getZ() + f.z * 1.6 + (random.nextDouble() - 0.5) * 2, 0, 0.1, 0);
                }
            }
            default -> super.handleEntityEvent(id);
        }
    }

    // ------------------------------------------------------------------ earth: tunnels, paths, debris

    /** True when a badgermole may bend {@code pos} away (spec 3.3; earth matter, ores stand). */
    public boolean canTunnel(BlockPos pos) {
        BlockState s = level().getBlockState(pos);
        boolean earth = !s.isAir() && EarthBlockTags.of(level(), pos, s) == EarthMatter.Bendability.BENDABLE
                && !s.is(Tags.Blocks.GLASS);
        return BadgermoleRules.canTunnel(new BadgermoleRules.BlockFacts(s.isAir(), earth, s.is(Tags.Blocks.ORES),
                s.hasBlockEntity() || level().getBlockEntity(pos) != null, s.is(EarthBlockTags.UNBENDABLE)
                        || s.is(Blocks.BEDROCK) || s.is(Blocks.OBSIDIAN),
                s.getDestroySpeed(level(), pos)));
    }

    private boolean mobGriefing() {
        return ForgeEventFactory.getMobGriefingEvent(level(), this);
    }

    /**
     * One tunnelling step of a ridden badgermole: bends the two 3 x 3 slices ahead (room for its
     * long snout) out of the way, with no drops. Returns how many blocks were removed; 0 when
     * mobGriefing is off.
     */
    public int tunnelStep() {
        if (level().isClientSide || !mobGriefing()) return 0;
        int removed = 0;
        for (double ahead : new double[]{TUNNEL_AHEAD, TUNNEL_AHEAD + 1.0}) {
            for (int[] c : BadgermoleRules.slice(getX(), getY(), getZ(), getYRot(), ahead)) {
                BlockPos pos = new BlockPos(c[0], c[1], c[2]);
                if (canTunnel(pos)) {
                    level().destroyBlock(pos, false, this);
                    removed++;
                }
            }
        }
        if (removed > 0) diggingFx();
        return removed;
    }

    private void diggingFx() {
        this.entityData.set(DIGGING, true);
        digTicks = 16;
        level().broadcastEntityEvent(this, EVENT_DIG);
        if (tickCount % 3 == 0 || digTicks == 16) {
            playSound(CreatureSounds.get("creature.badgermole.dig"), 1.4f, 0.9f + random.nextFloat() * 0.2f);
        }
    }

    /** On the surface, grass and dirt under a ridden badgermole's path become dirt path. */
    public int pave() {
        if (level().isClientSide || !mobGriefing()) return 0;
        BlockPos under = BlockPos.containing(getX(), getY() - 0.5, getZ());
        if (!level().canSeeSky(under.above(3))) return 0;
        int paved = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos p = under.offset(dx, 0, dz);
                BlockState s = level().getBlockState(p);
                if ((s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT)) && level().getBlockState(p.above()).isAir()) {
                    level().setBlockAndUpdate(p, Blocks.DIRT_PATH.defaultBlockState());
                    paved++;
                }
            }
        }
        return paved;
    }

    /** A tame, unridden badgermole pushes cobblestone, gravel and dirt piles back into the ground. */
    public int clearDebris() {
        if (!(level() instanceof ServerLevel server)) return 0;
        List<ItemEntity> piles = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(DEBRIS_RANGE),
                i -> i.isAlive() && i.getItem().is(DEBRIS));
        for (ItemEntity pile : piles) {
            BlockState dust = pile.getItem().getItem() instanceof BlockItem bi ? bi.getBlock().defaultBlockState()
                    : Blocks.DIRT.defaultBlockState();
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, dust), pile.getX(), pile.getY() + 0.2,
                    pile.getZ(), 18, 0.3, 0.15, 0.3, 0.05);
            server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pile.getX(), pile.getY(), pile.getZ(), 2, 0.2, 0.05, 0.2, 0.0);
            pile.discard();
        }
        if (!piles.isEmpty()) {
            level().playSound(null, this, SoundEvents.GRAVEL_BREAK, SoundSource.NEUTRAL, 1.0f, 0.7f);
            this.entityData.set(DIGGING, true);
            digTicks = 20;
        }
        return piles.size();
    }

    /**
     * A wild badgermole reshapes its tunnels (spec 3.3): digs a 4-8 block passage toward
     * {@code dir} and refills its previous passage with stone. mobGriefing and earth matter only.
     * Returns the number of blocks dug.
     */
    public int digWildPassage(Direction dir) {
        if (level().isClientSide || !mobGriefing()) return 0;
        int length = 4 + random.nextInt(5);
        float yaw = dir.toYRot();
        List<BlockPos> dug = new ArrayList<>();
        for (int i = 0; i < length; i++) {
            int removedHere = 0, blocked = 0;
            for (int[] c : BadgermoleRules.slice(getX(), getY(), getZ(), yaw, TUNNEL_AHEAD + i)) {
                BlockPos pos = new BlockPos(c[0], c[1], c[2]);
                if (level().getBlockState(pos).isAir()) continue;
                if (canTunnel(pos)) {
                    level().destroyBlock(pos, false, this);
                    dug.add(pos);
                    removedHere++;
                } else {
                    blocked++;
                }
            }
            if (removedHere == 0 && blocked > 0) break;
        }
        // the old passage closes behind it
        for (BlockPos old : lastPassage) {
            if (dug.contains(old) || !level().getBlockState(old).isAir()) continue;
            if (!level().getEntities((Entity) null, new AABB(old), e -> true).isEmpty()) continue;
            level().setBlockAndUpdate(old, Blocks.STONE.defaultBlockState());
        }
        lastPassage.clear();
        lastPassage.addAll(dug);
        if (!dug.isEmpty()) diggingFx();
        return dug.size();
    }

    List<BlockPos> lastPassage() { return lastPassage; }

    // ------------------------------------------------------------------ interaction

    @Override
    public boolean isFood(ItemStack stack) {
        return false; // no breeding; root vegetables tame (see mobInteract)
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean owner = isTame() && isOwnedBy(player);
        if (stack.is(Items.SADDLE) && owner && !isSaddled()) {
            if (!level().isClientSide) {
                setSaddled(true);
                if (!player.getAbilities().instabuild) stack.shrink(1);
                level().playSound(null, this, SoundEvents.HORSE_SADDLE, SoundSource.NEUTRAL, 1.0f, 0.7f);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (stack.is(FOOD)) {
            if (!level().isClientSide) {
                if (isTame()) {
                    if (getHealth() < getMaxHealth()) {
                        heal(6f);
                        if (!player.getAbilities().instabuild) stack.shrink(1);
                        gameEvent(GameEvent.EAT, this);
                    }
                } else {
                    feed(player, stack);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (owner && isSaddled() && !player.isSecondaryUseActive() && !isVehicle()) {
            if (!level().isClientSide) {
                player.setYRot(getYRot());
                player.setXRot(getXRot());
                player.startRiding(this);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    /**
     * A root vegetable offered to a wild badgermole (spec 3.3): only a tranquil one eats, and it is
     * tamed 1 time in 4. Returns whether it was tamed. Server side.
     */
    public boolean feed(Player player, ItemStack stack) {
        if (isTame() || level().isClientSide) return false;
        if (!isTranquil()) {
            player.displayClientMessage(Component.translatable("message.avatarbending.badgermole.restless"), true);
            return false;
        }
        if (!player.getAbilities().instabuild) stack.shrink(1);
        gameEvent(GameEvent.EAT, this);
        playSound(SoundEvents.GENERIC_EAT, 1.0f, 0.6f);
        if (BadgermoleRules.tames(true, random.nextInt(4)) && !ForgeEventFactory.onAnimalTame(this, player)) {
            tame(player);
            setOrderedToSit(false);
            setTarget(null);
            setMood(Mood.TRANQUIL);
            level().broadcastEntityEvent(this, (byte) 7); // taming hearts
            playSound(CreatureSounds.get("creature.badgermole.hum"), 1.6f, 1.1f);
            return true;
        }
        level().broadcastEntityEvent(this, (byte) 6); // smoke: not yet
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && source.getEntity() instanceof Player p) {
            BadgermoleVibrations.failLesson(p);
            if (!isTame() && !p.isCreative()) {
                tranquilTicks = 0;
                setMood(Mood.HOSTILE);
                trespasser = p;
                setTarget(p);
                unheardTicks = 0;
            }
        }
        return hurt;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        level().broadcastEntityEvent(this, EVENT_SWIPE);
        return super.doHurtTarget(target);
    }

    // ------------------------------------------------------------------ riding

    @Override
    @Nullable
    public LivingEntity getControllingPassenger() {
        if (!isTame() || !isSaddled()) return null;
        for (Entity e : getPassengers()) {
            if (e instanceof Player p && isOwnedBy(p)) return p;
        }
        return null;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty() && isTame() && isSaddled();
    }

    /** By UUID, so a GameTest player (not in the level's player list) still counts. */
    @Override
    public boolean isOwnedBy(LivingEntity entity) {
        java.util.UUID owner = getOwnerUUID();
        return owner != null && entity != null && owner.equals(entity.getUUID());
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        if (!hasPassenger(passenger)) return;
        float yaw = yBodyRot * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(yaw), fz = Mth.cos(yaw);
        move.accept(passenger, getX() + fx * 0.15, getY() + SEAT_HEIGHT + passenger.getMyRidingOffset(), getZ() + fz * 0.15);
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        super.tickRidden(player, input);
        float diff = Mth.wrapDegrees(player.getYRot() - getYRot());
        setYRot(getYRot() + Mth.clamp(diff, -5f, 5f));
        yRotO = getYRot();
        setXRot(0);
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 input) {
        float forward = player.zza < 0 ? player.zza * 0.35f : player.zza;
        return new Vec3(player.xxa * 0.25f, 0, forward);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED) * 0.9f;
    }

    // ------------------------------------------------------------------ life, death, data

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && isSaddled()) spawnAtLocation(Items.SADDLE);
        super.die(source);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }

    @Override
    public boolean canMate(net.minecraft.world.entity.animal.Animal other) {
        return false;
    }

    /** Spawn rule: deep underground, no sky, on solid ground (spec section 2: y < 50). */
    public static boolean checkSpawnRules(EntityType<BadgermoleEntity> type, LevelAccessor level, MobSpawnType reason,
                                          BlockPos pos, RandomSource random) {
        if (reason == MobSpawnType.SPAWN_EGG || reason == MobSpawnType.COMMAND) return true;
        return pos.getY() < 50 && !level.canSeeSky(pos) && level.getBlockState(pos.below()).isSolid()
                && level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Saddled", isSaddled());
        tag.putInt("Tranquil", tranquilTicks);
        tag.putInt("WildDig", wildDigCooldown);
        long[] passage = new long[lastPassage.size()];
        for (int i = 0; i < passage.length; i++) passage[i] = lastPassage.get(i).asLong();
        tag.put("LastPassage", new LongArrayTag(passage));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setSaddled(tag.getBoolean("Saddled"));
        tranquilTicks = tag.getInt("Tranquil");
        if (tranquilTicks > 0) this.entityData.set(MOOD, Mood.TRANQUIL.ordinal());
        if (tag.contains("WildDig")) wildDigCooldown = tag.getInt("WildDig");
        lastPassage.clear();
        if (tag.contains("LastPassage", Tag.TAG_LONG_ARRAY)) {
            for (long l : tag.getLongArray("LastPassage")) lastPassage.add(BlockPos.of(l));
        }
    }

    // ------------------------------------------------------------------ sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return CreatureSounds.get(isTranquil() ? "creature.badgermole.hum" : "creature.badgermole.sniff");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return CreatureSounds.get("creature.badgermole.hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return CreatureSounds.get("creature.badgermole.death");
    }

    @Override
    protected float getSoundVolume() {
        return 1.8f;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(1.5, 0.5, 1.5);
    }
}
