package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.earth.Metalbending;
import com.avatarbending.ability.earth.SandSpoutSail;
import com.avatarbending.ability.earth.EarthArmorEarthTunneling;
import com.avatarbending.ability.earth.EarthArmorMeteorFall;
import com.avatarbending.ability.earth.RockGloves;
import com.avatarbending.ability.earth.SeismicSenseToggle;
import com.avatarbending.client.anim.PlayerAnimDriver;
import com.avatarbending.core.earth.EarthGrip;
import com.avatarbending.core.earth.EarthStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Client copy of every visible player's earth statuses and grip ({@code SEarthStatusPacket}), and
 * the sustained Dai Li poses that follow from them: a bender held on a wall or ceiling by rock
 * shoes hangs still (spine straight, head level), one held by magnetization walks the wall level
 * out from it or stands on the ceiling upside down. The pose loops until the grip ends, then fades
 * back to neutral. A bender whose seismic sense is on and who stands still holds the breathing
 * stillness of {@code seismic_sense_still} (earth spec #12). Client thread only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class ClientEarthStatuses {
    private record Entry(int mask, EarthGrip grip) {}

    private static final Map<Integer, Entry> BY_ENTITY = new HashMap<>();
    /** The pose clip this class is playing on each player (entity id), so it only ends its own. */
    private static final Map<Integer, String> POSING = new HashMap<>();
    /** Client ticks each player's seismic sense has been on (entity id), for the stillness pose. */
    private static final Map<Integer, Integer> SEISMIC_TICKS = new HashMap<>();
    /** The stomp release clip runs this long before the breathing stillness takes over. */
    static final int SEISMIC_STILL_AFTER = 30;
    /** Client ticks each player's earth armour has been on (entity id): the plates' clap-on and the clips' reduced range. */
    private static final Map<Integer, Integer> ARMOUR_TICKS = new HashMap<>();
    /** Client ticks each player's metal armor has been on (entity id): the metal plates' clap-on. */
    private static final Map<Integer, Integer> METAL_ARMOR_TICKS = new HashMap<>();
    /** The block each armoured player's plates are made of (taken from the ground under them when the armour appeared). */
    private static final Map<Integer, BlockState> ARMOUR_MATERIAL = new HashMap<>();
    /** Client ticks the tunneling / meteor status has been on: the cast's own clip plays first, then the sustained pose. */
    private static final Map<Integer, Integer> TUNNEL_TICKS = new HashMap<>();
    private static final Map<Integer, Integer> SAIL_TICKS = new HashMap<>();
    private static final Map<Integer, Integer> METEOR_TICKS = new HashMap<>();
    /** Players whose meteor fall was on last tick, and players still holding the landing clip (ticks left). */
    private static final Set<Integer> METEOR_WAS = new HashSet<>();
    private static final Map<Integer, Integer> LANDING = new HashMap<>();
    /** The tunneling cast clip (1.6 s) and the meteor cast clip (0.8 s) play before the sustained pose takes over. */
    static final int TUNNEL_POSE_AFTER = 30;
    /** Ticks into sand sailing before the held pose takes over from the cast clip (0.8 s). */
    static final int SAIL_POSE_AFTER = 16;
    static final int METEOR_POSE_AFTER = 14;
    /** The landing clip is 2.0 s long. */
    static final int LANDING_TICKS = 40;

    private ClientEarthStatuses() {}

    public static void accept(int entityId, int mask, EarthGrip grip) {
        if (mask == 0 && grip == EarthGrip.NONE) BY_ENTITY.remove(entityId);
        else BY_ENTITY.put(entityId, new Entry(mask, grip));
    }

    public static boolean has(int entityId, EarthStatus status) {
        Entry e = BY_ENTITY.get(entityId);
        return e != null && status.in(e.mask());
    }

    /** Ticks this player's earth armour has been on (0 when it is not). */
    public static int armourTicks(int entityId) {
        return ARMOUR_TICKS.getOrDefault(entityId, 0);
    }

    /** Ticks this player's metal armor has been on (0 when it is not). */
    public static int metalArmorTicks(int entityId) {
        return METAL_ARMOR_TICKS.getOrDefault(entityId, 0);
    }

    /** The block this player's armour plates are drawn as (stone when unknown or not a full block). */
    public static BlockState armourMaterial(int entityId) {
        return ARMOUR_MATERIAL.getOrDefault(entityId, Blocks.STONE.defaultBlockState());
    }

    public static EarthGrip grip(int entityId) {
        Entry e = BY_ENTITY.get(entityId);
        return e == null ? EarthGrip.NONE : e.grip();
    }

    /** The sustained pose for a player's statuses and grip, or null. */
    @Nullable
    static String poseFor(int mask, EarthGrip grip) {
        return poseFor(mask, grip, 1000, 1000, 1000);
    }

    /** As {@link #poseFor(int, EarthGrip)}, with how long tunneling and the meteor fall have been on (their cast clips play first). */
    @Nullable
    static String poseFor(int mask, EarthGrip grip, int tunnelTicks, int meteorTicks, int sailTicks) {
        if (EarthStatus.LINE_SKATING.in(mask)) return Metalbending.LINE_SKATING_CLIP;
        if (EarthStatus.SAND_SAILING.in(mask)) return sailTicks >= SAIL_POSE_AFTER ? SandSpoutSail.LOOP_CLIP : null;
        if (EarthStatus.METEOR_FALL.in(mask)) {
            return meteorTicks >= METEOR_POSE_AFTER ? EarthArmorMeteorFall.DIVE_CLIP : null;
        }
        if (EarthStatus.EARTH_TUNNELING.in(mask)) {
            return tunnelTicks >= TUNNEL_POSE_AFTER ? EarthArmorEarthTunneling.SWIM_CLIP : null;
        }
        if (grip == EarthGrip.NONE) return null;
        if (EarthStatus.MAGNETIZATION.in(mask)) {
            return grip == EarthGrip.CEILING ? RockGloves.CEILING_WALK_CLIP : RockGloves.WALL_WALK_CLIP;
        }
        if (EarthStatus.ROCK_SHOES.in(mask)) {
            return grip == EarthGrip.CEILING ? RockGloves.CEILING_HANG_CLIP : RockGloves.WALL_HANG_CLIP;
        }
        return null;
    }

    /**
     * Seismic sense (earth spec #12): "thereafter only the breathing moves" - once the toe-tap has
     * played, a bender with the sense on who is standing still holds the breathing stillness loop;
     * walking (or the sense ending) lets it go.
     */
    @Nullable
    static String seismicPose(int mask, int ticksOn, boolean standingStill) {
        return EarthStatus.SEISMIC_SENSE.in(mask) && ticksOn >= SEISMIC_STILL_AFTER && standingStill
                ? SeismicSenseToggle.STILL_CLIP : null;
    }

    private static boolean standingStill(AbstractClientPlayer player) {
        double dx = player.getX() - player.xo;
        double dz = player.getZ() - player.zo;
        return player.onGround() && dx * dx + dz * dz < 1.0E-4 && !player.isShiftKeyDown();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            clear();
            return;
        }
        Set<Integer> seen = new HashSet<>();
        for (AbstractClientPlayer player : level.players()) {
            int id = player.getId();
            seen.add(id);
            Entry e = BY_ENTITY.get(id);
            tickArmour(player, e);
            count(METAL_ARMOR_TICKS, player.getId(), e != null && EarthStatus.METAL_ARMOR.in(e.mask()));
            int tunnel = count(TUNNEL_TICKS, id, e != null && EarthStatus.EARTH_TUNNELING.in(e.mask()));
            int sailing = count(SAIL_TICKS, id, e != null && EarthStatus.SAND_SAILING.in(e.mask()));
            int meteor = count(METEOR_TICKS, id, e != null && EarthStatus.METEOR_FALL.in(e.mask()));
            boolean falling = e != null && EarthStatus.METEOR_FALL.in(e.mask());
            if (METEOR_WAS.contains(id) && !falling && player.onGround()) {
                // The meteor has landed (only if it is on the ground: a cancelled dive in the air gets no landing): a full-depth horse, both fists driven into the ground.
                LANDING.put(id, LANDING_TICKS);
                POSING.put(id, EarthArmorMeteorFall.LAND_CLIP);
                PlayerAnimDriver.play(player, new ResourceLocation(EarthArmorMeteorFall.LAND_CLIP), false);
            }
            if (falling) METEOR_WAS.add(id);
            else METEOR_WAS.remove(id);
            String want = e == null ? null : poseFor(e.mask(), e.grip(), tunnel, meteor, sailing);
            if (e != null && EarthStatus.SEISMIC_SENSE.in(e.mask())) {
                int on = SEISMIC_TICKS.merge(id, 1, Integer::sum);
                if (want == null) want = seismicPose(e.mask(), on, standingStill(player));
            } else {
                SEISMIC_TICKS.remove(id);
            }
            String now = POSING.get(id);
            Integer landing = LANDING.get(id);
            if (landing != null) {
                if (landing > 1 && want == null) {
                    LANDING.put(id, landing - 1);
                    continue; // the landing clip is playing: leave it alone
                }
                LANDING.remove(id);
            }
            if (want == null) {
                if (now != null) {
                    POSING.remove(id);
                    PlayerAnimDriver.recoverToNeutral(player);
                }
            } else if (!want.equals(now)) {
                POSING.put(id, want);
                PlayerAnimDriver.play(player, new ResourceLocation(want), false);
            }
        }
        POSING.keySet().retainAll(seen);
        SEISMIC_TICKS.keySet().retainAll(seen);
        ARMOUR_TICKS.keySet().retainAll(seen);
        ARMOUR_MATERIAL.keySet().retainAll(seen);
        TUNNEL_TICKS.keySet().retainAll(seen);
        SAIL_TICKS.keySet().retainAll(seen);
        METEOR_TICKS.keySet().retainAll(seen);
        METEOR_WAS.retainAll(seen);
        LANDING.keySet().retainAll(seen);
    }

    /** Counts client ticks while {@code on}; forgets the player when it is off. */
    private static int count(Map<Integer, Integer> counter, int id, boolean on) {
        if (!on) {
            counter.remove(id);
            return 0;
        }
        return counter.merge(id, 1, Integer::sum);
    }

    /** Counts the armour's age and samples its material the tick it first shows. */
    private static void tickArmour(AbstractClientPlayer player, @Nullable Entry e) {
        int id = player.getId();
        boolean on = e != null && EarthStatus.EARTH_ARMOR.in(e.mask());
        if (!on) {
            ARMOUR_TICKS.remove(id);
            ARMOUR_MATERIAL.remove(id);
            return;
        }
        if (!ARMOUR_MATERIAL.containsKey(id)) {
            BlockState under = player.level().getBlockState(player.blockPosition().below());
            ARMOUR_MATERIAL.put(id, under.getRenderShape() == RenderShape.MODEL && !under.isAir()
                    ? under : Blocks.STONE.defaultBlockState());
        }
        ARMOUR_TICKS.merge(id, 1, Integer::sum);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    @SubscribeEvent
    public static void onRespawnOrDimensionChange(ClientPlayerNetworkEvent.Clone event) {
        clear();
    }

    private static void clear() {
        BY_ENTITY.clear();
        POSING.clear();
        SEISMIC_TICKS.clear();
        ARMOUR_TICKS.clear();
        METAL_ARMOR_TICKS.clear();
        ARMOUR_MATERIAL.clear();
        TUNNEL_TICKS.clear();
        SAIL_TICKS.clear();
        METEOR_TICKS.clear();
        METEOR_WAS.clear();
        LANDING.clear();
    }
}
