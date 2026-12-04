package com.avatarbending.showcase;

import java.util.Map;

/**
 * Scripted movement for the ability recorder's MOBILITY takes (Plan 4B air mobility: Wind Run, Air
 * Scooter, Air Spout). A movement technique does nothing visible unless the caster moves while it
 * runs, so after the release the client driver ({@code client.ShowcaseMotionDriver}) holds the walk
 * and sprint keys, turns the caster on a circle (Baguazhang circle walking; it also keeps the
 * performance in the locked camera's frame and clear of the dummies), aims at a dummy and presses
 * the bend key again where a technique has a recast (Wind Run's cannonball). Pure: no Minecraft
 * types, unit-tested. Every other take has {@link Input#NONE} and keeps the director's defaults.
 */
public final class ShowcaseMotion {
    /** Staging profiles of the mobility takes ({@code ShowcaseMobilityStage}). */
    public static final String PROFILE_WATER_AHEAD = "water_ahead";
    public static final String PROFILE_CLOSE_DUMMY = "close_dummy";
    public static final String PROFILE_TIMBER_AHEAD = "timber_ahead";
    /** The water run turns this far right (yaw) at the release, so it runs the length of the pool. */
    public static final float WATER_RUN_YAW = 20f;

    /**
     * One client tick of scripted input.
     *
     * @param forward    hold the walk-forward key
     * @param sprint     hold the sprint key
     * @param yawDelta   degrees to add to the caster's yaw this tick (negative turns left)
     * @param setYaw     an absolute yaw to set this tick, or NaN
     * @param aim        face the nearest dummy this tick
     * @param bend       hold the bend key this tick (a recast)
     * @param jump       hold the jump key this tick
     * @param sneak      hold the sneak key this tick
     */
    public record Input(boolean forward, boolean sprint, float yawDelta, float setYaw, boolean aim, boolean bend,
                        boolean jump, boolean sneak, float setPitch) {
        public static final Input NONE = new Input(false, false, 0f, Float.NaN, false, false, false, false);

        public Input(boolean forward, boolean sprint, float yawDelta, float setYaw, boolean aim, boolean bend,
                     boolean jump, boolean sneak) {
            this(forward, sprint, yawDelta, setYaw, aim, bend, jump, sneak, Float.NaN);
        }

        /** Only the look pitch (degrees, negative looks up) is set this tick. */
        public static Input pitch(float degrees) {
            return new Input(false, false, 0f, Float.NaN, false, false, false, false, degrees);
        }

        public Input(boolean forward, boolean sprint, float yawDelta, float setYaw, boolean aim, boolean bend) {
            this(forward, sprint, yawDelta, setYaw, aim, bend, false, false);
        }

        public boolean any() {
            return forward || sprint || yawDelta != 0f || !Float.isNaN(setYaw) || aim || bend || jump || sneak || !Float.isNaN(setPitch);
        }
    }

    /** The unassisted-flight take (not an ability: {@link ShowcaseRoster} builds it for target {@code air_flight}). */
    public static final String FLIGHT_TAKE = "avatarbending:air_flight";
    public static final String PROFILE_FLIGHT = "air_flight";

    /**
     * The Wind Run leap take (not an ability id: {@link ShowcaseRoster} builds it for target {@code wind_run_leap}, a
     * Wind Run tap on the open lane). Run straight, jump once, keep running through the flight, then stop.
     */
    public static final String LEAP_TAKE = "avatarbending:wind_run_leap";
    /** The wall-to-wall kick take (not an ability id: target {@code wind_run_wall_kicks}, the wall run up a staged two-wall gap). */
    public static final String WALL_KICKS_TAKE = "avatarbending:wind_run_wall_kicks";
    /** The Avatar State flight scene (not an ability id: scene {@code avatar_state_fly}): a loop round the arena, then a dive. */
    public static final String AVATAR_FLY_TAKE = "avatarbending:avatar_state_fly";
    /** Flight scene: ticks of climbing, of the turning loop (degrees per tick) and the tick at which the dive begins. */
    static final int FLY_RISE_TICKS = 14;
    static final float FLY_TURN = 4.4f;
    static final int FLY_DIVE_TICK = 96;
    /** Ticks after the release at which the take jumps (the run has been going a moment) and stops pressing forward. */
    public static final int LEAP_JUMP_TICK = 8;
    public static final int LEAP_STOP_TICK = 32;

    /** The air scooter takes end the ride with a fresh sneak this many ticks after the release (the dismount burst). */
    public static final int DISMOUNT_TICK = 96;

    /** A scripted take: inputs by ticks since the release, and how long to keep recording at least. */
    private interface Script {
        Input at(long since, boolean full);

        default int minFollow(boolean full) { return 0; }
    }

    /**
     * Running on a circle to the RIGHT (radius ~4 blocks at wind-run speed): the camera's side,
     * where no dummy stands between the locked follow camera and the caster.
     */
    private static final float CIRCLE = 8f;

    /** Dust-stepping take: ticks of walking after the climb, and the degrees turned per tick (a wide circle). */
    static final int DUST_STEP_WALK_TICKS = 64;
    static final float DUST_STEP_TURN = 3f;

    private static Input move(boolean sprint, float yaw) { return new Input(true, sprint, yaw, Float.NaN, false, false); }

    /** Earth tunneling: the caster looks up this many ticks after the release to surface among the dummies. */
    static final int TUNNEL_SURFACE_TICK = 26;
    static final float TUNNEL_SURFACE_PITCH = -55f;

    private static final Map<String, Script> SCRIPTS = Map.ofEntries(
            // Fire stream held to the end: the torrent flows for about 2.8 s after the strike, so keep recording past it.
            Map.entry("avatarbending:fire_stream", new Script() {
                @Override public Input at(long t, boolean full) { return Input.NONE; }
                @Override public int minFollow(boolean full) { return full ? 80 : 0; }
            }),
            // Thick mud: the staged walker needs time to crawl the whole patch (a few blocks a second slower on mud).
            Map.entry("avatarbending:mire_thick_mud", new Script() {
                @Override public Input at(long t, boolean full) { return Input.NONE; }
                @Override public int minFollow(boolean full) { return 120; }
            }),
            // Mud surge (mudbending at full Jing): the wall runs 54 ticks after the push, then slumps; the mesa holds 70.
            Map.entry("avatarbending:mire_mudbending", new Script() {
                @Override public Input at(long t, boolean full) { return Input.NONE; }
                @Override public int minFollow(boolean full) { return 120; }
            }),
            // Earth debris pass: keep recording until the landing puffs have faded (a puff lives up to 55 ticks).
            Map.entry("avatarbending:earthquake_stomp_earth_bomb", new Script() {
                @Override public Input at(long t, boolean full) { return Input.NONE; }
                @Override public int minFollow(boolean full) { return 110; }
            }),
            Map.entry("avatarbending:earth_fists", new Script() {
                @Override public Input at(long t, boolean full) { return Input.NONE; }
                @Override public int minFollow(boolean full) { return 100; }
            }),
            Map.entry("avatarbending:earthquake_stomp", new Script() {
                @Override public Input at(long t, boolean full) { return Input.NONE; }
                @Override public int minFollow(boolean full) { return 100; }
            }),
            Map.entry("avatarbending:earth_armor_earth_tunneling", new Script() {
                @Override public Input at(long t, boolean full) {
                    return t >= TUNNEL_SURFACE_TICK ? Input.pitch(TUNNEL_SURFACE_PITCH) : Input.NONE;
                }
                @Override public int minFollow(boolean full) { return 96; }
            }),
            Map.entry(FLIGHT_TAKE, new Script() {
                // Double-tap jump to take off (vanilla flight), rise, circle, come down with sneak.
                @Override public Input at(long t, boolean full) {
                    boolean jump = t == 2 || t == 3 || (t >= 6 && t <= 22);
                    if (t >= 1 && t <= 22) return new Input(false, false, 0f, Float.NaN, false, false, jump, false);
                    if (t >= 23 && t <= 70) return new Input(true, false, 7f, Float.NaN, false, false, false, false);
                    if (t >= 71 && t <= 100) return new Input(false, false, 0f, Float.NaN, false, false, false, true);
                    return Input.NONE;
                }
                @Override public int minFollow(boolean full) { return 120; }
            }),
            Map.entry("avatarbending:wind_run", new Script() {
                @Override public Input at(long t, boolean full) {
                    if (!full) return t >= 2 && t <= 58 ? move(true, CIRCLE) : Input.NONE;
                    if (t >= 2 && t <= 24) return move(true, CIRCLE);
                    if (t >= 25 && t <= 40) return new Input(true, true, 0f, Float.NaN, true, t >= 28 && t <= 29);
                    return Input.NONE;
                }
                @Override public int minFollow(boolean full) { return full ? 70 : 66; }
            }),
            Map.entry(LEAP_TAKE, new Script() {
                @Override public Input at(long t, boolean full) {
                    if (t >= 2 && t < LEAP_STOP_TICK) {
                        return new Input(true, true, 0f, Float.NaN, false, false, t == LEAP_JUMP_TICK || t == LEAP_JUMP_TICK + 1, false);
                    }
                    return Input.NONE;
                }
                @Override public int minFollow(boolean full) { return 80; }
            }),
            Map.entry("avatarbending:wind_run_wall", new Script() {
                @Override public Input at(long t, boolean full) { return t >= 1 && t <= 45 ? move(false, 0f) : Input.NONE; }
                @Override public int minFollow(boolean full) { return 60; }
            }),
            Map.entry(WALL_KICKS_TAKE, new Script() {
                @Override public Input at(long t, boolean full) { return t >= 1 && t <= 100 ? move(false, 0f) : Input.NONE; }
                @Override public int minFollow(boolean full) { return 120; }
            }),
            Map.entry(AVATAR_FLY_TAKE, new Script() {
                // Flight is already on (NpcScenes): rise a little, fly a wide turning loop, then straight on, low, into the back wall.
                @Override public Input at(long t, boolean full) {
                    if (t >= 1 && t < FLY_RISE_TICKS) return new Input(t >= 6, false, 0f, Float.NaN, false, false, true, false);
                    if (t >= FLY_RISE_TICKS && t < FLY_DIVE_TICK) return move(false, FLY_TURN);
                    if (t >= FLY_DIVE_TICK && t < FLY_DIVE_TICK + 50) return new Input(true, false, 0f, Float.NaN, false, false, false, t < FLY_DIVE_TICK + 12);
                    return Input.NONE;
                }
                @Override public int minFollow(boolean full) { return FLY_DIVE_TICK + 40; }
            }),
            Map.entry("avatarbending:wind_run_water", new Script() {
                @Override public Input at(long t, boolean full) {
                    if (t == 1) return new Input(true, true, 0f, WATER_RUN_YAW, false, false);
                    // 8 blocks of floor to the pool's edge, then its 15 blocks: about 80 ticks of sprint, so the run is seen
                    // crossing the whole pool (a fixed camera, AirTakeCameras), not stopping a few blocks into it.
                    return t >= 2 && t <= 82 ? move(true, 0f) : Input.NONE;
                }
                @Override public int minFollow(boolean full) { return 96; }
            }),
            Map.entry("avatarbending:air_scooter", new Script() {
                // The held scooter levitates in place (spec): it must stand still to show it (and to sit, after a second).
                // Every take ends the ride with a fresh sneak, so the dismount burst is in frame.
                @Override public Input at(long t, boolean full) {
                    if (t >= DISMOUNT_TICK && t < DISMOUNT_TICK + 3) return new Input(false, false, 0f, Float.NaN, false, false, false, true);
                    return !full && t >= 3 && t <= 90 ? move(false, 9f) : Input.NONE;
                }
                @Override public int minFollow(boolean full) { return DISMOUNT_TICK + 25; }
            }),
            Map.entry("avatarbending:air_scooter_passenger", new Script() {
                // Straight along the lane (the dummies are cleared off it, ShowcaseMobilityStage): the passenger sits behind
                // the caster and a pure side camera sees both figures apart for the whole ride; then the dismount.
                @Override public Input at(long t, boolean full) {
                    if (t >= 60 && t < 63) return new Input(false, false, 0f, Float.NaN, false, false, false, true);
                    return t >= 3 && t <= 16 ? move(false, 0f) : Input.NONE;
                }
                @Override public int minFollow(boolean full) { return 90; }
            }),
            Map.entry("avatarbending:air_scooter_wheel", new Script() {
                @Override public Input at(long t, boolean full) {
                    if (t >= 60 && t < 63) return new Input(false, false, 0f, Float.NaN, false, false, false, true);
                    return t >= 3 && t <= 26 ? move(false, 0f) : Input.NONE;
                }
                @Override public int minFollow(boolean full) { return 90; }
            }),
            Map.entry("avatarbending:air_spout", new Script() {
                @Override public Input at(long t, boolean full) { return Input.NONE; }
                @Override public int minFollow(boolean full) { return 120; }
            }),
            Map.entry("avatarbending:air_spout_levitation", new Script() {
                // The board flies where the bender looks: turn on a circle.
                @Override public Input at(long t, boolean full) { return t >= 3 && t <= 90 ? new Input(false, false, 8f, Float.NaN, false, false) : Input.NONE; }
                @Override public int minFollow(boolean full) { return 100; }
            }),
            Map.entry("avatarbending:air_spout_cloud", new Script() {
                @Override public Input at(long t, boolean full) { return Input.NONE; }
                @Override public int minFollow(boolean full) { return 80; }
            }),
            Map.entry("avatarbending:ice_sled", new Script() {
                // water look: the sled carries the caster on its own; keep recording for the whole ride
                @Override public Input at(long t, boolean full) { return Input.NONE; }
                @Override public int minFollow(boolean full) { return 64; }
            }),
            Map.entry("avatarbending:ice_sled_mist_step", new Script() {
                // water look: dodge-step across the water channel ahead, hopping, so a pillar forms under each footfall
                @Override public Input at(long t, boolean full) {
                    return t >= 6 && t <= 66 ? new Input(true, true, 0f, Float.NaN, false, false, true, false) : Input.NONE;
                }
                @Override public int minFollow(boolean full) { return 80; }
            }),
            Map.entry("avatarbending:dust_cloud_dust_stepping", new Script() {
                // The cast climbs onto the air (40 ticks), then an unhurried walk on a gentle circle for about
                // 3 s: every stride raises a pillar under the foot and the one behind sinks.
                @Override public Input at(long t, boolean full) {
                    return t >= 46 && t <= 46 + DUST_STEP_WALK_TICKS ? move(false, DUST_STEP_TURN) : Input.NONE;
                }
                @Override public int minFollow(boolean full) { return 46 + DUST_STEP_WALK_TICKS + 30; }
            }),
            Map.entry("avatarbending:sand_spout_sail", new Script() {
                // Sand sailing: the carry runs on its own along the look; the caster eases the look round in a wide
                // curve to show the steering (the sail heading follows it), then coasts off the end of the sand.
                @Override public Input at(long t, boolean full) {
                    return t >= 30 && t <= 56 ? new Input(false, false, 1.1f, Float.NaN, false, false) : Input.NONE;
                }
                @Override public int minFollow(boolean full) { return 110; }
            }),
            Map.entry("avatarbending:spiritual_projection", new Script() {
                @Override public Input at(long t, boolean full) { return Input.NONE; }
                @Override public int minFollow(boolean full) { return 140; }
            }));

    private ShowcaseMotion() {}

    /** The scripted input of {@code abilityId}'s take ({@code tap}/{@code full}) at {@code since} ticks after the release. */
    public static Input at(String abilityId, String holdKind, long since) {
        Script s = SCRIPTS.get(abilityId);
        if (s == null || since < 0) return Input.NONE;
        return s.at(since, "full".equals(holdKind));
    }

    /** Ticks to keep recording after the release at least (0 = the director's default). */
    public static int minFollow(String abilityId, String holdKind) {
        Script s = SCRIPTS.get(abilityId);
        return s == null ? 0 : s.minFollow("full".equals(holdKind));
    }

    /** True when the take has a script. */
    public static boolean scripted(String abilityId) { return SCRIPTS.containsKey(abilityId); }
}
