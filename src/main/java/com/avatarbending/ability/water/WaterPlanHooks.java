package com.avatarbending.ability.water;

import com.avatarbending.AvatarBending;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

/**
 * Seams for Plan B (water skin item) and Plan C (Spirit Oasis rite), which are not on this branch
 * (ruling R-T1-2). Same pattern as {@code WaterChiSampler.setNorthernWarriorSetCheck}: each plan
 * installs its real implementation with one line.
 *
 * <p>The default skin ({@link NbtSkin}) recognises the {@code avatarbending:water_skin} item by id
 * and keeps its charges in the stack's {@value #CHARGES_TAG} int tag, so a skin is a water source
 * only while it actually holds water (fix batch I1). Plan B may install its own accessors if it
 * stores charges differently. The rite default is inert (never armed).
 */
public final class WaterPlanHooks {
    public static final ResourceLocation WATER_SKIN_ID = new ResourceLocation(AvatarBending.MODID, "water_skin");
    /** NBT int tag the default skin keeps its charges in. */
    public static final String CHARGES_TAG = "Charges";
    public static final int DEFAULT_MAX_SKIN_CHARGES = 8;

    /** Plan B's {@code item.water.WaterSkinItem} charge accessors. */
    public interface Skin {
        /** Whether {@code stack} is a water skin at all (charged or not). Default: by item id. */
        default boolean isSkin(ItemStack stack) {
            return !stack.isEmpty() && WATER_SKIN_ID.equals(ForgeRegistries.ITEMS.getKey(stack.getItem()));
        }

        int charges(ItemStack stack);

        /** Takes {@code amount} charges; false (and nothing taken) if the skin holds fewer. */
        boolean consume(ItemStack stack, int amount);

        void fill(ItemStack stack, int amount);

        int maxCharges();
    }

    /** Plan C's {@code worldgen.water.SpiritOasisRite}. */
    public interface Rite {
        boolean isRiteArmed(ServerLevel level, ServerPlayer player);
        void completeCounter(ServerLevel level, ServerPlayer player);
    }

    /**
     * The default skin: charges live in the stack's {@value #CHARGES_TAG} tag, clamped to
     * {@code [0, maxCharges]} on every read (a corrupt or hand-edited tag cannot mint water).
     */
    public static class NbtSkin implements Skin {
        @Nullable private final Predicate<ItemStack> recognizer;
        private final int max;

        public NbtSkin() { this(null, DEFAULT_MAX_SKIN_CHARGES); }

        /** @param recognizer which stacks are skins; null = the {@code avatarbending:water_skin} id */
        public NbtSkin(@Nullable Predicate<ItemStack> recognizer, int maxCharges) {
            this.recognizer = recognizer;
            this.max = Math.max(1, maxCharges);
        }

        @Override
        public boolean isSkin(ItemStack stack) {
            if (recognizer == null) return Skin.super.isSkin(stack);
            return !stack.isEmpty() && recognizer.test(stack);
        }

        @Override public int charges(ItemStack stack) { return chargesIn(stack.getTag(), max); }

        @Override public boolean consume(ItemStack stack, int amount) { return consumeFrom(stack.getTag(), amount, max); }

        @Override public void fill(ItemStack stack, int amount) {
            if (amount > 0) fillInto(stack.getOrCreateTag(), amount, max);
        }

        @Override public int maxCharges() { return max; }
    }

    /** Charges held in {@code tag}, clamped to {@code [0, max]}; 0 for a missing tag or key. */
    public static int chargesIn(@Nullable CompoundTag tag, int max) {
        if (tag == null || !tag.contains(CHARGES_TAG, Tag.TAG_ANY_NUMERIC)) return 0;
        return Math.max(0, Math.min(Math.max(0, max), tag.getInt(CHARGES_TAG)));
    }

    /** Takes {@code amount} (> 0) charges from {@code tag}; false and unchanged if it holds fewer. */
    public static boolean consumeFrom(@Nullable CompoundTag tag, int amount, int max) {
        if (tag == null || amount <= 0) return false;
        int have = chargesIn(tag, max);
        if (have < amount) return false;
        tag.putInt(CHARGES_TAG, have - amount);
        return true;
    }

    /** Adds up to {@code amount} charges without passing {@code max}; returns how many were added. */
    public static int fillInto(CompoundTag tag, int amount, int max) {
        if (tag == null || amount <= 0) return 0;
        int have = chargesIn(tag, max);
        int next = (int) Math.min((long) Math.max(0, max), (long) have + amount);
        tag.putInt(CHARGES_TAG, next);
        return next - have;
    }

    private static final Skin DEFAULT_SKIN = new NbtSkin();

    private static final Rite NO_RITE = new Rite() {
        @Override public boolean isRiteArmed(ServerLevel level, ServerPlayer player) { return false; }
        @Override public void completeCounter(ServerLevel level, ServerPlayer player) {}
    };

    private static volatile Skin skin = DEFAULT_SKIN;
    private static volatile Rite rite = NO_RITE;

    private WaterPlanHooks() {}

    public static Skin skin() { return skin; }

    public static Rite rite() { return rite; }

    /** Plan B installs its skin accessors here; {@code null} restores the NBT default. Returns the previous one. */
    public static Skin setSkin(@Nullable Skin impl) {
        Skin previous = skin;
        skin = impl == null ? DEFAULT_SKIN : impl;
        return previous;
    }

    /** Plan C installs the rite here; {@code null} restores the inert default. */
    public static void setRite(Rite impl) { rite = impl == null ? NO_RITE : impl; }
}
