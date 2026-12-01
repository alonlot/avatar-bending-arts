package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.entity.earth.SandSpoutConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.network.ServerVfxEmitter;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Earth spec ability 11, <b>Sand Spout</b> - canon <i>sandbending</i>, <i>sand spout</i>. L: a
 * whirling column of sand bursts up under the target (the creature the bender looks at, else the
 * aimed sand, else the sand a few blocks ahead), throwing it up, spinning it round and
 * disorienting it. Hold: a taller spout rises under the bender, who rides it for travel along
 * their look over sand; it slumps the moment it leaves sand (Si Wong sandbenders on their
 * sand-sailers; Lin and Su spouting Zaheer). <b>Sand only</b> ({@code minecraft:sand} tag): on any
 * other ground it fizzles. A full-Jing release makes either spout taller.
 *
 * <p>Animation: <b>deliberately not Hung Gar</b> (spec: the sandbending style resembles air- and
 * waterbending) - circular and continuous, weight high, feet light, both arms describing long
 * spirals: {@code sand_spout_windup} rises onto the toes as the arms begin to circle,
 * {@code sand_spout_spiral_loop} keeps both arms spiralling while held (the sand visibly whirls up
 * round the feet: {@link SandSpoutCharge}), {@code sand_spout_release} spirals both arms up and
 * flings them overhead as the column rises.
 */
public class SandSpout extends EarthAbility {
    public static final String WINDUP_CLIP = "avatarbending:sand_spout_windup";
    public static final String LOOP_CLIP = "avatarbending:sand_spout_spiral_loop";
    public static final String RELEASE_CLIP = "avatarbending:sand_spout_release";
    /** Seconds into the release clip where both arms are flung overhead. */
    public static final float STRIKE_SECONDS = 0.4f;

    static final double RANGE = 12.0;
    static final float LIFT_HEIGHT = 3f;
    static final int LIFT_LIFE = 40;
    static final float RIDE_MIN = 4f;
    static final float RIDE_SPAN = 6f;

    public SandSpout() {
        super("sand_spout", "sand_spout", AbilityVariant.PRIMARY, MasteryTier.ADEPT, 14f, 60);
    }

    /** Hold = the taller, ridden spout (R-INPUT: hold = PRIMARY cast with charge). */
    @Override
    public boolean usesCharge() {
        return true;
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float release = EarthCastContext.release(player);
        float boost = Math.min(2f, release);
        if (EarthRules.held(ctx.charge())) {
            BlockPos ground = EarthTargets.groundUnder(player, 1);
            if (player.isPassenger() || ground == null || !isSand(level.getBlockState(ground))) {
                fizzle(player, level);
                return;
            }
            float charge = Math.min(1f, ctx.charge());
            float height = Math.min(SandSpoutConstruct.MAX_HEIGHT, (RIDE_MIN + RIDE_SPAN * charge) * boost);
            int life = EarthRules.scaledTicks(100 + Math.round(100 * charge), release, 400);
            BlockState sand = level.getBlockState(ground);
            SandSpoutVfx.erupt(level, player.position(), sand);
            new ServerVfxEmitter(player, new ResourceLocation(id())).play(SandSpoutVfx.eruptSpec(player.position()));
            SandSpoutConstruct.ride(level, EarthEntities.SAND_SPOUT.get(), player, sand, height, life);
            EarthSoundCues.play(level, player.position(), familyPath(), "release", 1.0f, 0.85f);
        } else {
            Vec3 base = spoutBase(player, level, EarthCastContext.range(player, RANGE));
            if (base == null) {
                fizzle(player, level);
                return;
            }
            BlockState sand = level.getBlockState(BlockPos.containing(base.x, base.y - 0.5, base.z));
            SandSpoutVfx.erupt(level, base, sand);
            new ServerVfxEmitter(player, new ResourceLocation(id())).play(SandSpoutVfx.eruptSpec(base));
            SandSpoutConstruct.lift(level, EarthEntities.SAND_SPOUT.get(), player, base, sand,
                    LIFT_HEIGHT * boost, LIFT_LIFE);
            EarthSoundCues.play(level, base, familyPath(), "release", 1.0f, 1.1f);
        }
        EarthSoundCues.hero(level, player.position(), "sand_hiss", 1.0f, 1.0f);
    }

    /** Hold feedback: sand whirls up round the feet while the charge builds (shared EarthChargeTicker hook). */
    @Override
    protected void chargingTick(ServerPlayer player, int ticksHeld) {
        SandSpoutCharge.tick(player, ticksHeld);
    }

    static boolean isSand(BlockState state) {
        return state.is(BlockTags.SAND);
    }

    /**
     * Where an unridden spout rises: under the creature in a narrow cone of the look (at its feet),
     * else on the aimed sand, else on the sand a few blocks ahead (LB-2: a level look works). Null
     * when that ground is not sand.
     */
    @Nullable
    static Vec3 spoutBase(ServerPlayer player, ServerLevel level, double range) {
        List<LivingEntity> seen = Targeting.cone(player, range, Mire.CONE_DEGREES);
        BlockPos ground = Mire.aimPatch(player, range);
        if (ground == null || !isSand(level.getBlockState(ground))) return null;
        if (!seen.isEmpty()) {
            LivingEntity target = seen.get(0);
            BlockPos under = EarthTargets.groundUnder(target, 3);
            if (ground.equals(under)) return new Vec3(target.getX(), ground.getY() + 1.0, target.getZ());
        }
        return Vec3.atBottomCenterOf(ground.above());
    }

    private void fizzle(ServerPlayer player, ServerLevel level) {
        SandSpoutVfx.fizzle(level, player.position(), EarthFists.groundState(player));
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
    }
}
