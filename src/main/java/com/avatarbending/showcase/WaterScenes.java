package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.water.CanalLockStoneBlock;
import com.avatarbending.block.water.ChiPathNodeBlock;
import com.avatarbending.block.water.TrainingTargetBlock;
import com.avatarbending.block.water.WaterBendingTarget;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.registry.WaterWorldBlocks;
import com.avatarbending.worldgen.water.AwakeningDrill;
import com.avatarbending.worldgen.water.HealingHutTrial;
import com.avatarbending.worldgen.water.SpiritOasisRite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Water lane scenes for the recorder ({@code /bending showcase scene:water_healing} ...), routed by
 * the same {@code scene:} prefix as {@link NpcScenes} and {@link FireScenes}. The arena is staged as
 * for any take; the scene then clears the dummies, places a water-world template from the structure
 * manager (the real piece, the same file the world generator and the GameTests use), puts the caster
 * in it and drives the real trial code server-side, the way {@code WaterStructureTemplateGameTests}
 * does, so the take shows what the mechanism looks like when it runs.
 *
 * <ul>
 *   <li>{@code water_healing}: the healing hut, an ADEPT waterbender traces the chi path node by node.</li>
 *   <li>{@code water_drill}: Pakku's school, a non-bender strikes the lit targets until awakening.</li>
 *   <li>{@code water_rite}: the Spirit Oasis on a full-moon night, a Master healer makes the offering.</li>
 *   <li>{@code water_lock}: the canal lock, a waterbender bends at the lock stone and the chamber rises.</li>
 *   <li>{@code water_view_<name>}: the template alone, framed from the south (the city from the bay).</li>
 * </ul>
 *
 * <p>Self-cleaning: the footprint of the last placed template is restored to the flat world's own
 * column (and its entities removed) before the next scene and when the run finishes. The take's
 * length, settle time, camera (caster frame, derived from template coordinates) and the client's
 * render distance come from the scene's {@link Def}.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class WaterScenes {
    private enum Kind { HEALING, DRILL, RITE, LOCK, VIEW, STORY }

    /**
     * One scene. Template coordinates are the template's own (x east, y up, z south); the template is
     * placed with its corner at {@code (-sx/2, floorY + originDy, -sz/2)}.
     *
     * @param originDy   template y that sits on the arena floor is {@code -originDy}
     * @param caster     where the caster stands (template coordinates, feet)
     * @param yaw        the caster's yaw (180 faces north, the way the structures face south)
     * @param eye        camera position (template coordinates)
     * @param look       camera aim point (template coordinates)
     * @param settle     client ticks of settling before capture (chunks must be meshed)
     * @param ticks      scene length after the take's release
     * @param render     client render distance for the take (chunks)
     */
    private record Def(Kind kind, String template, int originDy, double[] caster, float yaw, double[] eye,
                       double[] look, double fov, int settle, int ticks, int render, boolean swampWater) {}

    private static final Map<String, Def> DEFS = new LinkedHashMap<>();

    private static double[] v(double x, double y, double z) { return new double[]{x, y, z}; }

    private static void view(String name, String template, int originDy, double[] caster, double[] eye,
                             double[] look, double fov, boolean swampWater) {
        DEFS.put("water_view_" + name, new Def(Kind.VIEW, template, originDy, caster, 180f, eye, look, fov,
                260, 70, 16, swampWater));
    }

    static {
        DEFS.put("water_healing", new Def(Kind.HEALING, "water/pieces/healing_hut", 0, v(2.6, 1, 4.8), 180f,
                v(4.6, 3.0, 8.8), v(4.5, 3.4, 1.0), 58, 40, 130, 8, false));
        DEFS.put("water_drill", new Def(Kind.DRILL, "water/pieces/pakku_school", 0, v(8.5, 1, 15.5), 180f,
                v(8.5, 7.0, 27.0), v(8.5, 1.8, 14.5), 44, 40, 710, 8, false));
        DEFS.put("water_rite", new Def(Kind.RITE, "water/pieces/spirit_oasis", -2, v(24.5, 3, 16.6), 180f,
                v(24.0, 9.0, 25.0), v(24.0, 2.5, 10.0), 55, 60, 150, 8, false));
        DEFS.put("water_lock", new Def(Kind.LOCK, "water/pieces/canal_lock", -4, v(7.5, 5, 0.5), 0f,
                v(13.0, 14.0, -5.5), v(6.5, 5.5, 3.2), 56, 40, 150, 8, false));
        // Views, from the south (the way the structures face), a figure standing in front for scale.
        view("agna_qela", "water/agna_qela", -5, v(56.5, 6, 118.5), v(56.0, 50.0, 172.0), v(56.0, 27.0, 62.0), 62, false);
        view("southern_village_raided", "water/southern_village_raided", -3, v(32.5, 4, 70.5), v(34.0, 26.0, 94.0),
                v(56.0, 12.0, 28.0), 66, false);
        view("southern_village_rebuilt", "water/southern_village_rebuilt", -3, v(40.5, 4, 86.5), v(40.0, 30.0, 116.0),
                v(40.0, 7.0, 40.0), 62, false);
        view("foggy_swamp_village", "water/foggy_swamp_village", -1, v(36.5, 2, 78.5), v(36.0, 26.0, 104.0),
                v(36.0, 9.0, 36.0), 62, true);
        view("banyan_grove_tree", "water/banyan_grove_tree", 0, v(48.5, 1, 104.5), v(48.0, 28.0, 150.0),
                v(48.0, 25.0, 48.0), 62, false);
        view("fire_nation_prison", "water/fire_nation_prison", -1, v(13.5, 2, 26.5), v(19.0, 8.0, 37.0),
                v(13.5, 5.0, 10.0), 56, false);
    }

    /** Scenes whose template keeps the terrain under the floor (only the air above the floor is cleared first). */
    private static final Set<String> KEEP_TERRAIN = new java.util.HashSet<>();

    /**
     * Hook for {@link TrailerScenes}: registers one more VIEW scene (the template alone, a fixed camera,
     * the footprint restored afterwards) under the full scene name. Called from this class's initialiser.
     */
    static void addView(String name, String template, int originDy, double[] caster, float yaw, double[] eye,
                        double[] look, double fov, int settle, int ticks, int render, boolean keepTerrain) {
        DEFS.put(name, new Def(Kind.VIEW, template, originDy, caster, yaw, eye, look, fov, settle, ticks, render, false));
        if (keepTerrain) KEEP_TERRAIN.add(name);
    }

    /** Story scenes (StoryScenes): their actors' hooks by scene name. */
    private static final Map<String, StoryScenes.Hook> STORY_HOOKS = new HashMap<>();

    /** Hook for {@link StoryScenes}: a town template with a caster, a camera and a script of its own. */
    static void addStory(String name, String template, double[] caster, float yaw, double[] eye, double[] look, double fov,
                         int settle, int ticks, int render, StoryScenes.Hook hook) {
        DEFS.put(name, new Def(Kind.STORY, template, 0, caster, yaw, eye, look, fov, settle, ticks, render, false));
        STORY_HOOKS.put(name, hook);
    }

    /** Schedules a step on the capture clock (see {@link #captureElapsed}); it runs every tick from {@code due} until it returns true. */
    static void schedule(long due, java.util.function.LongPredicate step) { TASKS.add(new Task(due, step::test)); }

    /** Capture ticks since lockstep went active (-1 before). */
    static long captureElapsed() { return elapsed(); }

    static {
        TrailerScenes.register();
        StoryScenes.register();
        DuelScenes.register();
    }

    public static final Set<String> NAMES = Set.copyOf(DEFS.keySet());

    private interface Step { boolean run(long now); }

    private record Task(long due, Step step) {}

    private static final List<Task> TASKS = new ArrayList<>();
    /** Server ticks since the stage, and since the recorder started capturing (lockstep went active). */
    private static long sinceStage, captureTicks;
    private static int settleTicks;
    /** Capture tick at which a scene starts acting: the take's 10 pre-roll ticks, its tap, a margin. */
    private static final long CAPTURE_START = 16;
    private static final boolean LOCKSTEP_RUN = !"false".equalsIgnoreCase(
            System.getProperty("avatarbending.showcase.lockstep", "true"));

    /**
     * Ticks into the capture. The client's settle runs at the (slow) software render rate, so the
     * server's game time says nothing about where the capture is: lockstep going active marks its
     * start; without lockstep it is estimated from the stage.
     */
    private static long elapsed() {
        if (Lockstep.isActive()) return captureTicks;
        // Lockstep is set up by the client after the settle: wait for it, unless the run has none.
        return LOCKSTEP_RUN ? -1 : sinceStage - settleTicks - 3;
    }

    /** The footprint placed last (world coordinates, max exclusive), for cleanup. */
    private record Box(int x0, int y0, int z0, int x1, int y1, int z1) {}

    private static final int MARGIN = 16;
    private static Box lastBox;
    private static BlockState[] refColumn;
    private static int refMinY;

    private WaterScenes() {}

    public static boolean owns(String profile) {
        return profile.startsWith(NpcScenes.PREFIX) && NAMES.contains(profile.substring(NpcScenes.PREFIX.length()));
    }

    private static Def def(ShowcaseRoster.Take take) {
        return DEFS.get(take.profile().substring(NpcScenes.PREFIX.length()));
    }

    /** Whether the camera of this take follows the midpoint of the two NPC fighters (duels whose knockdowns throw a body out of frame). */
    public static boolean tracksFighters(ShowcaseRoster.Take take) {
        return owns(take.profile()) && "duel_agni_kai".equals(take.profile().substring(NpcScenes.PREFIX.length()));
    }

    /** Client ticks to settle before capture starts (a large build needs its chunks meshed). */
    public static int settleTicks(ShowcaseRoster.Take take) { return owns(take.profile()) ? def(take).settle() : 0; }

    /** Ticks the scene runs after the take's release. */
    public static int sceneTicks(ShowcaseRoster.Take take) { return def(take).ticks(); }

    /** Client render distance (chunks) the scene needs. */
    public static int renderDistance(ShowcaseRoster.Take take) { return owns(take.profile()) ? def(take).render() : 0; }

    /** The camera in the caster's frame (right, up, forward, then the same for the aim point, and the vertical FOV). */
    public static double[] camera(ShowcaseRoster.Take take) {
        Def d = def(take);
        double rad = Math.toRadians(d.yaw());
        double fx = -Math.sin(rad), fz = Math.cos(rad);
        double rx = -fz, rz = fx;
        double[] out = new double[7];
        for (int i = 0; i < 2; i++) {
            double[] p = i == 0 ? d.eye() : d.look();
            double dx = p[0] - d.caster()[0], dy = p[1] - d.caster()[1], dz = p[2] - d.caster()[2];
            out[i * 3] = dx * rx + dz * rz;
            out[i * 3 + 1] = dy;
            out[i * 3 + 2] = dx * fx + dz * fz;
        }
        out[6] = d.fov();
        return out;
    }

    // ---------------------------------------------------------------- staging

    static ShowcaseStage.Placement apply(ServerPlayer player, ShowcaseRoster.Take take, ShowcaseStage.Placement at) {
        ServerLevel level = player.serverLevel();
        Def d = def(take);
        int y0 = ShowcaseStage.floorY(level);
        referenceColumn(level, y0);
        cleanup(level);
        TASKS.clear();
        // The dummies have no place here (and the arena's own entities).
        for (Entity e : level.getEntities((Entity) null, new AABB(-40, y0 - 4, -40, 40, y0 + 40, 40), x -> !(x instanceof Player))) {
            e.discard();
        }
        boolean bare = d.template().isEmpty(); // the duel arenas: no template, the scene builds its own floor
        BlockPos origin;
        if (bare) {
            origin = new BlockPos(0, y0, 0);
            lastBox = new Box(-26, y0, -26, 26, y0 + 34, 26);
            // the arena's props (landmark pillars, back wall) go; the scene's floor is laid by its hook
            BlockState none = Blocks.AIR.defaultBlockState();
            int rr = ShowcaseStage.HALF + 6;
            for (int x = -rr; x < rr; x++) {
                for (int z = -rr; z < rr; z++) {
                    for (int y = y0 + 1; y <= y0 + 34; y++) set(level, new BlockPos(x, y, z), none);
                }
            }
        } else {
        StructureTemplate template = level.getStructureManager().get(new ResourceLocation(AvatarBending.MODID, d.template()))
                .orElse(null);
        if (template == null) {
            AvatarBending.LOGGER.warn("[showcase] water scene: template {} not found", d.template());
            return at;
        }
        var size = template.getSize();
        origin = new BlockPos(-(size.getX() / 2), y0 + d.originDy(), -(size.getZ() / 2));
        Box box = new Box(origin.getX(), origin.getY(), origin.getZ(), origin.getX() + size.getX(),
                origin.getY() + size.getY(), origin.getZ() + size.getZ());
        lastBox = box;
        // Clear the arena's props (landmark pillars, back wall) and the whole build volume first.
        BlockState air = Blocks.AIR.defaultBlockState();
        int r = ShowcaseStage.HALF + 6;
        for (int x = -r; x < r; x++) {
            for (int z = -r; z < r; z++) {
                for (int y = y0 + 1; y <= y0 + 34; y++) set(level, new BlockPos(x, y, z), air);
            }
        }
        for (int x = box.x0(); x < box.x1(); x++) {
            for (int z = box.z0(); z < box.z1(); z++) {
                int yFrom = KEEP_TERRAIN.contains(take.profile().substring(NpcScenes.PREFIX.length())) ? y0 + 1 : Math.max(box.y0(), refMinY);
                for (int y = Math.max(yFrom, Math.max(box.y0(), refMinY)); y < box.y1(); y++) set(level, new BlockPos(x, y, z), air);
            }
        }
        // Water set free by a build breaks the soft blocks it runs over; their drops are clutter, not the subject.
        level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS).set(false, level.getServer());
        long t0 = System.nanoTime();
        boolean placed = template.placeInWorld(level, origin, origin,
                new StructurePlaceSettings().setIgnoreEntities(false), level.getRandom(), Block.UPDATE_CLIENTS);
        if (d.swampWater()) swampWater(level, origin, size.getX(), size.getZ());
        AvatarBending.LOGGER.info("[showcase] scene {}: placed {} at {} ({}x{}x{}) -> {} in {} ms",
                take.profile(), d.template(), origin, size.getX(), size.getY(), size.getZ(), placed,
                (System.nanoTime() - t0) / 1_000_000);
        }
        Box box = lastBox;

        Map<String, Integer> kinds = new java.util.TreeMap<>();
        for (Entity e : level.getEntities((Entity) null, new AABB(box.x0(), box.y0(), box.z0(), box.x1(), box.y1(), box.z1()),
                x -> !(x instanceof Player))) {
            kinds.merge(net.minecraft.world.entity.EntityType.getKey(e.getType()).toString(), 1, Integer::sum);
        }
        AvatarBending.LOGGER.info("[showcase] scene {}: entities in the build volume {}", take.profile(), kinds);
        double cx = origin.getX() + d.caster()[0], cy = origin.getY() + d.caster()[1], cz = origin.getZ() + d.caster()[2];
        BlockPos casterPos = BlockPos.containing(cx, cy, cz);
        if (d.kind() == Kind.VIEW) {
            // The figure for scale stands on the flat ground in front of the build.
            if (!level.getBlockState(casterPos.below()).isSolid()) set(level, casterPos.below(), Blocks.STONE.defaultBlockState());
        }
        player.teleportTo(level, cx, cy, cz, d.yaw(), 0f);
        player.setYHeadRot(d.yaw());
        long start = CAPTURE_START; // capture ticks: after the pre-roll and the take's tap (see elapsed())
        sinceStage = 0;
        captureTicks = 0;
        settleTicks = d.settle();
        switch (d.kind()) {
            case HEALING -> {
                casterState(player, Element.WATER, MasteryTier.ADEPT);
                healing(level, player, origin, start);
            }
            case DRILL -> {
                casterState(player, Element.NONE, MasteryTier.NOVICE);
                drill(level, player, origin, start);
            }
            case RITE -> {
                casterState(player, Element.WATER, MasteryTier.MASTER, HealingHutTrial.HEALING_ID);
                level.setDayTime(8 * 24000L + 14000L); // a full-moon night (as the oasis GameTests)
                rite(level, player, origin, start);
            }
            case LOCK -> {
                casterState(player, Element.WATER, MasteryTier.ADEPT);
                lock(level, player, origin, start);
            }
            case VIEW -> casterState(player, Element.NONE, MasteryTier.NOVICE);
            case STORY -> {
                casterState(player, Element.NONE, MasteryTier.NOVICE);
                STORY_HOOKS.get(take.profile().substring(NpcScenes.PREFIX.length())).run(level, player, origin);
            }
        }
        return new ShowcaseStage.Placement(cx, cy, cz, d.yaw(), 0f);
    }

    /** Clears the last placed template and its entities back to the flat world's own column. */
    public static void cleanup(ServerLevel level) {
        TASKS.clear();
        StoryScenes.cleanup(level);
        level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS).set(true, level.getServer());
        Box b = lastBox;
        if (b == null || refColumn == null) return;
        lastBox = null;
        level.getEntities((Entity) null, new AABB(b.x0() - MARGIN, b.y0(), b.z0() - MARGIN, b.x1() + MARGIN, b.y1(),
                b.z1() + MARGIN), e -> !(e instanceof Player)).forEach(Entity::discard);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        // a margin: water set free by a build (the city's bay on flat ground) runs off its footprint
        for (int x = b.x0() - MARGIN; x < b.x1() + MARGIN; x++) {
            for (int z = b.z0() - MARGIN; z < b.z1() + MARGIN; z++) {
                for (int y = Math.max(b.y0(), refMinY); y < b.y1(); y++) {
                    int i = y - refMinY;
                    BlockState want = i < refColumn.length ? refColumn[i] : Blocks.AIR.defaultBlockState();
                    set(level, p.set(x, y, z), want);
                }
            }
        }
    }

    private static void referenceColumn(ServerLevel level, int y0) {
        if (refColumn != null) return;
        refMinY = level.getMinBuildHeight();
        refColumn = new BlockState[y0 - refMinY + 1];
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = refMinY; y <= y0; y++) {
            refColumn[y - refMinY] = level.getBlockState(p.set(-ShowcaseStage.HALF - 48, y, -ShowcaseStage.HALF - 48));
        }
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos) != state) level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }

    /**
     * The swamp provides its own water (the template writes none), a flat world does not: water fills
     * the air gaps of the template's lowest layer, whose surface is then the plane the skiffs sit on.
     */
    private static void swampWater(ServerLevel level, BlockPos origin, int sx, int sz) {
        BlockState water = Blocks.WATER.defaultBlockState();
        for (int x = 0; x < sx; x++) {
            for (int z = 0; z < sz; z++) {
                BlockPos pos = origin.offset(x, 0, z);
                if (level.getBlockState(pos).isAir()) set(level, pos, water);
            }
        }
    }

    private static void casterState(ServerPlayer player, Element element, MasteryTier tier, String... learned) {
        BenderData.of(player).ifPresent(data -> {
            BenderState s = data.state();
            s.forceElement(Element.NONE); // clears tier, learned and equipped
            if (element != Element.NONE) {
                s.forceElement(element);
                s.setTier(tier);
                for (String id : learned) s.learn(id, element, MasteryTier.NOVICE);
            }
            s.restoreEquipped(""); // the take's bend key must not cast anything
            s.cooldowns().clear();
        });
        BenderCapability.sync(player);
    }

    // ---------------------------------------------------------------- scenes

    private static void face(ServerPlayer player, BlockPos target) {
        double dx = target.getX() + 0.5 - player.getX();
        double dz = target.getZ() + 0.5 - player.getZ();
        double dy = target.getY() + 0.5 - player.getEyeY();
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        player.teleportTo(player.serverLevel(), player.getX(), player.getY(), player.getZ(), yaw, pitch);
        player.setYHeadRot(yaw);
    }

    private static void healing(ServerLevel level, ServerPlayer player, BlockPos origin, long start) {
        BlockPos mannequin = origin.offset(4, 5, 1);
        List<BlockPos> route = new ArrayList<>();
        long[] next = {0};
        int[] i = {-1};
        TASKS.add(new Task(start, now -> {
            if (i[0] == -1) {
                face(player, mannequin);
                HealingHutTrial.onMannequinUsed(level, mannequin, player);
                player.swing(InteractionHand.MAIN_HAND, true);
                for (BlockPos pos : BlockPos.betweenClosed(mannequin.offset(-HealingHutTrial.FIGURE_RADIUS, -HealingHutTrial.FIGURE_RADIUS,
                        -HealingHutTrial.FIGURE_RADIUS), mannequin.offset(HealingHutTrial.FIGURE_RADIUS,
                        HealingHutTrial.FIGURE_RADIUS, HealingHutTrial.FIGURE_RADIUS))) {
                    BlockState s = level.getBlockState(pos);
                    if (s.getBlock() instanceof ChiPathNodeBlock && !s.getValue(ChiPathNodeBlock.BRANCH)) route.add(pos.immutable());
                }
                route.sort(Comparator.comparingInt(p -> level.getBlockState(p).getValue(ChiPathNodeBlock.STEP)));
                AvatarBending.LOGGER.info("[showcase] scene water_healing: trial active {}, route of {} nodes",
                        HealingHutTrial.isActive(player), route.size());
                i[0] = 0;
                next[0] = now + 12;
                return false;
            }
            if (now < next[0]) return false;
            if (i[0] >= route.size()) {
                AvatarBending.LOGGER.info("[showcase] scene water_healing: learned healing {}, tier {}",
                        BenderData.of(player).map(dd -> dd.state().hasLearned(HealingHutTrial.HEALING_ID)).orElse(false),
                        BenderData.of(player).map(dd -> dd.state().getTier()).orElse(null));
                return true;
            }
            BlockPos node = route.get(i[0]++);
            face(player, node);
            player.swing(InteractionHand.MAIN_HAND, true);
            HealingHutTrial.onNodeTouched(level, node, player);
            next[0] = now + 10; // six nodes, about three seconds
            return false;
        }));
    }

    private static void drill(ServerLevel level, ServerPlayer player, BlockPos origin, long start) {
        BlockPos lectern = origin.offset(8, 1, 4);
        List<BlockPos> targets = new ArrayList<>();
        Map<BlockPos, Long> litSince = new HashMap<>();
        boolean[] begun = {false};
        TASKS.add(new Task(start, now -> {
            if (!begun[0]) {
                begun[0] = true;
                for (BlockPos pos : BlockPos.betweenClosed(lectern.offset(-12, -2, -4), lectern.offset(12, 4, 24))) {
                    if (level.getBlockState(pos).getBlock() instanceof TrainingTargetBlock) targets.add(pos.immutable());
                }
                face(player, lectern);
                player.swing(InteractionHand.MAIN_HAND, true);
                AvatarBending.LOGGER.info("[showcase] scene water_drill: {} targets, drill begins by the lectern",
                        targets.size());
                net.minecraft.world.InteractionResult r = level.getBlockState(lectern).use(level, player,
                        InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(
                                net.minecraft.world.phys.Vec3.atCenterOf(lectern), net.minecraft.core.Direction.UP, lectern, false));
                AvatarBending.LOGGER.info("[showcase] scene water_drill: lectern use {} active {}", r,
                        AwakeningDrill.isActive(level, lectern));
                return false;
            }
            if (!AwakeningDrill.isActive(level, lectern)) {
                AvatarBending.LOGGER.info("[showcase] scene water_drill: drill over, element {}",
                        BenderData.of(player).map(dd -> dd.state().getElement()).orElse(null));
                return true;
            }
            // strike the lit target, a few ticks after it lights (on the beat, not on the very tick)
            for (BlockPos t : targets) {
                BlockState s = level.getBlockState(t);
                if (!(s.getBlock() instanceof TrainingTargetBlock)) continue;
                if (!s.getValue(TrainingTargetBlock.LIT)) {
                    litSince.remove(t);
                    continue;
                }
                long since = litSince.computeIfAbsent(t, k -> now);
                if (now - since >= 12) {
                    litSince.remove(t);
                    face(player, t);
                    player.swing(InteractionHand.MAIN_HAND, true);
                    AwakeningDrill.onStrike(level, t, player);
                }
                break;
            }
            return false;
        }));
    }

    private static void rite(ServerLevel level, ServerPlayer player, BlockPos origin, long start) {
        BlockPos threshold = origin.offset(24, 3, 15);
        TASKS.add(new Task(start, now -> {
            face(player, threshold);
            ItemStack offering = new ItemStack(Items.COOKED_COD);
            player.setItemInHand(InteractionHand.MAIN_HAND, offering);
            player.swing(InteractionHand.MAIN_HAND, true);
            boolean ok = level.getBlockState(threshold).use(level, player, InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(threshold),
                            net.minecraft.core.Direction.UP, threshold, false)).consumesAction();
            AvatarBending.LOGGER.info("[showcase] scene water_rite: offering used {}, rite armed {}, night {}", ok,
                    SpiritOasisRite.isRiteArmed(level, player), level.getDayTime());
            return true;
        }));
    }

    private static void lock(ServerLevel level, ServerPlayer player, BlockPos origin, long start) {
        BlockPos stone = origin.offset(7, 5, 1);
        TASKS.add(new Task(start, now -> {
            BlockState state = level.getBlockState(stone);
            face(player, stone);
            player.swing(InteractionHand.MAIN_HAND, true);
            if (state.getBlock() instanceof WaterBendingTarget target) {
                target.onWaterBending(level, stone, player, WaterPhase.LIQUID);
            }
            AvatarBending.LOGGER.info("[showcase] scene water_lock: bent at the lock stone ({}), stage {}",
                    state.getBlock() == WaterWorldBlocks.CANAL_LOCK_STONE.get(),
                    level.getBlockState(stone).getValue(CanalLockStoneBlock.STAGE));
            return true;
        }));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (TASKS.isEmpty()) return;
        long now = event.getServer().overworld().getGameTime();
        sinceStage++;
        captureTicks = Lockstep.isActive() ? captureTicks + 1 : 0;
        long elapsed = elapsed();
        TASKS.removeIf(t -> elapsed >= t.due() && t.step().run(now));
    }
}
