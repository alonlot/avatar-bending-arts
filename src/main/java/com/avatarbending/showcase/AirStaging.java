package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.air.AirClips;
import com.avatarbending.ability.air.AirGuard;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.world.earth.EarthScheduler;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import static com.avatarbending.showcase.ShowcaseStage.CASTER_X;
import static com.avatarbending.showcase.ShowcaseStage.CASTER_Z;

/**
 * Staging of the air final-review takes (dev tooling): what a variant acts on is in the take. Called once from
 * {@link ShowcaseStage}; every method schedules against server ticks after staging (the director settles 20 ticks,
 * rolls 10 and presses the key at about tick {@value #PRESS}).
 */
final class AirStaging {
    /** The tick the director presses the bend key at (about). */
    static final int PRESS = 31;

    private AirStaging() {}

    static void apply(ServerPlayer player, ServerLevel level, int y0, ShowcaseRoster.Take take) {
        String profile = take.profile();
        if (ShowcaseRoster.PROFILE_BLASTS_INCOMING.equals(profile)) blastsIncoming(level, y0, take);
        if (ShowcaseRoster.PROFILE_STANCE_BLOW.equals(profile)) stanceBlow(player, level, y0, take);
        if (ShowcaseRoster.PROFILE_ITEMS_SCATTERED.equals(profile)) itemsScattered(level, y0);
        if (ShowcaseRoster.PROFILE_ALLY_FUNNEL.equals(profile)) allyFunnel(level, y0);
        if (ShowcaseRoster.PROFILE_ROCK_INCOMING.equals(profile)) rockIncoming(level, y0, take);
        if (ShowcaseRoster.PROFILE_SPOUT_AVATAR_SAND.equals(profile)) spoutAvatarSand(player, level, y0);
        if (ShowcaseRoster.PROFILE_LAVA_AHEAD.equals(profile)) lavaAhead(level, y0);
        if (ShowcaseRoster.PROFILE_CLOUD_MOB.equals(profile)) cloudMob(level, y0, take);
        if (ShowcaseRoster.PROFILE_SHOUT_NEAR.equals(profile)) shoutNear(level, y0);
        if (ShowcaseRoster.PROFILE_SPIRIT_BOND.equals(profile)) spiritBond(player, level, y0);
    }

    /** Takes whose subject needs the lane clear: the stock dummies stand well off to the side instead of behind it. */
    static boolean clearLane(String profile) {
        return ShowcaseRoster.PROFILE_STANCE_BLOW.equals(profile) || ShowcaseRoster.PROFILE_LEVITATE_LOAD.equals(profile)
                || ShowcaseRoster.PROFILE_AUGMENT_THROWN.equals(profile)
                || ShowcaseRoster.PROFILE_ROCK_INCOMING.equals(profile) || ShowcaseRoster.PROFILE_LAVA_AHEAD.equals(profile);
    }

    /** Ticks from the release to the strike keyframe of {@code abilityId}'s release clip. */
    static int strikeTicks(String abilityId) {
        return Math.round(AirClips.strikeSeconds(AirClips.of(abilityId).release()) * 20f);
    }

    /** The tick the key goes up. */
    static int release(ShowcaseRoster.Take take) { return PRESS + take.holdTicks(); }

    /**
     * One rival air ball from {@code from} that reaches {@code aim} at server tick {@code arrive}; {@code damage} is
     * what it does if nothing turns it aside.
     */
    static void rivalBall(ServerLevel level, Vec3 from, Vec3 aim, double speed, int arrive, float damage) {
        net.minecraft.world.entity.player.Player rival = net.minecraftforge.common.util.FakePlayerFactory.get(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("showcase-rival".getBytes()), "rival"));
        Vec3 dir = aim.subtract(from).normalize();
        double dist = from.distanceTo(aim);
        var id = new ResourceLocation(AvatarBending.MODID, "air_ball");
        var params = AirProjectileConstruct.Params.builder(dir).speed(speed).range(dist + 6)
                .hitRadius(0.45f).size(0.55f, 0.55f).damage(damage).knockback(0f, 0f)
                .hit(AirLinks.Hit.SPIRAL)
                .shape(AirProjectileConstruct.Shape.BALL).power(0.7f).build();
        int leave = Math.max(1, arrive - (int) Math.ceil(dist / speed));
        EarthScheduler.schedule(level, leave, () -> {
            if (!(rival instanceof ServerPlayer fake)) return;
            fake.moveTo(from.x, from.y - fake.getEyeHeight(), from.z);
            AirProjectileConstruct.launch(fake, id, from, params);
        });
    }

    /**
     * Air Shield: rival blasts fly in at the caster, two while a tapped shield stands (up from the strike for one
     * second), two more later in a held one (up for up to four). Alternately from its left front and right front, each
     * reaching the dome's edge (2.5 blocks out) at the stated tick.
     */
    private static void blastsIncoming(ServerLevel level, int y0, ShowcaseRoster.Take take) {
        int up = release(take) + strikeTicks(take.abilityId());
        Vec3 chest = new Vec3(CASTER_X + 0.5, y0 + 2.0, CASTER_Z + 0.5);
        int[] after = take.holdTicks() > ShowcaseRoster.TAP_TICKS ? new int[] {4, 14, 30, 46} : new int[] {3, 11};
        for (int i = 0; i < after.length; i++) {
            double side = i % 2 == 0 ? 1 : -1;
            Vec3 from = new Vec3(CASTER_X + 0.5 + side * 6.0, y0 + 2.3, CASTER_Z + 0.5 + 4.5);
            // the ball is 2.5 blocks from the chest (the dome's edge) 5 ticks before it would reach the chest
            rivalBall(level, from, chest, 0.5, up + after[i] + 5, 0f);
        }
    }

    /**
     * Stunning stance: a husk stands 7 blocks down the lane, on the far side of the caster from the camera, and its blow is thrown at it (a rival air ball that
     * only shows it, and the blow itself, struck through the guard's own damage rule because a creative caster takes
     * none), so the stance takes it, keeps its footing and the blast goes back at the husk.
     */
    private static void stanceBlow(ServerPlayer player, ServerLevel level, int y0, ShowcaseRoster.Take take) {
        Mob striker = EntityType.HUSK.create(level);
        if (striker == null) return;
        // far side of the caster from the camera, down the dummy lane: caster, incoming blast and returned blast read in one line
        Vec3 at = new Vec3(CASTER_X + 0.5 + 0.4, y0 + 1, CASTER_Z + 0.5 + 7.5);
        striker.moveTo(at.x, at.y, at.z, 0f, 0f);
        striker.setNoAi(true);
        striker.setPersistenceRequired();
        striker.setSilent(true);
        striker.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(CASTER_X + 0.5, y0 + 2, CASTER_Z + 0.5));
        level.addFreshEntity(striker);
        int blow = release(take) + strikeTicks(take.abilityId()) + 14;
        Vec3 chest = new Vec3(CASTER_X + 0.5, y0 + 2.0, CASTER_Z + 0.5);
        rivalBall(level, at.add(0, 1.3, 0), chest, 0.6, blow, 0f);
        EarthScheduler.schedule(level, blow, () -> {
            if (striker.isAlive()) AirGuard.adjust(player, level.damageSources().mobAttack(striker), 3f);
        });
    }

    /**
     * Air Blades: a rival's boulder is thrown at the caster along the lane at chest height (0.3 blocks per tick,
     * no damage), timed to meet the crescent 5 blocks ahead, 3 ticks after it leaves.
     */
    private static void rockIncoming(ServerLevel level, int y0, ShowcaseRoster.Take take) {
        net.minecraft.world.entity.player.Player rival = net.minecraftforge.common.util.FakePlayerFactory.get(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("showcase-rival".getBytes()), "rival"));
        // the flight line ends at the meeting point 5 blocks ahead (the line is lifted to cancel the rock's gravity
        // only over that length), hand height, so the rock is level with the crescent when they meet
        double[] from = {CASTER_X + 0.5, y0 + 2.1, CASTER_Z + 0.5 + 10.0};
        double[] to = {CASTER_X + 0.5, y0 + 2.1, CASTER_Z + 0.5 + 5.0};
        double speed = 0.3;
        double[] v = com.avatarbending.core.earth.ShowcaseRockFlight.velocity(from, to, speed);
        int spawn = Math.max(2, release(take) + strikeTicks(take.abilityId()) + 3 - (int) Math.round(5.0 / speed));
        EarthScheduler.schedule(level, spawn, () -> {
            if (!(rival instanceof ServerPlayer fake)) return;
            com.avatarbending.entity.earth.EarthBlockConstruct.create(level,
                            com.avatarbending.registry.EarthEntities.EARTH_BLOCK.get(), fake,
                            new Vec3(from[0], from[1] - 0.3, from[2]), net.minecraft.world.level.block.Blocks.COBBLED_DEEPSLATE.defaultBlockState(),
                            "avatarbending:earth_fists", 80)
                    .phantom().quietFlight().scaled(1.0f).damage(0f, 0.0).aim(new Vec3(v[0], v[1], v[2]))
                    .fly(new Vec3(v[0], v[1], v[2]));
        });
    }

    /**
     * Air Spout in the Avatar State over sand: a sand floor under and round the caster, a dark sandstone below it, and the
     * caster an air Avatar (water opened) who enters the Avatar State a few ticks after staging, before the key press.
     */
    private static void spoutAvatarSand(ServerPlayer player, ServerLevel level, int y0) {
        net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int x = CASTER_X - 6; x <= CASTER_X + 6; x++) {
            for (int z = CASTER_Z - 6; z <= CASTER_Z + 8; z++) {
                level.setBlock(p.set(x, y0, z), net.minecraft.world.level.block.Blocks.SAND.defaultBlockState(), 2);
                level.setBlock(p.set(x, y0 - 1, z), net.minecraft.world.level.block.Blocks.SANDSTONE.defaultBlockState(), 2);
            }
        }
        com.avatarbending.core.BenderData.of(player).ifPresent(d -> {
            var s = d.state();
            s.avatar().setAvatar(true);
            s.avatar().openElement(com.avatarbending.core.Element.WATER);
            s.avatar().setStateTicks(0);
            s.avatar().setStateReadyAt(0);
        });
        com.avatarbending.core.BenderCapability.sync(player);
        EarthScheduler.schedule(level, 4, () -> com.avatarbending.avatar.AvatarState.tryEnter(player, false));
        // the column ends part-way through the take (a hold released), so the dust blast at its foot is on the sheet
        EarthScheduler.schedule(level, 150, () -> com.avatarbending.core.BenderData.of(player).ifPresent(d ->
                com.avatarbending.ability.air.AirChannels.stopAll(player, d.state(),
                        com.avatarbending.core.air.bending.ChannelRules.EndReason.FINISHED)));
    }

    /**
     * Air Swipe, held: a lava trough 5 wide and 5 deep in a blackstone rim, 4 to 8 blocks ahead, lava at the height of the
     * swing's volume (a block above the floor), so the crescent crosses it and turns it to basalt.
     */
    private static void lavaAhead(ServerLevel level, int y0) {
        net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int x = CASTER_X - 3; x <= CASTER_X + 3; x++) {
            for (int z = CASTER_Z + 3; z <= CASTER_Z + 9; z++) {
                boolean rim = x == CASTER_X - 3 || x == CASTER_X + 3 || z == CASTER_Z + 3 || z == CASTER_Z + 9;
                level.setBlock(p.set(x, y0 + 1, z), (rim ? net.minecraft.world.level.block.Blocks.BLACKSTONE
                        : net.minecraft.world.level.block.Blocks.LAVA).defaultBlockState(), 2);
            }
        }
    }

    /** Air Pull's gather: six loose items on the floor round the caster, 3 to 7 blocks out, in front and behind. */
    private static void itemsScattered(ServerLevel level, int y0) {
        int[][] spots = {{3, 3}, {-3, 2}, {4, 5}, {-2, 5}, {1, 3}, {-4, 4}};
        net.minecraft.world.level.ItemLike[] kinds = {Items.APPLE, Items.IRON_INGOT, Items.FEATHER, Items.DIAMOND,
                Items.GOLDEN_CARROT, Items.EMERALD};
        for (int i = 0; i < spots.length; i++) {
            ItemEntity item = new ItemEntity(level, CASTER_X + 0.5 + spots[i][0], y0 + 1.1, CASTER_Z + 0.5 + spots[i][1],
                    new ItemStack(kinds[i]));
            item.setDeltaMovement(Vec3.ZERO);
            item.setPickUpDelay(32767);
            item.setUnlimitedLifetime();
            level.addFreshEntity(item);
        }
    }

    /**
     * Tornado merge: an Air Nomad stands at the caster's far (left) side beside a small funnel of its own behind the caster, which drifts forward into the merged one after the strike, so the merged
     * tornado is made of two (the merge counts the nomad and takes the funnel in).
     */
    private static void allyFunnel(ServerLevel level, int y0) {
        var ally = com.avatarbending.registry.NpcEntities.AIR_NOMAD_BENDER.get().create(level);
        if (ally == null) return;
        ally.moveTo(CASTER_X + 0.5 + 2.0, y0 + 1, CASTER_Z + 0.5 - 2.5, 90f, 0f);
        ally.configure(com.avatarbending.npc.NpcRank.SOLDIER, com.avatarbending.npc.NpcRole.MONK);
        ally.setNoAi(true);
        ally.setPersistenceRequired();
        level.addFreshEntity(ally);
        var id = new ResourceLocation(AvatarBending.MODID, "tornado");
        // a small standing funnel behind the caster's line, so its drift into the merged one (which peels off ahead) runs across the camera's view
        com.avatarbending.entity.air.AirVortexConstruct.spawn(ally.proxy(), id,
                new Vec3(CASTER_X + 0.5 + 2.0, y0 + 1, CASTER_Z + 0.5 - 4.5),
                com.avatarbending.entity.air.AirVortexConstruct.Mode.STATIC, Vec3.ZERO, 0, 1.6f, 6f, 400, 0.5f);
    }

    /**
     * Cloudbending: once the cloud is laid (a few ticks after the strike) a pig is set on top of it, so the platform is
     * seen carrying a creature.
     */
    private static void cloudMob(ServerLevel level, int y0, ShowcaseRoster.Take take) {
        int at = release(take) + strikeTicks(take.abilityId());
        EarthScheduler.schedule(level, at, () -> placePigOnCloud(level, y0, 12));
    }

    /** Looks for the cloud every 2 ticks (the press can land a tick or two either side of the estimate) and sets a pig on it. */
    private static void placePigOnCloud(ServerLevel level, int y0, int triesLeft) {
        var box = new net.minecraft.world.phys.AABB(CASTER_X - 12, y0, CASTER_Z - 12, CASTER_X + 12, y0 + 12, CASTER_Z + 16);
        for (var cloud : level.getEntitiesOfClass(com.avatarbending.entity.air.CloudPlatformConstruct.class, box)) {
            var pig = EntityType.PIG.create(level);
            if (pig == null) return;
            pig.moveTo(cloud.getX(), cloud.getBoundingBox().maxY + 0.05, cloud.getZ(), 90f, 0f);
            pig.setNoAi(true);
            pig.setPersistenceRequired();
            pig.setSilent(true);
            level.addFreshEntity(pig);
            return;
        }
        if (triesLeft > 0) EarthScheduler.schedule(level, 2, () -> placePigOnCloud(level, y0, triesLeft - 1));
    }

    /** Twisting wind: a husk stands inside the shout's 6 blocks, at the caster's left front (away from the camera). */
    private static void shoutNear(ServerLevel level, int y0) {
        Mob mob = EntityType.HUSK.create(level);
        if (mob == null) return;
        mob.moveTo(CASTER_X + 0.5 + 1.8, y0 + 1, CASTER_Z + 0.5 + 3.0, 0f, 0f);
        mob.setPersistenceRequired();
        mob.setSilent(true);
        mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        mob.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(0.0);
        mob.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(CASTER_X + 0.5, y0 + 2, CASTER_Z + 0.5));
        level.addFreshEntity(mob);
    }

    /** Seeking spirit: the caster's own tamed wolf stands 3 blocks to the camera side and 1.5 ahead, in the open, so the ghost settles over it with floor and sky behind. */
    private static void spiritBond(ServerPlayer player, ServerLevel level, int y0) {
        var wolf = EntityType.WOLF.create(level);
        if (wolf == null) return;
        wolf.moveTo(CASTER_X + 0.5 - 3.0, y0 + 1, CASTER_Z + 0.5 + 1.5, 0f, 0f);
        wolf.setOwnerUUID(player.getUUID());
        wolf.setTame(true);
        wolf.setNoAi(true);
        wolf.setPersistenceRequired();
        wolf.setSilent(true);
        level.addFreshEntity(wolf);
    }
}
