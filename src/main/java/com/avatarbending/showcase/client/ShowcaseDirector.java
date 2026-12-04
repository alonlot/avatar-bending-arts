package com.avatarbending.showcase.client;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.client.KeyBinds;
import com.avatarbending.showcase.CreatureTakes;
import com.avatarbending.showcase.GearTakes;
import com.avatarbending.showcase.Lockstep;
import com.avatarbending.showcase.ShowcaseNet;
import com.avatarbending.showcase.ShowcaseRoster;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Client half of the ability recorder (dev tooling): plays a {@link ShowcaseRoster} through the
 * real input path and records it. For each take: ask the server to stage it, let the world
 * settle, start capture (and lockstep), wait a short pre-roll, then press the bend key exactly as a
 * player does - {@code KeyBinds.BEND} held down for the take's hold time with the variant's key
 * (the modifier key or sneak) held through the release - and keep recording until the effect is
 * over. {@code KeyBinds} itself turns the key into the windup prediction, the begin-charge packet
 * and the release packet, so animation, VFX and constructs are the real ones.
 *
 * <p>Output per take: {@code <out>/<family>/<variant>_<tap|full>/frame_NNNNN.png} and
 * {@code meta.json}; per run: {@code <out>/_status.json}. {@code <out>} is
 * {@code -Davatarbending.showcase.out} or {@code <game dir>/showcase}.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class ShowcaseDirector {
    private enum State { IDLE, REQUEST, WAIT_STAGE, SETTLE, PREROLL, HOLD, FOLLOW }

    private static final int STAGE_TIMEOUT = 2400; // water lane: placing a 112x92x112 template takes the server a while
    private static final int SETTLE_TICKS = 20;
    private static final int PREROLL_TICKS = 10;
    private static final int MIN_FOLLOW = 40;
    private static final int QUIET_TAIL = 10;
    private static final int MAX_FOLLOW = 160;

    private static final boolean LOCKSTEP = !"false".equalsIgnoreCase(
            System.getProperty("avatarbending.showcase.lockstep", "true"));
    private static final int FRAMES_PER_TICK = Integer.getInteger("avatarbending.showcase.fpt", 3);

    private static State state = State.IDLE;
    private static String target;
    private static List<ShowcaseRoster.Take> roster = List.of();
    private static int index;
    private static int counter;
    /** Client ticks completed since capture of the current take began. */
    private static long ticks;
    private static int holdLeft;
    private static long windupTick = -1, releaseTick = -1, impactTick = -1;
    private static int quiet;
    private static Vec3 stagedAt = Vec3.ZERO;
    private static FrameRecorder recorder;
    /** The frame drawn right after capture starts still used the wall-clock timer: not recorded. */
    private static boolean skipFrame;
    private static long takeWallStart;
    private static KeyMapping variantKey;
    private static final List<String> actionBar = new ArrayList<>();
    private static final JsonArray results = new JsonArray();
    private static boolean anyFailed;
    private static boolean savedHideGui;
    private static CameraType savedCamera;
    private static Runnable onFinished;

    private ShowcaseDirector() {}

    public static boolean isRunning() { return state != State.IDLE; }

    /** Where takes are written. */
    static Path outRoot() {
        String prop = System.getProperty("avatarbending.showcase.out");
        if (prop != null && !prop.isBlank()) return Paths.get(prop);
        return Minecraft.getInstance().gameDirectory.toPath().resolve("showcase");
    }

    /** Called when the run ends (unattended mode quits the game). */
    static void onFinished(Runnable r) { onFinished = r; }

    static boolean anyFailed() { return anyFailed; }

    /** S2C {@code Start}: {@code /bending showcase <target>} accepted. */
    public static void start(String newTarget) {
        Minecraft mc = Minecraft.getInstance();
        if (state != State.IDLE) {
            AvatarBending.LOGGER.warn("[showcase] already running; ignoring {}", newTarget);
            return;
        }
        roster = ShowcaseRoster.build(Abilities.REGISTRY, newTarget);
        target = newTarget;
        while (results.size() > 0) results.remove(0);
        anyFailed = false;
        if (roster.isEmpty()) {
            fail("roster is empty for " + newTarget);
            finishRun();
            return;
        }
        LockstepTimer.install();
        savedHideGui = mc.options.hideGui;
        savedCamera = mc.options.getCameraType();
        mc.options.hideGui = true;
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        mc.options.pauseOnLostFocus = false;
        index = 0;
        state = State.REQUEST;
        log("starting {} takes for {} (lockstep={}, frames/tick={}, camera {})", roster.size(), target,
                LOCKSTEP, FRAMES_PER_TICK, ShowcaseCamera.describe());
    }

    /** S2C {@code Staged}. */
    public static void staged(ShowcaseNet.Staged m) {
        if (state != State.WAIT_STAGE || m.index() != index) return;
        if (!m.ok()) {
            takeFailed("staging failed: " + m.error());
            return;
        }
        stagedAt = new Vec3(m.x(), m.y(), m.z());
        ShowcaseCamera.lock(stagedAt, m.yaw());
        // Creature takes (creatures lane): the take's own framing; the subject is found while settling.
        creatureSpec = CreatureTakes.spec(roster.get(index)).orElse(null);
        gearSpec = GearTakes.spec(roster.get(index)).orElse(null);
        if (creatureSpec != null) {
            if (creatureSpec.rigid()) ShowcaseCamera.frameRigid(creatureSpec.camera(), creatureSpec.action().equals("glide") ? 0.0 : 30.0, creatureSpec.ticks());
            else if (creatureSpec.chase()) ShowcaseCamera.frameChase(creatureSpec.camera());
            else if (creatureSpec.fixed()) ShowcaseCamera.frameFixed(creatureSpec.camera());
            else ShowcaseCamera.frame(creatureSpec.camera());
        }
        else if ("avatarbending:jet_propulsion".equals(roster.get(index).abilityId())) {
            // Jet flight: from the caster's right, aimed a little behind them so they sit at about 60 % of the
            // frame width and the jets and trail fill the space on their left.
            ShowcaseCamera.frame(new double[]{6.0, 2.2, -0.2, 0.0, 0.9, -1.5, 58.0});
        } else if (com.avatarbending.showcase.WaterScenes.owns(roster.get(index).profile())) { // water lane
            ShowcaseCamera.frame(com.avatarbending.showcase.WaterScenes.camera(roster.get(index)));
            if (com.avatarbending.showcase.WaterScenes.tracksFighters(roster.get(index))) ShowcaseCamera.trackFighters();
        } else if (gearSpec != null) ShowcaseCamera.frame(gearSpec.camera());
        else if (ShowcaseRoster.PROFILE_WALL_TOUCH.equals(roster.get(index).profile())) {
            // Behind the caster's right shoulder: the wall face the hand touches is turned to the camera.
            ShowcaseCamera.frame(new double[]{3.5, 1.6, -1.2, 0.0, 1.3, 1.0, 42.0});
        } else if (ShowcaseRoster.PROFILE_WALL_SIDE.equals(roster.get(index).profile())) {
            // Side-on from the caster's right: the wall is a thin slab beyond the runner, never in front of it.
            ShowcaseCamera.frame(new double[]{4.0, 2.2, 0.2, 0.0, 2.0, 0.9, 52.0});
        } else if (ShowcaseRoster.PROFILE_TRACK_ASIDE.equals(roster.get(index).profile())) {
            // Almost straight down over the line between the caster and the dummy 27 degrees to its left: the
            // missile leaves along the look and the bend onto the target is seen from above, not end-on.
            ShowcaseCamera.frame(new double[]{1.5, 9.5, -0.5, -2.4, 0.0, 4.0, 64.0});
        } else if ("avatarbending:fire_stream_pillar".equals(roster.get(index).abilityId())) {
            // Wide side 3/4 from the caster's right and a little ahead: the caster at the left edge, the 8-block
            // columns standing on the dummy 7 blocks ahead and their two smaller neighbours, the whole height in frame.
            ShowcaseCamera.frame(new double[]{13.0, 6.5, -2.0, 0.0, 4.2, 6.5, 66.0});
        } else if ("avatarbending:blazing_ring".equals(roster.get(index).abilityId())
                && roster.get(index).variant() == com.avatarbending.ability.AbilityVariant.PRIMARY
                && roster.get(index).holdTicks() > ShowcaseRoster.TAP_TICKS) {
            // High 3/4 from in front of the dummies, looking back at the caster: the 8-block ring and the dummy
            // crossing it are in frame, seen from above so the ring reads as a ring and not an edge-on line.
            ShowcaseCamera.frame(new double[]{5.0, 11.0, 13.5, 0.0, 0.3, 0.0, 64.0});
        } else if ("avatarbending:blazing_ring".equals(roster.get(index).abilityId())
                && roster.get(index).variant() == com.avatarbending.ability.AbilityVariant.PRIMARY) {
            // High 3/4 front from the caster's right: the ring is seen from above, so the band rolling out to 5 blocks
            // reads as a band on the floor and not an edge-on line.
            ShowcaseCamera.frame(new double[]{3.6, 5.6, 5.4, 0.0, 0.3, 0.2, 68.0});
        } else if (ShowcaseRoster.PROFILE_WALL_SHAFT.equals(roster.get(index).profile())) {
            // Side-on from the caster's right, level with the gap: both walls are thin slabs, the zig-zag crosses the frame.
            ShowcaseCamera.frame(new double[]{6.5, 2.6, -1.0, 0.0, 2.2, -1.0, 62.0});
        } else if (ShowcaseRoster.PROFILE_LIGHTNING_INCOMING.equals(roster.get(index).profile())) {
            // High 3/4 front from the caster's left (so the bolt in from the right and the bolt out along the look make a clear angle): the hurler stands 7 blocks to the caster's right (the catch arm's
            // side), so the bolt in, the catch arm, the path through the body and the out-arm all show in one frame.
            ShowcaseCamera.frame(new double[]{-3.0, 4.6, 4.4, 1.4, 0.8, 0.4, 62.0});
        } else if (ShowcaseRoster.PROFILE_WRITING_TOPDOWN.equals(roster.get(index).profile())) {
            // Straight down over the text (the aim point is 6 ahead, the text reaches back 1.3): the top row
            // is the top of the frame, so the letters read as written.
            ShowcaseCamera.frame(new double[]{0.0, 6.5, 4.5, 0.0, 0.0, 5.35, 44.0});
        } else if (ShowcaseRoster.PROFILE_WRITING_AHEAD.equals(roster.get(index).profile())) {
            // High behind the caster's right shoulder, looking down the line at the text and the dummy beyond it.
            ShowcaseCamera.frame(new double[]{3.2, 4.2, -0.8, 0.0, 0.0, 5.6, 55.0});
        } else if (ShowcaseRoster.PROFILE_FIREBALL_PARRY.equals(roster.get(index).profile())) {
            // Front 3/4 from the caster's right and above: the catch at the palm, the ribbon round the body and the
            // punch back down the line to the dummies are all in frame, with the caster's whole body visible.
            ShowcaseCamera.frame(new double[]{4.2, 3.0, 2.4, -0.4, 1.2, 0.6, 62.0});
        } else if (ShowcaseRoster.PROFILE_LIGHTNING_GRAB.equals(roster.get(index).profile())) {
            // Side-on from the caster's left, wide enough for the hurler's raised arm and the bolt going up.
            ShowcaseCamera.frame(new double[]{-4.2, 2.6, 1.6, 1.0, 1.8, 1.2, 66.0});
        } else if (ShowcaseRoster.PROFILE_FIREBALL_INCOMING.equals(roster.get(index).profile())) {
            // High 3/4 front from the caster's right: the fireball arrives at the disc from the camera's side and the
            // two flame ribbons round the caster's shoulders are seen across the body, not edge-on.
            ShowcaseCamera.frame(new double[]{3.6, 3.6, 3.4, -0.2, 1.2, 0.5, 60.0});
        } else if (ShowcaseRoster.PROFILE_COMBUSTION_FAR.equals(roster.get(index).profile())
                || ShowcaseRoster.PROFILE_COMBUSTION_MISFIRE.equals(roster.get(index).profile())) {
            // Wide, from the caster's right at the middle of the 15 block line: the caster at the left edge (head, rings and
            // streak seen from the side), the target and the whole fireball at the right, the floor between.
            ShowcaseCamera.frame(new double[]{13.0, 3.2, 7.5, 0.0, 1.6, 7.5, 62.0});
        } else if ("avatarbending:flame_shield".equals(roster.get(index).abilityId())) {
            // side 3/4 (about 55 degrees off the facing) from the caster's right: the disc is seen at an angle beside the caster, so its round face
            // reads as a shield and the guard pose is seen from the front.
            ShowcaseCamera.frame(new double[]{5.2, 1.9, 3.3, 0.0, 1.2, 0.9, 54.0});
        } else if ("avatarbending:flame_shield_wall".equals(roster.get(index).abilityId())) {
            // Wide, high and to the side of the caster: the caster and the whole 5-wide wall 4 blocks ahead.
            ShowcaseCamera.frame(new double[]{7.5, 3.6, -2.2, 0.0, 1.2, 3.2, 62.0});
        } else if ("avatarbending:fire_breathing_wall".equals(roster.get(index).abilityId())) {
            // 3/4 view from behind and above the caster's right shoulder (about 30 degrees off the line of
            // fire): the wall's face turns to the camera and the target stands visible beyond it.
            ShowcaseCamera.frame(new double[]{5.0, 3.2, -3.5, 0.0, 1.3, 4.5, 55.0});
        } else if ("avatarbending:slab_shackles".equals(roster.get(index).family())
                && roster.get(index).variant() == com.avatarbending.ability.AbilityVariant.MODIFIER) {
            // The shackled dummy stands 4 ahead: from the front right, close, with the caster still in frame
            // at the left edge, so the two slabs clamping its arms read at full size.
            ShowcaseCamera.frame(new double[]{3.8, 1.8, -1.2, 0.3, 1.1, 2.2, 50.0});
        } else if ("avatarbending:slab_shackles".equals(roster.get(index).family())
                && roster.get(index).variant() == com.avatarbending.ability.AbilityVariant.PRIMARY
                && roster.get(index).holdTicks() <= ShowcaseRoster.TAP_TICKS) {
            // Rock cuffs: side-on from the caster's right, close, with the caster (the clap) at the left edge and the
            // cuffed dummy 7 blocks ahead at the right edge, so the rings round its ankles read.
            ShowcaseCamera.frame(new double[]{5.0, 2.0, 3.5, 0.0, 0.7, 3.5, 66.0});
        } else if ("avatarbending:earth_gauntlet".equals(roster.get(index).family())
                && roster.get(index).variant() == com.avatarbending.ability.AbilityVariant.MODIFIER) {
            // Earth etching: close on the stone a block ahead of the caster, from the caster's right and above, so the
            // glowing groove and the carved sigil read; the caster stays in frame at the left edge.
            ShowcaseCamera.frame(new double[]{3.2, 2.4, -0.3, 0.0, 0.1, 1.0, 50.0});
        } else if (ShowcaseRoster.PROFILE_SLIDE_TO_WALL.equals(roster.get(index).profile())) {
            // Rock shoes: the slide runs 5 blocks to the pillar and the caster clings to it. A fixed camera from the
            // caster's right, ahead of the start and looking at the wall face, keeps the whole run in frame without a cut.
            ShowcaseCamera.defaultFraming();
            ShowcaseCamera.frameFixed(new double[]{5.5, 2.6, 1.0, -0.4, 1.9, 4.2, 62.0});
        } else if ("avatarbending:earth_armor_earth_tunneling".equals(roster.get(index).abilityId())) {
            // Tunneling: the follow camera would sink with the caster and show only cross-sections. A fixed, low
            // surface camera looks down the line of the swim, so the ground ripple above the caster and the exit burst show.
            ShowcaseCamera.defaultFraming();
            ShowcaseCamera.frameFixed(new double[]{5.5, 2.4, 3.0, -0.5, 0.0, 4.2, 62.0});
        } else if ("avatarbending:sand_spout_sail".equals(roster.get(index).abilityId())) {
            // The sail covers 20 blocks in 3 s: a chase camera behind and to the side, high enough to see the plume.
            ShowcaseCamera.defaultFraming();
            ShowcaseCamera.frameChase(new double[]{3.0, 1.7, -4.6, 0.0, 0.9, 1.2, 60.0});
        } else if ("avatarbending:sand_spout_compaction".equals(roster.get(index).abilityId())) {
            // The squeezed ball is half a block: close, from the front right, with the lifting hands in frame.
            ShowcaseCamera.defaultFraming();
            ShowcaseCamera.frame(new double[]{3.6, 2.0, 0.6, -0.2, 1.2, 2.4, 54.0});
        } else if ("avatarbending:sand_spout".equals(roster.get(index).family())
                && roster.get(index).holdTicks() <= ShowcaseRoster.TAP_TICKS) {
            // A tap lifts one column: the normal stage distance, so the column is not a smudge in a far frame.
            ShowcaseCamera.defaultFraming();
        } else if ("avatarbending:sand_spout".equals(roster.get(index).family())) {
            // The ridden spout stands 4-7 blocks tall and travels: farther back and higher, the follow
            // on the ground plane only, so the whole funnel and its rider stay in frame.
            ShowcaseCamera.defaultFraming();
            ShowcaseCamera.frameTallRise(new double[]{12.0, 4.6, -2.0, 0.0, 4.6, 3.0, 70.0});
        } else if (ShowcaseRoster.PROFILE_ARROWS_RACE.equals(roster.get(index).profile())
                && roster.get(index).holdTicks() > ShowcaseRoster.TAP_TICKS) {
            // The lens stays where it is (the circle is about 2 blocks in radius, round a point 2 to the caster's left),
            // near enough that the sprinting caster is a quarter of the frame height.
            ShowcaseCamera.defaultFraming();
            ShowcaseCamera.frameFixed(new double[]{7.0, 3.0, 0.5, -1.8, 1.3, 0.5, 55.0});
        } else if ("avatarbending:air_spout".equals(roster.get(index).abilityId())) {
            // Air Spout rises 6-10 blocks: farther back and level with the column's middle, the follow on the ground
            // plane only, so the whole column from the ground to the caster's feet stays in frame for the whole hover.
            ShowcaseCamera.defaultFraming();
            ShowcaseCamera.frameTallRise(new double[]{12.0, 5.0, -1.0, 0.0, 5.0, 1.0, 70.0});
        } else if (ShowcaseRoster.PROFILE_SEISMIC_HOLLOW.equals(roster.get(index).profile())) {
            // Cavity probe: higher and looking down, so the hollow cubes under the floor stay in frame.
            ShowcaseCamera.frame(new double[]{6.0, 4.6, 0.0, -0.5, 0.0, 3.0, 56.0});
        } else if ("avatarbending:earth_wall".equals(roster.get(index).abilityId())
                && roster.get(index).variant() == com.avatarbending.ability.AbilityVariant.PRIMARY) {
            // The wall spans the caster's left-right axis: the default camera (6.5 blocks to the right) looks along
            // that line and sees it edge-on, a 1-block pillar. From behind and only a little to the right it reads as
            // a wall. The held wall (5 x 4) is filmed 3 blocks further back so it does not fill the frame.
            if (roster.get(index).holdTicks() > ShowcaseRoster.TAP_TICKS) {
                ShowcaseCamera.frame(new double[]{3.5, 3.4, -7.0, 0.0, 1.5, 3.5, 56.0});
            } else {
                ShowcaseCamera.frame(new double[]{5.0, 2.4, -0.5, -0.5, 1.2, 3.0, 56.0});
            }
        } else if (AirTakeCameras.of(roster.get(index)).isPresent()) {
            ShowcaseCamera.defaultFraming();
            if (AirTakeCameras.fixed(roster.get(index))) ShowcaseCamera.frameFixed(AirTakeCameras.of(roster.get(index)).get());
            else ShowcaseCamera.frame(AirTakeCameras.of(roster.get(index)).get());
        } else if (WaterTakeCameras.of(roster.get(index)).isPresent()) {
            ShowcaseCamera.defaultFraming();
            if (com.avatarbending.showcase.WaterMasterStaging.tendril() && "avatarbending:water_shield_sphere".equals(roster.get(index).abilityId())) {
                ShowcaseCamera.frameFixed(WaterTakeCameras.of(roster.get(index)).get()); // the offender is dragged across the frame
            } else {
                ShowcaseCamera.frame(WaterTakeCameras.of(roster.get(index)).get());
            }
        } else if (WaterLookCameras.of(roster.get(index)).isPresent()) { // water look takes
            ShowcaseCamera.defaultFraming();
            ShowcaseCamera.frame(WaterLookCameras.of(roster.get(index)).get());
        } else if (ShowcaseRoster.PROFILE_METAL_SKATE.equals(roster.get(index).profile())) {
            // Line skating: a pure side view, from the open left, from behind the caster so the camera never overtakes the stage wall at the strip end,
            // following the slide: the caster stays in frame from the start of the strip to the end of the take.
            ShowcaseCamera.frame(new double[]{-5.5, 1.8, -2.5, 0.0, 1.0, 0.8, 50.0});
        } else if (com.avatarbending.showcase.NpcScenes.fighterCamera(roster.get(index)) != null) {
            ShowcaseCamera.defaultFraming();
            double[] f = com.avatarbending.showcase.NpcScenes.fighterCamera(roster.get(index));
            ShowcaseCamera.frameFighters(f[0], f[1], f[2], f[3], (int) Math.round(f[4]), f[5]);
        } else if (com.avatarbending.showcase.NpcScenes.camera(roster.get(index)) != null) {
            ShowcaseCamera.defaultFraming();
            ShowcaseCamera.frame(com.avatarbending.showcase.NpcScenes.camera(roster.get(index)));
        } else ShowcaseCamera.defaultFraming();
        int wantedRender = com.avatarbending.showcase.WaterScenes.renderDistance(roster.get(index)); // water lane
        if (wantedRender == 0 && creatureSpec != null) wantedRender = CreatureTakes.renderDistance(creatureSpec);
        WaterSceneClient.renderDistance(wantedRender);
        clearLeftovers();
        counter = 0;
        state = State.SETTLE;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (state == State.IDLE) return;
        try {
            if (event.phase == TickEvent.Phase.START) tickStart();
            else tickEnd();
        } catch (Exception e) {
            AvatarBending.LOGGER.error("[showcase] director failed", e);
            takeFailed("director exception: " + e);
        }
    }

    private static void tickStart() throws IOException {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            fail("left the world mid-run");
            abortRun();
            return;
        }
        if (mc.screen != null && state != State.REQUEST && state != State.WAIT_STAGE) {
            log("closing unexpected screen {}", mc.screen.getClass().getSimpleName());
            mc.setScreen(null);
        }
        ShowcaseRoster.Take take = roster.get(index);
        switch (state) {
            case REQUEST -> {
                if (mc.screen != null) mc.setScreen(null);
                releaseKeys();
                ShowcaseNet.CHANNEL.sendToServer(new ShowcaseNet.Stage(index, target));
                counter = 0;
                state = State.WAIT_STAGE;
            }
            case WAIT_STAGE -> {
                if (++counter > STAGE_TIMEOUT) takeFailed("no reply to the stage request");
            }
            case SETTLE -> {
                if (++counter >= Math.max(SETTLE_TICKS, com.avatarbending.showcase.WaterScenes.settleTicks(take))) { // water lane: big builds settle longer
                    if (creatureSpec != null) ShowcaseCamera.setSubject(findSubject(mc, creatureSpec));
                    else if (com.avatarbending.showcase.NpcScenes.followsNpc(take)) {
                        ShowcaseCamera.setSubject(findNpc(mc));
                        ShowcaseCamera.setFightTarget(findFightTarget(mc));
                    }
                    beginCapture(take);
                }
            }
            case PREROLL -> {
                if ((creatureSpec != null || gearSpec != null) && ticks >= PREROLL_TICKS) {
                    windupTick = ticks;
                    holdLeft = take.holdTicks();
                    state = State.HOLD;
                } else if (ticks >= PREROLL_TICKS) {
                    variantKey = switch (take.variant()) {
                        case MODIFIER -> KeyBinds.MODIFIER;
                        case SHIFT -> mc.options.keyShift;
                        case PRIMARY -> null;
                    };
                    // Returning wind is the SHIFT variant but the race is run upright: the sneak key (which would crouch and
                    // stop the sprint) goes down only for the last ticks of the hold, before the release picks the variant.
                    boolean lateShift = ShowcaseRoster.PROFILE_ARROWS_RACE.equals(take.profile()) && take.holdTicks() > ShowcaseRoster.TAP_TICKS;
                    // The energybending take is the stance itself: a cast would replace its pose clip.
                    boolean stanceOnly = take.profile().equals(com.avatarbending.showcase.NpcScenes.PREFIX + "energybend");
                    if (stanceOnly) variantKey = null;
                    if (variantKey != null && !lateShift) variantKey.setDown(true);
                    if (!stanceOnly) KeyBinds.BEND.setDown(true);
                    windupTick = ticks;
                    holdLeft = take.holdTicks();
                    state = State.HOLD;
                }
            }
            case HOLD -> {
                if (gearSpec != null) {
                    driveGear(mc, gearSpec, take.holdTicks() - holdLeft);
                    if (--holdLeft <= 0) {
                        releaseKeys();
                        releaseTick = ticks;
                        state = State.FOLLOW;
                    }
                } else if (creatureSpec != null) {
                    driveCreature(mc, creatureSpec, take.holdTicks() - holdLeft);
                    if (--holdLeft <= 0) {
                        releaseKeys();
                        releaseTick = ticks;
                        state = State.FOLLOW;
                    }
                } else if (ShowcaseRoster.PROFILE_CIRCLE.equals(take.profile()) && holdLeft > 1) {
                    // Air lane: walk the Baguazhang circle during the hold, a whole number of laps,
                    // so the caster ends facing the dummies again.
                    mc.options.keyUp.setDown(true);
                    mc.player.setYRot(mc.player.getYRot()
                            + 360f * ShowcaseRoster.CIRCLE_LAPS / ShowcaseRoster.CIRCLE_HOLD_TICKS);
                    holdLeft--;
                } else if (ShowcaseRoster.PROFILE_ARROWS_RACE.equals(take.profile())
                        && take.holdTicks() > ShowcaseRoster.TAP_TICKS && holdLeft > 1) {
                    // Air lane, Returning wind: race a tight circle at a sprint for the hold (RACE_LAPS whole laps,
                    // radius about a block), ending facing the dummies, then the key goes up and the cyclone rises.
                    mc.options.keyUp.setDown(true);
                    mc.options.keySprint.setDown(true);
                    mc.player.setYRot(mc.player.getYRot()
                            - 360f * ShowcaseRoster.RACE_LAPS / ShowcaseRoster.RACE_HOLD_TICKS); // left turns: the circle bends away from the camera
                    holdLeft--;
                    if (holdLeft == 4 && variantKey != null) variantKey.setDown(true); // the sneak that picks the variant at the release
                } else if (--holdLeft <= 0) {
                    if (ShowcaseRoster.PROFILE_CIRCLE.equals(take.profile())) {
                        mc.options.keyUp.setDown(false);
                        mc.player.setYRot(0f);
                    }
                    if (ShowcaseRoster.PROFILE_ARROWS_RACE.equals(take.profile()) && take.holdTicks() > ShowcaseRoster.TAP_TICKS) {
                        mc.options.keyUp.setDown(false);
                        mc.options.keySprint.setDown(false);
                        mc.player.setYRot(0f);
                    }
                    KeyBinds.BEND.setDown(false);
                    releaseTick = ticks;
                    quiet = 0;
                    state = State.FOLLOW;
                }
            }
            case FOLLOW -> {
                long since = ticks - releaseTick;
                if (gearSpec != null) {
                    if (since >= GearTakes.TAIL) endTake(take);
                    return;
                }
                if (creatureSpec != null) {
                    if (since >= CreatureTakes.TAIL) endTake(take);
                    return;
                }
                if (since == 3 && variantKey != null) {
                    variantKey.setDown(false);
                    variantKey = null;
                }
                // Air lane, ledge profile: step off the ledge after the release (Air Bomb lands from height).
                if (ShowcaseRoster.PROFILE_LEDGE.equals(take.profile())) {
                    mc.options.keyUp.setDown(since >= 6 && since < 14);
                }
                // Fire lane, step-out profile: the caster backs away inside the shield (it follows them).
                if (ShowcaseRoster.PROFILE_STEP_OUT.equals(take.profile())) {
                    mc.options.keyDown.setDown(since >= 20 && since < 50);
                }
                quiet = busy(mc) ? 0 : quiet + 1;
                // NPC/Avatar lane scenes run a fixed length: an NPC fight is quiet between casts.
                if (take.profile().startsWith(com.avatarbending.showcase.NpcScenes.PREFIX)) {
                    int length = com.avatarbending.showcase.WaterScenes.owns(take.profile()) // water lane: the scene's own length
                            ? com.avatarbending.showcase.WaterScenes.sceneTicks(take)
                            : com.avatarbending.showcase.FireScenes.owns(take.profile()) // fire lane: the whole rite
                            ? com.avatarbending.showcase.FireScenes.SCENE_TICKS : com.avatarbending.showcase.NpcScenes.SCENE_TICKS;
                    if (since >= length) endTake(take);
                } else if ((since >= Math.max(MIN_FOLLOW, com.avatarbending.showcase.ShowcaseMotion.minFollow(take.abilityId(), take.holdKind()))
                        && quiet >= QUIET_TAIL) || since >= maxFollow(take)) endTake(take);
            }
            default -> { }
        }
    }

    /** Takes that stand for seconds on end (a placed wall lives 10 s) are cut short: the show is the rise, not the wait. */
    private static int maxFollow(ShowcaseRoster.Take take) {
        return "avatarbending:flame_shield_wall".equals(take.abilityId()) ? 70 : MAX_FOLLOW;
    }

    private static void tickEnd() {
        Minecraft mc = Minecraft.getInstance();
        if (recorder != null) {
            ticks++;
            if (impactTick < 0 && mc.level != null && dummyHit(mc)) impactTick = ticks;
        }
        if (LockstepTimer.install().isScripted()) Lockstep.clientTicked();
    }

    /** Render thread, after the frame is complete. */
    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || recorder == null) return;
        if (state != State.PREROLL && state != State.HOLD && state != State.FOLLOW) return;
        if (skipFrame) {
            skipFrame = false;
            return;
        }
        recorder.capture(ticks, event.renderTickTime);
    }

    @SubscribeEvent
    public static void onActionBar(ClientChatReceivedEvent.System event) {
        if (recorder != null && event.isOverlay()) {
            actionBar.add("t" + ticks + ": " + event.getMessage().getString());
        }
    }

    /** Drop particles left over from the previous take so the windup frames start clean. */
    private static void clearLeftovers() {
        Minecraft mc = Minecraft.getInstance();
        // clearParticles() is private; setLevel() on the same level clears every particle and tracking emitter.
        mc.particleEngine.setLevel(mc.level);
        // Decals (etched marks, punch cracks) outlive a take by up to a minute: a sigil from the last take must not show.
        com.avatarbending.client.vfx.DecalRenderer.clearAll();
    }

    private static void beginCapture(ShowcaseRoster.Take take) throws IOException {
        Path dir = outRoot().resolve(take.familyDir()).resolve(take.variantDir());
        recorder = new FrameRecorder(dir);
        skipFrame = true;
        ticks = 0;
        windupTick = releaseTick = impactTick = -1;
        actionBar.clear();
        takeWallStart = System.currentTimeMillis();
        clearLeftovers();
        if (LOCKSTEP && Minecraft.getInstance().hasSingleplayerServer()) {
            LockstepTimer.install().script(FRAMES_PER_TICK);
        }
        state = State.PREROLL;
        log("take {}/{}: {} -> {}", index + 1, roster.size(), take.label(), dir);
    }

    /** Something besides the caster and the dummies is still in the arena, or the caster is airborne. */
    private static boolean busy(Minecraft mc) {
        Player p = mc.player;
        if (!p.onGround()) return true;
        AABB box = new AABB(stagedAt, stagedAt).inflate(30, 4, 30).expandTowards(0, 30, 0);
        return !mc.level.getEntities((Entity) null, box,
                e -> !(e instanceof Player) && !(e instanceof Mob) && !(e instanceof ItemEntity)
                        && !(e instanceof ExperienceOrb) && e.isAlive()).isEmpty();
    }

    private static boolean dummyHit(Minecraft mc) {
        AABB box = new AABB(stagedAt, stagedAt).inflate(30, 6, 30);
        for (Entity e : mc.level.getEntities((Entity) null, box, e -> e instanceof Mob)) {
            LivingEntity mob = (LivingEntity) e;
            if (mob.hurtTime > 0 || mob.isOnFire() || mob.isDeadOrDying()) return true;
        }
        return false;
    }

    private static void endTake(ShowcaseRoster.Take take) throws IOException {
        releaseKeys();
        LockstepTimer timer = LockstepTimer.install();
        boolean scripted = timer.isScripted();
        int fpt = scripted ? timer.framesPerTick() : 0;
        int clientTimeouts = timer.clientTimeouts();
        timer.release();
        FrameRecorder rec = recorder;
        recorder = null;
        state = State.REQUEST; // provisional; next() decides
        long wallMs = System.currentTimeMillis() - takeWallStart;
        rec.flush();
        int frames = rec.frames().size();
        double wallFps = frames / Math.max(0.001, wallMs / 1000.0);
        double gameSeconds = ticks / 20.0;
        double gameFps = frames / Math.max(0.001, gameSeconds);

        JsonObject meta = new JsonObject();
        meta.addProperty("ability", take.abilityId());
        meta.addProperty("family", take.family());
        meta.addProperty("variant", take.variant().name().toLowerCase(Locale.ROOT));
        meta.addProperty("hold", take.holdKind());
        meta.addProperty("hold_ticks", take.holdTicks());
        meta.addProperty("label", take.label());
        meta.addProperty("stage_profile", take.profile());
        meta.addProperty("lockstep", scripted);
        meta.addProperty("frames_per_tick", fpt);
        // Playback rate for true game speed: exact under lockstep, measured otherwise.
        meta.addProperty("fps", scripted ? 20.0 * fpt : gameFps);
        meta.addProperty("game_ticks", ticks);
        meta.addProperty("frame_count", frames);
        meta.addProperty("width", rec.width());
        meta.addProperty("height", rec.height());
        meta.addProperty("wall_ms", wallMs);
        meta.addProperty("render_fps_wall", round(wallFps));
        meta.addProperty("capture_fps_game_time", round(gameFps));
        meta.addProperty("grab_ms_per_frame", round(rec.grabMsPerFrame()));
        meta.addProperty("lockstep_server_timeouts", Lockstep.serverTimeouts());
        meta.addProperty("lockstep_client_timeouts", clientTimeouts);
        meta.addProperty("camera", ShowcaseCamera.describe());
        JsonObject events = new JsonObject();
        // Frame tick at which each moment is first visible (input applied during the tick before).
        events.addProperty("windup_tick", windupTick + 1);
        events.addProperty("release_tick", releaseTick + 1);
        if (impactTick >= 0) events.addProperty("impact_tick", impactTick);
        meta.add("events", events);
        JsonArray bar = new JsonArray();
        actionBar.forEach(bar::add);
        meta.add("action_bar", bar);
        JsonArray list = new JsonArray();
        for (FrameRecorder.Frame f : rec.frames()) {
            JsonObject o = new JsonObject();
            o.addProperty("i", f.index());
            o.addProperty("tick", f.tick());
            o.addProperty("partial", round(f.partial()));
            o.addProperty("wall_ms", f.wallMs());
            if (f.casterBox() != null) {
                JsonArray box = new JsonArray();
                for (int v : f.casterBox()) box.add(v);
                o.add("caster_box", box);
            }
            list.add(o);
        }
        meta.add("frames", list);
        Files.writeString(rec.dir().resolve("meta.json"),
                new GsonBuilder().setPrettyPrinting().create().toJson(meta), StandardCharsets.UTF_8);

        JsonObject r = new JsonObject();
        r.addProperty("dir", outRoot().relativize(rec.dir()).toString().replace('\\', '/'));
        r.addProperty("ability", take.abilityId());
        r.addProperty("ok", frames > 0);
        r.addProperty("frames", frames);
        r.addProperty("render_fps_wall", round(wallFps));
        r.addProperty("impact", impactTick >= 0);
        r.add("action_bar", bar);
        results.add(r);
        if (frames == 0) anyFailed = true;
        log("take {} done: {} frames over {} ticks in {} ms ({} fps wall, impact={}){}", take.label(), frames,
                ticks, wallMs, String.format(Locale.ROOT, "%.2f", wallFps), impactTick >= 0,
                actionBar.isEmpty() ? "" : " action bar: " + actionBar);
        next();
    }

    private static double round(double v) { return Math.round(v * 1000.0) / 1000.0; }

    private static void takeFailed(String why) {
        ShowcaseRoster.Take take = index < roster.size() ? roster.get(index) : null;
        AvatarBending.LOGGER.error("[showcase] take {} failed: {}", take == null ? "?" : take.label(), why);
        releaseKeys();
        LockstepTimer.install().release();
        recorder = null;
        JsonObject r = new JsonObject();
        r.addProperty("ability", take == null ? "?" : take.abilityId());
        r.addProperty("dir", take == null ? "?" : take.familyDir() + "/" + take.variantDir());
        r.addProperty("ok", false);
        r.addProperty("error", why);
        results.add(r);
        anyFailed = true;
        next();
    }

    private static void next() {
        index++;
        if (index >= roster.size()) {
            finishRun();
        } else {
            state = State.REQUEST;
        }
    }

    private static void fail(String why) {
        AvatarBending.LOGGER.error("[showcase] {}", why);
        JsonObject r = new JsonObject();
        r.addProperty("ok", false);
        r.addProperty("error", why);
        results.add(r);
        anyFailed = true;
    }

    private static void abortRun() {
        finishRun();
    }

    private static void finishRun() {
        Minecraft mc = Minecraft.getInstance();
        releaseKeys();
        LockstepTimer.install().release();
        ShowcaseCamera.unlock();
        ShowcaseCamera.defaultFraming();
        creatureSpec = null;
        gearSpec = null;
        recorder = null;
        state = State.IDLE;
        if (savedCamera != null) {
            mc.options.hideGui = savedHideGui;
            mc.options.setCameraType(savedCamera);
            savedCamera = null;
        }
        if (mc.getConnection() != null) ShowcaseNet.CHANNEL.sendToServer(new ShowcaseNet.Finish(false));
        writeStatus();
        log("run finished for {} ({} takes, failed={})", target, results.size(), anyFailed);
        if (onFinished != null) onFinished.run();
    }

    private static void writeStatus() {
        JsonObject s = new JsonObject();
        s.addProperty("ok", !anyFailed);
        s.addProperty("target", target);
        s.addProperty("lockstep", LOCKSTEP);
        s.addProperty("frames_per_tick", FRAMES_PER_TICK);
        s.add("takes", results);
        try {
            Files.createDirectories(outRoot());
            Files.writeString(outRoot().resolve("_status.json"),
                    new GsonBuilder().setPrettyPrinting().create().toJson(s), StandardCharsets.UTF_8);
        } catch (IOException e) {
            AvatarBending.LOGGER.error("[showcase] could not write _status.json", e);
        }
    }

    /** Fail the run from outside (unattended boot). */
    static void failRun(String why) {
        fail(why);
        writeStatus();
    }

    private static void releaseKeys() {
        Minecraft mc = Minecraft.getInstance();
        KeyBinds.BEND.setDown(false);
        KeyBinds.MODIFIER.setDown(false);
        mc.options.keyShift.setDown(false);
        variantKey = null;
        // creature takes (creatures lane)
        mc.options.keyUp.setDown(false);
        mc.options.keyDown.setDown(false);
        mc.options.keyLeft.setDown(false);
        mc.options.keyRight.setDown(false);
        mc.options.keyJump.setDown(false);
        mc.options.keySprint.setDown(false);
        com.avatarbending.client.creatures.CreatureClient.MOUNT_DESCEND.setDown(false);
        mc.options.keyUse.setDown(false); // air gear takes
    }

    // ---- air gear takes (append-only) ----------------------------------------------------------
    private static GearTakes.Spec gearSpec;

    /** Mouse-like turn: the same call a mouse movement makes, so prediction and the model see a real turn. */
    private static void turnBy(Minecraft mc, float yawDelta, float pitchTarget, boolean pitchToo) {
        float dp = pitchToo ? pitchTarget - mc.player.getXRot() : 0f;
        mc.player.turn(yawDelta / 0.15, dp / 0.15);
    }

    /** One scripted tick of a gear take, t = ticks since the performance began. */
    private static void driveGear(Minecraft mc, GearTakes.Spec spec, int t) {
        switch (spec.action()) {
            case "glider" -> {
                // snap the wings open (sneak + use, one click), then launch (use, one click), then steer.
                if (t <= 1) mc.player.getInventory().selected = 0; // the saved world remembers the last run's slot
                mc.options.keyShift.setDown(t >= 0 && t < 8);
                mc.options.keyUse.setDown(t == 3 || t == 14);
                if (t < 16) { turnBy(mc, 0f, 0f, true); return; }
                float pitch = 12f;
                float yawRate = (t >= 40 && t < 85) ? 2.0f : 0f; // a right turn: 90 degrees, away from the camera
                float dp = Math.max(-3f, Math.min(3f, pitch - mc.player.getXRot()));
                mc.player.turn(yawRate / 0.15, dp / 0.15);
            }
            case "tattoo", "tattoo_head" -> {
                turnBy(mc, 360f / spec.ticks(), 0f, true);
                mc.player.yBodyRot = mc.player.getYRot();
                mc.player.yBodyRotO = mc.player.yRotO;
            }
            case "items" -> {
                if (t <= 1) mc.player.getInventory().selected = 0; // the saved world remembers the last run's slot
                if (t == 60) KeyMapping.click(mc.options.keyHotbarSlots[1].getKey()); // slot 2: the closed staff
                mc.options.keyUse.setDown(t >= 105 && t < 145); // hold use: the closed staff spins
                float yawRate = t < 100 ? 0.6f : 0f;
                turnBy(mc, yawRate, 0f, true);
                mc.player.yBodyRot = mc.player.getYRot();
                mc.player.yBodyRotO = mc.player.yRotO;
            }
            default -> { }
        }
    }

    // ---- creature takes (creatures lane, append-only) ----------------------------------------
    private static CreatureTakes.Spec creatureSpec;

    /** The staged creature: the mob of the take's species nearest the staged spot. */
    /** The NPC an NPC scene is about: the one nearest the staged spot (the camera follows it, not the recording player). */
    /** The opponent the NPC fights: the nearest non-NPC mob on the stage. */
    private static Entity findFightTarget(Minecraft mc) {
        Entity best = null;
        double bestD = Double.MAX_VALUE;
        AABB box = new AABB(stagedAt, stagedAt).inflate(16, 8, 16);
        for (Entity e : mc.level.getEntities((Entity) null, box,
                e -> e instanceof net.minecraft.world.entity.Mob && !(e instanceof com.avatarbending.npc.NpcBenderEntity))) {
            double d = e.distanceToSqr(stagedAt.add(0, 0, 7));
            if (d < bestD) { bestD = d; best = e; }
        }
        return best;
    }

    private static Entity findNpc(Minecraft mc) {
        Entity best = null;
        double bestD = Double.MAX_VALUE;
        AABB box = new AABB(stagedAt, stagedAt).inflate(16, 8, 16);
        for (Entity e : mc.level.getEntities((Entity) null, box, e -> e instanceof com.avatarbending.npc.NpcBenderEntity)) {
            double d = e.distanceToSqr(stagedAt);
            if (d < bestD) { bestD = d; best = e; }
        }
        if (best == null) log("no NPC found near the stage; the camera follows the player");
        return best;
    }

    private static Entity findSubject(Minecraft mc, CreatureTakes.Spec spec) {
        String id = "entity.avatarbending." + spec.species();
        Entity best = null;
        double bestD = Double.MAX_VALUE;
        AABB box = new AABB(stagedAt, stagedAt).inflate(16, 8, 16).expandTowards(0, 30, 0);
        for (Entity e : mc.level.getEntities((Entity) null, box, e -> e instanceof Mob)) {
            if (!e.getType().getDescriptionId().equals(id)) continue;
            double d = e.distanceToSqr(stagedAt);
            if (d < bestD) { bestD = d; best = e; }
        }
        if (best == null) log("no {} found near the stage; the camera follows the player", spec.species());
        return best;
    }

    /** A ridden take: hold the script's keys and turn the rider like a mouse would. */
    private static void driveCreature(Minecraft mc, CreatureTakes.Spec spec, int t) {
        // the calf take's later camera phases, in the calf's body frame: a side view at calf height while it walks (the
        // tail's profile), then a higher rear 3/4 so the flat top of the paddle shows
        if (spec.species().equals("flying_bison") && spec.action().equals("calf")) {
            if (t == 46) ShowcaseCamera.frameRigid(new double[]{-3.0, 1.5, -1.0, 0.0, 0.45, -0.4, 38}, 0.0, 1);
            if (t == 112) ShowcaseCamera.frameRigid(new double[]{0.8, 2.2, -2.7, 0.0, 0.1, 0.5, 44}, 0.0, 1);
        }
        if (!spec.ridden()) return;
        var keys = CreatureTakes.keysAt(spec, t);
        mc.options.keyUp.setDown(keys.contains("forward"));
        mc.options.keyDown.setDown(keys.contains("back"));
        mc.options.keyLeft.setDown(keys.contains("left"));
        mc.options.keyRight.setDown(keys.contains("right"));
        mc.options.keyJump.setDown(keys.contains("jump"));
        mc.options.keySprint.setDown(keys.contains("sprint"));
        com.avatarbending.client.creatures.CreatureClient.MOUNT_DESCEND.setDown(keys.contains("descend"));
        CreatureTakes.segmentAt(spec, t).ifPresent(g -> {
            mc.player.setYRot(mc.player.getYRot() + g.yawRate());
            mc.player.setXRot(g.pitch());
        });
    }

    /** The take being recorded, or null (air mobility: {@link ShowcaseMotionDriver}). */
    public static ShowcaseRoster.Take currentTake() {
        return state == State.IDLE || index >= roster.size() ? null : roster.get(index);
    }

    /** Client ticks since the bend key was released in the current take, or -1 outside FOLLOW. */
    public static long ticksSinceRelease() { return state == State.FOLLOW ? ticks - releaseTick : -1; }

    /**
     * Seconds of game time since the take's release for the keyframed camera ({@link CameraPaths}): the real release once
     * it happened, else the predicted one (windup + hold), else -infinity (before the windup, settling: the path's first key).
     * NaN when no run is active.
     */
    static double cameraSeconds(float partial) {
        if (state == State.IDLE) return Double.NaN;
        if (recorder == null || (state != State.PREROLL && state != State.HOLD && state != State.FOLLOW)) return Double.NEGATIVE_INFINITY;
        double ref;
        if (releaseTick >= 0) ref = releaseTick + 1;
        else if (windupTick >= 0 && index < roster.size()) ref = windupTick + roster.get(index).holdTicks() + 1;
        else return Double.NEGATIVE_INFINITY;
        return (ticks + partial - ref) / 20.0;
    }

    static void log(String msg, Object... args) { AvatarBending.LOGGER.info("[showcase] " + msg, args); }
}
