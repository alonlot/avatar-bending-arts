package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.avatar.AvatarState;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.combat.HitReaction;
import com.avatarbending.core.combat.dodge.DodgeKind;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.npc.NpcAnimations;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.npc.NpcCaster;
import com.avatarbending.npc.NpcRank;
import com.avatarbending.npc.NpcRole;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.server.AbilityCaster;
import com.avatarbending.server.combat.CombatTrace;
import com.avatarbending.server.combat.Dodges;
import com.avatarbending.server.combat.HitReactions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The fight-feel duels ({@code scene:duel_agni_kai}, {@code duel_fire_water}, {@code duel_earth_air},
 * {@code duel_avatar_fire}): two fighters about 12 blocks apart on a clean courtyard, a wide side camera, daylight,
 * and a script of 25 to 28 seconds on the capture clock. Every fighter is an NPC bender running the real ability
 * engine ({@link NpcCaster}); in the Avatar duel the Avatar is the (visible) recording player, who casts through
 * {@link AbilityCaster} like a player's key press does.
 *
 * <p>Each duel scripts: attacks with the nation's windup clip 10-12 ticks before the cast, a clash (both casts on the
 * same tick, aimed at each other), a block (a shield or wall cast ahead of a shot), a dodge (armed, then triggered
 * by the shot's approach), and a knockdown with its get-up (a heavy hit; the reaction is requested with
 * {@link HitReactions#markNext}, the damage and the reaction are logged either way). Every beat and every clash,
 * hit, reaction and dodge result is logged ({@code [duel]} and {@code [combat]} lines).
 *
 * <p>Coordinates are offsets from the arena origin (x east, y up, z south); the floor's top block is y 0, so
 * fighters stand at y 1. The camera stands south of the line between the fighters (z 18) and looks north.
 */
final class DuelScenes {
    private static final String NO_TEMPLATE = "";
    private static final int LENGTH = 595;
    private static final double GAP = 4.5;
    /** The Agni Kai stands closer so both fighters fit the close side camera (eye 6.8 blocks from the line). */
    private static final double AGNI_GAP = 3.5;
    /** Light attacks are cast at a low charge (a full charge of a fireball is a knockdown on its own). */
    private static final float LIGHT_CHARGE = 0.3f;

    private DuelScenes() {}

    static void register() {
        // caster/camera are in arena coordinates; the recording player is the camera body and stands behind the camera
        // in the three NPC duels (unseen), and is the Avatar (visible, at the left mark) in the fourth.
        double[] eye = {0, 2.3, 16.0}, look = {0, 1.55, 0};
        // Agni Kai: close side camera, 6.8 blocks from the line (frame about 7.2 high, 12.9 wide: a fighter is 1/4 of it);
        // the recorder body stays at z 14.5, behind the camera and off the knockdown paths along x at z 0.
        double[] agniEye = {0, 1.6, 6.8}, agniLook = {0, 1.1, 0};
        WaterScenes.addStory("duel_agni_kai", NO_TEMPLATE, new double[]{0, 1, 14.5}, 180f, agniEye, agniLook, 56, 100, LENGTH, 8, DuelScenes::agniKai);
        WaterScenes.addStory("duel_fire_water", NO_TEMPLATE, new double[]{0, 1, 14.5}, 180f, eye, look, 56, 100, LENGTH, 8, DuelScenes::fireWater);
        WaterScenes.addStory("duel_earth_air", NO_TEMPLATE, new double[]{0, 1, 14.5}, 180f, eye, look, 56, 100, LENGTH, 8, DuelScenes::earthAir);
        WaterScenes.addStory("duel_avatar_fire", NO_TEMPLATE, new double[]{-GAP, 1, 0}, 270f, eye, look, 56, 100, LENGTH, 8, DuelScenes::avatarFire);
    }

    // ------------------------------------------------------------------ fighters

    /** A fighter: an NPC bender or the recording player (the Avatar). */
    private static final class F {
        final String name;
        final NpcBenderEntity npc;
        final ServerPlayer player;
        final float yaw;
        final double markX;
        F foe;

        F(String name, NpcBenderEntity npc, ServerPlayer player, float yaw, double markX) {
            this.name = name;
            this.npc = npc;
            this.player = player;
            this.yaw = yaw;
            this.markX = markX;
        }

        LivingEntity body() { return npc != null ? npc : player; }

        Vec3 chest() { return body().position().add(0, 1.15, 0); }
    }

    private static final class Duel {
        final ServerLevel level;
        final BlockPos origin;
        final String scene;
        final Map<Integer, List<Runnable>> beats = new TreeMap<>();
        final List<F> fighters = new ArrayList<>();
        final List<Armed> armed = new ArrayList<>();
        final Map<F, Integer> tracks = new HashMap<>();
        final Map<Integer, Vec3> lastPos = new HashMap<>();
        int k;

        Duel(ServerLevel level, BlockPos origin, String scene) {
            this.level = level;
            this.origin = origin;
            this.scene = scene;
        }

        void at(int tick, Runnable r) { beats.computeIfAbsent(tick, t -> new ArrayList<>()).add(r); }

        void log(String what) { AvatarBending.LOGGER.info("[duel] {} k={} {}", scene, k, what); }
    }

    private record Armed(F who, DodgeKind kind, double radius) {}

    private static Vec3 w(Duel d, double x, double y, double z) {
        return new Vec3(d.origin.getX() + x, d.origin.getY() + y, d.origin.getZ() + z);
    }

    private static F npc(Duel d, ServerLevel level, EntityTypeSupplier type, String name, double x, float yaw, int skin,
                         NpcRole role, String... ids) {
        NpcBenderEntity n = StoryScenes.spawn(level, d.origin, type.get(), x, 0, yaw, NpcRank.NAMED_MASTER, role, skin, ids);
        n.setCustomName(net.minecraft.network.chat.Component.literal(name));
        n.setCustomNameVisible(false);
        F f = new F(name, n, null, yaw, x);
        d.fighters.add(f);
        return f;
    }

    private interface EntityTypeSupplier {
        net.minecraft.world.entity.EntityType<NpcBenderEntity> get();
    }

    // ------------------------------------------------------------------ beats

    /** Windup clip at {@code k - lead}, the cast at {@code k}. */
    private static void shoot(Duel d, int k, F who, String id, int lead, String tag) {
        d.at(k - lead, () -> { d.log(tag + ": " + who.name + " windup (" + id + ")"); windup(who, id); });
        d.at(k, () -> cast(d, who, id, who.foe.chest(), LIGHT_CHARGE, tag));
    }

    /** A heavy attack: the windup, the cast, and the foe's next bending hit is marked a knockdown. */
    private static void heavy(Duel d, int k, F who, String id, int lead, String tag) {
        d.at(k - lead, () -> { d.log(tag + ": " + who.name + " heavy windup (" + id + ")"); windup(who, id); });
        d.at(k, () -> {
            HitReactions.markNext(who.foe.body(), HitReaction.KNOCKDOWN);
            cast(d, who, id, who.foe.chest(), 1.0f, tag);
        });
    }

    /** A defence cast at a ground point ahead of the caster (wall) or in front of the body (shield). */
    private static void block(Duel d, int k, F who, String id, double ahead, int lead, String tag) {
        d.at(k - lead, () -> { d.log(tag + ": " + who.name + " guard windup (" + id + ")"); windup(who, id); });
        d.at(k, () -> {
            double dir = Math.signum(who.foe.body().getX() - who.body().getX());
            Vec3 p = who.body().position().add(dir * ahead, ahead > 0 ? 0.2 : 1.2, 0);
            cast(d, who, id, p, 1.0f, tag);
        });
    }

    /** Measured flight of a shot (from the logs): ticks from the cast to the first sight, blocks ahead of the mark, blocks per tick. */
    private record Flight(int delay, double ahead, double speed) {}

    private static final Map<String, Flight> FLIGHTS = Map.of(
            "fire_fists", new Flight(2, 0.6, 2.2),
            "fire_blade_disc", new Flight(7, 0.6, 1.5),
            "earth_fists", new Flight(9, 0.6, 2.0),
            "air_swipe", new Flight(8, 0.1, 1.6),
            "air_blast", new Flight(8, 0.1, 1.6),
            "air_blast_push", new Flight(8, 0.1, 1.6),
            "water_bullet", new Flight(11, 2.0, 1.6));

    /**
     * A clash: both shots are cast so that they meet at x = 0 on tick {@code meet} (spawn time plus the flight to the
     * middle), the windups {@code lead} ticks before each cast.
     */
    private static void clash(Duel d, int meet, F a, String idA, F b, String idB, int lead, String tag) {
        shoot(d, castFor(meet, a, idA), a, idA, lead, tag);
        shoot(d, castFor(meet, b, idB), b, idB, lead, tag);
    }

    private static int castFor(int meet, F who, String id) {
        Flight f = FLIGHTS.getOrDefault(id, new Flight(8, 0.5, 1.6));
        double dist = Math.abs(who.markX) - f.ahead();
        return (int) Math.round(meet - dist / f.speed() - f.delay());
    }

    /** The wall a guard cast raised comes down {@code after} ticks later, block by block breaking (so it does not shut the lane for good). */
    private static void crumble(Duel d, int k, F who, double ahead, int after) {
        d.at(k + after, () -> {
            double dir = Math.signum(who.foe.body().getX() - who.body().getX());
            double cx = who.markX + dir * ahead;
            int n = 0;
            for (int x = (int) Math.floor(cx - 2.5); x <= (int) Math.ceil(cx + 2.5); x++) {
                for (int z = -5; z <= 5; z++) {
                    for (int y = 1; y <= 7; y++) {
                        BlockPos pos = d.origin.offset(x, y, z);
                        if (!d.level.getBlockState(pos).isAir()) {
                            d.level.destroyBlock(pos, false);
                            n++;
                        }
                    }
                }
            }
            d.log("the wall crumbles (" + n + " blocks)");
        });
    }

    /** From tick {@code k} the fighter dodges when a shot closes in within {@code radius} blocks (once). */
    private static void dodge(Duel d, int k, F who, DodgeKind kind, double radius, String tag) {
        d.at(k, () -> { d.log(tag + ": " + who.name + " watches for a shot (" + kind + ")"); d.armed.add(new Armed(who, kind, radius)); });
    }

    private static void windup(F f, String abilityId) {
        if (f.npc != null) {
            NpcAnimations.send(f.npc, NpcAnimations.windupClip(f.npc.nation()));
        } else if (f.player != null) {
            AnimationSync.broadcastPhase(f.player, abilityId, AnimationPhase.WINDUP);
        }
    }

    private static void cast(Duel d, F who, String id, Vec3 target, float charge, String tag) {
        String full = "avatarbending:" + id;
        if (who.npc != null) {
            StoryScenes.aim(who.npc, target);
            var r = NpcCaster.cast(who.npc, full, charge);
            Abilities.ANIMATIONS.clipFor(full, AnimationPhase.RELEASE).ifPresent(c -> com.avatarbending.npc.NpcAnimations.send(who.npc, c));
            d.log(tag + ": " + who.name + " casts " + id + " -> fired " + r.fired() + " " + r.refusal());
        } else {
            ServerPlayer p = who.player;
            BenderState st = BenderData.of(p).map(BenderData::state).orElseThrow(IllegalStateException::new);
            Abilities.REGISTRY.get(full).ifPresent(a -> st.equip(a.family()));
            // look at the target (the client's own rotation would otherwise decide where the shot goes)
            Vec3 dd = target.subtract(p.getEyePosition());
            float yaw = (float) Math.toDegrees(Math.atan2(-dd.x, dd.z));
            float pitch = (float) -Math.toDegrees(Math.atan2(dd.y, Math.sqrt(dd.x * dd.x + dd.z * dd.z)));
            p.setYRot(yaw);
            p.setXRot(pitch);
            p.setYHeadRot(yaw);
            var r = AbilityCaster.cast(p, st, full, charge);
            d.log(tag + ": " + who.name + " (Avatar) casts " + id + " -> fired " + r.fired() + " " + r.refusal());
        }
    }

    // ------------------------------------------------------------------ the script runner

    private static void run(Duel d) {
        CombatTrace.enable();
        StoryScenes.script(LENGTH, k -> {
            d.k = k;
            List<Runnable> now = d.beats.get(k);
            if (now != null) now.forEach(Runnable::run);
            for (F f : d.fighters) {
                if (f.npc != null) {
                    if (f.npc.isAlive() && f.npc.getHealth() < f.npc.getMaxHealth()) f.npc.setHealth(f.npc.getMaxHealth());
                    // stand facing the foe unless the body is thrown or lying
                    boolean free = HitReactions.phase(f.npc) == com.avatarbending.core.combat.ReactionPhase.NONE && !Dodges.isDodging(f.npc);
                    if (free) {
                        StoryScenes.turn(f.npc, f.yaw);
                        // walk back to the mark (a skid, a dodge or a push moved the body)
                        double dx = d.origin.getX() + f.markX - f.npc.getX(), dz = d.origin.getZ() - f.npc.getZ();
                        double dist = Math.sqrt(dx * dx + dz * dz);
                        if (dist > 0.1 && f.npc.onGround()) {
                            double step = Math.min(0.3, dist) / dist;
                            f.npc.setPos(f.npc.getX() + dx * step, f.npc.getY(), f.npc.getZ() + dz * step);
                        }
                    }
                }
            }
            watch(d);
            trace(d);
        });
    }

    private static void trace(Duel d) {
        d.tracks.entrySet().removeIf(e -> {
            if (d.k > e.getValue()) return true;
            LivingEntity b = e.getKey().body();
            d.log("track " + e.getKey().name + " x=" + fmt(b.getX() - d.origin.getX()) + " z=" + fmt(b.getZ() - d.origin.getZ()));
            return false;
        });
    }

    /** Tracks constructs (logs the first sight and then every 2 ticks) and fires the armed dodges. */
    private static void watch(Duel d) {
        AABB box = new AABB(d.origin.getX() - 24, d.origin.getY() - 2, d.origin.getZ() - 14, d.origin.getX() + 24,
                d.origin.getY() + 12, d.origin.getZ() + 14);
        for (BendingConstruct c : d.level.getEntitiesOfClass(BendingConstruct.class, box)) {
            Vec3 prev = d.lastPos.put(c.getId(), c.position());
            if (prev == null) {
                d.log("construct " + c.abilityId() + " appears at x=" + fmt(c.getX() - d.origin.getX()) + " y=" + fmt(c.getY() - d.origin.getY())
                        + " z=" + fmt(c.getZ() - d.origin.getZ()));
            } else if (d.k % 2 == 0) {
                d.log("construct " + c.abilityId() + " x=" + fmt(c.getX() - d.origin.getX()) + " y=" + fmt(c.getY() - d.origin.getY())
                        + " z=" + fmt(c.getZ() - d.origin.getZ()));
            }
            if (prev == null) continue;
            Vec3 v = c.position().subtract(prev);
            if (v.lengthSqr() < 0.04) continue; // not a flying shot
            for (Armed a : new ArrayList<>(d.armed)) {
                Vec3 to = a.who().body().position().subtract(c.position());
                if (to.x * v.x <= 0) continue; // flying away
                if (Math.abs(to.z) > 1.6 || to.length() > a.radius()) continue;
                boolean ok = Dodges.perform(a.who().body(), a.kind());
                d.log("DODGE " + a.who().name + " " + a.kind() + " as " + c.abilityId() + " is " + fmt(to.length()) + " blocks away -> " + ok);
                d.tracks.put(a.who(), d.k + 14);
                d.armed.remove(a);
            }
        }
    }

    private static String fmt(double v) { return String.format("%.1f", v); }

    // ------------------------------------------------------------------ arenas

    private static void floor(Duel d, net.minecraft.world.level.block.state.BlockState main,
                              net.minecraft.world.level.block.state.BlockState rim, int halfX, int halfZ) {
        ServerLevel level = d.level;
        for (int x = -20; x < 20; x++) {
            for (int z = -20; z < 20; z++) {
                boolean inside = Math.abs(x) < halfX && Math.abs(z) < halfZ;
                boolean edge = inside && (Math.abs(x) == halfX - 1 || Math.abs(z) == halfZ - 1);
                level.setBlock(d.origin.offset(x, 0, z), (edge ? rim : inside ? main : Blocks.SMOOTH_SANDSTONE.defaultBlockState()),
                        Block.UPDATE_CLIENTS);
            }
        }
    }

    private static void pool(Duel d, int x0, int z0, int w, int l) {
        for (int x = x0; x < x0 + w; x++) {
            for (int z = z0; z < z0 + l; z++) d.level.setBlock(d.origin.offset(x, 0, z), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private static void stage(Duel d, ServerPlayer player, boolean unseen) {
        StoryScenes.sky(d.level, 6000);
        if (unseen) StoryScenes.unseenPlayer(player);
    }

    // ------------------------------------------------------------------ 1. Agni Kai

    private static void agniKai(ServerLevel level, ServerPlayer player, BlockPos origin) {
        Duel d = new Duel(level, origin, "duel_agni_kai");
        floor(d, Blocks.STONE_BRICKS.defaultBlockState(), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), 15, 7);
        stage(d, player, true);
        String[] fire = {"avatarbending:fire_fists", "avatarbending:fire_blade_disc", "avatarbending:flame_shield"};
        F a = npc(d, level, StoryScenes::fire, "Kaen", -AGNI_GAP, 270f, 0, NpcRole.WARRIOR, fire);
        F b = npc(d, level, StoryScenes::fire, "Rhe", AGNI_GAP, 90f, 1, NpcRole.WARRIOR, fire);
        a.foe = b;
        b.foe = a;
        // blocker = Kaen (flame shield), the other = Rhe
        clash(d, 24, a, "fire_fists", b, "fire_fists", 12, "CLASH 1");
        dodge(d, 80, a, DodgeKind.SIDESTEP_LEFT, 10.5, "DODGE");
        shoot(d, 95, b, "fire_fists", 12, "DODGE");
        block(d, 128, a, "flame_shield", 0, 10, "BLOCK");
        shoot(d, 140, b, "fire_fists", 12, "BLOCK");
        shoot(d, 160, a, "fire_fists", 10, "LIGHT");
        shoot(d, 171, a, "fire_fists", 0, "LIGHT");
        heavy(d, 215, a, "fire_blade_disc", 12, "KNOCKDOWN");
        shoot(d, 340, b, "fire_fists", 10, "LIGHT");
        shoot(d, 351, b, "fire_fists", 0, "LIGHT");
        heavy(d, 400, b, "fire_blade_disc", 12, "KNOCKDOWN");
        clash(d, 553, a, "fire_fists", b, "fire_fists", 12, "CLASH 2");
        run(d);
    }

    // ------------------------------------------------------------------ 2. fire vs water

    private static void fireWater(ServerLevel level, ServerPlayer player, BlockPos origin) {
        Duel d = new Duel(level, origin, "duel_fire_water");
        floor(d, Blocks.SMOOTH_SANDSTONE.defaultBlockState(), Blocks.CUT_SANDSTONE.defaultBlockState(), 16, 8);
        pool(d, 7, -3, 3, 2); // the waterbender's source, behind her to the east
        stage(d, player, true);
        F a = npc(d, level, StoryScenes::fire, "Kaen", -GAP, 270f, 0, NpcRole.WARRIOR,
                "avatarbending:fire_fists", "avatarbending:fire_blade_disc");
        F b = npc(d, level, StoryScenes::water, "Nuuk", GAP, 90f, 0, NpcRole.WARRIOR,
                "avatarbending:water_bullet", "avatarbending:water_bullet_snowball", "avatarbending:water_shield");
        a.foe = b;
        b.foe = a;
        // blocker = Nuuk (water shield), the other = Kaen
        clash(d, 58, a, "fire_fists", b, "water_bullet", 12, "CLASH 1");
        dodge(d, 80, a, DodgeKind.SIDESTEP_RIGHT, 10.5, "DODGE");
        shoot(d, 100, b, "water_bullet", 12, "DODGE");
        block(d, 128, b, "water_shield", 0, 10, "BLOCK");
        shoot(d, 140, a, "fire_fists", 12, "BLOCK");
        shoot(d, 160, b, "water_bullet", 11, "LIGHT");
        shoot(d, 177, b, "water_bullet", 0, "LIGHT");
        heavy(d, 248, b, "water_bullet", 12, "KNOCKDOWN");
        shoot(d, 372, a, "fire_fists", 10, "LIGHT");
        shoot(d, 383, a, "fire_fists", 0, "LIGHT");
        heavy(d, 430, a, "fire_blade_disc", 12, "KNOCKDOWN");
        clash(d, 560, a, "fire_fists", b, "water_bullet", 12, "CLASH 2");
        run(d);
    }

    // ------------------------------------------------------------------ 3. earth vs air

    private static void earthAir(ServerLevel level, ServerPlayer player, BlockPos origin) {
        Duel d = new Duel(level, origin, "duel_earth_air");
        floor(d, Blocks.SMOOTH_SANDSTONE.defaultBlockState(), Blocks.CUT_SANDSTONE.defaultBlockState(), 16, 8);
        stage(d, player, true);
        F a = npc(d, level, StoryScenes::earth, "Doru", -GAP, 270f, 0, NpcRole.WARRIOR,
                "avatarbending:earth_fists", "avatarbending:earth_fists_earth_smash", "avatarbending:earth_wall");
        F b = npc(d, level, StoryScenes::air, "Sela", GAP, 90f, 0, NpcRole.MONK,
                "avatarbending:air_swipe", "avatarbending:air_blast");
        a.foe = b;
        b.foe = a;
        // blocker = Doru (earth wall), the other = Sela
        // blocker = Doru (earth wall), the other = Sela
        clash(d, 58, a, "earth_fists", b, "air_blast", 12, "CLASH 1");
        dodge(d, 80, b, DodgeKind.AIR_LEAP, 11.0, "DODGE");
        shoot(d, 95, a, "earth_fists", 12, "DODGE");
        block(d, 128, a, "earth_wall", 3.0, 10, "BLOCK");
        crumble(d, 128, a, 3.0, 40);
        shoot(d, 142, b, "air_blast", 12, "BLOCK");
        shoot(d, 175, a, "earth_fists", 10, "LIGHT");
        shoot(d, 187, a, "earth_fists", 0, "LIGHT");
        heavy(d, 240, a, "earth_fists", 12, "KNOCKDOWN");
        shoot(d, 370, b, "air_blast", 10, "LIGHT");
        shoot(d, 382, b, "air_swipe", 0, "LIGHT");
        heavy(d, 430, b, "air_blast", 12, "KNOCKDOWN");
        clash(d, 560, a, "earth_fists", b, "air_blast", 12, "CLASH 2");
        run(d);
    }

    // ------------------------------------------------------------------ 4. the Avatar vs a firebender

    private static void avatarFire(ServerLevel level, ServerPlayer player, BlockPos origin) {
        Duel d = new Duel(level, origin, "duel_avatar_fire");
        floor(d, Blocks.SMOOTH_SANDSTONE.defaultBlockState(), Blocks.CUT_SANDSTONE.defaultBlockState(), 16, 8);
        stage(d, player, false);
        ShowcaseStage.dressMonk(player);
        player.removeAllEffects();
        BenderData.of(player).ifPresent(s0 -> {
            BenderState s = s0.state();
            s.forceElement(Element.FIRE);
            s.setTier(MasteryTier.MASTER);
            s.avatar().setAvatar(true);
            for (Element e : new Element[]{Element.AIR, Element.WATER, Element.EARTH}) {
                s.avatar().openElement(e);
                s.avatar().setExtraTier(e, MasteryTier.MASTER);
            }
            s.avatar().setStateTicks(0);
            s.avatar().setStateReadyAt(0);
            s.restoreLearned(java.util.Set.of());
            for (String id : new String[]{"fire_fists", "earth_fists", "earth_fists_earth_smash", "earth_wall", "air_swipe", "air_blast",
                    "water_bullet"}) {
                Abilities.REGISTRY.get("avatarbending:" + id).ifPresent(ab -> s.learn(ab.family(), ab.element(), MasteryTier.MASTER));
            }
            s.restoreEquipped("");
        });
        BenderCapability.sync(player);
        player.teleportTo(level, origin.getX() - GAP, origin.getY() + 1, origin.getZ(), 270f, 0f);
        player.setYHeadRot(270f);
        F a = new F("Avatar", null, player, 270f, -GAP);
        d.fighters.add(a);
        F b = npc(d, level, StoryScenes::fire, "Rhe", GAP, 90f, 1, NpcRole.WARRIOR,
                "avatarbending:fire_fists", "avatarbending:fire_blade_disc");
        a.foe = b;
        b.foe = a;
        // blocker = the Avatar (earth wall), the other = Rhe
        // blocker = the Avatar (earth wall), the other = Rhe
        clash(d, 52, a, "fire_fists", b, "fire_fists", 12, "CLASH 1");
        dodge(d, 80, b, DodgeKind.SIDESTEP_RIGHT, 11.0, "DODGE");
        shoot(d, 95, a, "air_blast", 12, "DODGE");
        block(d, 128, a, "earth_wall", 3.0, 10, "BLOCK");
        crumble(d, 128, a, 3.0, 40);
        shoot(d, 142, b, "fire_fists", 12, "BLOCK");
        shoot(d, 175, a, "air_swipe", 10, "LIGHT");
        shoot(d, 187, a, "fire_fists", 0, "LIGHT");
        d.at(210, () -> d.log("Avatar State -> " + AvatarState.tryEnter(player, false)));
        heavy(d, 250, a, "earth_fists", 12, "KNOCKDOWN");
        shoot(d, 370, b, "fire_fists", 10, "LIGHT");
        shoot(d, 381, b, "fire_fists", 0, "LIGHT");
        shoot(d, 420, a, "air_swipe", 12, "LIGHT");
        clash(d, 560, a, "fire_fists", b, "fire_fists", 12, "CLASH 2");
        run(d);
    }
}
