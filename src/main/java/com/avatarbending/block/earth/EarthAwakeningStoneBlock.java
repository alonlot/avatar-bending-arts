package com.avatarbending.block.earth;

import net.minecraft.world.level.block.Block;

/**
 * The awakening stone set in the floor of the academy courtyard (master spec 8: the earth
 * awakening trial is "the earthbending academy courtyard"; earth spec 4: Master Yu's academy).
 * A marker: the rule lives in {@link com.avatarbending.world.earth.EarthAwakening} and
 * {@link com.avatarbending.core.earth.AwakeningVigil}. Unbreakable in survival, drops nothing,
 * unbendable (not in {@code avatarbending:bendable}) -- a town's one awakening site cannot be
 * carried off or bent away.
 */
public class EarthAwakeningStoneBlock extends Block {
    public EarthAwakeningStoneBlock(Properties properties) {
        super(properties);
    }
}
