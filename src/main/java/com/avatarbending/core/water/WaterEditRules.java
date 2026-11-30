package com.avatarbending.core.water;

/**
 * Master spec 5.4, water row: what a water, freezing or melting effect does to the block it
 * reaches. Plan D classifies the block into a {@link Target} and performs the returned
 * {@link Action} through its vetoable, capped world-edit routine (snapshot, set, post the Forge
 * event with the player as actor, restore on veto; never block entities; never drops). Pure.
 */
public final class WaterEditRules {
    public enum Target { FIRE, FARMLAND, DIRT, WATER_SOURCE, ICE, SNOW_LAYER_SPOT, WATERLOGGABLE, OTHER }

    public enum Action { EXTINGUISH, HYDRATE, MUD, FREEZE, MELT, LAY_SNOW, WATERLOG, NONE }

    private WaterEditRules() {}

    /** Liquid water arriving: "extinguishes fire; hydrates farmland and turns dirt to mud;
     *  waterlogs blocks; lays snow in cold biomes". */
    public static Action onWater(Target target, boolean coldBiome) {
        if (target == null) return Action.NONE;
        return switch (target) {
            case FIRE -> Action.EXTINGUISH;
            case FARMLAND -> Action.HYDRATE;
            case DIRT -> Action.MUD;
            case WATERLOGGABLE -> Action.WATERLOG;
            case SNOW_LAYER_SPOT -> coldBiome ? Action.LAY_SNOW : Action.NONE;
            case WATER_SOURCE, ICE, OTHER -> Action.NONE;
        };
    }

    /** A freezing effect (R, Ice Breath): "freezes water to ice"; frost snuffs fire and lays snow. */
    public static Action onFreeze(Target target) {
        if (target == null) return Action.NONE;
        return switch (target) {
            case WATER_SOURCE -> Action.FREEZE;
            case FIRE -> Action.EXTINGUISH;
            case SNOW_LAYER_SPOT -> Action.LAY_SNOW;
            case FARMLAND, DIRT, ICE, WATERLOGGABLE, OTHER -> Action.NONE;
        };
    }

    /** A melting effect (steam, phase change back): "ice back to water". */
    public static Action onMelt(Target target) {
        return target == Target.ICE ? Action.MELT : Action.NONE;
    }

    /**
     * Ultrawarm dimensions (the Nether) boil liquid water away, as vanilla does for a bucket: no
     * edit may leave a water source or a waterlogged block there (fix batch I3).
     */
    public static Action forDimension(Action action, boolean ultraWarm) {
        return ultraWarm && action == Action.WATERLOG ? Action.NONE : action;
    }

    /** Whether a real water source block may be placed (5.4 "places real water source blocks"). */
    public static boolean mayPlaceWaterSource(boolean ultraWarm) {
        return !ultraWarm;
    }

    /** Whether melting placed ice gives the water source back (else it leaves air). */
    public static boolean meltsBackToWater(boolean revertToWater, boolean ultraWarm) {
        return revertToWater && !ultraWarm;
    }
}
