package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.primitive.VfxQuality;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * <p>Visuals now go through the Plan 1B VfxSpec seam ({@link AbilityContext#vfx()}): this class
 * only ever describes the effect it wants ({@link VfxSpec.FlameTrail}) and never touches
 * {@code VfxConfig}, {@code AvatarPostChain}, {@code FlameParticleOptions} or any renderer -
 * those are all client-only concerns, decided per-viewer by
 * {@code com.avatarbending.client.vfx.ClientVfxHandler} on the other end of the packet
 * {@code ServerVfxEmitter} sends. This class must stay free of any {@code client}-package
 * import; a dedicated server loads this class to run the ability, and Plan 1B's Amendment 1
 * review caught an earlier draft that called those client-only classes directly here, which is
 * a guaranteed {@code NoClassDefFoundError} the first time any player casts on a dedicated
 * server.
 *
 * <p>Damage is fire damage via {@link FireDamage#source(ServerPlayer)} (Plan 1D Amendment 1),
 * not {@code playerAttack}: the hit and the ignition now agree that this is fire, so Fire
 * Resistance negates both and fire-immune mobs (blazes, magma cubes, wither skeletons) ignore
 * both. This is the reference pattern every later fire ability follows.
 */
public class FireFists implements ServerAbility {
    private static final double RANGE = 18.0;
    private static final float BASE_DAMAGE = 3.0f;
    private static final float CHARGED_DAMAGE = 9.0f;
    private static final int BASE_IGNITE_SECONDS = 3;
    private static final int BASE_TRAIL_PARTICLES = 6;
    private static final int RIBBON_LIFE_TICKS = 8;

    @Override public String id() { return "avatarbending:fire_fists"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 6f; }
    @Override public int cooldownTicks() { return 8; }

    /**
     * How many flame particles this cast spawns, before per-step distribution along the trail.
     * Extracted as a static pure function (takes {@link VfxQuality} as a parameter rather than
     * reading a config singleton) so quality/charge scaling is unit-testable without a
     * {@code ServerLevel} or a loaded config, and so it can be called from either the server
     * (never - see class javadoc) or, as it actually is, from
     * {@code ClientVfxHandler} on the client, per viewer.
     */
    public static int particleCountFor(VfxQuality quality, float charge) {
        float c = Math.max(0f, Math.min(1f, charge));
        int base = BASE_TRAIL_PARTICLES + Math.round(c * BASE_TRAIL_PARTICLES);
        return quality.scaleParticles(base);
    }

    @Override
    public void execute(AbilityContext ctx) {
        var player = ctx.player();
        ServerLevel level = player.serverLevel();
        float charge = Math.max(0f, Math.min(1f, ctx.charge()));

        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = Targeting.lookBlock(player, RANGE);
        Vec3 end = hit.getLocation();

        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 0.8f, 1.2f - charge * 0.4f);

        // Fire affects the world: the impact point ignites, per master spec 5.4. Unchanged from
        // Plan 1A - this task only touches rendering.
        igniteAt(level, player, hit, charge);

        LivingEntity target = Targeting.raycastEntity(player, RANGE);
        boolean hitTarget = target != null;
        Vec3 impactPoint = end;
        if (target != null) {
            float damage = BASE_DAMAGE + (CHARGED_DAMAGE - BASE_DAMAGE) * charge;
            // Real fire damage (avatarbending:fire_bending, in minecraft:is_fire): Fire
            // Resistance and fire-immune mobs ignore it, agreeing with setSecondsOnFire below.
            target.hurt(FireDamage.source(player), damage);
            target.setSecondsOnFire(BASE_IGNITE_SECONDS + (int) (charge * 4));
            impactPoint = new Vec3(target.getX(),
                    target.getY() + target.getBbHeight() * 0.5, target.getZ());
        }

        // I-5 fix: the trail must terminate at the nearer of the block hit and the entity hit,
        // not always at the block hit (which is the block hit or max range - 18 blocks - even
        // when a much closer mob was punched). Targeting.raycastEntity already bounds its search
        // to no further than the block hit, so impactPoint (the entity's centre when hitTarget,
        // otherwise the block hit itself) is always the nearer of the two - passing it as both
        // the trail endpoint and the impact-burst point makes the ember trail/ribbon stop exactly
        // where the burst is drawn, instead of shooting through the mob and out the far side.
        // Gameplay (damage/ignite/hit detection above) is untouched - only these VfxSpec values
        // change.
        ctx.vfx().play(new VfxSpec.FlameTrail(eye, impactPoint, charge, hitTarget, impactPoint,
                RIBBON_LIFE_TICKS));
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
