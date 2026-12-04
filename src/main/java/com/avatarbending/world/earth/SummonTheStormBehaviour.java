package com.avatarbending.world.earth;

import com.avatarbending.core.earth.DustCloudRules;
import com.avatarbending.entity.earth.DustCloudConstruct;
import com.avatarbending.primitive.Targeting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Summon the storm (earth spec #10, R): grit torn from the ground swirls round the bender and
 * abrades anyone who closes in. Ruling (from the plan): "abrades attackers" = every creature within
 * {@link DustCloudRules#STORM_RADIUS} of the bender takes a small earth blow and a flash of blindness
 * (unless the dust cannot blind it: {@link DustCloudConstruct#blinds}) every
 * {@link DustCloudRules#STORM_INTERVAL} ticks while the storm lasts. The grit is the ground's own
 * block under the bender (sand on sand, dirt on dirt).
 */
public final class SummonTheStormBehaviour implements StatusBehaviour {
    private static final Map<UUID, Integer> TICKS = new HashMap<>();

    @Override
    public void start(ServerPlayer player, float magnitude) {
        TICKS.put(player.getUUID(), 0);
        BlockState g = grit(player);
        DustCloudVfx.stormRise(player.serverLevel(), player.position(), g, radius(g));
    }

    @Override
    public void tick(ServerPlayer player, float magnitude) {
        int t = TICKS.merge(player.getUUID(), 1, Integer::sum);
        ServerLevel level = player.serverLevel();
        BlockState grit = grit(player);
        DustCloudVfx.storm(level, player.position(), grit, radius(grit), t);
        if (t % 40 == 0) EarthSoundCues.play(level, player.position(), "dust_cloud", "loop", 0.6f, 1.1f);
        if (t % DustCloudRules.STORM_INTERVAL == 0) abrade(player, level, grit, magnitude);
    }

    @Override
    public void end(ServerPlayer player) {
        TICKS.remove(player.getUUID());
        if (!player.isRemoved()) DustCloudVfx.settle(player.serverLevel(), player.position(), grit(player), 1.5);
    }

    /** One pulse of the storm: everyone close round the bender is abraded. */
    static void abrade(ServerPlayer player, ServerLevel level, BlockState grit, float magnitude) {
        float damage = DustCloudRules.stormDamage(magnitude);
        for (LivingEntity e : Targeting.sphere(level, player.position(), radius(grit), player)) {
            e.hurt(EarthDamage.source(player), damage);
            if (DustCloudConstruct.blinds(e, player.getUUID())) {
                e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, DustCloudRules.STORM_BLIND_TICKS, 0, false, true));
            }
            DustCloudVfx.abrade(level, e.position().add(0, e.getBbHeight() * 0.6, 0), grit);
            EarthSoundCues.play(level, e.position(), "dust_cloud", "impact", 0.5f, 1.4f);
        }
    }

    /** Sand makes the big storm ({@link DustCloudRules#SAND_STORM_RADIUS}), other earth the small one. */
    public static double radius(BlockState grit) {
        return DustCloudRules.stormRadius(grit.is(net.minecraft.tags.BlockTags.SAND));
    }

    /** The earth under or near the bender ({@link DustGround#near}); sand if there is none in reach. */
    static BlockState grit(ServerPlayer player) {
        BlockState s = DustGround.near(player);
        return s == null ? Blocks.SAND.defaultBlockState() : s;
    }
}
