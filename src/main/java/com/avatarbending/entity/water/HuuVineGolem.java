package com.avatarbending.entity.water;

import com.avatarbending.ability.water.PlantbendingVfx;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.ability.water.WaterSoundCues;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Huu's vine construct (#15 hold L): "a hulking plant body that fights alongside you for a
 * duration". Ruling P-8: a short-lived owned summon on the vanilla iron-golem model and AI with an
 * original moss-and-vine texture. It attacks hostiles (golem AI) and whatever last hurt its bender,
 * never its bender; it keeps close to its bender; it withers back into the ground after its life or
 * at a lunar eclipse (it is waterbending - the water in the plants), and like every construct it is
 * deleted, never dropped (master 5.4: no loot).
 */
public class HuuVineGolem extends IronGolem {
    public static final int LIFE_TICKS = 600;
    /** It walks back to its bender when farther than this. */
    public static final double LEASH = 8;

    @Nullable private UUID ownerId;
    @Nullable private ServerPlayer ownerRef;
    private int life = LIFE_TICKS;

    public HuuVineGolem(EntityType<? extends IronGolem> type, Level level) {
        super(type, level);
        setPlayerCreated(true);
    }

    public void bind(ServerPlayer owner, int lifeTicks) {
        this.ownerId = owner.getUUID();
        this.ownerRef = owner;
        this.life = Math.max(1, lifeTicks);
    }

    public boolean isOwnedBy(Entity entity) { return ownerId != null && ownerId.equals(entity.getUUID()); }

    public int lifeLeft() { return life; }

    @Nullable
    private ServerPlayer owner() {
        if (ownerRef != null && !ownerRef.isRemoved()) return ownerRef;
        if (ownerId == null || level().getServer() == null) return null;
        return ownerRef = level().getServer().getPlayerList().getPlayer(ownerId);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        if (--life <= 0 || WaterCast.eclipseNow(server)) {
            wither(server);
            return;
        }
        ServerPlayer owner = owner();
        if (owner == null || owner.level() != level()) return;
        LivingEntity threat = owner.getLastHurtByMob();
        if (threat != null && threat.isAlive() && threat != this && !isOwnedBy(threat)) setTarget(threat);
        if (getTarget() == null && tickCount % 20 == 0 && distanceToSqr(owner) > LEASH * LEASH) {
            getNavigation().moveTo(owner, 1.0);
        }
        if (tickCount % 10 == 0) {
            PlantbendingVfx.debris(server, position().add(0, getBbHeight() * 0.6, 0),
                    Blocks.MOSS_BLOCK.defaultBlockState(), 2, 0.5);
        }
    }

    /** Back into the ground: a burst of leaves and the plant cue, then gone. */
    public void wither(ServerLevel server) {
        PlantbendingVfx.debris(server, position().add(0, getBbHeight() * 0.5, 0), Blocks.OAK_LEAVES.defaultBlockState(), 40, 0.7);
        WaterSoundCues.play(server, position(), WaterSoundCues.Cue.PLANT, 1f);
        discard();
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !isOwnedBy(target) && super.canAttack(target);
    }

    @Override
    protected boolean shouldDropLoot() { return false; }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("VineOwner")) ownerId = tag.getUUID("VineOwner");
        life = tag.contains("VineLife") ? Math.max(1, Math.min(LIFE_TICKS, tag.getInt("VineLife"))) : LIFE_TICKS;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerId != null) tag.putUUID("VineOwner", ownerId);
        tag.putInt("VineLife", life);
    }
}
