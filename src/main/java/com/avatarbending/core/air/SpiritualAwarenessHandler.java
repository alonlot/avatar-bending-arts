package com.avatarbending.core.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.registry.AirItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.Npc;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Spiritual awareness in the world (Air spec line 97, §8 "Vegetarianism" and "The pacifism
 * constraint"). Reads the world, calls {@link AttachmentModel}. Never cancels anything.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class SpiritualAwarenessHandler {
    public static final int STORED_SCAN_INTERVAL_TICKS = 100;
    public static final int SCAN_RADIUS = 8;
    public static final int SCAN_HEIGHT = 4;
    public static final int MAX_CONTAINERS = 64;
    public static final int MAX_SLOTS_PER_CONTAINER = 54;
    /** CONSTANT: balance, not canon (Air spec line 391, the Air Nomad necklace). */
    public static final float NECKLACE_RESISTANCE = 0.15f;
    public static final String GIFTED_TAG = "avatarbending_gifted";
    public static final String TOSSER_UUID_KEY = "avatarbending:tosser";
    public static final String TOSSER_ELEMENT_KEY = "avatarbending:tosser_element";
    /** Compound on a tossed stack's own NBT: {Giver: UUID, Element: string}. Removed on pickup. */
    public static final String TOSS_STAMP_KEY = "avatarbending_toss";
    private static final String STAMP_GIVER = "Giver";
    private static final String STAMP_ELEMENT = "Element";

    private SpiritualAwarenessHandler() {}

    // ------------------------------------------------------------------ counting

    public static int valuableUnits(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.is(AirTags.VALUABLES_DENSE)) return stack.getCount() * 9;
        if (stack.is(AirTags.VALUABLES)) return stack.getCount();
        return 0;
    }

    public static int carriedUnits(Player player) {
        Inventory inv = player.getInventory();
        return sum(inv.items) + sum(inv.armor) + sum(inv.offhand);
    }

    private static int sum(List<ItemStack> stacks) {
        int total = 0;
        for (ItemStack s : stacks) total += valuableUnits(s);
        return total;
    }

    /** Ender chest + containers near the player. Bounded; callers throttle it. */
    public static int storedUnits(Player player) {
        int total = 0;
        Container ender = player.getEnderChestInventory();
        for (int i = 0; i < ender.getContainerSize(); i++) total += valuableUnits(ender.getItem(i));

        Level level = player.level();
        BlockPos c = player.blockPosition();
        int scanned = 0;
        for (int cx = (c.getX() - SCAN_RADIUS) >> 4; cx <= (c.getX() + SCAN_RADIUS) >> 4; cx++) {
            for (int cz = (c.getZ() - SCAN_RADIUS) >> 4; cz <= (c.getZ() + SCAN_RADIUS) >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                for (Map.Entry<BlockPos, BlockEntity> e : level.getChunk(cx, cz).getBlockEntities().entrySet()) {
                    BlockPos pos = e.getKey();
                    if (Math.abs(pos.getX() - c.getX()) > SCAN_RADIUS
                            || Math.abs(pos.getZ() - c.getZ()) > SCAN_RADIUS
                            || Math.abs(pos.getY() - c.getY()) > SCAN_HEIGHT) continue;
                    if (!(e.getValue() instanceof Container container)) continue;
                    if (holdsUnrolledLoot(e.getValue())) continue; // reading it would roll the loot
                    if (++scanned > MAX_CONTAINERS) return total;
                    int slots = Math.min(container.getContainerSize(), MAX_SLOTS_PER_CONTAINER);
                    for (int i = 0; i < slots; i++) total += valuableUnits(container.getItem(i));
                }
            }
        }
        return total;
    }

    /**
     * A loot chest nobody has opened yet still carries its loot table; reading any slot of it
     * ({@code getItem}) rolls and fills it. The scan must leave such containers untouched (and
     * an unrolled table is not anyone's wealth anyway).
     */
    public static boolean holdsUnrolledLoot(BlockEntity blockEntity) {
        if (!(blockEntity instanceof RandomizableContainerBlockEntity randomizable)) return false;
        Field field = LootTableField.FIELD;
        if (field != null) {
            try {
                return field.get(randomizable) != null;
            } catch (IllegalAccessException | RuntimeException ignored) {
                // fall through to the slow but always-correct check
            }
        }
        return randomizable.saveWithoutMetadata().contains("LootTable");
    }

    /** RandomizableContainerBlockEntity.lootTable (SRG f_59605_); null if it cannot be resolved. */
    private static final class LootTableField {
        static final Field FIELD = find();

        private static Field find() {
            try {
                return ObfuscationReflectionHelper.findField(RandomizableContainerBlockEntity.class, "f_59605_");
            } catch (RuntimeException e) {
                return null;
            }
        }
    }

    public static boolean carriesNecklace(Player player) {
        Inventory inv = player.getInventory();
        for (List<ItemStack> part : List.of(inv.items, inv.armor, inv.offhand)) {
            for (ItemStack s : part) if (s.is(AirItems.AIR_NOMAD_NECKLACE.get())) return true;
        }
        return false;
    }

    public static float resistance(Player player) {
        float r = AirClothingHandler.bonusFor(player).attachmentResistance();
        if (carriesNecklace(player)) r += NECKLACE_RESISTANCE;
        return AttachmentModel.clampResistance(r);
    }

    // ------------------------------------------------------------------ the clock

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (!AirBenders.isAirBender(player)) return;
        AirData.of(player).ifPresent(data -> {
            long now = player.level().getGameTime();
            data.meditation().tick(player.isShiftKeyDown(), player.getX(), player.getZ(),
                    now - data.lastAttackGameTime() < MeditationTracker.ATTACK_GRACE_TICKS);
            if (player.tickCount % STORED_SCAN_INTERVAL_TICKS == 0) {
                data.setCachedStoredUnits(storedUnits(player));
            }
            if (player.tickCount % 20 == 0) secondTick(player, data);
        });
    }

    /**
     * One second of Spiritual awareness. Public so GameTests drive the exact production step.
     * This is the ONLY driver of {@link AttachmentModel#tickSecond}, which is the only thing that
     * advances {@code AirState.secondsSinceLastKill}.
     */
    public static void secondTick(ServerPlayer player, AirData data) {
        AirState s = data.state();
        boolean barred = s.isTempleBarred();
        AttachmentModel.tickSecond(s, carriedUnits(player), data.cachedStoredUnits(),
                data.meditation().isMeditating(), resistance(player));
        if (barred != s.isTempleBarred()) AirCapability.sync(player);
    }

    // ------------------------------------------------------------------ kills

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) return;
        if (killer == event.getEntity() || !AirBenders.isAirBender(killer)) return;
        recordKill(killer, event.getEntity());
    }

    public static void recordKill(ServerPlayer killer, LivingEntity victim) {
        AirData.of(killer).ifPresent(d -> {
            boolean barred = d.state().isTempleBarred();
            AttachmentModel.onKill(d.state(), kindOf(victim));
            if (barred != d.state().isTempleBarred()) AirCapability.sync(killer);
        });
    }

    public static AttachmentModel.KillKind kindOf(LivingEntity victim) {
        if (victim instanceof Player || victim instanceof Npc) return AttachmentModel.KillKind.PERSON;
        if (victim instanceof Enemy) return AttachmentModel.KillKind.MONSTER;
        return AttachmentModel.KillKind.ANIMAL;
    }

    // ------------------------------------------------------------------ meat

    /** Records the food level as the meal begins: "before eating" is read, never reconstructed. */
    @SubscribeEvent
    public static void onStartEating(LivingEntityUseItemEvent.Start event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        int level = AirTags.isMeat(event.getItem()) ? player.getFoodData().getFoodLevel() : -1;
        AirData.of(player).ifPresent(d -> d.setFoodLevelAtUseStart(level));
    }

    @SubscribeEvent
    public static void onStopEating(LivingEntityUseItemEvent.Stop event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AirData.of(player).ifPresent(d -> d.setFoodLevelAtUseStart(-1));
        }
    }

    @SubscribeEvent
    public static void onFinishEating(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        int recorded = AirData.of(player).map(AirData::foodLevelAtUseStart).orElse(-1);
        AirData.of(player).ifPresent(d -> d.setFoodLevelAtUseStart(-1));
        if (!AirBenders.isAirBender(player)) return;
        ItemStack eaten = event.getItem();
        if (!AirTags.isMeat(eaten)) return;
        applyMeat(player, eaten, recorded >= 0 ? recorded : reconstructedFoodBefore(player, eaten));
    }

    /**
     * Fallback when no start was recorded (another mod finished the use): Finish fires after the
     * food was applied, so undo the entity-aware nutrition. Underestimates when the meal was
     * capped at 20, which only ever errs toward "starving" (no penalty).
     */
    private static int reconstructedFoodBefore(ServerPlayer player, ItemStack eaten) {
        FoodProperties food = eaten.getFoodProperties(player);
        return Math.max(0, player.getFoodData().getFoodLevel() - (food == null ? 0 : food.getNutrition()));
    }

    public static boolean applyMeat(ServerPlayer player, ItemStack eaten, int foodLevelBefore) {
        if (!AirTags.isMeat(eaten)) return false;
        boolean gifted = eaten.hasTag() && eaten.getTag().getBoolean(GIFTED_TAG);
        float res = resistance(player);
        return AirData.of(player)
                .map(d -> AttachmentModel.onAteMeat(d.state(), foodLevelBefore, gifted, res))
                .orElse(false);
    }

    // ------------------------------------------------------------------ gifts

    /**
     * Stamps a toss with its giver. The entity's persistent data always gets it; a stack that
     * matters (wealth or meat) also carries it in its own NBT, so it can never silently merge
     * with another giver's (or an unstamped) item entity on the ground and lend it its stamp.
     */
    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        ItemEntity item = event.getEntity();
        CompoundTag data = item.getPersistentData();
        Player tosser = event.getPlayer();
        String element = BenderData.of(tosser).resolve()
                .map(d -> d.state().getElement()).orElse(Element.NONE).getSerializedName();
        data.putUUID(TOSSER_UUID_KEY, tosser.getUUID());
        data.putString(TOSSER_ELEMENT_KEY, element);
        ItemStack stack = item.getItem();
        if (valuableUnits(stack) > 0 || AirTags.isMeat(stack)) {
            ItemStack stamped = stack.copy();
            CompoundTag stamp = new CompoundTag();
            stamp.putUUID(STAMP_GIVER, tosser.getUUID());
            stamp.putString(STAMP_ELEMENT, element);
            stamped.getOrCreateTag().put(TOSS_STAMP_KEY, stamp);
            item.setItem(stamped);
        }
    }

    /** Who tossed it: the stack's own stamp first (merge-proof), else the entity's. */
    @Nullable
    public static UUID giverOf(ItemEntity item, ItemStack stack) {
        CompoundTag stamp = stackStamp(stack);
        if (stamp != null && stamp.hasUUID(STAMP_GIVER)) return stamp.getUUID(STAMP_GIVER);
        CompoundTag data = item.getPersistentData();
        return data.hasUUID(TOSSER_UUID_KEY) ? data.getUUID(TOSSER_UUID_KEY) : null;
    }

    private static String giverElementOf(ItemEntity item, ItemStack stack) {
        CompoundTag stamp = stackStamp(stack);
        if (stamp != null && stamp.contains(STAMP_ELEMENT)) return stamp.getString(STAMP_ELEMENT);
        return item.getPersistentData().getString(TOSSER_ELEMENT_KEY);
    }

    @Nullable
    private static CompoundTag stackStamp(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(TOSS_STAMP_KEY) ? tag.getCompound(TOSS_STAMP_KEY) : null;
    }

    /** Before pickup: meat tossed by someone else of another nation becomes "gifted". */
    @SubscribeEvent
    public static void onTouchItem(EntityItemPickupEvent event) {
        ItemEntity item = event.getItem();
        UUID giver = giverOf(item, item.getItem());
        if (giver == null || giver.equals(event.getEntity().getUUID())) return;
        markGiftedFood(item.getItem(), giverElementOf(item, item.getItem()));
    }

    /**
     * After a real pickup: the stamp comes off the picked-up stack (so it stacks normally again),
     * the giver is credited for net giving only, and the receiver's received balance grows.
     * Re-picking one's own toss is neither a gift nor a receipt.
     */
    @SubscribeEvent
    public static void onPickedUp(PlayerEvent.ItemPickupEvent event) {
        Player picker = event.getEntity();
        ItemStack picked = event.getStack();
        UUID giverId = giverOf(event.getOriginalEntity(), picked);
        clearTossStamps(picker);
        if (giverId == null || giverId.equals(picker.getUUID())) return;
        if (!(picker instanceof ServerPlayer receiver)) return;
        int units = valuableUnits(picked);
        ServerPlayer giver = giverLookup.apply(receiver, giverId);
        if (giver != null) creditGift(giver, picked);
        recordReceived(receiver, units);
    }

    /**
     * Finds the online giver. Production: the server's player list. GameTests swap it (and
     * restore it in a finally) because test players are never added to the player list.
     */
    public static java.util.function.BiFunction<ServerPlayer, UUID, ServerPlayer> giverLookup =
            defaultGiverLookup();

    public static java.util.function.BiFunction<ServerPlayer, UUID, ServerPlayer> defaultGiverLookup() {
        return (receiver, id) -> receiver.server.getPlayerList().getPlayer(id);
    }

    /** Removes toss stamps from every stack in the player's inventory. */
    public static void clearTossStamps(Player player) {
        Inventory inv = player.getInventory();
        for (List<ItemStack> part : List.of(inv.items, inv.armor, inv.offhand)) {
            for (ItemStack s : part) {
                CompoundTag tag = s.getTag();
                if (tag == null || !tag.contains(TOSS_STAMP_KEY)) continue;
                tag.remove(TOSS_STAMP_KEY);
                if (tag.isEmpty()) s.setTag(null);
            }
        }
    }

    public static void recordReceived(ServerPlayer receiver, int units) {
        if (units <= 0) return;
        AirData.of(receiver).ifPresent(d ->
                d.setReceivedGiftUnits(GiftLedger.receive(d.receivedGiftUnits(), units)));
    }

    public static void markGiftedFood(ItemStack stack, String tosserElement) {
        if (AirTags.isMeat(stack) && !Element.AIR.getSerializedName().equals(tosserElement)) {
            stack.getOrCreateTag().putBoolean(GIFTED_TAG, true);
        }
    }

    /** Credits net giving only: units first pay back what the giver received from others. */
    public static void creditGift(ServerPlayer tosser, ItemStack given) {
        if (!AirBenders.isAirBender(tosser)) return;
        int units = valuableUnits(given);
        if (units <= 0) return;
        AirData.of(tosser).ifPresent(d -> {
            GiftLedger.Result net = GiftLedger.give(units, d.receivedGiftUnits());
            d.setReceivedGiftUnits(net.receivedAfter());
            if (net.credited() <= 0) return;
            boolean barred = d.state().isTempleBarred();
            AttachmentModel.onGave(d.state(), net.credited());
            if (barred != d.state().isTempleBarred()) AirCapability.sync(tosser);
        });
    }
}
