package com.avatarbending.entity;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxEmitter;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.HitTracker;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Base entity for anything a bending ability flies, floats or persists in the world with real
 * collision, damage and multiplayer sync (master spec 5.2: "base entity for anything that flies,
 * floats or persists"; constructs "are real server-side entities... so they collide, damage,
 * interact with the world and work in multiplayer"). Element-agnostic (R-HIT): the base never
 * decides what kind of damage it deals - the caller passes the {@link DamageSource} (fire
 * constructs pass {@code FireDamage.source(level, this, owner)}) - so water, earth and air
 * constructs reuse it unchanged. Concrete constructs extend this and implement
 * {@link #constructTick()}.
 *
 * <p><b>Server-only logic.</b> {@link #tick()} does nothing on the client beyond the vanilla
 * entity upkeep: the server decides everything (motion, collision, damage, expiry) and vanilla
 * tracking sends the position to viewers. Visuals are NOT drawn by an entity renderer: the
 * renderer is a no-op ({@code client.ConstructRenderers}); the look arrives through the VfxSpec
 * seam via {@link #vfx()} (R-C).
 *
 * <p><b>Lifetime.</b> {@code life} counts down once per server tick; at zero {@link #onExpire()}
 * runs and the entity is discarded. A subclass may {@code discard()} earlier (a projectile that
 * hit something).
 *
 * <p><b>Owner.</b> Stored as a UUID (so it saves and survives a reload) plus a transient
 * reference to the live {@link ServerPlayer}. {@link #owner()} prefers that reference while the
 * player object is still in the world, and otherwise looks the UUID up in the player list - which
 * is what makes it correct both for a connected player (the reference) and after a relog or world
 * reload (a fresh {@code ServerPlayer} object under the same UUID). A construct whose owner is
 * gone (offline) simply has {@code owner() == null}: it still expires through {@code life}.
 *
 * <p><b>Save and reload.</b> A construct persists: {@code Life}, {@code Owner} and
 * {@code Ability} are written to NBT and restored, so a chunk that unloads with a construct in it
 * brings it back with its remaining life instead of leaving a half-state. Subclasses add their
 * own fields in {@link #addAdditionalSaveData}/{@link #readAdditionalSaveData} (calling super).
 * An owner-less construct after a reload (the owner is offline) just runs out its life.
 *
 * <p>Not pickable (it cannot be punched or targeted), not attackable, not pushable, no gravity.
 */
public abstract class BendingConstruct extends Entity {

    protected int life;
    @Nullable private UUID ownerId;
    /** The live owner object while it is still in the world; never saved. See the class javadoc. */
    @Nullable private transient ServerPlayer ownerRef;
    @Nullable private ResourceLocation abilityId;
    private final HitTracker hitTracker = new HitTracker();

    protected BendingConstruct(EntityType<? extends BendingConstruct> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    /**
     * Creates, configures and adds a construct. {@code beforeAdd} runs after
     * {@link #configure} and before the entity joins the level, so a subclass can set its own
     * state first (the add-entity packet is built from the entity as it is at the moment it
     * joins).
     */
    public static <T extends BendingConstruct> T spawn(ServerLevel level, EntityType<T> type,
                                                        ServerPlayer owner, ResourceLocation abilityId,
                                                        Vec3 pos, int lifeTicks,
                                                        Consumer<? super T> beforeAdd) {
        T entity = type.create(level);
        if (entity == null) throw new IllegalStateException("Failed to create construct: " + type);
        entity.configure(owner, abilityId, lifeTicks);
        entity.setPos(pos.x, pos.y, pos.z);
        beforeAdd.accept(entity);
        if (!level.addFreshEntity(entity)) {
            AvatarBending.LOGGER.warn("Construct {} for {} was refused by the level (UUID in use, removed or join event cancelled) at {}",
                    type, abilityId, pos);
        }
        return entity;
    }

    /** {@link #spawn(ServerLevel, EntityType, ServerPlayer, ResourceLocation, Vec3, int, Consumer)}
     *  without any subclass set-up. */
    public static <T extends BendingConstruct> T spawn(ServerLevel level, EntityType<T> type,
                                                        ServerPlayer owner, ResourceLocation abilityId,
                                                        Vec3 pos, int lifeTicks) {
        return spawn(level, type, owner, abilityId, pos, lifeTicks, e -> {});
    }

    public void configure(ServerPlayer owner, ResourceLocation abilityId, int lifeTicks) {
        this.ownerRef = owner;
        this.ownerId = owner.getUUID();
        this.abilityId = abilityId;
        this.life = lifeTicks;
    }

    /** The casting player if they are online (see the class javadoc), else null. */
    @Nullable
    protected ServerPlayer owner() {
        if (ownerRef != null && !ownerRef.isRemoved()) return ownerRef;
        if (ownerId == null || level().getServer() == null) return null;
        ServerPlayer online = level().getServer().getPlayerList().getPlayer(ownerId);
        if (online != null) ownerRef = online;
        return online;
    }

    /** True if {@code other} is this construct's owner, by UUID - so it also holds for a
     *  player object that was re-created after a relog. */
    protected boolean isOwner(Entity other) {
        return ownerId != null && ownerId.equals(other.getUUID());
    }

    /** Remaining server ticks of life. */
    public int lifeTicks() { return life; }

    /** Combat clash seam: removes {@code fraction} (0-1) of the remaining life (a body that swallowed another is weaker). */
    public void trimLife(double fraction) {
        if (!(fraction > 0.0)) return;
        life = (int) Math.floor(life * (1.0 - Math.min(1.0, fraction)));
    }

    /** Combat clash seam: makes sure at least {@code ticks} of life remain (a struggle holds both bodies). */
    public void extendLife(int ticks) {
        if (life < ticks) life = ticks;
    }

    /** The ability this construct belongs to (stamped on its VFX packets), or null if never set. */
    @Nullable
    public ResourceLocation abilityId() { return abilityId; }

    /** The owner's UUID, or null for an ownerless construct. */
    @Nullable
    public UUID ownerId() { return ownerId; }

    /**
     * The construct emitter for this entity (Plan 1D F4): the only way a construct draws
     * anything. Effects reach every player tracking the construct, plus the owner when the owner
     * is not tracking it. Call it BEFORE {@code discard()}: once the entity is removed it has no
     * viewers and nothing is sent.
     */
    protected VfxEmitter vfx() {
        ResourceLocation id = abilityId != null ? abilityId : typeId();
        return ServerVfxEmitter.forEntity(this, owner(), id);
    }

    private ResourceLocation typeId() {
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(getType());
        return key != null ? key : new ResourceLocation(AvatarBending.MODID, "construct");
    }

    protected abstract void constructTick();

    protected void onExpire() {}

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (life-- <= 0) {
            onExpire();
            discard();
            return;
        }
        constructTick();
    }

    /**
     * Damages every living entity in {@code box} once each over this construct's whole life,
     * excluding the owner, dead entities and spectators. The caller supplies the damage source
     * (R-HIT) - the base is element-agnostic. Two separate single-pass steps on purpose:
     * combining the alive/owner filter with the {@link HitTracker} dedup in one lambda risks
     * Minecraft's collision query evaluating the predicate more than once per candidate, which
     * would corrupt the hit count.
     *
     * @return the entities that were hurt this call (not those already hit earlier).
     */
    protected List<LivingEntity> hitOnce(AABB box, float damage, DamageSource source) {
        List<LivingEntity> candidates = level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && !e.isSpectator() && !isOwner(e));
        List<LivingEntity> fresh = candidates.stream()
                .filter(e -> hitTracker.tryHit(e.getUUID()))
                .toList();
        for (LivingEntity target : fresh) {
            target.hurt(source, damage);
        }
        return fresh;
    }

    /**
     * Hurts one specific target, at most once over this construct's life (shared dedup with
     * {@link #hitOnce}). For constructs that resolve their own target - a projectile hits the
     * first thing in its path - rather than sweeping a box.
     *
     * @return whether the hit LANDED: false if this construct had already hit {@code target}, and
     *         also false if the target refused the damage ({@code LivingEntity.hurt} returned false:
     *         PvP off or same-team friendly fire off, spawn invulnerability, a shield, a claim mod
     *         cancelling {@code LivingAttackEvent}, Fire Resistance against fire damage, fire
     *         immunity). Callers must gate any side effect of the hit (ignition, knockback, ...) on
     *         this, exactly as vanilla's {@code SmallFireball} does - a refused hit does nothing.
     */
    protected boolean damageOnce(LivingEntity target, float damage, DamageSource source) {
        return damageOnce(target, target, damage, source);
    }

    /**
     * {@link #damageOnce(LivingEntity, float, DamageSource)} for a multi-part target: the dedup is
     * keyed on {@code target} (the whole creature, so hitting its head and then its body is still
     * one hit), but the damage is dealt to {@code struck}, the part that was actually in the way.
     * An Ender Dragon only takes damage through its {@code EnderDragonPart}s: its own
     * {@code hurt(DamageSource, float)} always refuses. For an ordinary entity pass it twice (or
     * use the three-argument overload).
     */
    protected boolean damageOnce(LivingEntity target, Entity struck, float damage, DamageSource source) {
        if (!hitTracker.tryHit(target.getUUID())) return false;
        return struck.hurt(source, damage);
    }

    /**
     * Records {@code id} as already hit, so this construct will not hurt it later (its caster's
     * instant melee hit of the same cast already did). Returns false when it was already recorded.
     */
    public boolean markHit(UUID id) {
        return hitTracker.tryHit(id);
    }

    /** Moves with vanilla collision ({@link Entity#move}); for constructs that glide along
     *  surfaces. A projectile does its own swept collision instead. */
    protected void moveByDelta(Vec3 delta) {
        this.setDeltaMovement(delta);
        this.move(MoverType.SELF, delta);
    }

    @Override
    protected void defineSynchedData() {
        // No extra synced fields: position and rotation sync inherited from Entity is enough for a
        // server-driven construct whose look arrives through the VfxSpec seam.
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.life = tag.getInt("Life");
        this.ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        this.ownerRef = null; // re-resolved from the UUID through the player list
        this.abilityId = tag.contains("Ability", 8) ? ResourceLocation.tryParse(tag.getString("Ability")) : null;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Life", this.life);
        if (ownerId != null) tag.putUUID("Owner", ownerId);
        if (abilityId != null) tag.putString("Ability", abilityId.toString());
    }

    /**
     * Never changes dimension (m4). A construct that glides ({@link #moveByDelta} runs vanilla
     * {@code move}, which checks portal blocks) would otherwise be copied through a nether portal,
     * end portal or gateway: the copy has no live owner, a fresh {@link HitTracker} (so it can hit
     * the same targets again) and an orphaned sustained effect.
     */
    @Override public boolean canChangeDimensions() { return false; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isAttackable() { return false; }
}
