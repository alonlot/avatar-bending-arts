package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.ShardFan;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthWorldEdit;
import com.avatarbending.world.earth.Metal;
import com.avatarbending.world.earth.MetalbendingVfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Earth spec ability 13, <b>Metalbending</b> - canon <i>metal levitation</i>, <i>hurl metal</i>,
 * <i>metal cables</i>, <i>ironshard cloud</i> (Toph escaping Xin Fu's cage; Kuvira's shard cloud).
 * L: lift a real metal block and hurl it (it lands as a block); with a cable spool held, a grapple
 * instead (an impulse, no rope entity: ruling P-24). Hold: the <b>ironshard cloud</b> - shards gather
 * in front of the bender while the key is held (a real hold, {@link MetalbendingCloud}) and fan out
 * on release, from carried iron (an ingot or nuggets, consumed) or a shattered metal block; shards never become blocks. Only for
 * players who learned the metalbending family; netherite (platinum) never bends.
 *
 * <p>Animation (P-3): the signature beat is a <b>squeeze</b> - both hands close slowly on nothing,
 * forearms tensing, before anything moves. The release clip is that squeeze (0 - {@link #SQUEEZE_TICKS}
 * ticks: the metal shudders in its place, glints drawn onto the hands) and then a flat two-handed
 * shove at {@link #STRIKE_SECONDS}: the metal is lifted after the squeeze and leaves on the shove.
 */
public class Metalbending extends EarthAbility {
    public static final String WINDUP_CLIP = "avatarbending:metalbending_windup";
    public static final String CHARGE_LOOP_CLIP = "avatarbending:metalbending_charge_loop";
    public static final String RELEASE_CLIP = "avatarbending:metalbending_release";
    /** Upright, knees bent, one arm along the cable: held by the client while LINE_SKATING is on. */
    public static final String LINE_SKATING_CLIP = "avatarbending:metalbending_line_skating";

    /** The squeeze: nothing moves for this long. */
    public static final int SQUEEZE_TICKS = 6;
    /** The metal levitates this long before the shove. */
    public static final int LIFT_TICKS = 5;
    /** Ticks from the cast to the shove: the release clip's strike beat. */
    public static final int STRIKE_TICKS = SQUEEZE_TICKS + LIFT_TICKS;
    public static final float STRIKE_SECONDS = STRIKE_TICKS / 20f;

    static final double REACH = 6.0;
    static final float HURL_DAMAGE = 7f;
    static final double HURL_SPEED = 1.8;
    static final double LIFT_HEIGHT = 1.3;
    static final double GRAPPLE_RANGE = 24.0;
    static final double GRAPPLE_SPEED = 2.0;
    /** The grapple cable stays drawn this long (it also ends when the bender reaches the anchor). */
    public static final int CABLE_TICKS = 30;
    static final float SHARD_DAMAGE = ShardFan.damageEach(ShardFan.TOTAL_DAMAGE, ShardFan.CLOUD);
    static final float SHARD_SPREAD = ShardFan.SPREAD;
    static final double SHARD_SPEED = 1.8;
    static final int SHARD_LIFE = 40;

    public Metalbending() {
        super("metalbending", "metalbending", AbilityVariant.PRIMARY, MasteryTier.MASTER, 10f, 20);
    }

    @Override
    public boolean usesCharge() {
        return true;
    }

    /** The ironshard cloud gathering while the key is held. */
    @Override
    protected void chargingTick(ServerPlayer player, int ticksHeld) {
        MetalbendingCloud.charging(player, ticksHeld);
        if (ticksHeld >= GATHER_FROM && (ticksHeld - GATHER_FROM) % LOOP_SOUND_EVERY == 0) {
            EarthSoundCues.play(player.serverLevel(), player.position(), familyPath(), "loop", 0.5f, 1.0f);
        }
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        if (EarthRules.held(ctx.charge())) {
            ironshardCloud(player, level, release);
        } else if (Metal.holdsSpool(player)) {
            grapple(player, level);
        } else {
            hurl(player, level, release);
        }
    }

    // ---------------------------------------------------------------- hurl

    private void hurl(ServerPlayer player, ServerLevel level, float release) {
        BlockPos source;
        try (EarthEditSession s = EarthWorldEdit.beginMetal(level, player, id(), 1)) {
            source = Metal.source(player, s, EarthCastContext.range(player, REACH));
        }
        if (source == null) {
            fizzle(player, level);
            return;
        }
        BlockState shown = level.getBlockState(source);
        EarthSoundCues.hero(level, player.position(), "metal_groan_ping", 0.7f, 0.9f);
        MetalbendingVfx.squeeze(player, 0, 0f);
        for (int t = 1; t < SQUEEZE_TICKS; t++) {
            final int tick = t;
            EarthScheduler.schedule(level, t, () -> {
                if (!player.isAlive()) return;
                MetalbendingVfx.squeeze(player, tick, tick / (float) SQUEEZE_TICKS);
                if (tick % 2 == 0) MetalbendingVfx.shudder(player, level, source, shown, tick);
            });
        }
        EarthScheduler.schedule(level, SQUEEZE_TICKS, () -> lift(player, level, source, release));
    }

    private void lift(ServerPlayer player, ServerLevel level, BlockPos source, float release) {
        if (!player.isAlive() || player.isRemoved()) return;
        EarthBlockConstruct metal;
        try (EarthEditSession s = EarthWorldEdit.beginMetal(level, player, id(), 1)) {
            if (!s.isMetal(source) || !s.canBend(source)) {
                fizzle(player, level);
                return;
            }
            EarthEditSession.Take take = s.take(source, Direction.UP);
            if (!take.construct()) {
                fizzle(player, level);
                return;
            }
            MetalbendingVfx.liftOff(player, level, source, take.state());
            metal = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                    Vec3.atBottomCenterOf(source), take.state(), id(), 100);
            metal.bent().damage(EarthRules.scaled(HURL_DAMAGE, release), 0).reaction(com.avatarbending.core.combat.HitReaction.SKID)
                    .aimAt(EarthFists.aimed(player))
                    .rise(LIFT_TICKS, HURL_SPEED, Direction.UP, LIFT_HEIGHT);
            if (take.phantom()) metal.phantom();
        }
        final EarthBlockConstruct flying = metal;
        EarthScheduler.schedule(level, LIFT_TICKS, () -> {
            if (flying.isRemoved()) return;
            Vec3 c = flying.position().add(0, flying.getBbHeight() / 2.0, 0);
            MetalbendingVfx.shove(player, c, player.getLookAngle());
            MetalbendingVfx.follow(player, level, flying, true);
            EarthSoundCues.play(level, c, familyPath(), "release", 1.0f, 0.85f);
        });
    }

    // ---------------------------------------------------------------- grapple

    private void grapple(ServerPlayer player, ServerLevel level) {
        BlockHitResult hit = Targeting.raycastBlock(player, GRAPPLE_RANGE);
        if (hit.getType() != HitResult.Type.BLOCK) {
            EarthSoundCues.play(level, player.position(), familyPath(), "cable_crack", 0.5f, 1.4f);
            MetalbendingVfx.fizzle(player);
            return;
        }
        final Vec3 anchor = hit.getLocation();
        MetalbendingVfx.squeeze(player, 0, 0.5f);
        MetalbendingVfx.cable(player, anchor, STRIKE_TICKS + CABLE_TICKS);
        EarthScheduler.schedule(level, STRIKE_TICKS, () -> {
            // The spool must still be in hand when the cable pulls (a swap or drop during the squeeze lets go).
            if (!player.isAlive() || !Metal.holdsSpool(player)) return;
            Vec3 to = anchor.subtract(player.position().add(0, 1.0, 0));
            double distance = to.length();
            if (distance < 1.5) return;
            Vec3 pull = to.normalize().scale(Math.min(GRAPPLE_SPEED, 0.25 * distance)).add(0, 0.25, 0);
            player.setDeltaMovement(pull);
            player.hurtMarked = true;
            player.resetFallDistance();
            MetalbendingVfx.anchor(player, anchor);
            EarthSoundCues.play(level, player.position(), familyPath(), "cable_zip", 0.9f, 1.0f);
        });
    }

    // ---------------------------------------------------------------- ironshard cloud

    private void ironshardCloud(ServerPlayer player, ServerLevel level, float release) {
        if (!Metal.isMetalbender(player)) {
            // Not a metalbender: nothing is spent and nothing is gathered (a hold's shards drop).
            MetalbendingCloud.Gathered stray = MetalbendingCloud.claim(player);
            if (stray != null) stray.drop();
            fizzle(player, level);
            return;
        }
        MetalbendingCloud.Gathered gathered = MetalbendingCloud.claim(player);
        int shards = 0;
        BlockState shardState = Metal.ironShard();
        if (Metal.consume(player, Items.IRON_INGOT, 1) == 1) {
            shards = ShardFan.CLOUD;
        } else {
            shards = Metal.consume(player, Items.IRON_NUGGET, ShardFan.CLOUD);
        }
        if (shards == 0) {
            try (EarthEditSession s = EarthWorldEdit.beginMetal(level, player, id(), 1)) {
                BlockPos pos = Metal.aimed(player, s, EarthCastContext.range(player, REACH));
                if (pos != null) {
                    EarthEditSession.Take take = s.take(pos, Direction.UP);
                    if (take.construct()) {
                        shards = ShardFan.CLOUD;
                        shardState = take.state();
                        MetalbendingVfx.liftOff(player, level, pos, take.state());
                    }
                }
            }
        }
        if (shards == 0) {
            if (gathered != null) gathered.drop();
            fizzle(player, level);
            return;
        }
        // The shards: those the hold gathered (kept), then fresh ones at the same places.
        List<EarthBlockConstruct> cloud = new ArrayList<>();
        if (gathered != null) cloud.addAll(gathered.take(shards));
        while (cloud.size() < shards) {
            cloud.add(MetalbendingCloud.spawn(player, level, shardState, id()));
        }
        final int n = cloud.size();
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.9f, 1.4f);
        final float damage = EarthRules.scaled(SHARD_DAMAGE, release);
        final float knock = 0.2f * release;
        // Until the shove the cloud keeps hanging in front of the bender (HELD shards drop if nobody holds them).
        for (int t = 1; t < STRIKE_TICKS; t++) {
            EarthScheduler.schedule(level, t, () ->
                    MetalbendingCloud.arrange(player, cloud, n, SHARD_SPREAD, player.tickCount));
        }
        EarthScheduler.schedule(level, STRIKE_TICKS, () -> {
            List<double[]> fan = ShardFan.directions(player.getYRot(), player.getXRot(), n, SHARD_SPREAD, ShardFan.TILT);
            Vec3 eye = player.getEyePosition();
            for (int i = 0; i < n; i++) {
                EarthBlockConstruct shard = cloud.get(i);
                if (shard.isRemoved()) continue;
                double[] d = fan.get(i);
                shard.hurl(new Vec3(d[0], d[1], d[2]).scale(SHARD_SPEED), damage, knock, SHARD_LIFE);
            }
            MetalbendingVfx.cloudRelease(player, eye.add(player.getLookAngle().scale(1.0)), player.getLookAngle());
            EarthSoundCues.play(level, player.position(), familyPath(), "release", 1.0f, 1.3f);
        });
    }

    private void fizzle(ServerPlayer player, ServerLevel level) {
        MetalbendingVfx.fizzle(player);
        EarthParticles.dust(level, player.position().add(0, 0.1, 0), Metal.ironShard(), 3, 0.2);
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
    }

    /** The 3 s metal-stress loop clip is replayed this often while the shards gather. */
    private static final int LOOP_SOUND_EVERY = 56;

    /** Hold ticks before the cloud gathers: the first tick a release would count as a hold. */
    public static final int GATHER_FROM = (int) Math.ceil(EarthRules.HOLD_THRESHOLD * ChargeClock.MAX_CHARGE_TICKS);
}
