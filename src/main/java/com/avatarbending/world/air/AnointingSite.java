package com.avatarbending.world.air;

import com.avatarbending.block.air.AirNomadBannerBlock;
import com.avatarbending.block.air.IncenseBurnerBlock;
import com.avatarbending.block.air.WindChimesBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Counts what an anointing hall holds around its presiding-master dais (spec 4 stage 3). */
public final class AnointingSite {
    public static final int RADIUS = 10;

    public record Scan(int litIncense, int banners, int chimes) {}

    private AnointingSite() {}

    public static Scan scan(Level level, BlockPos centre) {
        int incense = 0, banners = 0, chimes = 0;
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-RADIUS, -3, -RADIUS), centre.offset(RADIUS, 6, RADIUS))) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof IncenseBurnerBlock && s.getValue(IncenseBurnerBlock.LIT)) incense++;
            else if (s.getBlock() instanceof AirNomadBannerBlock) banners++;
            else if (s.getBlock() instanceof WindChimesBlock) chimes++;
        }
        return new Scan(incense, banners, chimes);
    }
}
