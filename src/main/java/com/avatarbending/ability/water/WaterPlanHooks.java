package com.avatarbending.ability.water;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Seams for Plan B (water skin item) and Plan C (Spirit Oasis rite), which are not on this branch
 * (ruling R-T1-2). Same pattern as {@code WaterChiSampler.setNorthernWarriorSetCheck}: the defaults
 * are inert ("no charges, nothing consumed, rite not armed") and each plan installs its real
 * implementation with one line.
 */
public final class WaterPlanHooks {
    /** Plan B's {@code item.water.WaterSkinItem} charge accessors. */
    public interface Skin {
        int charges(ItemStack stack);
        boolean consume(ItemStack stack, int amount);
        void fill(ItemStack stack, int amount);
        int maxCharges();
    }

    /** Plan C's {@code worldgen.water.SpiritOasisRite}. */
    public interface Rite {
        boolean isRiteArmed(ServerLevel level, ServerPlayer player);
        void completeCounter(ServerLevel level, ServerPlayer player);
    }

    public static final int DEFAULT_MAX_SKIN_CHARGES = 8;

    private static final Skin NO_SKIN = new Skin() {
        @Override public int charges(ItemStack stack) { return 0; }
        @Override public boolean consume(ItemStack stack, int amount) { return false; }
        @Override public void fill(ItemStack stack, int amount) {}
        @Override public int maxCharges() { return DEFAULT_MAX_SKIN_CHARGES; }
    };

    private static final Rite NO_RITE = new Rite() {
        @Override public boolean isRiteArmed(ServerLevel level, ServerPlayer player) { return false; }
        @Override public void completeCounter(ServerLevel level, ServerPlayer player) {}
    };

    private static volatile Skin skin = NO_SKIN;
    private static volatile Rite rite = NO_RITE;

    private WaterPlanHooks() {}

    public static Skin skin() { return skin; }

    public static Rite rite() { return rite; }

    /** Plan B installs its skin accessors here; {@code null} restores the inert default. */
    public static void setSkin(Skin impl) { skin = impl == null ? NO_SKIN : impl; }

    /** Plan C installs the rite here; {@code null} restores the inert default. */
    public static void setRite(Rite impl) { rite = impl == null ? NO_RITE : impl; }
}
