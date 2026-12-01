package com.avatarbending.world.air;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.AirCapability;
import com.avatarbending.core.air.AirData;
import com.avatarbending.core.air.AirState;
import com.avatarbending.registry.AirItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/**
 * Plan 4C's only contact with Plan 4A. If 4A named anything differently, change it here and
 * nowhere else (see the plan's "Interfaces assumed from Plan 4A" block).
 *
 * Reconciled against the real 4A tree (lane ledger drift table): AirState has no
 * reduceAttachment (set(get - amount), clamped by AirState); the sync is AirCapability.sync;
 * sand vials are the four AirLoreItems AirItems.SAND_VIAL_{RED,YELLOW,BLUE,GREEN}, mapped here.
 */
public final class AirAccess {
    private AirAccess() {}

    public static Optional<AirState> air(Player p) {
        return AirData.of(p).resolve().map(AirData::state);
    }

    public static Optional<BenderState> bender(Player p) {
        return BenderData.of(p).resolve().map(BenderData::state);
    }

    public static Element element(Player p) {
        return bender(p).map(BenderState::getElement).orElse(Element.NONE);
    }

    public static boolean isAirbender(Player p) { return element(p) == Element.AIR; }

    public static MasteryTier tier(Player p) {
        return bender(p).map(BenderState::getTier).orElse(MasteryTier.NOVICE);
    }

    public static boolean isBarred(Player p) { return air(p).map(AirState::isTempleBarred).orElse(false); }

    public static boolean isTierCleared(Player p, int index) {
        return air(p).map(s -> s.isTierCleared(index)).orElse(false);
    }

    public static boolean clearTier(Player p, int index) {
        return air(p).map(s -> s.clearTier(index)).orElse(false);
    }

    public static int clearedTierCount(Player p) { return air(p).map(AirState::clearedTierCount).orElse(0); }

    public static boolean isTattooed(Player p) { return air(p).map(AirState::isTattooed).orElse(false); }

    public static void setTattooed(Player p, boolean v) { air(p).ifPresent(s -> s.setTattooed(v)); }

    public static void reduceAttachment(Player p, float amount) { air(p).ifPresent(s -> s.setAttachment(s.getAttachment() - amount)); }

    public static boolean isGliding(Player p) { return air(p).map(AirState::isGliding).orElse(false); }

    /** Spec 4 stage 3: the candidate enters wearing the yellow hooded anointing robe. */
    public static boolean wearsAnointingRobe(Player p) {
        return p.getItemBySlot(EquipmentSlot.CHEST).is(AirItems.ANOINTING_ROBE.get());
    }

    /** "A presiding master removes the robe" -- the one-use robe is consumed (spec 6). */
    public static void removeAnointingRobe(Player p) {
        if (wearsAnointingRobe(p)) p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
    }

    /** Dye id 0..15 of a coloured-sand vial, or -1 for anything else. */
    public static int sandDyeId(ItemStack stack) {
        DyeColor color = vialColor(stack);
        return color == null ? -1 : color.getId();
    }

    /** The dye colour of one of 4A's four sand vials, or null for anything else. */
    public static DyeColor vialColor(ItemStack stack) {
        if (stack.isEmpty()) return null;
        Item item = stack.getItem();
        if (item == AirItems.SAND_VIAL_RED.get()) return DyeColor.RED;
        if (item == AirItems.SAND_VIAL_YELLOW.get()) return DyeColor.YELLOW;
        if (item == AirItems.SAND_VIAL_BLUE.get()) return DyeColor.BLUE;
        if (item == AirItems.SAND_VIAL_GREEN.get()) return DyeColor.GREEN;
        return null;
    }

    public static void sync(ServerPlayer p) { AirCapability.sync(p); }

    /** GameTests only: 4A's kill logic owns this flag in play. */
    public static void setBarred(Player p, boolean v) { air(p).ifPresent(s -> s.setTempleBarred(v)); }

    /** GameTests only: 4A's glider owns this flag in play. */
    public static void setGliding(Player p, boolean v) { air(p).ifPresent(s -> s.setGliding(v)); }
}
