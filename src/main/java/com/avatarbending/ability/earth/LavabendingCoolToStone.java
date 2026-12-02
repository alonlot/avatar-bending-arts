package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.earth.LavabendingRules;
import com.avatarbending.entity.earth.LavaConstruct;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthWorldEdit;
import com.avatarbending.world.earth.LavabendingBlocks;
import com.avatarbending.world.earth.LavabendingVfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Lavabending's shift variant: <b>cool to stone</b> (Bolin turning Ghazan's lava). At
 * {@link LavabendingRules#COOL_STRIKE_TICKS} ticks (0.6 s) every lava construct of ANY owner within
 * {@link LavabendingRules#COOL_RADIUS} blocks cools (ruling L-3): moat cells turn to stone at once and
 * whoever stands in them is stone-locked for 3 s, columns keep a short crust and go, discs drop. Real
 * lava blocks within {@link LavabendingRules#COOL_BLOCK_RADIUS} blocks turn to stone (sources) or
 * cobblestone (flowing), at most {@link LavabendingRules#COOL_MAX_BLOCK_EDITS} journalled edits. With
 * nothing to cool the cast is refused before anything is spent.
 */
public class LavabendingCoolToStone extends LavabendingAbility {
    public static final String CLIP = "avatarbending:lavabending_cool";
    public static final int STRIKE_TICKS = LavabendingRules.COOL_STRIKE_TICKS;
    public static final float STRIKE_SECONDS = LavabendingRules.seconds(STRIKE_TICKS);
    public static final String NOTHING_KEY = "message.avatarbending.lava_nothing_to_cool";

    public LavabendingCoolToStone() {
        super("lavabending_cool_to_stone", AbilityVariant.SHIFT, 14f, 60);
    }

    @Nullable
    @Override
    protected String worldPrecondition(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        return constructsNear(level, player.position()).isEmpty() && lavaNear(level, player.position(), 1).isEmpty()
                ? NOTHING_KEY : null;
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        if (constructsNear(level, player.position()).isEmpty() && lavaNear(level, player.position(), 1).isEmpty()) {
            fizzle(player, level);
            return;
        }
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.8f, 1.3f);
        EarthScheduler.schedule(level, STRIKE_TICKS, player.getUUID(), () -> {
            if (!player.isAlive() || player.isRemoved()) return;
            Vec3 at = player.position();
            int cooled = 0;
            for (LavaConstruct c : constructsNear(level, at)) {
                c.coolNow(player);
                cooled++;
            }
            cooled += coolBlocks(level, player);
            if (cooled == 0) {
                LavabendingVfx.fizzle(level, at.add(0, 0.2, 0));
                return;
            }
            LavabendingVfx.coolShock(level, at);
            EarthSoundCues.play(level, at, familyPath(), "cool", 1.0f, 1.0f);
        });
    }

    /** Every lava construct of any owner within the cool radius of {@code at}. */
    static List<LavaConstruct> constructsNear(ServerLevel level, Vec3 at) {
        double r = LavabendingRules.COOL_RADIUS + LavabendingRules.RING_OUTER + 1.0;
        List<LavaConstruct> out = new ArrayList<>();
        for (Entity e : level.getEntitiesOfClass(Entity.class, new AABB(at, at).inflate(r),
                x -> x instanceof LavaConstruct && !x.isRemoved())) {
            LavaConstruct c = (LavaConstruct) e;
            if (c.distanceTo(at) <= LavabendingRules.COOL_RADIUS) out.add(c);
        }
        return out;
    }

    /** Up to {@code max} real lava blocks within the block radius of {@code at}, nearest first. */
    static List<BlockPos> lavaNear(ServerLevel level, Vec3 at, int max) {
        int r = (int) Math.ceil(LavabendingRules.COOL_BLOCK_RADIUS);
        BlockPos centre = BlockPos.containing(at);
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-r, -r, -r), centre.offset(r, r, r))) {
            if (Vec3.atCenterOf(p).distanceTo(at) > LavabendingRules.COOL_BLOCK_RADIUS) continue;
            if (!level.isLoaded(p) || !LavabendingBlocks.isLava(level.getBlockState(p))) continue;
            found.add(p.immutable());
        }
        found.sort(Comparator.comparingDouble(p -> Vec3.atCenterOf(p).distanceToSqr(at)));
        return found.size() > max ? new ArrayList<>(found.subList(0, max)) : found;
    }

    private int coolBlocks(ServerLevel level, ServerPlayer player) {
        List<BlockPos> lava = lavaNear(level, player.position(), LavabendingRules.COOL_MAX_BLOCK_EDITS);
        if (lava.isEmpty()) return 0;
        int done = 0;
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), LavabendingRules.COOL_MAX_BLOCK_EDITS)) {
            for (BlockPos p : lava) {
                BlockState was = level.getBlockState(p);
                BlockState to = LavabendingRules.coolsToStone(was.getFluidState().isSource())
                        ? Blocks.STONE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
                if (s.place(p, to, Direction.UP) == EarthEditSession.Outcome.EDITED) {
                    done++;
                    LavabendingVfx.cool(level, Vec3.atCenterOf(p));
                }
            }
        }
        return done;
    }
}
