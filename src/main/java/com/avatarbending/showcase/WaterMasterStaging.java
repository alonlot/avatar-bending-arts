package com.avatarbending.showcase;

import com.avatarbending.config.WaterConfig;
import com.avatarbending.core.water.LunarCalendar;
import com.avatarbending.core.water.LunarEclipseSchedule;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.registry.WaterEntities;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Showcase staging extras for the master-tier water families (Plan 2D Tasks 15-16), applied after
 * the caster is staged. They only set the scene each technique needs to do anything at all; they
 * never change the ability:
 * <ul>
 *   <li>healing: a pool at the caster's side (the source), the caster wounded, and a poisoned,
 *       confused villager ally three blocks ahead in the line of sight (R and shift target it);</li>
 *   <li>plantbending: a pool, a swamp thicket (grass, ferns, leaf bushes on moss) around the first
 *       dummy (seize), plants around the caster's feet (drain) and a potion in hand (shift);</li>
 *   <li>bloodbending: a full-moon night (its hard gate). The recorder's camera player gets night
 *       vision so the night take is readable; the game itself is darker than the sheet.</li>
 * </ul>
 * Coordinates are relative to the caster block, +x the caster's left, +z ahead (as the stage).
 */
public final class WaterMasterStaging {
    private WaterMasterStaging() {}

    public static void apply(ServerPlayer player, ShowcaseRoster.Take take, int y0) {
        String family = take.family();
        ServerLevel level = player.serverLevel();
        if (take.abilityId().equals("avatarbending:ice_spear_anchor") || take.abilityId().equals("avatarbending:ice_sled_ramp")) {
            openWall(level, y0);
        }
        if (bigWater() && take.variant() == com.avatarbending.ability.AbilityVariant.PRIMARY && take.holdTicks() > ShowcaseRoster.TAP_TICKS
                && (take.abilityId().equals("avatarbending:water_bullet") || take.abilityId().equals("avatarbending:water_shield"))) {
            bigWater(level, take, y0); // round-2 items 02 / 13: a lake beside the caster (extra takes, named *_bigwater)
        } else if (take.abilityId().equals("avatarbending:water_shield")) {
            shieldArrow(level, player);
        }
        if ((take.abilityId().equals("avatarbending:water_bullet") || take.abilityId().equals("avatarbending:water_whip"))
                && take.variant() == com.avatarbending.ability.AbilityVariant.PRIMARY
                && take.holdTicks() <= ShowcaseRoster.TAP_TICKS) {
            // Fight feel 2.2: the bender already holds a mass, so the strike takes it and the water coils back.
            Vec3 pos = player.position().add(0, 1.2, 0).add(player.getLookAngle().scale(1.6));
            WaterMassConstruct held = WaterConstruct.spawnFor(level, WaterEntities.WATER_MASS.get(), player,
                    new ResourceLocation("avatarbending:stream_the_water"), pos, WaterMassConstruct.LIFE_TICKS,
                    WaterPhase.LIQUID, 1.4f);
            held.setVolume(4);
        }
        if (heavyTarget() && take.abilityId().equals("avatarbending:water_whip")
                && take.variant() == com.avatarbending.ability.AbilityVariant.PRIMARY
                && take.holdTicks() > ShowcaseRoster.TAP_TICKS) {
            heavyTarget(level, y0); // round-2 item 12: an iron golem where the first dummy stands
        }
        if (avatarState() && family.equals("avatarbending:water_spout")) {
            // Round-2 item 15: the caster is in the Avatar State (the taller spout, the travelling tornado).
            com.avatarbending.core.BenderData.of(player).ifPresent(d -> d.state().avatar().setStateTicks(2400));
        }
        if (take.abilityId().equals("avatarbending:water_rings") && take.variant() == com.avatarbending.ability.AbilityVariant.PRIMARY
                && take.holdTicks() <= ShowcaseRoster.TAP_TICKS) {
            crescentStage(level, player, y0);
        }
        if (plainRings() && take.abilityId().equals("avatarbending:water_rings") && take.variant() == com.avatarbending.ability.AbilityVariant.PRIMARY
                && take.holdTicks() > ShowcaseRoster.TAP_TICKS) {
            clearDummies(level, y0); // no creature in the aim: the hold raises the caster's own rings, not the snare round a target
        }
        if (crashWave() && take.abilityId().equals("avatarbending:water_shield_sphere")) crashWave(level, player, y0);
        if (tendril() && take.abilityId().equals("avatarbending:water_shield_sphere")) tendril(level, player, y0);
        switch (family) {
            case "avatarbending:healing" -> healing(level, player, take, y0);
            case "avatarbending:plantbending" -> plantbending(level, player, take, y0);
            case "avatarbending:bloodbending" -> bloodbending(level, player);
            case "avatarbending:phase_change" -> phaseChange(level, player, take);
            case "avatarbending:stream_the_water" -> streamTheWater(level, player, take, y0);
            case "avatarbending:ice_spear" -> iceSpear(level, take, y0);
            case "avatarbending:ice_sled" -> iceSled(level, take, y0);
            case "avatarbending:ice_breath" -> iceBreath(level, take, y0);
            case "avatarbending:water_cloak" -> waterCloak(level, take, y0);
            case "avatarbending:ice_claws" -> iceClaws(level, take, y0);
            case "avatarbending:ice_prison" -> icePrison(level, take, y0);
            default -> { }
        }
        if (take.abilityId().equals("avatarbending:water_rings_suspend_rain")) suspendRain(level, player, y0);
        if (boatJet() && take.abilityId().equals("avatarbending:ice_sled")) boatJet(level, player, y0);
        if (jointFreeze() && take.abilityId().equals("avatarbending:ice_prison_encase")) jointFreeze(level, player, y0);
    }

    /** Whether the full take of Water Rings is staged with no creature in the aim (env {@code AVATARBENDING_SHOWCASE_PLAINRINGS=1}). */
    public static boolean plainRings() { return "1".equals(System.getenv("AVATARBENDING_SHOWCASE_PLAINRINGS")); }

    /** Whether the recorder stages the boat take of Ice Sled (env {@code AVATARBENDING_SHOWCASE_BOATJET=1}). */
    public static boolean boatJet() { return "1".equals(System.getenv("AVATARBENDING_SHOWCASE_BOATJET")); }

    /** Whether the recorder stages the joint flash-freeze take of Ice Prison encase (env {@code AVATARBENDING_SHOWCASE_JOINTFREEZE=1}). */
    public static boolean jointFreeze() { return "1".equals(System.getenv("AVATARBENDING_SHOWCASE_JOINTFREEZE")); }

    /**
     * Ice Sled L from a boat (show: vessels surging on white wake jets): a dark channel of water runs 30 blocks ahead of
     * the caster, who sits in a boat on it; the stage's dummies and walls are out of the way, so the boat runs the whole take.
     */
    private static void boatJet(ServerLevel level, ServerPlayer player, int y0) {
        clearDummies(level, y0);
        for (net.minecraft.world.entity.vehicle.Boat old : level.getEntitiesOfClass(net.minecraft.world.entity.vehicle.Boat.class, stageBox(y0))) old.discard();
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 34; z++) {
                set(level, rel(x, y0 - 1, z), Blocks.STONE.defaultBlockState());
                set(level, rel(x, y0, z), Blocks.WATER.defaultBlockState());
                for (int y = 1; y <= 4; y++) set(level, rel(x, y0 + y, z), Blocks.AIR.defaultBlockState());
            }
        }
        net.minecraft.world.entity.vehicle.Boat boat = EntityType.BOAT.create(level);
        if (boat == null) return;
        boat.moveTo(player.getX(), y0 + 1.0, player.getZ(), player.getYRot(), 0f);
        level.addFreshEntity(boat);
        player.startRiding(boat, true);
    }

    /**
     * Ice Prison R as a joint flash-freeze (show: Katara frozen with Azula): the caster stands in a shallow pool and the
     * first dummy stands one block ahead of her in it, hardy enough to hold the whole take.
     */
    private static void jointFreeze(ServerLevel level, ServerPlayer player, int y0) {
        for (int x = -3; x <= 3; x++) {
            for (int z = -2; z <= 4; z++) {
                set(level, rel(x, y0 - 1, z), Blocks.STONE.defaultBlockState());
                set(level, rel(x, y0, z), Blocks.WATER.defaultBlockState());
            }
        }
        for (Mob mob : level.getEntitiesOfClass(Mob.class, stageBox(y0))) {
            if (mob.getCustomName() == null || !"dummy 1".equals(mob.getCustomName().getString())) mob.discard();
        }
        stand(level, y0, "dummy 1", 0, 2, true);
    }

    /**
     * Water Rings tap (round-1 item 03, the crescent water blade): the bender already has three rings up (the tap
     * throws one), and two curtains of leaves hang across the line of fire (5 and 9 blocks ahead) and the first dummy stands 13 blocks
     * ahead, so the blade is seen in flight, cutting through them on its way.
     */
    private static void crescentStage(ServerLevel level, ServerPlayer player, int y0) {
        com.avatarbending.entity.water.WaterWardConstruct rings = WaterConstruct.spawnFor(level, WaterEntities.WATER_WARD.get(),
                player, new ResourceLocation("avatarbending:water_rings"), player.position().add(0, 1.1, 0),
                com.avatarbending.ability.water.WaterRings.RING_TICKS, WaterPhase.LIQUID, 1f);
        rings.setup(com.avatarbending.entity.water.WaterWardConstruct.Kind.RINGS, 1f, 1);
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
        for (int z : new int[]{5, 9}) {
            for (int x = -2; x <= 2; x++) {
                for (int y = 1; y <= 3; y++) set(level, rel(x, y0 + y, z), leaves);
            }
        }
        // The first dummy steps back to 13 blocks so the blade is in the air for several frames.
        for (Mob m : level.getEntitiesOfClass(Mob.class, new AABB(player.blockPosition()).inflate(24),
                e -> e.hasCustomName() && "dummy 1".equals(e.getCustomName().getString()))) {
            Vec3 at = Vec3.atBottomCenterOf(rel(0, y0 + 1, 13));
            m.moveTo(at.x, at.y, at.z, 180f, 0f);
        }
    }

    /**
     * Stream the Water R (freeze) and shift (return) act on the water the bender already holds: a
     * mass owned by the caster hovering at the hand. Return puts each remembered source block back,
     * so the mass remembers one origin: a notch cut into the floor just past the pool's far end (across the
     * camera's view, not along it), where the water arcs down and refills it.
     */
    private static void streamTheWater(ServerLevel level, ServerPlayer player, ShowcaseRoster.Take take, int y0) {
        boolean freeze = take.abilityId().endsWith("_freeze");
        boolean back = take.abilityId().endsWith("_return");
        if (!freeze && !back) return;
        Vec3 pos = player.position().add(0, 1.2, 0).add(player.getLookAngle().scale(1.6));
        WaterMassConstruct mass = WaterConstruct.spawnFor(level, WaterEntities.WATER_MASS.get(), player,
                new ResourceLocation("avatarbending:stream_the_water"), pos, WaterMassConstruct.LIFE_TICKS,
                WaterPhase.LIQUID, 1.4f);
        mass.setVolume(4);
        if (back) {
            BlockPos notch = rel(2, y0, 3);
            set(level, notch.below(), Blocks.STONE.defaultBlockState());
            set(level, notch, Blocks.AIR.defaultBlockState());
            mass.addOrigin(notch);
        }
    }

    /**
     * Anchor and ramp need a wall to plant in / grow up. The stage's own wall stands one block ahead, so the
     * caster fills the cell the spear would take; it is moved four blocks out and widened, leaving the cell
     * in front of its face free and the face in view of the side camera ({@code WaterTakeCameras}).
     */
    private static void openWall(ServerLevel level, int y0) {
        for (int x = 0; x <= 2; x++) {
            for (int y = 1; y <= 5; y++) set(level, rel(x, y0 + y, 1), Blocks.AIR.defaultBlockState());
        }
        for (int x = -3; x <= 3; x++) {
            for (int y = 1; y <= 5; y++) set(level, rel(x, y0 + y, 4), Blocks.STONE_BRICKS.defaultBlockState());
        }
    }

    /**
     * Ice Spear L held: the iceberg spike rises out of water beneath the target, so a ring of water
     * is sunk around the first dummy (its own cell stays floor, so it stands dry).
     */
    private static void iceSpear(ServerLevel level, ShowcaseRoster.Take take, int y0) {
        if (!take.abilityId().equals("avatarbending:ice_spear") || take.holdTicks() <= ShowcaseRoster.TAP_TICKS) return;
        for (int x = -1; x <= 1; x++) {
            for (int z = 6; z <= 8; z++) {
                if (x == 0 && z == 7) continue;
                set(level, rel(x, y0 - 1, z), Blocks.STONE.defaultBlockState());
                set(level, rel(x, y0, z), Blocks.WATER.defaultBlockState());
            }
        }
    }

    /** Whether the recorder swaps the first dummy of the full Water Whip take for an iron golem (env {@code AVATARBENDING_SHOWCASE_HEAVY=1}). */
    public static boolean heavyTarget() { return "1".equals(System.getenv("AVATARBENDING_SHOWCASE_HEAVY")); }

    /** Whether the recorder puts the Water Spout caster in the Avatar State (env {@code AVATARBENDING_SHOWCASE_AVATAR=1}). */
    public static boolean avatarState() { return "1".equals(System.getenv("AVATARBENDING_SHOWCASE_AVATAR")); }

    /** An iron golem takes the first dummy's place: still, hardy and 6 blocks ahead, so the full whip's two ropes can flip it. */
    private static void heavyTarget(ServerLevel level, int y0) {
        for (Mob mob : level.getEntitiesOfClass(Mob.class, stageBox(y0))) {
            if (mob.getCustomName() != null && "dummy 1".equals(mob.getCustomName().getString())) mob.discard();
        }
        net.minecraft.world.entity.animal.IronGolem golem = net.minecraft.world.entity.EntityType.IRON_GOLEM.create(level);
        if (golem == null) return;
        BlockPos at = rel(0, y0 + 1, 6);
        golem.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180f, 0f);
        golem.setYHeadRot(180f);
        golem.setYBodyRot(180f);
        golem.setPersistenceRequired();
        golem.setSilent(true);
        golem.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        golem.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(0.0);
        golem.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
        golem.setHealth(400f);
        golem.setCustomName(net.minecraft.network.chat.Component.literal("dummy 1"));
        golem.setCustomNameVisible(false);
        level.addFreshEntity(golem);
    }

    /** Whether the recorder stages the sphere release take (env {@code AVATARBENDING_SHOWCASE_CRASHWAVE=1}). */
    public static boolean crashWave() { return "1".equals(System.getenv("AVATARBENDING_SHOWCASE_CRASHWAVE")); }

    /**
     * Round-2 item 09: five hardy dummies stand round the caster at 4-6 blocks (three of the stage's, two more), and
     * once the sphere has stood a dozen ticks the caster taps again, so the sphere drops into the ring wave.
     */
    private static void crashWave(ServerLevel level, ServerPlayer player, int y0) {
        stand(level, y0, "dummy 1", 0, 5, true);
        stand(level, y0, "dummy 2", 4, 2, true);
        stand(level, y0, "dummy 3", -4, 2, true);
        int n = 4;
        for (int[] spot : new int[][] {{-3, 5}, {3, 5}}) {
            Mob mob = EntityType.HUSK.create(level);
            if (mob == null) continue;
            BlockPos at = rel(spot[0], y0 + 1, spot[1]);
            mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180f, 0f);
            mob.setPersistenceRequired();
            mob.setSilent(true);
            mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
            mob.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(0.0);
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
            mob.setHealth(400f);
            mob.setCustomName(net.minecraft.network.chat.Component.literal("dummy " + n++));
            mob.setCustomNameVisible(false);
            level.addFreshEntity(mob);
        }
        crashWaveTap(level, player, 0);
    }

    private static void crashWaveTap(ServerLevel level, ServerPlayer player, int waited) {
        if (waited > 200 || !player.isAlive()) return;
        boolean ready = false;
        for (var w : com.avatarbending.entity.water.WaterConstructs.ownedBy(player,
                com.avatarbending.entity.water.WaterWardConstruct.class)) {
            if (w.kind() == com.avatarbending.entity.water.WaterWardConstruct.Kind.SPHERE
                    && w.tickCount >= com.avatarbending.ability.water.WaterShield.RELEASE_MIN_AGE + 8) ready = true;
        }
        if (!ready) {
            com.avatarbending.ability.water.StrikeTimer.schedule(level, 1, () -> crashWaveTap(level, player, waited + 1));
            return;
        }
        com.avatarbending.core.BenderData.of(player).resolve().ifPresent(d ->
                com.avatarbending.server.AbilityCaster.tryCast(player, d.state(), "avatarbending:water_shield_sphere", 0f));
    }

    /** Whether the recorder stages the Ocean Spirit tendril event (env {@code AVATARBENDING_SHOWCASE_TENDRIL=1}). */
    public static boolean tendril() { return "1".equals(System.getenv("AVATARBENDING_SHOWCASE_TENDRIL")); }

    /**
     * Round-2 item 16: a canal two deep, 5 to 9 blocks ahead of the caster, with a spirit koi swimming over it. After a
     * beat (the sphere cast of the take has faded) the caster strikes the koi (the real {@code SpiritKoi.hurt} path), so the eclipse falls and the tendril
     * rises from the canal to wrap and drag the caster in. The recorder drops the Darkness effect at once (it blanks the
     * frame); everything else is the rite as it runs in the world.
     */
    private static void tendril(ServerLevel level, ServerPlayer player, int y0) {
        clearDummies(level, y0);
        for (int x = -4; x <= 4; x++) {
            for (int z = 5; z <= 9; z++) {
                set(level, rel(x, y0 - 3, z), Blocks.STONE.defaultBlockState());
                set(level, rel(x, y0 - 2, z), Blocks.WATER.defaultBlockState());
                set(level, rel(x, y0 - 1, z), Blocks.WATER.defaultBlockState());
                set(level, rel(x, y0, z), Blocks.AIR.defaultBlockState());
            }
        }
        com.avatarbending.entity.water.SpiritKoi koi = com.avatarbending.registry.WaterWorldEntities.SPIRIT_KOI.get().create(level);
        if (koi == null) return;
        BlockPos at = rel(0, y0, 7);
        koi.moveTo(at.getX() + 0.5, at.getY() - 0.3, at.getZ() + 0.5, 0f, 0f);
        koi.setCircle(1.6f, 0f);
        level.addFreshEntity(koi);
        com.avatarbending.ability.water.StrikeTimer.schedule(level, 60, () -> {
            if (!player.isAlive() || koi.isRemoved()) return;
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); // the tendril never grabs a creative player
            koi.hurt(level.damageSources().playerAttack(player), 4f);
            player.removeEffect(net.minecraft.world.effect.MobEffects.DARKNESS);
        });
    }

    /** Whether the recorder stages the large-source takes of Water Bullet and Water Shield (env {@code AVATARBENDING_SHOWCASE_BIGWATER=1}). */
    public static boolean bigWater() { return "1".equals(System.getenv("AVATARBENDING_SHOWCASE_BIGWATER")); }

    /**
     * Round-2 items 02 and 13: a lake of 7 x 7 sources beside the caster (49, past the 20 that make a source large).
     * Water Bullet full: three ice steps (a rise of one block per block of run) climb to a plateau where the dummies
     * stand, so the ground wave is seen climbing. Water Shield full: the dummies stand in the curtain's crash zone
     * (5 wide, 6 forward of the wall, which rises 4 blocks ahead); a hardy dummy survives the crash for the whole take.
     */
    private static void bigWater(ServerLevel level, ShowcaseRoster.Take take, int y0) {
        for (int x = 1; x <= 7; x++) {
            for (int z = -5; z <= 1; z++) {
                set(level, rel(x, y0 - 1, z), Blocks.STONE.defaultBlockState());
                set(level, rel(x, y0, z), Blocks.WATER.defaultBlockState());
            }
        }
        if (take.abilityId().equals("avatarbending:water_bullet")) {
            for (int x = -3; x <= 3; x++) {
                for (int z = 2; z <= 14; z++) {
                    int h = Math.min(3, z - 1); // z=2 one block, z=3 two, z>=4 three: a staircase, then a plateau
                    for (int y = 0; y < h; y++) set(level, rel(x, y0 + y, z), Blocks.PACKED_ICE.defaultBlockState());
                }
            }
            stand(level, y0, 3, "dummy 1", 0, 7, true);
            stand(level, y0, 3, "dummy 2", 2, 9, true);
            stand(level, y0, 3, "dummy 3", -2, 10, true);
        } else {
            stand(level, y0, "dummy 1", 0, 7, true);
            stand(level, y0, "dummy 2", 2, 9, true);
            stand(level, y0, "dummy 3", -1, 10, true);
        }
    }

    /** True when this take lays its own water, so the stage's standard pool must not be built (it would be boiled first). */
    public static boolean ownsPool(ShowcaseRoster.Take take) {
        return "avatarbending:ice_breath_steam".equals(take.abilityId())
                || (tendril() && "avatarbending:water_shield_sphere".equals(take.abilityId()))
                || WaterSourceDrawStaging.active(); // source-draw evidence: the water is staged ahead, not beside the caster
    }

    /**
     * Ice sled: the ride needs an open lane, not the stage's dummies and back wall (the sled crashed into it). The
     * mist-step also gets a 6-long, 2-deep channel of water across the lane three blocks ahead: the footfall pillars
     * form over water, a path of ice where there was none.
     */
    private static void iceSled(ServerLevel level, ShowcaseRoster.Take take, int y0) {
        boolean sled = "avatarbending:ice_sled".equals(take.abilityId());
        boolean mist = "avatarbending:ice_sled_mist_step".equals(take.abilityId());
        if (!sled && !mist) return;
        clearDummies(level, y0);
        for (int x = -5; x <= 5; x++) {
            for (int y = 1; y <= 3; y++) set(level, rel(x, y0 + y, 15), Blocks.AIR.defaultBlockState());
        }
        if (!mist) return;
        for (int x = -4; x <= 4; x++) {
            for (int z = 3; z <= 8; z++) {
                set(level, rel(x, y0 - 2, z), Blocks.STONE.defaultBlockState());
                set(level, rel(x, y0 - 1, z), Blocks.WATER.defaultBlockState());   // surface flush with the floor
                set(level, rel(x, y0, z), Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static AABB stageBox(int y0) {
        BlockPos a = rel(-30, y0, -30), b = rel(30, y0, 30);
        return new AABB(a.getX(), y0, a.getZ(), b.getX(), y0 + 6, b.getZ());
    }

    private static void clearDummies(ServerLevel level, int y0) {
        for (Mob mob : level.getEntitiesOfClass(Mob.class, stageBox(y0))) mob.discard();
    }

    /**
     * Steam screen: its own pond of 54 sources five blocks ahead of the caster, so the steam becomes a fog bank rising
     * from the water a few blocks from the caster (the fog hides whoever stands in it, the caster only after it has
     * rolled out). The standard pool beside the caster is not built for this take ({@link #ownsPool}).
     */
    private static void iceBreath(ServerLevel level, ShowcaseRoster.Take take, int y0) {
        if (!"avatarbending:ice_breath_steam".equals(take.abilityId())) return;
        // A pond (9 x 6) six blocks ahead: a big water body, so the steam becomes a fog bank. The stage's dummies are
        // moved out of it (they would stand in the water).
        clearDummies(level, y0);
        for (int x = -4; x <= 4; x++) {
            for (int z = 5; z <= 10; z++) {
                set(level, rel(x, y0 - 1, z), Blocks.STONE.defaultBlockState());
                set(level, rel(x, y0, z), Blocks.WATER.defaultBlockState());
            }
        }
    }

    /**
     * Cloak ice spears: the tips are only spears when they swing at something, so the first dummy steps up inside the
     * tendrils' reach (about three blocks ahead and two to the left) and is made hardy enough to be struck through
     * the whole take.
     */
    private static void waterCloak(ServerLevel level, ShowcaseRoster.Take take, int y0) {
        String id = take.abilityId();
        if ("avatarbending:water_cloak_ice_spears".equals(id)) {
            stand(level, y0, "dummy 1", 2, 3, true);
        } else if ("avatarbending:water_cloak_octopus".equals(id)) {
            // Tendrils strike independently: three foes inside the six arms' reach, spread across the front.
            stand(level, y0, "dummy 1", 2, 3, true);
            stand(level, y0, "dummy 2", -2, 3, true);
            stand(level, y0, "dummy 3", 0, 4, true);
        } else {
            // The cloak: two arms, each with a foe to lash and grab.
            stand(level, y0, "dummy 1", 2, 3, true);
            stand(level, y0, "dummy 2", -2, 3, true);
        }
    }

    /** Ice claws rake a foe at arm's length: the first dummy steps up two blocks ahead, hardy enough to take every cut. */
    private static void iceClaws(ServerLevel level, ShowcaseRoster.Take take, int y0) {
        if (!"avatarbending:ice_claws".equals(take.abilityId())) return;
        stand(level, y0, "dummy 1", 0, 2, true);
    }

    /** The dome and the encasement close on a foe five blocks ahead (near enough to read the freeze, clear of the caster). */
    private static void icePrison(ServerLevel level, ShowcaseRoster.Take take, int y0) {
        boolean encase = "avatarbending:ice_prison_encase".equals(take.abilityId());
        boolean dome = "avatarbending:ice_prison".equals(take.abilityId()) && take.holdTicks() > ShowcaseRoster.TAP_TICKS;
        if (encase || dome) stand(level, y0, "dummy 1", 0, 5, false);
    }

    /** Moves a stage dummy to {@code lateral}/{@code forward} of the caster, facing it; {@code hardy} makes it survive the whole take. */
    private static void stand(ServerLevel level, int y0, String name, int lateral, int forward, boolean hardy) {
        stand(level, y0, 0, name, lateral, forward, hardy);
    }

    /** {@link #stand(ServerLevel, int, String, int, int, boolean)} on a platform {@code lift} blocks above the floor. */
    private static void stand(ServerLevel level, int y0, int lift, String name, int lateral, int forward, boolean hardy) {
        BlockPos at = rel(lateral, y0 + 1 + lift, forward);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, stageBox(y0))) {
            if (mob.getCustomName() == null || !name.equals(mob.getCustomName().getString())) continue;
            mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180f, 0f);
            mob.setYHeadRot(180f);
            mob.setYBodyRot(180f);
            if (hardy) {
                mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
                mob.setHealth(400f);
            }
        }
    }

    /**
     * Water Shield L: nothing flies at the bender in a bare take, so the parry is unseen. Once the disc has risen, one
     * arrow is shot at it from ahead (checked each tick for up to three seconds), reaching the disc 14 ticks later.
     */
    private static void shieldArrow(ServerLevel level, ServerPlayer player) {
        shieldArrowWait(level, player, 0);
    }

    private static void shieldArrowWait(ServerLevel level, ServerPlayer player, int waited) {
        if (waited > 90 || !player.isAlive()) return;
        com.avatarbending.entity.water.WaterWardConstruct disc = null;
        for (var w : com.avatarbending.entity.water.WaterConstructs.ownedBy(player,
                com.avatarbending.entity.water.WaterWardConstruct.class)) {
            if (w.kind() == com.avatarbending.entity.water.WaterWardConstruct.Kind.DISC) disc = w;
        }
        if (disc == null) {
            com.avatarbending.ability.water.StrikeTimer.schedule(level, 1, () -> shieldArrowWait(level, player, waited + 1));
            return;
        }
        final var ward = disc;
        com.avatarbending.ability.water.StrikeTimer.schedule(level, 2, () -> {
            net.minecraft.world.phys.Vec3 look = player.getLookAngle();
            net.minecraft.world.phys.Vec3 to = ward.position();
            net.minecraft.world.phys.Vec3 from = to.add(look.scale(6.5));
            net.minecraft.world.phys.Vec3 d = to.subtract(from);
            double v0 = d.length() * 0.01 / (1 - Math.pow(0.99, 14));
            var arrow = new net.minecraft.world.entity.projectile.Arrow(level, from.x, from.y, from.z);
            arrow.setNoGravity(true);
            arrow.setDeltaMovement(d.normalize().scale(v0));
            arrow.setBaseDamage(0);
            arrow.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
            level.addFreshEntity(arrow);
        });
    }

    /**
     * Suspending rain is told by what it stops: it is raining hard through the whole take (the stage's rain), and
     * arrows keep crossing the caster's front from the left, one every eight ticks around the cast, so one of them is
     * mid-flight when the field closes and hangs where it stood. They are aimed to pass beside the caster.
     */
    private static void suspendRain(ServerLevel level, ServerPlayer player, int y0) {
        level.setWeatherParameters(0, 1_000_000, true, false);
        level.setRainLevel(1f);
        // Rain falls in sight from the start (the client's own rain takes seconds to build up): thin blue-white
        // streaks (the wind-streak sprite along a downward velocity) until the field closes and holds the drops.
        var vfx = new com.avatarbending.network.ServerVfxEmitter(player,
                new ResourceLocation("avatarbending:water_rings_suspend_rain"));
        for (int t = 1; t <= 9; t++) {
            com.avatarbending.world.earth.EarthScheduler.schedule(level, 2 * t, () -> {
                if (player.isRemoved()) return;
                Vec3 top = new Vec3(ShowcaseStage.CASTER_X + 0.5 + 2.0, y0 + 7.0, ShowcaseStage.CASTER_Z + 0.5 + 5.0);
                Vec3 down = new Vec3(0, -7.0, 0);
                vfx.play(com.avatarbending.ability.VfxSpec.builder()
                        .emitter(com.avatarbending.ability.VfxSpec.Emitter.line(top, top.add(down)).radius(4.5f)
                                .sprite(com.avatarbending.vfx.VfxSprite.SPRAY.id())
                                .ramp(com.avatarbending.primitive.VfxRamp.WATER).count(48).speed(0.5f).scale(2.2f)
                                .lifetime(16).emissive(0f).turbulence(0f))
                        .emitter(com.avatarbending.ability.VfxSpec.Emitter.line(top, top.add(down)).radius(4.5f)
                                .sprite(com.avatarbending.vfx.VfxSprite.SPRAY.id())
                                .ramp(com.avatarbending.primitive.VfxRamp.VAPOR).count(24).speed(0.5f).scale(1.8f)
                                .lifetime(16).emissive(0f).turbulence(0f))
                        .build());
            });
        }
        // Arrows start just outside the field's radius (8) and fly in level from the caster's left, so each is seen
        // flying for a moment and then hangs where it crosses the rim, in front of the quartz pillar.
        for (int i = 0; i < 6; i++) {
            final int k = i;
            com.avatarbending.world.earth.EarthScheduler.schedule(level, 22 + 8 * i, () -> {
                Vec3 from = new Vec3(ShowcaseStage.CASTER_X + 0.5 + 9.6, y0 + 1.8 + 0.35 * (k % 3),
                        ShowcaseStage.CASTER_Z + 0.5 + 0.9 * k);
                var arrow = new net.minecraft.world.entity.projectile.Arrow(level, from.x, from.y, from.z);
                arrow.setNoGravity(true);
                arrow.shoot(-1, 0, 0, 0.9f, 0f);
                arrow.setBaseDamage(0);
                arrow.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
                level.addFreshEntity(arrow);
            });
        }
    }

    private static BlockPos rel(int lateral, int y, int forward) {
        return new BlockPos(ShowcaseStage.CASTER_X + lateral, y, ShowcaseStage.CASTER_Z + forward);
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }

    /** A 2 x 3 pool sunk into the floor at the caster's left, rimmed so it cannot flow. */
    private static void pool(ServerLevel level, int y0) {
        for (int x = 2; x <= 3; x++) {
            for (int z = -1; z <= 1; z++) set(level, rel(x, y0, z), Blocks.WATER.defaultBlockState());
        }
    }

    private static void healing(ServerLevel level, ServerPlayer player, ShowcaseRoster.Take take, int y0) {
        pool(level, y0);
        player.setHealth(6f);
        Villager ally = EntityType.VILLAGER.create(level);
        if (ally == null) return;
        BlockPos at = rel(0, y0 + 1, 3);
        ally.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180f, 0f);
        ally.setYHeadRot(180f);
        ally.setYBodyRot(180f);
        freeze(ally);
        ally.setHealth(6f);
        if (take.abilityId().endsWith("_cleanse")) {
            ally.addEffect(new MobEffectInstance(MobEffects.POISON, 1200, 0));
            ally.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 1200, 0));
        }
        level.addFreshEntity(ally);
    }

    private static void plantbending(ServerLevel level, ServerPlayer player, ShowcaseRoster.Take take, int y0) {
        if (!WaterSourceDrawStaging.active()) pool(level, y0); // source-draw takes stage their own source ahead
        // The thicket around the first dummy (7 ahead): moss floor, grass, ferns, two leaf bushes.
        for (int x = -3; x <= 3; x++) {
            for (int z = 5; z <= 9; z++) {
                if (x == 0 && z == 7) continue;
                set(level, rel(x, y0, z), Blocks.MOSS_BLOCK.defaultBlockState());
                int k = Math.floorMod(x * 7 + z * 3, 5);
                BlockState plant = k == 0 ? Blocks.FERN.defaultBlockState()
                        : k == 1 || k == 3 ? Blocks.GRASS.defaultBlockState()
                        : k == 2 && Math.abs(x) == 3 ? Blocks.AZALEA_LEAVES.defaultBlockState() : null;
                if (plant != null && !(x == 0 && z >= 1 && z <= 7)) set(level, rel(x, y0 + 1, z), plant);
            }
        }
        // Plants around the caster's feet for drain (within its 5 blocks, mostly ahead-left).
        int[][] near = {{1, 1}, {2, 2}, {-1, 2}, {1, 3}, {3, 2}, {-2, 1}, {2, 4}};
        for (int[] p : near) {
            set(level, rel(p[0], y0, p[1]), Blocks.GRASS_BLOCK.defaultBlockState());
            set(level, rel(p[0], y0 + 1, p[1]), (p[0] + p[1]) % 2 == 0 ? Blocks.FERN.defaultBlockState()
                    : Blocks.GRASS.defaultBlockState());
        }
        if (take.abilityId().endsWith("_liquids")) {
            // A regeneration potion: its own pink is what the bent liquid keeps.
            player.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.alchemy.PotionUtils.setPotion(
                    new ItemStack(Items.POTION), net.minecraft.world.item.alchemy.Potions.REGENERATION));
        }
    }

    /**
     * Phase Change: L needs something of the caster's to re-phase (a mass hovering at the hand); the
     * counter needs an enemy water construct in front (a mass held by a stand-in bender four blocks
     * ahead, facing the caster: a flying bullet could not wait for the recorder's cast). The tunnel's
     * ice slab is {@code ShowcaseStage.iceWall}.
     */
    private static void phaseChange(ServerLevel level, ServerPlayer player, ShowcaseRoster.Take take) {
        ResourceLocation id = new ResourceLocation(take.abilityId());
        if (take.abilityId().endsWith("_tunnel")) return;
        ServerPlayer owner = player;
        if (take.abilityId().endsWith("_counter")) {
            owner = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "Tide"));
            Vec3 at = player.position().add(0, 0, 4);
            owner.moveTo(at.x, at.y, at.z, 180f, 0f);
        }
        // Held out ahead of the chest, not at the body, so the frost burst never covers the bender.
        Vec3 pos = owner.position().add(0, 1.2, 0);
        if (!take.abilityId().endsWith("_counter")) pos = pos.add(owner.getLookAngle().scale(1.6));
        WaterMassConstruct mass = WaterConstruct.spawnFor(level, WaterEntities.WATER_MASS.get(), owner, id, pos,
                WaterMassConstruct.LIFE_TICKS, WaterPhase.LIQUID, 1.4f);
        mass.setVolume(4);
    }

    private static void bloodbending(ServerLevel level, ServerPlayer player) {
        level.setDayTime(fullMoonTime());
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 60, 0, false, false));
    }

    /** A full-moon midnight that is not a lunar eclipse. */
    static long fullMoonTime() {
        int period = WaterConfig.eclipsePeriod();
        for (long day = 8; day < 10_000; day++) {
            long t = day * 24000L + 18000L;
            if (LunarCalendar.isFullMoonNight(t) && !LunarEclipseSchedule.isEclipse(t, period)) return t;
        }
        return 18000L;
    }

    private static void freeze(Mob mob) {
        mob.setPersistenceRequired();
        mob.setSilent(true);
        mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
    }
}
