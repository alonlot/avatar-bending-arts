package com.avatarbending.worldgen.fire;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.fire.SunDragonEntity;
import com.avatarbending.registry.FireEntities;
import com.avatarbending.registry.FireItems;
import com.avatarbending.sound.FireCues;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * The Ran and Shaw rite (Fire spec section 2, deferred from Phase 1E; done by lane-fire): carry a burning
 * Eternal Flame across the bridge of the Sun-Blessed Peak and offer it at the dragon altar. Ran (red) and
 * Shaw (blue) rise from the two caves, circle the offerer, and judge: an offerer still holding a burning
 * flame who stayed at the altar is wrapped in many-coloured fire and BLESSED (the flame is accepted:
 * consumed; fire resistance, regeneration, a lasting blessing mark); anyone else is REJECTED and burned.
 *
 * <p>Server only. Rites are kept per level in memory and ticked on the level's END tick; nothing is saved
 * (the dragons are never saved either), so a restart mid-rite just ends it with no outcome. One rite per
 * altar at a time. Motion: {@link RanShawChoreography}.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class RanShawRite {
    private RanShawRite() {}

    /** Persisted (survives death) player flag set by a blessing. */
    public static final String BLESSED_TAG = AvatarBending.MODID + ":ran_shaw_blessed";
    public static final int FIRE_RESISTANCE_TICKS = 6000;
    public static final int REGENERATION_TICKS = 600;
    public static final int REJECTION_BURN_SECONDS = 4;

    /** The rainbow of the dragons' fire (canon: "a vortex of many colours"). */
    private static final int[] RAINBOW = {0xE8341C, 0xF2811D, 0xF6C431, 0x58C447, 0x2F8BE6, 0x8A4FD8};

    public static final class Rite {
        final BlockPos altar;
        final Vec3 top;
        final Vec3 axis;
        final ServerPlayer offerer; // the same object for the whole rite; a relog ends their presence
        final SunDragonEntity ran;
        final SunDragonEntity shaw;
        int tick;
        Boolean blessed; // null until judged

        Rite(BlockPos altar, Vec3 axis, ServerPlayer offerer, SunDragonEntity ran, SunDragonEntity shaw) {
            this.altar = altar;
            this.top = Vec3.atBottomCenterOf(altar).add(0, 1, 0);
            this.axis = axis;
            this.offerer = offerer;
            this.ran = ran;
            this.shaw = shaw;
        }

        public BlockPos altar() { return altar; }
        public int tick() { return tick; }
        public Boolean blessed() { return blessed; }
        public SunDragonEntity ran() { return ran; }
        public SunDragonEntity shaw() { return shaw; }
    }

    private static final Map<ServerLevel, List<Rite>> RITES = new IdentityHashMap<>();

    public static List<Rite> active(ServerLevel level) {
        return Collections.unmodifiableList(RITES.getOrDefault(level, List.of()));
    }

    public static boolean isBlessed(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(BLESSED_TAG);
    }

    /** The offering: true when a rite started. {@code facing} points from the altar toward Ran's cave. */
    public static boolean begin(ServerLevel level, BlockPos altar, Direction facing, ServerPlayer offerer) {
        if (!holdsFlame(offerer)) {
            offerer.displayClientMessage(Component.translatable("message.avatarbending.ran_shaw_need_flame"), true);
            return false;
        }
        for (Rite r : active(level)) {
            if (r.altar.equals(altar)) {
                offerer.displayClientMessage(Component.translatable("message.avatarbending.ran_shaw_busy"), true);
                return false;
            }
        }
        Vec3 axis = new Vec3(facing.getStepX(), 0, facing.getStepZ());
        SunDragonEntity ran = spawn(level, SunDragonEntity.RAN);
        SunDragonEntity shaw = spawn(level, SunDragonEntity.SHAW);
        if (ran == null || shaw == null) return false;
        Rite rite = new Rite(altar.immutable(), axis, offerer, ran, shaw);
        place(rite, 0);
        level.addFreshEntity(ran);
        level.addFreshEntity(shaw);
        RITES.computeIfAbsent(level, k -> new ArrayList<>()).add(rite);
        offerer.displayClientMessage(Component.translatable("message.avatarbending.ran_shaw_offered"), false);
        return true;
    }

    private static SunDragonEntity spawn(ServerLevel level, int variant) {
        SunDragonEntity dragon = FireEntities.SUN_DRAGON.get().create(level);
        if (dragon != null) dragon.setVariant(variant);
        return dragon;
    }

    /** A burning Eternal Flame anywhere in the inventory (a dead flame is removed by the item itself). */
    static boolean holdsFlame(Player player) {
        // By item, never Inventory.contains(ItemStack): that also compares NBT, and a carried flame
        // always has a Temperature tag once it has ticked (found by the recorder, not the GameTests).
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(FireItems.ETERNAL_FLAME.get())) return true;
        }
        return false;
    }

    private static void place(Rite rite, int t) {
        for (SunDragonEntity d : List.of(rite.ran, rite.shaw)) {
            int side = d == rite.ran ? 1 : -1;
            Vec3 now = rite.top.add(RanShawChoreography.head(rite.axis, side, t));
            Vec3 next = rite.top.add(RanShawChoreography.head(rite.axis, side, t + 1));
            Vec3 look = RanShawChoreography.phase(t) == RanShawChoreography.Phase.BREATHE
                    ? rite.top.add(0, 1, 0).subtract(now) : next.subtract(now);
            float yaw = d.getYRot(), pitch = d.getXRot();
            if (look.lengthSqr() > 1e-6) {
                yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90f;
                pitch = (float) -(Mth.atan2(look.y, look.horizontalDistance()) * Mth.RAD_TO_DEG);
            }
            d.moveTo(now.x, now.y, now.z, yaw, pitch);
            d.setYHeadRot(yaw);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        List<Rite> rites = RITES.get(level);
        if (rites == null || rites.isEmpty()) return;
        for (Iterator<Rite> it = rites.iterator(); it.hasNext(); ) {
            Rite rite = it.next();
            rite.tick++;
            if (rite.tick >= RanShawChoreography.TOTAL || rite.ran.isRemoved() || rite.shaw.isRemoved()) {
                rite.ran.discard();
                rite.shaw.discard();
                it.remove();
                continue;
            }
            step(level, rite);
        }
    }

    private static void step(ServerLevel level, Rite rite) {
        int t = rite.tick;
        place(rite, t);
        ServerPlayer offerer = rite.offerer;
        if (offerer.hasDisconnected() || offerer.isRemoved() || offerer.level() != level) offerer = null;

        if (t == RanShawChoreography.ROAR_TICK) FireCues.play(level, rite.altar, "ran_shaw.roar", SoundSource.NEUTRAL);
        if (t == RanShawChoreography.JUDGE_TICK) {
            rite.blessed = offerer != null && RanShawChoreography.blessed(holdsFlame(offerer),
                    Math.sqrt(offerer.distanceToSqr(rite.top)));
            FireCues.play(level, rite.altar, rite.blessed ? "ran_shaw.fire" : "ran_shaw.roar", SoundSource.NEUTRAL);
        }

        var phase = RanShawChoreography.phase(t);
        // the dragons breathe a little flame as they fly: Ran's is ordinary, Shaw's is blue
        if (t % 2 == 0 && phase != RanShawChoreography.Phase.BREATHE) {
            level.sendParticles(ParticleTypes.FLAME, rite.ran.getX(), rite.ran.getY(), rite.ran.getZ(), 3, 0.3, 0.3, 0.3, 0.01);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, rite.shaw.getX(), rite.shaw.getY(), rite.shaw.getZ(), 3, 0.3, 0.3, 0.3, 0.01);
        }
        if (phase == RanShawChoreography.Phase.BREATHE) breathe(level, rite, t);
        if (t == RanShawChoreography.OUTCOME_TICK && offerer != null) outcome(level, rite, offerer);
    }

    private static void breathe(ServerLevel level, Rite rite, int t) {
        boolean blessed = Boolean.TRUE.equals(rite.blessed);
        double u = (t - RanShawChoreography.CIRCLE_END) / (double) (RanShawChoreography.BREATH_END - RanShawChoreography.CIRCLE_END);
        for (SunDragonEntity d : List.of(rite.ran, rite.shaw)) {
            Vec3 mouth = d.position();
            Vec3 to = rite.top.add(0, 1, 0);
            // a stream from each mouth toward the offerer
            for (int i = 0; i < 6; i++) {
                Vec3 p = mouth.add(to.subtract(mouth).scale(i / 6.0 + level.random.nextDouble() * 0.15));
                if (blessed) {
                    int c = RAINBOW[(i + t / 3) % RAINBOW.length];
                    level.sendParticles(new DustParticleOptions(new Vector3f(((c >> 16) & 255) / 255f,
                            ((c >> 8) & 255) / 255f, (c & 255) / 255f), 2.2f), p.x, p.y, p.z, 1, 0.15, 0.15, 0.15, 0);
                } else {
                    level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0.02);
                }
            }
        }
        if (blessed) {
            // the vortex: a rising spiral of every colour round the offerer
            for (int k = 0; k < RAINBOW.length; k++) {
                double a = t * 0.35 + k * (2 * Math.PI / RAINBOW.length);
                double r = 1.6 - 0.6 * u, y = (k * 0.45 + t * 0.08) % 3.0;
                int c = RAINBOW[k];
                level.sendParticles(new DustParticleOptions(new Vector3f(((c >> 16) & 255) / 255f,
                                ((c >> 8) & 255) / 255f, (c & 255) / 255f), 2.5f),
                        rite.top.x + r * Math.cos(a), rite.top.y + y, rite.top.z + r * Math.sin(a), 2, 0.05, 0.05, 0.05, 0);
            }
        }
    }

    private static void outcome(ServerLevel level, Rite rite, ServerPlayer offerer) {
        if (Boolean.TRUE.equals(rite.blessed) && takeFlame(offerer)) {
            offerer.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, FIRE_RESISTANCE_TICKS));
            offerer.addEffect(new MobEffectInstance(MobEffects.REGENERATION, REGENERATION_TICKS, 1));
            CompoundTag persisted = offerer.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
            persisted.putBoolean(BLESSED_TAG, true);
            offerer.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
            offerer.displayClientMessage(Component.translatable("message.avatarbending.ran_shaw_blessed"), false);
        } else {
            rite.blessed = false;
            offerer.setSecondsOnFire(REJECTION_BURN_SECONDS);
            FireCues.play(level, rite.altar, "ran_shaw.roar", SoundSource.NEUTRAL);
            offerer.displayClientMessage(Component.translatable("message.avatarbending.ran_shaw_rejected"), false);
        }
    }

    /** The offering is accepted: one Eternal Flame leaves the inventory. */
    private static boolean takeFlame(Player player) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(FireItems.ETERNAL_FLAME.get())) {
                s.shrink(1);
                return true;
            }
        }
        return false;
    }
}
