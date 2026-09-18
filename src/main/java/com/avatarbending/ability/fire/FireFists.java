package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.BlockSnapshot;

/**
 * Canon: "fire fists / fire jabs" — jabs and punches produce miniature fireballs and missiles
 * of flame, and can be charged for a larger, slower burst.
 * Spec: docs/superpowers/specs/2026-09-17-fire-nation-design.md, ability 1.
 *
 * Visuals here are vanilla placeholders. The custom particle engine replaces them in Plan 1B.
 */
public class FireFists implements ServerAbility {
    private static final double RANGE = 18.0;
    private static final float BASE_DAMAGE = 3.0f;
    private static final float CHARGED_DAMAGE = 9.0f;
    private static final int BASE_IGNITE_SECONDS = 3;

    @Override public String id() { return "avatarbending:fire_fists"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 6f; }
    @Override public int cooldownTicks() { return 8; }

    @Override
    public void execute(AbilityContext ctx) {
        var player = ctx.player();
        ServerLevel level = player.serverLevel();
        float charge = Math.max(0f, Math.min(1f, ctx.charge()));

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        BlockHitResult hit = Targeting.lookBlock(player, RANGE);
        Vec3 end = hit.getLocation();

        // Placeholder trail: vanilla flame along the look vector.
        int steps = (int) (eye.distanceTo(end) * 2);
        for (int i = 0; i < steps; i++) {
            Vec3 p = eye.add(look.scale(i * 0.5));
            level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z,
                    1 + (int) (charge * 3), 0.05, 0.05, 0.05, 0.01);
        }

        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 0.8f, 1.2f - charge * 0.4f);

        // Fire affects the world: the impact point ignites, per master spec 5.4.
        igniteAt(level, player, hit, charge);

        LivingEntity target = Targeting.raycastEntity(player, RANGE);
        if (target != null) {
            float damage = BASE_DAMAGE + (CHARGED_DAMAGE - BASE_DAMAGE) * charge;
            target.hurt(level.damageSources().playerAttack(player), damage);
            target.setSecondsOnFire(BASE_IGNITE_SECONDS + (int) (charge * 4));
            level.sendParticles(ParticleTypes.LAVA,
                    target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                    6 + (int) (charge * 10), 0.2, 0.2, 0.2, 0.02);
        }
    }

    /**
     * Sets the impact point alight. When charged past half, this scans a full 3x3x3 cube of
     * block positions centered on the impact point (radius 1 in every axis, not a flat 3x3
     * plane) - {@link BaseFireBlock#canBePlacedAt} then filters that cube down to only the
     * positions that actually have solid support, so in practice far fewer than 27 blocks
     * ever ignite. Goes through Forge's place event with the bending player as actor, so
     * claim mods and spawn protection veto it exactly as they veto flint and steel
     * (master spec 5.4).
     *
     * <p>The seed position is derived from the hit face, not the raw hit point: a
     * {@link BlockHitResult}'s location sits exactly on the surface of the block it hit, so
     * flooring it with {@link BlockPos#containing} lands back inside that same solid block
     * whenever the ray travelled in a positive axis direction (looking at a wall on +Z, a
     * ceiling on +Y, and so on - see the C-1 review finding). Stepping off the hit block in
     * the direction of the hit face always lands in the air pocket the ray actually grazed.
     */
    private static void igniteAt(ServerLevel level, ServerPlayer player, BlockHitResult hitResult,
                                  float charge) {
        BlockPos seed = hitResult.getType() == HitResult.Type.MISS
                ? BlockPos.containing(hitResult.getLocation())
                : hitResult.getBlockPos().relative(hitResult.getDirection());
        Direction placeFace = hitResult.getType() == HitResult.Type.MISS
                ? Direction.UP
                : hitResult.getDirection();
        int radius = charge > 0.5f ? 1 : 0; // radius 1 => full 3x3x3 volume, support-filtered below

        for (BlockPos pos : BlockPos.betweenClosed(seed.offset(-radius, -radius, -radius),
                                                   seed.offset(radius, radius, radius))) {
            BlockPos target = pos.immutable();
            if (!level.getBlockState(target).isAir()) continue;
            if (!BaseFireBlock.canBePlacedAt(level, target, player.getDirection())) continue;

            // Forge's own canonical sequence (ForgeHooks#onPlaceItemIntoWorld): snapshot the
            // pre-placement state, place the block, THEN post the event, restoring the
            // snapshot if a listener vetoes it. Posting the event before setBlockAndUpdate (as
            // this used to) hands every listener a snapshot whose getCurrentBlock() still
            // reads air, since BlockSnapshot captures level state live at construction time -
            // block-filtering/logging mods (CoreProtect/Ledger/Prism-style) would then log the
            // placement as air instead of fire (I-2).
            BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, target);
            BlockState fire = BaseFireBlock.getState(level, target);
            level.setBlockAndUpdate(target, fire);
            if (net.minecraftforge.event.ForgeEventFactory.onBlockPlace(player, snapshot, placeFace)) {
                snapshot.restore(true, false); // a protection mod vetoed it
            }
        }
    }
}
