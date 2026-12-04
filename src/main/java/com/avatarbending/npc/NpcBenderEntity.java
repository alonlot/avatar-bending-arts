package com.avatarbending.npc;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireChiSampler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * An NPC bender (spec 1.1). Owns a real {@link BenderState} (element, tier, learned families, chi,
 * cooldowns) and casts through the real cast path via its {@link NpcCasterProxy}. One entity type
 * per nation; the nation fixes the element.
 */
public class NpcBenderEntity extends PathfinderMob {
    private static final EntityDataAccessor<String> RANK =
            SynchedEntityData.defineId(NpcBenderEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> ROLE =
            SynchedEntityData.defineId(NpcBenderEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> SKIN =
            SynchedEntityData.defineId(NpcBenderEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> MASTER_NAME =
            SynchedEntityData.defineId(NpcBenderEntity.class, EntityDataSerializers.STRING);

    private final NpcNation nation;
    private final BenderData bender = new BenderData();
    private final NpcCastLog castLog = new NpcCastLog();
    private boolean rosterInitialised;
    private int barkCooldown;
    /** Ticks left in which a hit cancels the current windup (spec 1.4). */
    private int staggerTicks;
    @Nullable private NpcCasterProxy proxy;
    /** A teaching demonstration waiting for the gesture to finish (spec 4). */
    private String demoAbility = "";
    private int demoTicks;
    @Nullable private NpcBendGoal bendGoal;

    public NpcBenderEntity(EntityType<? extends NpcBenderEntity> type, Level level, NpcNation nation) {
        super(type, level);
        this.nation = nation;
        state().forceElement(nation.element());
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.ARMOR, 2.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(RANK, NpcRank.SOLDIER.getSerializedName());
        entityData.define(ROLE, NpcRole.WARRIOR.getSerializedName());
        entityData.define(SKIN, 0);
        entityData.define(MASTER_NAME, "");
    }

    @Override
    protected void registerGoals() {
        bendGoal = new NpcBendGoal(this);
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new NpcFleeGoal(this));
        goalSelector.addGoal(2, new NpcHealAllyGoal(this));
        goalSelector.addGoal(3, bendGoal);
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers(NpcBenderEntity.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false,
                e -> getRole().aggressive() && !(e instanceof Creeper)));
    }

    // --- identity ----------------------------------------------------------------------------

    public NpcNation nation() { return nation; }
    public BenderState state() { return bender.state(); }
    public NpcCastLog castLog() { return castLog; }
    public NpcRank getRank() { return NpcRank.byName(entityData.get(RANK)); }
    public NpcRole getRole() { return NpcRole.byName(entityData.get(ROLE)); }
    public int getSkin() { return entityData.get(SKIN); }
    public String getMasterName() { return entityData.get(MASTER_NAME); }
    public void setMasterName(String langKey) { entityData.set(MASTER_NAME, langKey == null ? "" : langKey); }
    public void setSkin(int skin) { entityData.set(SKIN, skin); }

    /**
     * Sets rank and role and (re)builds the learned roster from the nation's pool in the live
     * ability registry. Families whose ids are not registered in this build are simply absent.
     */
    public void configure(NpcRank rank, NpcRole role) {
        entityData.set(RANK, rank.getSerializedName());
        entityData.set(ROLE, role.getSerializedName());
        BenderState s = state();
        s.forceElement(nation.element());
        s.setTier(rank.tier());
        s.restoreLearned(Set.of());
        s.restoreEquipped("");
        if (role.bends()) {
            for (String family : NpcRoster.pick(poolFor(nation.element()), rank, getUUID().getLeastSignificantBits())) {
                s.learn(family, nation.element(), Abilities.REGISTRY.get(family).map(Ability::requiredTier)
                        .orElse(MasteryTier.MASTER));
            }
        }
        if (nation == NpcNation.WATER_TRIBE && role == NpcRole.HEALER) {
            // A healer's trade is healing: it always knows it, and the village's healer holds the
            // healing-hut trial's tier (Healing is a Master family).
            s.setTier(MasteryTier.MASTER);
            s.learn(com.avatarbending.core.water.WaterAbilityIds.id("healing"), nation.element(), MasteryTier.MASTER);
        }
        s.chi().setAbsolute(s.chi().getMax());
        ensureWaterSkin();
        var health = getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(rank.maxHealth());
        setHealth(getMaxHealth());
        rosterInitialised = true;
    }

    // --- the lavabending master ---------------------------------------------------------------

    /** Lang key of the lavabending master's name; the name doubles as the persistent mark of the role. */
    public static final String LAVA_MASTER_NAME = "npc.avatarbending.name.master_ostrin_kell";

    /** True for the one earth master of the Earth Rumble circuit who teaches lavabending. */
    public boolean isLavabendingMaster() {
        return nation == NpcNation.EARTH_KINGDOM && LAVA_MASTER_NAME.equals(getMasterName());
    }

    /**
     * Makes this earth NPC the lavabending master: marks it by name and teaches it the two gate
     * families and lavabending. Ordinary masters never get here (their pool has no lavabending row).
     */
    public void becomeLavabendingMaster() {
        setMasterName(LAVA_MASTER_NAME);
        setCustomName(net.minecraft.network.chat.Component.translatable(LAVA_MASTER_NAME));
        for (String id : new String[]{com.avatarbending.core.earth.LavabendingRules.GATE_FAMILIES.get(0),
                com.avatarbending.core.earth.LavabendingRules.GATE_FAMILIES.get(1),
                com.avatarbending.core.earth.LavabendingRules.FAMILY}) {
            state().learn(id, nation.element(), MasteryTier.MASTER);
        }
    }

    // --- the combustion master ----------------------------------------------------------------

    /** Lang key of the combustion master's name; the name doubles as the persistent mark of the role. */
    public static final String COMBUSTION_MASTER_NAME = "npc.avatarbending.name.master_vessa_kaitan";

    /** True for the one fire master (an original hermit-artisan of Caldera Town) who teaches combustion. */
    public boolean isCombustionMaster() {
        return nation == NpcNation.FIRE_NATION && COMBUSTION_MASTER_NAME.equals(getMasterName());
    }

    /**
     * Makes this fire NPC the combustion master: marks it by name and teaches it combustion. Ordinary
     * fire masters never get here (combustion has no NPC tactics row, so no pool picks it).
     */
    public void becomeCombustionMaster() {
        setMasterName(COMBUSTION_MASTER_NAME);
        setCustomName(net.minecraft.network.chat.Component.translatable(COMBUSTION_MASTER_NAME));
        state().learn(com.avatarbending.core.fire.CombustionRules.FAMILY, nation.element(), MasteryTier.MASTER);
    }

    // --- water supply ------------------------------------------------------------------------

    /**
     * A water NPC that bends (or heals) carries a filled water skin in its offhand. The water cast gate scans
     * the caster proxy's inventory (which includes the offhand slot, mirrored from the body by
     * {@link NpcCasterProxy#syncFromBody}) and takes one charge only when no water source block is
     * in its 8-block scan, so the skin is a real, limited source and nothing is bypassed.
     */
    void ensureWaterSkin() {
        if (nation != NpcNation.WATER_TRIBE || !(getRole().bends() || getRole() == NpcRole.HEALER)) return;
        if (getOffhandItem().isEmpty()) {
            setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND,
                    com.avatarbending.item.water.WaterSkinItem.full());
            setDropChance(net.minecraft.world.entity.EquipmentSlot.OFFHAND, 0f);
        }
    }

    /**
     * Out of a fight, a water NPC standing at a water source refills its skin, as a player does by
     * right-clicking the water with it (WaterSkinItem.use: a source stays, the skin is filled).
     */
    private void refillSkinAtWater() {
        if (getTarget() != null) return;
        var skin = getOffhandItem();
        if (!(skin.getItem() instanceof com.avatarbending.item.water.WaterSkinItem)) return;
        if (com.avatarbending.item.water.WaterSkinItem.charges(skin)
                >= com.avatarbending.item.water.WaterSkinItem.MAX_CHARGES) return;
        if (com.avatarbending.ability.water.WaterSources.countWater((ServerLevel) level(), blockPosition(), 3, 1, 2) > 0) {
            com.avatarbending.item.water.WaterSkinItem.fill(skin, com.avatarbending.item.water.WaterSkinItem.MAX_CHARGES);
        }
    }

    /** The nation's family pool from the live registry: every family root with a selectable tactics row. */
    public static List<NpcRoster.PoolEntry> poolFor(Element element) {
        List<NpcRoster.PoolEntry> pool = new ArrayList<>();
        for (Ability root : Abilities.REGISTRY.familyRoots(element)) {
            boolean selectable = false;
            for (Ability a : Abilities.REGISTRY.forElement(element)) {
                if (a.family().equals(root.id())) {
                    selectable |= NpcTactics.get(a.id()).map(r -> r.role().selectable()).orElse(false);
                }
            }
            pool.add(new NpcRoster.PoolEntry(root.id(), root.requiredTier(), selectable));
        }
        return pool;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData data,
                                        @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        if (!rosterInitialised) {
            float r = random.nextFloat();
            NpcRank rank = r < 0.35f ? NpcRank.RECRUIT : r < 0.85f ? NpcRank.SOLDIER : NpcRank.VETERAN;
            configure(rank, NpcRole.WARRIOR);
            setSkin(random.nextInt(2));
        }
        return result;
    }

    // --- caster proxy ------------------------------------------------------------------------

    /** The proxy for this NPC's level, created lazily and rebuilt after a dimension change. */
    public NpcCasterProxy proxy() {
        if (!(level() instanceof ServerLevel server)) throw new IllegalStateException("server only");
        if (proxy == null || proxy.level() != server || proxy.isRemoved()) {
            proxy = new NpcCasterProxy(server, this);
        }
        proxy.syncFromBody();
        return proxy;
    }

    // --- ticking -----------------------------------------------------------------------------

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (!rosterInitialised) configure(getRank(), getRole());
        BenderState s = state();
        s.cooldowns().tick();
        if (tickCount % 10 == 0) {
            if (s.getElement() == Element.FIRE) FireChiSampler.tick(proxy(), s.chi(), 10);
            else s.chi().tick(0.25f * 10, 1f);
        }
        if (nation == NpcNation.WATER_TRIBE && tickCount % 20 == 0) {
            ensureWaterSkin();
            refillSkinAtWater();
        }
        if (proxy != null) { // movement constructs push the proxy; the body follows, then the proxy follows the body
            proxy.pushIntoBody();
            proxy.syncFromBody();
        }
        if (demoTicks > 0 && --demoTicks == 0 && !demoAbility.isEmpty()) {
            Abilities.REGISTRY.get(demoAbility).ifPresent(a -> NpcTeaching.demonstrate(this, a));
            demoAbility = "";
        }
        if (barkCooldown > 0) barkCooldown--;
        if (staggerTicks > 0) staggerTicks--;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // A firebender bends loose flames off its body: burning from fire blocks and from being on fire
        // does not hurt a Fire Nation bender. Bending damage (the mod's own damage types) still does,
        // so player firebenders remain effective against them.
        if (nation == NpcNation.FIRE_NATION && getRole().bends()
                && (source.is(net.minecraft.world.damagesource.DamageTypes.IN_FIRE)
                || source.is(net.minecraft.world.damagesource.DamageTypes.ON_FIRE))) {
            clearFire();
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && isAlive()) {
            staggerTicks = 8;
            if (bendGoal != null) bendGoal.interrupt();
            NpcAnimations.send(this, NpcAnimations.hitClip(nation));
            bark(NpcBarks.Situation.HURT, 0.5f);
        }
        return hurt;
    }

    public boolean isStaggered() { return staggerTicks > 0; }

    /** A hit reaction cancels the pending windup (fight-feel combat core); nothing was spent. */
    public void interruptCast() {
        if (bendGoal != null) bendGoal.interrupt();
    }

    /** The kill is the victory bark's moment (the voice catalog has a victory line for some ranks). */
    @Override
    public boolean killedEntity(net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.LivingEntity victim) {
        boolean result = super.killedEntity(level, victim);
        bark(NpcBarks.Situation.VICTORY, 1.0f);
        return result;
    }

    /** Casts {@code abilityId} as a teaching demonstration after {@code ticks} (the gesture first). */
    public void scheduleDemonstration(String abilityId, int ticks) {
        demoAbility = abilityId;
        demoTicks = Math.max(1, ticks);
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (proxy != null) proxy.remove(reason);
    }

    // --- barks -------------------------------------------------------------------------------

    /** Plays a bark for the situation with probability {@code chance}, rate-limited per NPC. */
    public void bark(NpcBarks.Situation situation, float chance) {
        if (barkCooldown > 0 || random.nextFloat() > chance) return;
        SoundEvent sound = NpcBarks.soundFor(nation, getRole(), getRank(), situation);
        if (sound == null) return;
        playSound(sound, 1.0f, 0.95f + random.nextFloat() * 0.1f);
        barkCooldown = 160 + random.nextInt(240);
    }

    @Override
    public int getAmbientSoundInterval() { return 400; }

    // --- interaction -------------------------------------------------------------------------

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || getTarget() != null) return super.mobInteract(player, hand);
        if (level().isClientSide) return InteractionResult.SUCCESS;
        NpcInteractions.interact(this, player);
        return InteractionResult.CONSUME;
    }

    // --- persistence -------------------------------------------------------------------------

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Bender", bender.serializeNBT());
        tag.putString("Rank", getRank().getSerializedName());
        tag.putString("Role", getRole().getSerializedName());
        tag.putInt("Skin", getSkin());
        tag.putString("MasterName", getMasterName());
        tag.putBoolean("RosterSet", rosterInitialised);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Rank")) entityData.set(RANK, tag.getString("Rank"));
        if (tag.contains("Role")) entityData.set(ROLE, tag.getString("Role"));
        setSkin(tag.getInt("Skin"));
        setMasterName(tag.getString("MasterName"));
        if (tag.contains("Bender")) bender.deserializeNBT(tag.getCompound("Bender"));
        rosterInitialised = tag.getBoolean("RosterSet");
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !isPersistenceRequired() && super.removeWhenFarAway(distance);
    }
}
