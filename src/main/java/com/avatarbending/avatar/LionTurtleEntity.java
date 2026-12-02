package com.avatarbending.avatar;

import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The Lion Turtle (spec 3.3): a vast, ancient, stationary creature of the deep ocean that grants
 * energybending to an Avatar who has mastered all four elements. It cannot be harmed and does not
 * move; the blessing is permanent. It is rendered with its own island-shell model (trees and grass
 * on a domed shell, a lion's head with a great mane) at {@link #RENDER_SCALE} times model size;
 * the hitbox covers the shell, so the creature can be clicked anywhere on its body.
 */
public class LionTurtleEntity extends PathfinderMob {
    /** How many times larger than the raw model the creature is drawn. */
    public static final float RENDER_SCALE = 3.0f;
    /** Plays the slow idle (head sway, mane, breathing) on the client. */
    public final net.minecraft.world.entity.AnimationState idleState = new net.minecraft.world.entity.AnimationState();

    public LionTurtleEntity(EntityType<? extends LionTurtleEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 500.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override public boolean hurt(DamageSource source, float amount) { return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount); }
    @Override public boolean isPushable() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) idleState.startIfStopped(tickCount);
        setDeltaMovement(getDeltaMovement().multiply(0, 0, 0));
        if (level() instanceof ServerLevel server && tickCount % 40 == 0) {
            server.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, getX(), getY() + 1, getZ(), 8, 2.5, 0.5, 2.5, 0.05);
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        BenderState s = BenderData.of(sp).map(BenderData::state).orElse(null);
        if (s == null || !AvatarRules.allFourMastered(s)) {
            sp.displayClientMessage(Component.translatable("message.avatarbending.lion_turtle.silent"), false);
            return InteractionResult.CONSUME;
        }
        if (s.avatar().lionTurtleBlessed()) {
            sp.displayClientMessage(Component.translatable("message.avatarbending.lion_turtle.already"), false);
            return InteractionResult.CONSUME;
        }
        s.avatar().setLionTurtleBlessed(true);
        level().playSound(null, blockPosition(), SoundEvents.ELDER_GUARDIAN_AMBIENT, SoundSource.NEUTRAL, 2f, 0.4f);
        ((ServerLevel) level()).sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1, sp.getZ(), 80, 0.4, 1, 0.4, 0.15);
        sp.displayClientMessage(Component.translatable("message.avatarbending.lion_turtle.blessing"), false);
        if (sp.connection != null) BenderCapability.sync(sp);
        return InteractionResult.CONSUME;
    }
}
