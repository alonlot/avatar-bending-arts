package com.avatarbending.core.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.sound.AirCueTable;
import com.avatarbending.item.air.AirbenderStaffItem;
import com.avatarbending.sound.AirCues;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Field;
import java.util.Optional;
import java.util.UUID;

/**
 * Glider flight and staff spin (Air spec §3). The flight curve is the pure {@link GlideDynamics}
 * (on Task 10's {@link GliderPhysics}); this class reads the world and applies it.
 *
 * <p><b>How the glide reaches the gliding client.</b> The server is authoritative over WHETHER a
 * player glides (the AirState flag, synced by {@link AirCapability#sync}), over chi, over landing
 * and over fall damage. The trajectory itself is integrated on both sides with the same
 * {@link #flightStep}: a player's position is client-authoritative in Minecraft, so the gliding
 * client predicts its own flight every tick (client/air GliderClientPrediction), and the server
 * does NOT send a motion packet per tick (hurtMarked), which would overwrite that prediction with
 * a velocity one round trip old and rubber-band the flight. Only one-off impulses (the launch
 * burst, the hover) are sent with hurtMarked.
 *
 * <p>Both sides switch off vanilla gravity and air drag for the gliding player while airborne
 * ({@link #applyFlightPhysics}: a transient ENTITY_GRAVITY modifier, which is never saved, plus
 * {@code setDiscardFriction}), so the curve is the glider's alone. The server keeps the vanilla
 * "floating too long" counter at zero while gliding ({@link #resetFloatingKick}): vanilla
 * ServerGamePacketListenerImpl zeroes its vertical residual before the floating test, so ANY
 * airborne player with no blocks around is kicked after 80 ticks unless allow-flight is set;
 * sinking slowly does not avoid it.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class GliderController {
    /** DEVIATION (canon names no snack, no refill time): one cookie a minute. */
    public static final int SNACK_COOLDOWN_TICKS = 1200;
    /** An airbender falling this far with the wings open catches the wind without a launch. */
    public static final float CATCH_FALL_DISTANCE = 2.5f;
    /** Chi an airbender needs in hand before a fall is caught (one second of calm gliding). */
    public static final float CATCH_MIN_CHI = GliderPhysics.BASE_DRAIN_PER_TICK * 20f;
    /** Ticks after the last glide tick during which a landing still takes no fall damage. */
    public static final int LANDING_COVER_TICKS = 2;

    public static final UUID GLIDE_GRAVITY_ID = UUID.fromString("3e6f0b8a-91c4-4d27-b5a3-8c2d7e1f4a60");
    private static final AttributeModifier GLIDE_GRAVITY = new AttributeModifier(GLIDE_GRAVITY_ID,
            "Glider lift", -1.0, AttributeModifier.Operation.MULTIPLY_TOTAL);

    /** ServerGamePacketListenerImpl#aboveGroundTickCount (SRG name; remapped in development). */
    static final String ABOVE_GROUND_TICK_COUNT_SRG = "f_9737_";
    private static Field aboveGroundTickCount;
    private static boolean aboveGroundLookupFailed;

    private GliderController() {}

    public static Optional<ItemStack> heldOpenGlider(Player player) {
        if (AirbenderStaffItem.isOpen(player.getMainHandItem())) return Optional.of(player.getMainHandItem());
        if (AirbenderStaffItem.isOpen(player.getOffhandItem())) return Optional.of(player.getOffhandItem());
        return Optional.empty();
    }

    // ------------------------------------------------------------------ open / close / launch

    /** Sneak + use: "all four wings fold back into the body with a single snap" (and open with one). */
    public static void snap(ServerPlayer player, ItemStack stack) {
        boolean open = !AirbenderStaffItem.isOpen(stack);
        AirbenderStaffItem.setOpen(stack, open);
        playSnap(player, open);
        AirData data = AirData.of(player).resolve().orElse(null);
        if (data == null) return;
        if (open) {
            if (!data.state().isGliding() && canCatchTheWind(player)) startGliding(player, data);
        } else if (data.state().isGliding() && heldOpenGlider(player).isEmpty()) {
            stopGliding(player, data);
        }
    }

    /** "Launch requires a burst of wind - a chi cost, and the reason a non-bender cannot use the staff at all." */
    public static boolean tryLaunch(ServerPlayer player) {
        Optional<BenderState> bender = AirBenders.airBenderState(player);
        if (bender.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.avatarbending.glider_needs_airbender"), true);
            return false;
        }
        if (heldOpenGlider(player).isEmpty() || player.isInWater()) return false;
        if (!bender.get().chi().spend(GliderPhysics.LAUNCH_CHI)) {
            player.displayClientMessage(Component.translatable("message.avatarbending.not_enough_chi"), true);
            return false;
        }
        Vec3 look = player.getLookAngle();
        double[] v = GliderPhysics.launchVelocity(look.x, look.z);
        player.setDeltaMovement(v[0], v[1], v[2]);
        player.hurtMarked = true;               // a one-off impulse: the client must get it
        player.resetFallDistance();
        player.level().playSound(null, player.blockPosition(), SoundEvents.PHANTOM_FLAP,
                SoundSource.PLAYERS, 0.6f, 1.4f);
        AirData.of(player).ifPresent(d -> startGliding(player, d));
        BenderCapability.sync(player);
        return true;
    }

    public static void startGliding(ServerPlayer player, AirData data) {
        long now = player.level().getGameTime();
        data.state().setGliding(true);
        data.setGlideStartGameTime(now);
        data.setLastGlideGameTime(now);
        AirCapability.sync(player);
        playFlightLoop(player);
    }

    /** Ends the glide (the wings stay as they are). No-op when not gliding. */
    public static void stopGliding(ServerPlayer player, AirData data) {
        applyFlightPhysics(player, false);
        if (!data.state().isGliding()) return;
        data.state().setGliding(false);
        AirCapability.sync(player);
        stopFlightLoop(player);
    }

    /** Touching down ends the glide and folds the wings: the model closes back into a staff. */
    public static void land(ServerPlayer player, AirData data) {
        stopGliding(player, data);
        heldOpenGlider(player).ifPresent(stack -> {
            AirbenderStaffItem.setOpen(stack, false);
            playSnap(player, false);
        });
    }

    /**
     * Review m1: gliding is persisted in AirState, so a player who logged out (or died, or changed
     * dimension) mid-glide must not come back "gliding". Clears the flag, the session counters and
     * the flight physics, and re-syncs.
     */
    public static void clearFlightSession(ServerPlayer player) {
        AirData.of(player).ifPresent(data -> {
            data.resetGliderSession();
            forceVanillaPhysics(player);
            data.state().setGliding(false);
            AirCapability.sync(player);
        });
        resetFloatingKick(player);
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) clearFlightSession(player);
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        // Nothing is sent to a leaving player; this only keeps the saved state clean.
        if (event.getEntity() instanceof ServerPlayer player) {
            AirData.of(player).ifPresent(data -> {
                data.resetGliderSession();
                data.state().setGliding(false);
            });
            forceVanillaPhysics(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) clearFlightSession(player);
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) clearFlightSession(player);
    }

    // ------------------------------------------------------------------ sustained flight

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        AirData.of(player).ifPresent(data -> {
            if (player.onGround()) data.setHoverTicks(0);
            if (data.state().isGliding()) {
                tickGlider(player, data);
            } else if (flightPhysicsOn(player)) {
                applyFlightPhysics(player, false);
            } else if (player.fallDistance >= CATCH_FALL_DISTANCE && heldOpenGlider(player).isPresent()
                    && canCatchTheWind(player)) {
                startGliding(player, data);  // fell with the wings open: they catch the air
            }
        });
    }

    /** One tick of sustained flight. Public seam for GameTests. */
    public static void tickGlider(ServerPlayer player, AirData data) {
        Optional<BenderState> bender = AirBenders.airBenderState(player);
        long now = player.level().getGameTime();
        boolean inGrace = now - data.glideStartGameTime() < GliderPhysics.LAUNCH_GRACE_TICKS;
        if (bender.isEmpty() || player.isInWater() || player.isPassenger() || player.isFallFlying()
                || player.getAbilities().flying || heldOpenGlider(player).isEmpty()) {
            stopGliding(player, data);
            return;
        }
        if (player.onGround() && !inGrace) {
            land(player, data);
            return;
        }
        boolean updraft = sampleUpdraft(player);
        boolean enclosed = !player.level().canSeeSky(BlockPos.containing(player.getEyePosition()));
        float drain = GliderPhysics.drainPerTick(updraft, enclosed,
                AirClothingHandler.bonusFor(player).gliderDrainFactor());
        if (!bender.get().chi().spend(drain)) {
            stopGliding(player, data);       // "as long as the bender has the strength"
            return;
        }
        data.setLastGlideGameTime(now);
        long glided = now - data.glideStartGameTime();
        if (glided > 0 && glided % FLIGHT_LOOP_PERIOD_TICKS == 0) playFlightLoop(player);
        player.resetFallDistance();
        resetFloatingKick(player);
        if (player.onGround()) return;       // launch grace: the burst lifts before the glide steers
        applyFlightPhysics(player, true);
        player.setDeltaMovement(flightStep(player, updraft));
        // Deliberately no hurtMarked: see the class comment (the client predicts this same step).
    }

    /** The shared glide step: the player's velocity after one tick of flight. Both sides call it. */
    public static Vec3 flightStep(Player player, boolean updraft) {
        Vec3 v = player.getDeltaMovement();
        Vec3 look = player.getLookAngle();
        double[] next = GlideDynamics.step(v.x, v.y, v.z, look.x, look.y, look.z, updraft);
        return new Vec3(next[0], next[1], next[2]);
    }

    /**
     * Gravity and air drag off (on = true) or back on. Idempotent; "off" only undoes what "on" did
     * (a player whose friction something else discarded is left alone). The gravity modifier is
     * transient, so it is never saved with the player.
     */
    public static void applyFlightPhysics(Player player, boolean on) {
        AttributeInstance gravity = player.getAttribute(ForgeMod.ENTITY_GRAVITY.get());
        boolean has = gravity != null && gravity.getModifier(GLIDE_GRAVITY_ID) != null;
        if (on) {
            if (gravity != null && !has) gravity.addTransientModifier(GLIDE_GRAVITY);
            player.setDiscardFriction(true);
        } else if (has) {
            gravity.removeModifier(GLIDE_GRAVITY_ID);
            player.setDiscardFriction(false);
        }
    }

    /** Unconditionally back to vanilla gravity and drag (session clears, a client ending its prediction). */
    public static void forceVanillaPhysics(Player player) {
        AttributeInstance gravity = player.getAttribute(ForgeMod.ENTITY_GRAVITY.get());
        if (gravity != null && gravity.getModifier(GLIDE_GRAVITY_ID) != null) gravity.removeModifier(GLIDE_GRAVITY_ID);
        player.setDiscardFriction(false);
    }

    public static boolean flightPhysicsOn(Player player) {
        AttributeInstance gravity = player.getAttribute(ForgeMod.ENTITY_GRAVITY.get());
        return gravity != null && gravity.getModifier(GLIDE_GRAVITY_ID) != null;
    }

    /** Keeps vanilla's "kicked for floating too long" counter at zero for a gliding player. */
    public static void resetFloatingKick(ServerPlayer player) {
        setFloatingTicks(player, 0);
    }

    /** Vanilla's floating counter, or -1 if it cannot be read. Public for GameTests. */
    public static int floatingTicks(ServerPlayer player) {
        Field f = aboveGroundField();
        if (f == null || player.connection == null) return -1;
        try {
            return f.getInt(player.connection);
        } catch (IllegalAccessException e) {
            return -1;
        }
    }

    public static void setFloatingTicks(ServerPlayer player, int ticks) {
        Field f = aboveGroundField();
        if (f == null || player.connection == null) return;
        try {
            f.setInt(player.connection, ticks);
        } catch (IllegalAccessException e) {
            AvatarBending.LOGGER.error("Glider: cannot reset the floating counter", e);
        }
    }

    private static Field aboveGroundField() {
        if (aboveGroundTickCount != null || aboveGroundLookupFailed) return aboveGroundTickCount;
        try {
            aboveGroundTickCount = ObfuscationReflectionHelper.findField(ServerGamePacketListenerImpl.class,
                    ABOVE_GROUND_TICK_COUNT_SRG);
        } catch (RuntimeException e) {
            aboveGroundLookupFailed = true;
            AvatarBending.LOGGER.error("Glider: vanilla floating counter not found; long glides may be "
                    + "kicked on servers without allow-flight", e);
        }
        return aboveGroundTickCount;
    }

    // ------------------------------------------------------------------ fall damage

    /** Gliding, and the landing tick right after it, take no fall damage. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        AirData.of(player).ifPresent(data -> {
            if (coversFall(data, player.level().getGameTime())) {
                event.setDistance(0f);
                event.setDamageMultiplier(0f);
                event.setCanceled(true);
            }
        });
    }

    public static boolean coversFall(AirData data, long now) {
        return data.state().isGliding() || now - data.lastGlideGameTime() <= LANDING_COVER_TICKS;
    }

    private static boolean canCatchTheWind(ServerPlayer player) {
        if (player.onGround() || player.isInWater() || player.isPassenger() || player.isFallFlying()
                || player.getAbilities().flying) {
            return false;
        }
        return AirBenders.airBenderState(player).map(s -> s.chi().get() >= CATCH_MIN_CHI).orElse(false);
    }

    /** The generated wing snap (ruling R-SOUND-4B), replacing 4A's leather stand-in. */
    private static void playSnap(ServerPlayer player, boolean open) {
        AirCues.play(player.level(), player.position(),
                open ? AirCueTable.GLIDER_SNAP_OPEN : AirCueTable.GLIDER_SNAP_CLOSE, SoundSource.PLAYERS);
    }

    /** Length of the generated glider_flight_loop file (3.0 s): the loop is re-sent each period while gliding. */
    static final int FLIGHT_LOOP_PERIOD_TICKS = 60;

    private static void playFlightLoop(ServerPlayer player) {
        AirCues.playAttached(player.level(), player, AirCueTable.GLIDER_FLIGHT_LOOP, SoundSource.PLAYERS);
    }

    /** Cuts the glider's own wind loop short for the glider on landing (others hear its tail, at most one period). */
    private static void stopFlightLoop(ServerPlayer player) {
        if (player.connection == null) return;
        player.connection.send(new ClientboundStopSoundPacket(new ResourceLocation(AvatarBending.MODID,
                AirCueTable.EVENT_PREFIX + AirCueTable.GLIDER_FLIGHT_LOOP), SoundSource.PLAYERS));
    }

    // ------------------------------------------------------------------ updrafts

    /** Cliff faces and drops make updrafts (line 137). Pure read of blocks: same answer on both sides. */
    public static boolean sampleUpdraft(Player player) {
        Level level = player.level();
        BlockPos feet = player.blockPosition();
        for (int i = 1; i <= GliderPhysics.UPDRAFT_AIR_BELOW; i++) {
            if (!level.getBlockState(feet.below(i)).isAir()) return false;   // near the ground: no updraft
        }
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            for (int r = 1; r <= GliderPhysics.CLIFF_REACH; r++) {
                if (!level.getBlockState(feet.relative(dir, r)).isAir()) return true;   // a face beside a drop
            }
        }
        for (int i = GliderPhysics.UPDRAFT_AIR_BELOW + 1; i <= GliderPhysics.OVER_DROP_DEPTH; i++) {
            if (!level.getBlockState(feet.below(i)).isAir()) return false;
        }
        return true;   // a long clear drop: a chasm
    }

    // ------------------------------------------------------------------ the spun staff

    /**
     * One tick of a spun, closed staff. Airborne: hover (returns -1). Grounded: deflect incoming
     * projectiles in front (returns how many). Airbending only - a non-bender just twirls a stick.
     */
    public static int spinTick(ServerPlayer player) {
        Optional<BenderState> bender = AirBenders.airBenderState(player);
        if (bender.isEmpty()) return 0;
        AirData data = AirData.of(player).resolve().orElse(null);
        if (data == null) return 0;

        if (!player.onGround()) {
            if (data.hoverTicks() >= GliderPhysics.HOVER_MAX_TICKS) return 0;
            if (!bender.get().chi().spend(GliderPhysics.HOVER_CHI_PER_TICK)) return 0;
            data.setHoverTicks(data.hoverTicks() + 1);
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x * 0.8, 0.0, v.z * 0.8);
            player.hurtMarked = true;
            player.resetFallDistance();
            return -1;
        }

        Vec3 look = player.getLookAngle();
        int deflected = 0;
        for (Projectile p : player.level().getEntitiesOfClass(Projectile.class,
                player.getBoundingBox().inflate(GliderPhysics.DEFLECT_RADIUS),
                p -> p.isAlive() && p.getOwner() != player)) {
            Vec3 v = p.getDeltaMovement();
            Vec3 toPlayer = player.position().subtract(p.position());
            if (!Hypersensitivity.approaching(v.x, v.y, v.z, toPlayer.x, toPlayer.y, toPlayer.z)) continue;
            if (!GliderPhysics.inFrontHalf(look.x, look.z, p.getX() - player.getX(), p.getZ() - player.getZ())) continue;
            if (!bender.get().chi().spend(GliderPhysics.DEFLECT_CHI_PER_PROJECTILE)) break;
            p.setDeltaMovement(v.scale(-GliderPhysics.DEFLECT_SPEED_FACTOR));
            p.setOwner(player);
            p.hurtMarked = true;
            deflected++;
        }
        return deflected;
    }

    /** Mechanist's glider: "dispenses snacks when the handle is twisted" (line 386). */
    public static boolean dispenseSnack(ServerPlayer player, Item glider) {
        if (player.getCooldowns().isOnCooldown(glider)) return false;
        ItemStack snack = new ItemStack(Items.COOKIE);
        if (!player.getInventory().add(snack)) player.drop(snack, false);
        player.getCooldowns().addCooldown(glider, SNACK_COOLDOWN_TICKS);
        return true;
    }
}
