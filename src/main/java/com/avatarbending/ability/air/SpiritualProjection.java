package com.avatarbending.ability.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxEmitter;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.entity.air.SpiritProjectionConstruct;
import com.avatarbending.entity.creatures.BisonBond;
import com.avatarbending.primitive.AnimationBinding;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * Air spec ability 16, Spiritual Projection (master bracket; ADEPT per R-BRACKET-TIER). Canon:
 * <i>spiritual projection</i> (Mangal, Jinora). PRIMARY: meditate - the spirit leaves the body and
 * passes through solid matter to scout sealed or underground places (a SPIRIT channel, 10-30 s); the
 * bender sees through it. MODIFIER {@link #SEEK}: the spirit seeks someone the bender shares a strong
 * bond with - the bender's bonded bison, a tamed animal of theirs or a teammate (R4B-BOND). A new
 * BEND press (release), the end of the hold, or any blow to the body snaps the spirit back: "the body
 * stays vulnerable for the duration; this is the roster's one hard commitment".
 *
 * <p>Looks: the spirit is a translucent, pale-blue, glowing copy of the bender that drifts rather than
 * walks (client SpiritProjectionRenderer), motes of light rising off the crown as it leaves
 * ({@link AirMobilityVfx#spiritLeave}) and gathering back in on the return. Sound: near-silence -
 * the low {@code spiritual_projection_loop} room tone, {@code spiritual_projection_release} on the
 * snap back. Animation: AA-10 / AA-11 seated meditation, legs folded, fists together, and then no
 * motion at all.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class SpiritualProjection {
    public static final String ID = "avatarbending:spiritual_projection";
    public static final String SEEK = "avatarbending:spiritual_projection_seek";
    /** CONSTANT: how far a seeking spirit looks for a bond nearby (blocks, before the staff focus). */
    public static final float SEEK_RADIUS = 64f;
    /** CONSTANT: a projection lasts 10 s tapped, 30 s held. */
    public static final int BASE_TICKS = 200;
    public static final int HELD_TICKS = 400;

    private SpiritualProjection() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, c -> project(c, null));
        AirAbilities.add(registry, animations, SEEK, c -> project(c, bondFor(c.player(), c.range(SEEK_RADIUS))));
    }

    static int ticks(float charge) {
        float p = Float.isNaN(charge) ? 0f : Math.max(0f, Math.min(1f, charge));
        return BASE_TICKS + Math.round(HELD_TICKS * p);
    }

    static void project(AirCast c, @Nullable Entity bond) {
        int ticks = ticks(c.charge());
        c.startChannel(new ProjectionChannel(c, bond), ticks);
        c.castLook(AirMobilityVfx.spiritLeave(c.feet()));
    }

    /**
     * The bond a seeking spirit goes to: the bender's bonded flying bison wherever it is in this
     * level, else the nearest teammate or tamed animal of the bender's within {@code r}.
     */
    @Nullable
    public static Entity bondFor(ServerPlayer p, double r) {
        var bison = BisonBond.get(p.server).forOwner(p.getUUID())
                .filter(e -> e.dimension().equals(p.level().dimension()))
                .map(e -> p.serverLevel().getEntity(e.bison())).orElse(null);
        if (bison != null && bison.isAlive()) return bison;
        return nearestBond(p, r);
    }

    /**
     * A teammate (vanilla scoreboard team) or a tamed animal the bender owns (by owner UUID:
     * {@code isOwnedBy} resolves the owner through the level's player list), nearest first.
     */
    @Nullable
    public static LivingEntity nearestBond(ServerPlayer p, double r) {
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r),
                        e -> e != p && e.isAlive() && (p.isAlliedTo(e) || (e instanceof TamableAnimal t && p.getUUID().equals(t.getOwnerUUID()))))
                .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null);
    }

    /** The struck body pulls the spirit home (spec 16: the body stays vulnerable). */
    public static void onBodyHurt(ServerPlayer p) {
        AirChannels.find(p, ProjectionChannel.class).ifPresent(ch -> ch.struck = true);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && event.getAmount() > 0f) onBodyHurt(p);
    }

    static final class ProjectionChannel implements AirChannel {
        private final VfxEmitter emitter;
        private final String abilityId;
        private final String familyId;
        private final net.minecraft.resources.ResourceLocation resource;
        private final int lifeTicks;
        @Nullable private final Entity bond;
        @Nullable private SpiritProjectionConstruct spirit;
        boolean struck;

        ProjectionChannel(AirCast c, @Nullable Entity bond) {
            this.emitter = c.ctx().vfx();
            this.abilityId = c.id();
            this.familyId = c.family();
            this.resource = c.abilityId();
            this.lifeTicks = ticks(c.charge()) + 20;
            this.bond = bond;
        }

        @Override public Slot slot() { return Slot.SPIRIT; }

        /** The spirit (GameTests). */
        @Nullable SpiritProjectionConstruct spirit() { return spirit; }

        @Override
        public void start(ServerPlayer p) {
            spirit = SpiritProjectionConstruct.spawn(p, resource, lifeTicks, bond == null ? null : bond.getUUID());
        }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            return !struck && spirit != null && spirit.isAlive();
        }

        @Override
        public void end(ServerPlayer p, ChannelRules.EndReason why) {
            if (spirit != null && !spirit.isRemoved()) spirit.discard();
            emitter.play(AirMobilityVfx.spiritReturn(p.getBoundingBox().getCenter()));
            AirLinks.playCue(p.level(), p.position(), abilityId, familyId, AirLinks.Phase.RELEASE); // the snap back
        }
    }
}
