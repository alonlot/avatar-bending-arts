package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.avatar.AvatarState;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.npc.NpcRank;
import com.avatarbending.npc.NpcRole;
import com.avatarbending.registry.NpcEntities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * NPC/Avatar lane scenes for the recorder ({@code /bending showcase scene:<name>}): the arena and
 * dummies are staged as for any take, then the scene adds its actors.
 * <ul>
 *   <li>{@code npc_fight}: a Fire Nation named master stands on the caster's mark and fights the
 *       dummies through the real cast path; the recording player is moved aside and invisible.</li>
 *   <li>{@code avatar_state}: the caster is a fire master Avatar with air opened; the Avatar State
 *       awakens just after capture starts, and the take's bend key casts Fire Fists inside it.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class NpcScenes {
    public static final String PREFIX = "scene:";
    public static final Set<String> NAMES = Set.of("npc_fight", "npc_fight_earth", "npc_fight_water", "npc_fight_air", "avatar_state", "avatar_state_air", "avatar_state_all", "avatar_state_fly", "avatar_bigmove_water", "avatar_bigmove_earth", "avatar_bigmove_air", "npc_teach", "energybend", "npc_clips", "npc_dai_li", "npc_heal", NpcCivilianScene.NAME, AvatarAwakenScene.NAME);
    /** Ticks a scene records after the take's release (the recorder's default follow is for one cast). */
    public static final int SCENE_TICKS = 180;

    private record Pending(ServerPlayer player, long dueTick, boolean fly) {
        Pending(ServerPlayer player, long dueTick) { this(player, dueTick, false); }
    }
    /** Avatars of the flight scene waiting for the state's flight grant, to be set flying (a recorder shortcut for the double jump). */
    private static final List<ServerPlayer> FLY_START = new ArrayList<>();

    private static final List<Pending> AVATAR_STATE = new ArrayList<>();
    /** Distance of the big-move scenes' target ahead of the Avatar (blocks), and the ticks after the scene starts at which the move is cast (the Avatar State opens at 40). */
    public static final double BIGMOVE_GAP = 8.0;
    private static final double BIGMOVE_BACK = 4.0;
    private static final int BIGMOVE_CAST_TICK = 55;
    private record BigMove(ServerPlayer player, NpcBenderEntity target, Element element, long dueTick) {}
    private static final List<BigMove> BIGMOVES = new ArrayList<>();
    private record Lesson(ServerPlayer player, NpcBenderEntity master, long dueTick) {}
    private static final List<Lesson> LESSONS = new ArrayList<>();

    private record EnergyPending(ServerPlayer player, NpcBenderEntity target, long dueTick) {}
    private static final List<EnergyPending> ENERGY = new ArrayList<>();

    /** Follow camera of the flight scene (translation only, side 3/4 view about 9 blocks out, level with the Avatar) (right, up, forward, look right/up/forward, vfov). */
    public static final double[] FLY_CAMERA = {7.0, 1.9, -5.5, 0.0, 1.3, 0.0, 56.0};

    /** Side-on camera of the big-move scenes: right 10.5, up 2.6, forward 2.4 (the middle of caster, target and carry), vfov 54. */
    public static final double[] BIGMOVE_EARTH_CAMERA = {6.0, 2.3, -7.0, 0.0, 1.0, 1.5, 52.0};
    public static final double[] BIGMOVE_CAMERA = {10.5, 2.6, 2.4, 0.0, 1.0, 2.8, 54.0};

    private NpcScenes() {}

    /** True when the take is an NPC fight scene: the camera follows the NPC instead of the recording player. */
    public static boolean followsNpc(ShowcaseRoster.Take take) {
        return take.profile().startsWith(PREFIX + "npc_fight");
    }

    /** The scene's own close-up framing in the staged frame (right, up, forward, look r/u/f, vfov), or null for the default. */
    public static double[] camera(ShowcaseRoster.Take take) {
        // Others: about 6 blocks, 3/4 view from behind the NPC's right shoulder; the NPC and the target ahead both in frame.
        if (followsNpc(take)) return new double[]{4.5, 2.2, -3.0, 0.3, 1.2, 3.5, 58.0};
        // Teaching: about 4 blocks from the master, 3/4 front (on the student's right), master and student both in frame.
        if (take.profile().equals(PREFIX + "npc_teach")) return new double[]{3.3, 1.9, -1.7, 0.0, 1.25, 1.5, 58.0};
        if (take.profile().equals(PREFIX + "npc_clips")) return NpcClipScenes.camera();
        // The flight loop: a camera that stays put, high and well back, so the whole loop round the arena is in frame.
        if (take.profile().equals(PREFIX + "avatar_state_fly")) return FLY_CAMERA;
        if (take.profile().equals(PREFIX + NpcCivilianScene.NAME)) return NpcCivilianScene.camera();
        if (take.profile().equals(PREFIX + AvatarAwakenScene.NAME)) return AvatarAwakenScene.camera();
        // Big moves: the Avatar and the target 8 blocks ahead (13.5 after a carry) side on, from a little behind the caster.
        // The stone pin holds both arms out to the sides, which a side-on camera sees end on: its camera stands back and to the right of the Avatar.
        if (take.profile().equals(PREFIX + "avatar_bigmove_earth")) return BIGMOVE_EARTH_CAMERA;
        if (take.profile().startsWith(PREFIX + "avatar_bigmove_")) return BIGMOVE_CAMERA;
        if (NpcRoleScenes.NAMES.contains(take.profile().substring(Math.min(PREFIX.length(), take.profile().length()))))
            return NpcRoleScenes.camera(take.profile().substring(PREFIX.length()));
        // SHOWCASE_CAMERA set: honour it (a wide shot) instead of the close framing; unset keeps the close framing
        if (take.profile().equals(PREFIX + "energybend") && System.getProperty("avatarbending.showcase.camera", "").isBlank())
            return new double[]{2.7, 1.45, 0.1, 0.0, 1.4, 0.45, 50.0};
        return null;
    }

    /**
     * The fighter-framing cameras of two scenes: {gap, eye height, aim height, vfov, mode, aim fraction}, or null.
     * Mode 0 = orbit, 1 = profile, 2 = side of the line. Air: side of the line, 5.5 blocks out from the monk-target
     * midpoint and square to it, so the blast crosses the frame over a dark floor. Water: a pure profile view, 90 degrees to the NPC-target line, on the NPC's
     * right, 4.8 blocks out from the midpoint (about 5 from the NPC), so the Tai Chi arm circle reads in profile
     * and the water strike crosses the frame. See ShowcaseCamera#frameFighters.
     */
    public static double[] fighterCamera(ShowcaseRoster.Take take) {
        if (take.profile().equals(PREFIX + "npc_fight_air")) return new double[]{5.5, 3.4, 0.9, 60.0, 2, 0.5};
        if (take.profile().equals(PREFIX + "npc_fight_water")) return new double[]{3.1, 1.5, 1.0, 62.0, 1, 0.35};
        return null;
    }

    /** No Avatar State (or its aura, glow or exhaustion effects) leaks into a scene from an earlier take. */
    private static void resetAvatarState(ServerPlayer player) {
        BenderData.of(player).ifPresent(d -> AvatarState.clearForShowcase(player, d.state()));
    }

    static void apply(ServerPlayer player, ShowcaseRoster.Take take, ShowcaseStage.Placement at) {
        String scene = take.profile().substring(PREFIX.length());
        var level = player.serverLevel();
        if (!scene.equals("energybend")) resetAvatarState(player);
        switch (scene) {
            case "npc_fight", "npc_fight_earth", "npc_fight_water", "npc_fight_air" -> {
                NpcBenderEntity npc = (scene.equals("npc_fight") ? NpcEntities.FIRE_NATION_BENDER
                        : scene.equals("npc_fight_water") ? NpcEntities.WATER_TRIBE_BENDER
                        : scene.equals("npc_fight_air") ? NpcEntities.AIR_NOMAD_BENDER
                        : NpcEntities.EARTH_KINGDOM_BENDER).get().create(level);
                if (npc == null) return;
                npc.moveTo(at.x(), at.y(), at.z(), at.yaw(), 0f);
                npc.setYHeadRot(at.yaw());
                npc.setYBodyRot(at.yaw());
                npc.configure(NpcRank.NAMED_MASTER, scene.equals("npc_fight_air") ? NpcRole.MONK : NpcRole.WARRIOR);
                npc.setPersistenceRequired();
                level.addFreshEntity(npc);
                clearProps(level, at, scene.equals("npc_fight_air"));
                if (scene.equals("npc_fight_water")) placePool(level, at);
                Mob target = level.getEntitiesOfClass(Mob.class, new AABB(at.x(), at.y(), at.z(), at.x(), at.y(), at.z()).inflate(30),
                        m -> !(m instanceof NpcBenderEntity)).stream().min((a, b) -> Double.compare(a.distanceTo(npc), b.distanceTo(npc))).orElse(null);
                if (target != null) {
                    npc.setTarget(target);
                    // The dummy stays on its mark when hit, so the fight stays in the frame the camera was placed for.
                    var kb = target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
                    if (kb != null) kb.setBaseValue(1.0);
                    if (scene.equals("npc_fight_air")) {
                        // One target only, pinned on its mark: the other dummies would wander through the frame.
                        final Mob keep = target;
                        level.getEntitiesOfClass(Mob.class, new AABB(at.x(), at.y(), at.z(), at.x(), at.y(), at.z()).inflate(30),
                                m -> !(m instanceof NpcBenderEntity) && m != keep).forEach(Mob::discard);
                        target.setNoAi(true);
                    }
                }
                if (scene.equals("npc_fight_air") && target != null) {
                    // The monk starts on its ~3-block circle round the target, on the side away from the camera.
                    double yawRad = Math.toRadians(at.yaw());
                    double sx = Math.cos(yawRad), sz = Math.sin(yawRad);
                    npc.moveTo(target.getX() - sx * 3.0, at.y(), target.getZ() - sz * 3.0, at.yaw(), 0f);
                    darkenFloor(level, at, (npc.getX() + target.getX()) / 2, (npc.getZ() + target.getZ()) / 2);
                }
                // The recording player steps aside, invisible, and cannot cast.
                player.teleportTo(level, at.x() - 3, at.y(), at.z() - 3, at.yaw(), at.pitch());
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20 * 60, 0, false, false));
                BenderData.of(player).ifPresent(d -> d.state().restoreLearned(Set.of()));
                BenderCapability.sync(player);
            }
            case "npc_clips" -> NpcClipScenes.apply(player, at);
            case NpcCivilianScene.NAME -> NpcCivilianScene.apply(player, at);
            case "avatar_state" -> {
                ShowcaseStage.dressTrailerMonk(player);
                BenderData.of(player).ifPresent(d -> {
                    var s = d.state();
                    s.forceElement(Element.FIRE);
                    s.setTier(MasteryTier.MASTER);
                    s.restoreLearned(Set.of("avatarbending:fire_fists"));
                    s.equip("avatarbending:fire_fists");
                    s.avatar().setAvatar(true);
                    s.avatar().openElement(Element.AIR);
                    s.avatar().setStateTicks(0);
                    s.avatar().setStateReadyAt(0);
                });
                BenderCapability.sync(player);
                // The face is filmed with a front camera instead of turning the player (the client keeps
                // its own view rotation): SHOWCASE_CAMERA="1.4,1.9,4.2,0,1.55,0,46" (see progress.md).
                // Settle (20 client ticks) then pre-roll: awaken a few ticks into capture.
                AVATAR_STATE.add(new Pending(player, level.getGameTime() + 40)); // inside the capture, after the bend press
            }
            case "avatar_state_air", "avatar_state_all", "avatar_state_fly" -> {
                // An air master Avatar with the arrow tattoos and the shaved head, for the Avatar State glow close-up.
                ShowcaseStage.dressTrailerMonk(player);
                com.avatarbending.command.air.AirCommand.setTattooed(player, true);
                com.avatarbending.command.air.AirCommand.setHeadStyle(player, "shaved");
                BenderData.of(player).ifPresent(d -> {
                    var s = d.state();
                    s.forceElement(Element.AIR);
                    s.setTier(MasteryTier.MASTER);
                    s.restoreLearned(Set.of("avatarbending:air_blast"));
                    s.equip("avatarbending:air_blast");
                    s.avatar().setAvatar(true);
                    s.avatar().openElement(Element.WATER); // the Avatar State needs a second element (spec 3.2)
                    if (scene.equals("avatar_state_all")) {
                        s.avatar().openElement(Element.EARTH);
                        s.avatar().openElement(Element.FIRE);
                    }
                    s.avatar().setStateTicks(0);
                    s.avatar().setStateReadyAt(0);
                });
                BenderCapability.sync(player);
                // The state grants flight only to a survival Avatar (a creative player already flies and is never touched).
                if (scene.equals("avatar_state_fly")) player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                AVATAR_STATE.add(new Pending(player, level.getGameTime() + 40, scene.equals("avatar_state_fly")));
            }
            case "energybend" -> {
                // The Avatar (all four mastered, blessed) energybends a subdued Fire Nation soldier at arm's reach.
                BenderData.of(player).ifPresent(d -> {
                    var s = d.state();
                    s.forceElement(Element.WATER);
                    s.setTier(MasteryTier.MASTER);
                    s.restoreLearned(Set.of());
                    s.avatar().setAvatar(true);
                    s.avatar().setLionTurtleBlessed(true);
                    s.avatar().setEnergyReadyAt(0);
                    s.avatar().setStateTicks(0);
                    for (Element e : new Element[]{Element.AIR, Element.EARTH, Element.FIRE}) {
                        s.avatar().openElement(e);
                        s.avatar().setExtraTier(e, MasteryTier.MASTER);
                    }
                });
                BenderCapability.sync(player);
                level.getEntitiesOfClass(Mob.class, new AABB(at.x(), at.y(), at.z(), at.x(), at.y(), at.z()).inflate(30),
                        m -> !(m instanceof NpcBenderEntity)).forEach(Mob::discard);
                NpcBenderEntity target = NpcEntities.FIRE_NATION_BENDER.get().create(level);
                if (target == null) return;
                double yawRad = Math.toRadians(at.yaw());
                target.moveTo(at.x() - Math.sin(yawRad) * 0.9, at.y(), at.z() + Math.cos(yawRad) * 0.9, at.yaw() + 180f, 0f);
                target.setYHeadRot(at.yaw() + 180f);
                target.setYBodyRot(at.yaw() + 180f);
                target.configure(NpcRank.SOLDIER, NpcRole.WARRIOR);
                target.setPersistenceRequired();
                clearProps(level, at, false);
                target.goalSelector.removeAllGoals(g -> true);
                target.targetSelector.removeAllGoals(g -> true);
                target.setHealth(target.getMaxHealth() * 0.2f);
                level.addFreshEntity(target);
                ENERGY.add(new EnergyPending(player, target, level.getGameTime() + 25));
            }
            case "avatar_bigmove_water", "avatar_bigmove_earth", "avatar_bigmove_air" -> {
                Element bar = scene.endsWith("water") ? Element.WATER : scene.endsWith("earth") ? Element.EARTH : Element.AIR;
                ShowcaseStage.dressTrailerMonk(player);
                com.avatarbending.command.air.AirCommand.setTattooed(player, true);
                com.avatarbending.command.air.AirCommand.setHeadStyle(player, "shaved");
                BenderData.of(player).ifPresent(d -> {
                    var s = d.state();
                    s.forceElement(Element.AIR);
                    s.setTier(MasteryTier.MASTER);
                    s.restoreLearned(Set.of()); // the take's bend press casts nothing: only the big move is on screen
                    s.avatar().setAvatar(true);
                    s.avatar().openElement(Element.WATER);
                    s.avatar().openElement(Element.EARTH);
                    s.avatar().setStateTicks(0);
                    s.avatar().setStateReadyAt(0);
                    s.loadout().setBarElement(bar);
                });
                BenderCapability.sync(player);
                clearProps(level, at, false);
                level.getEntitiesOfClass(Mob.class, new AABB(at.x(), at.y(), at.z(), at.x(), at.y(), at.z()).inflate(30),
                        m -> !(m instanceof NpcBenderEntity)).forEach(Mob::discard);
                // The Avatar steps back so the target (8 blocks ahead of him) and the 5.5 blocks of a carry stay inside the arena.
                double yawRad = Math.toRadians(at.yaw());
                double px = at.x() + Math.sin(yawRad) * BIGMOVE_BACK, pz = at.z() - Math.cos(yawRad) * BIGMOVE_BACK;
                player.teleportTo(level, px, at.y(), pz, at.yaw(), at.pitch());
                double tx = px - Math.sin(yawRad) * BIGMOVE_GAP, tz = pz + Math.cos(yawRad) * BIGMOVE_GAP;
                NpcBenderEntity target = NpcEntities.FIRE_NATION_BENDER.get().create(level);
                if (target == null) return;
                target.moveTo(tx, at.y(), tz, at.yaw() + 180f, 0f);
                target.setYHeadRot(at.yaw() + 180f);
                target.setYBodyRot(at.yaw() + 180f);
                target.configure(NpcRank.SOLDIER, NpcRole.WARRIOR);
                target.setPersistenceRequired();
                target.goalSelector.removeAllGoals(g -> true);
                target.targetSelector.removeAllGoals(g -> true);
                level.addFreshEntity(target);
                darkenFloor(level, at, (px + tx) / 2, (pz + tz) / 2);
                AVATAR_STATE.add(new Pending(player, level.getGameTime() + 40));
                BIGMOVES.add(new BigMove(player, target, bar, level.getGameTime() + BIGMOVE_CAST_TICK));
            }
            case AvatarAwakenScene.NAME -> AvatarAwakenScene.apply(player, at);
            case "npc_dai_li", "npc_heal" -> NpcRoleScenes.apply(player, scene, at);
            case "npc_teach" -> {
                // A Fire Nation master faces a novice student and teaches a lesson for emeralds:
                // the real teaching flow, with its demonstration cast through the cast path.
                BenderData.of(player).ifPresent(d -> {
                    var s = d.state();
                    s.forceElement(Element.FIRE);
                    s.setTier(MasteryTier.NOVICE);
                    s.restoreLearned(Set.of());
                    s.avatar().setAvatar(false); // a previous take may have left the Avatar State on
                    com.avatarbending.avatar.AvatarState.broadcast(player, s);
                });
                player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                player.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD, 4));
                BenderCapability.sync(player);
                NpcBenderEntity master = NpcEntities.FIRE_NATION_BENDER.get().create(level);
                if (master == null) return;
                master.moveTo(at.x(), at.y(), at.z() + 3.0, at.yaw() + 180f, 0f);
                master.setYHeadRot(at.yaw() + 180f);
                master.setYBodyRot(at.yaw() + 180f);
                master.configure(NpcRank.MASTER, NpcRole.WARRIOR);
                master.setPersistenceRequired();
                clearProps(level, at, false);
                master.goalSelector.removeAllGoals(g -> true);
                level.addFreshEntity(master);
                // The dummies would draw the master's attention: clear them for this scene.
                level.getEntitiesOfClass(Mob.class, new AABB(at.x(), at.y(), at.z(), at.x(), at.y(), at.z()).inflate(30),
                        m -> !(m instanceof NpcBenderEntity)).forEach(Mob::discard);
                // After the take's bend-key press (~32 ticks after staging), so the student cannot cast the new lesson at the master.
                LESSONS.add(new Lesson(player, master, level.getGameTime() + 50));
            }
            default -> AvatarBending.LOGGER.warn("unknown showcase scene {}", scene);
        }
    }

    /** A 2x2 pool of water sources sunk into the floor, one block to the side of the NPC's mark. */
    /** The landmark pillars (and for the air ring the back wall) stand where an NPC fight's camera and ring pass: remove them. */
    static void clearProps(net.minecraft.server.level.ServerLevel level, ShowcaseStage.Placement at, boolean wall) {
        int x0 = ShowcaseStage.CASTER_X, z0 = ShowcaseStage.CASTER_Z;
        int[][] columns = {{x0 + 5, z0 + 3}, {x0 + 9, z0 + 6}, {x0 - 9, z0 + 14}};
        int y = (int) Math.floor(at.y());
        for (int[] c : columns) clearColumn(level, c[0], c[1], y);
        if (wall) for (int x = -5; x <= 5; x++) clearColumn(level, x0 + x, z0 + 15, y);
    }

    private static void clearColumn(net.minecraft.server.level.ServerLevel level, int x, int z, int y) {
        for (int dy = 0; dy < 8; dy++) {
            var pos = new net.minecraft.core.BlockPos(x, y + dy, z);
            if (!level.getBlockState(pos).isAir()) level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        }
    }

    private static void placePool(net.minecraft.server.level.ServerLevel level, ShowcaseStage.Placement at) {
        double yaw = Math.toRadians(at.yaw());
        double sideX = Math.cos(yaw);
        double sideZ = Math.sin(yaw);
        double fwdX = -Math.sin(yaw);
        double fwdZ = Math.cos(yaw);
        for (int along = 0; along < 2; along++) {
            for (int forward = 0; forward < 2; forward++) {
                var pos = net.minecraft.core.BlockPos.containing(at.x() + sideX * (2 + along) + fwdX * forward,
                        at.y() - 1, at.z() + sideZ * (2 + along) + fwdZ * forward);
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(), 3);
            }
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        LESSONS.removeIf(l -> {
            if (l.player().level().getGameTime() < l.dueTick()) return false;
            boolean taught = com.avatarbending.npc.NpcTeaching.handle(l.master(), l.player());
            AvatarBending.LOGGER.info("[showcase] scene npc_teach: lesson given -> {}, learned {}", taught,
                    BenderData.of(l.player()).map(d -> d.state().getLearned()).orElse(Set.of()));
            return true;
        });
        ENERGY.removeIf(p -> {
            if (p.player().level().getGameTime() < p.dueTick()) return false;
            AvatarBending.LOGGER.info("[showcase] scene energybend: channel -> {}",
                    com.avatarbending.avatar.Energybending.start(p.player(), p.target(), true));
            return true;
        });
        FLY_START.removeIf(p -> {
            if (!AvatarState.flightGranted(p)) return !p.isAlive();
            p.getAbilities().flying = true; // the state's flight is on: take off, as the double jump would
            p.onUpdateAbilities();
            p.teleportTo(p.getX(), p.getY() + 1.2, p.getZ());
            return true;
        });
        BIGMOVES.removeIf(p -> {
            if (p.player().level().getGameTime() < p.dueTick()) return false;
            AvatarBending.LOGGER.info("[showcase] scene avatar_bigmove: {} -> {}", p.element(),
                    com.avatarbending.avatar.AvatarBigMoveControl.start(p.player(), p.target(), p.element()));
            return true;
        });
        if (AVATAR_STATE.isEmpty()) return;
        AVATAR_STATE.removeIf(p -> {
            if (p.player().level().getGameTime() < p.dueTick()) return false;
            AvatarBending.LOGGER.info("[showcase] scene avatar_state: entering the Avatar State -> {}",
                    AvatarState.tryEnter(p.player(), false));
            if (p.fly()) FLY_START.add(p.player());
            return true;
        });
    }

    /** The floor blocks the air fight's dark backdrop replaced, by position, so the next take gets the plain floor back. */
    private static final java.util.Map<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState> SAVED_FLOOR = new java.util.LinkedHashMap<>();
    private static final int DARK_RADIUS = 11;

    /** Replaces the floor's top block in a disc round (cx, cz) with polished deepslate, remembering what was there. */
    private static void darkenFloor(net.minecraft.server.level.ServerLevel level, ShowcaseStage.Placement at, double cx, double cz) {
        cleanup(level);
        int y = (int) Math.floor(at.y()) - 1;
        var dark = net.minecraft.world.level.block.Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        for (int dx = -DARK_RADIUS; dx <= DARK_RADIUS; dx++) {
            for (int dz = -DARK_RADIUS; dz <= DARK_RADIUS; dz++) {
                if (dx * dx + dz * dz > DARK_RADIUS * DARK_RADIUS) continue;
                var pos = new net.minecraft.core.BlockPos((int) Math.floor(cx) + dx, y, (int) Math.floor(cz) + dz);
                var old = level.getBlockState(pos);
                if (old.isAir() || old.is(dark.getBlock())) continue;
                SAVED_FLOOR.put(pos, old);
                level.setBlock(pos, dark, 3);
            }
        }
    }

    /** Puts back the floor blocks the air fight darkened. Idempotent; called before each take is staged and when the run finishes. */
    public static void cleanup(net.minecraft.server.level.ServerLevel level) {
        if (SAVED_FLOOR.isEmpty()) return;
        SAVED_FLOOR.forEach((pos, state) -> level.setBlock(pos, state, 3));
        SAVED_FLOOR.clear();
    }
}
