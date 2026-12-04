package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.IceBreathVfx;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.core.water.CondensationRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.Targeting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Water as gas (#10 Ice Breath): the held breath's cloud of freezing mist (Katara freezing Jet to a
 * tree) and the steam screen (Katara's steam cloud hiding a ship). Canon: <i>ice breath</i>;
 * <i>steam manipulation</i>; <i>phase change</i> (gas).
 * <ul>
 *   <li>{@link Kind#FREEZING_MIST}: every creature inside but the bender builds real vanilla freeze
 *       ticks ({@link CondensationRules#MIST_CHILL_PER_TICK}: frosted screen, shaking, then the
 *       vanilla freezing damage) and is slowed.</li>
 *   <li>{@link Kind#STEAM}: blinds everyone inside except the bender, whom it hides (invisible
 *       while inside). Fire inside goes out.</li>
 * </ul>
 * Always VAPOR; drawn as dense particle fog by {@link IceBreathVfx#cloud} through the construct
 * emitter (no body mesh).
 */
public class VaporCloudConstruct extends WaterConstruct {
    public enum Kind { FREEZING_MIST, STEAM }

    /** Ticks the exhale takes to reach a freezing mist before it chills anyone. */
    public static final int ARRIVE_TICKS = 8;

    private static final String FAMILY = "ice_breath";
    private static final int LOOP_PERIOD_TICKS = 40;

    private Kind kind = Kind.FREEZING_MIST;
    private double radius = CondensationRules.MIST_RADIUS;

    public VaporCloudConstruct(EntityType<? extends VaporCloudConstruct> type, Level level) {
        super(type, level);
    }

    /** Kind and radius (bounded to [1, 6]; a steam fog bank to [1, 16]); call right after spawning. */
    public void setup(Kind kind, double radius) {
        this.kind = kind == null ? Kind.FREEZING_MIST : kind;
        this.radius = bound(this.kind, radius);
        setSize((float) this.radius);
    }

    private static double bound(Kind kind, double r) {
        double max = kind == Kind.STEAM ? CondensationRules.FOG_MAX_RADIUS : CondensationRules.STEAM_MAX_RADIUS;
        return Double.isFinite(r) ? Math.max(1.0, Math.min(max, r)) : CondensationRules.MIST_RADIUS;
    }

    /** True for the dense fog bank a big water body makes (radius wider than any steam screen). */
    public boolean isFog() { return kind == Kind.STEAM && CondensationRules.isFogRadius(radius); }

    public Kind kind() { return kind; }

    public double radius() { return radius; }

    @Override
    public boolean rendersAsBlock() { return false; }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        if (tickCount % LOOP_PERIOD_TICKS == 1) WaterSoundCues.playFamily(level, position(), FAMILY, "loop", 0.4f);
        // The breath has to cross to the cloud first: a freezing mist does nothing until it has arrived.
        if (kind == Kind.FREEZING_MIST && tickCount < ARRIVE_TICKS) return;
        boolean fog = isFog();
        for (LivingEntity e : Targeting.sphere(level, position(), radius, null)) {
            // The fog is a low bank: only what stands in its height is hidden or blinded.
            if (fog && (e.getY() < getY() - 2 || e.getY() > getY() + CondensationRules.FOG_HEIGHT)) continue;
            boolean own = isOwnedBy(e);
            if (kind == Kind.FREEZING_MIST) {
                if (own) continue;
                e.setTicksFrozen(CondensationRules.chill(e.getTicksFrozen(), e.getTicksRequiredToFreeze(),
                        CondensationRules.MIST_CHILL_PER_TICK));
                if (tickCount % 10 == 0) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
            } else if (tickCount % 10 == 0) {
                // The caster stays in view while the fog rolls out, and is hidden only once it has settled.
                if (own) {
                    if (!fog || tickCount >= CondensationRules.FOG_HIDE_DELAY_TICKS) {
                        e.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, false, false));
                    }
                } else e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0));
            }
            if (kind == Kind.STEAM && e.isOnFire()) e.clearFire();
        }
    }

    @Override
    protected VfxSpec vfxSpec() {
        if (isFog()) return IceBreathVfx.fogBank(position(), radius, tickCount);
        return IceBreathVfx.cloud(position(), radius, kind == Kind.STEAM, tickCount);
    }

    @Override
    protected void onExpire() {
        if (level() instanceof ServerLevel server) {
            vfx().play(isFog() ? IceBreathVfx.fogDisperse(position(), radius)
                    : IceBreathVfx.disperse(position(), radius, kind == Kind.STEAM));
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        kind = tag.getInt("Kind") == 1 ? Kind.STEAM : Kind.FREEZING_MIST;
        double r = tag.contains("Radius") ? tag.getDouble("Radius") : CondensationRules.MIST_RADIUS;
        radius = bound(kind, r);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", kind.ordinal());
        tag.putDouble("Radius", radius);
    }
}
