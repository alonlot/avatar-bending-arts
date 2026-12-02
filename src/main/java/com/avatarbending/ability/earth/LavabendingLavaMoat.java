package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.earth.LavabendingRules;
import com.avatarbending.entity.earth.LavaMoatConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Lavabending's R variant: the <b>lava moat</b>. The bender kneels and pushes both hands into the
 * earth; at {@link LavabendingRules#MOAT_STRIKE_TICKS} ticks (1.0 s) a ring round the feet (centres 2.5 to 3.5 blocks out) melts in a ripple ({@link LavaMoatConstruct}): burns and slows who
 * wades in, then sets to stone. Each cell is a journalled edit (see the construct).
 */
public class LavabendingLavaMoat extends LavabendingAbility {
    public static final String CLIP = "avatarbending:lavabending_moat";
    public static final int STRIKE_TICKS = LavabendingRules.MOAT_STRIKE_TICKS;
    public static final float STRIKE_SECONDS = LavabendingRules.seconds(STRIKE_TICKS);

    public LavabendingLavaMoat() {
        super("lavabending_lava_moat", AbilityVariant.MODIFIER, 28f, 200);
    }

    @Nullable
    @Override
    protected String worldPrecondition(ServerPlayer player) {
        return earthNearFeet(player) ? null : noEarthKey();
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        if (!earthNearFeet(player)) {
            fizzle(player, level);
            return;
        }
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 1.0f, 0.8f);
        EarthScheduler.schedule(level, STRIKE_TICKS, player.getUUID(), () -> {
            if (!player.isAlive() || player.isRemoved()) return;
            List<BlockPos> ring = ringGround(level, player);
            if (ring.isEmpty()) {
                fizzle(player, level);
                return;
            }
            LavaMoatConstruct.melt(level, EarthEntities.LAVA_MOAT.get(), player, id(), player.position(), ring);
        });
    }

    /** The solid ground blocks one below the feet round the ring, in ripple order. */
    public static List<BlockPos> ringGround(ServerLevel level, ServerPlayer player) {
        int y = player.blockPosition().below().getY();
        List<BlockPos> out = new ArrayList<>();
        for (int[] c : LavabendingRules.ringCells(player.getX(), player.getZ())) {
            BlockPos p = new BlockPos(c[0], y, c[1]);
            BlockState st = level.getBlockState(p);
            if (!st.isAir() && !st.getCollisionShape(level, p).isEmpty()) out.add(p);
        }
        return out;
    }
}
