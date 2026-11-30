package com.avatarbending.item.water;

import com.avatarbending.config.BloodbendingSwitch;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.core.water.WaterScrollCatalog;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A waterbending scroll (water spec section 5: "ancient, authentic, illustrated with the 24-step
 * Tai Chi postures; canon price two hundred gold pieces"). Teaches one family root at the tier in
 * {@link WaterScrollCatalog} (ruling C-4), refusing a wrong element, a low tier or a known
 * technique without being consumed -- the same contract as {@code ScrollItem}.
 *
 * <p>AM-8: this extends {@link Item}, not {@code ScrollItem}: {@code FireScrollGameTests} walks
 * every {@code ScrollItem} and asserts it is one of the fire roots, and {@code ScrollItem} learns
 * through {@code Abilities.REGISTRY}, where the water abilities are not registered on this lane
 * (C-4). It carries its own {@link #abilityId()} and {@link #root()}.
 *
 * <p>Coordinator ruling N-5: Hama's scroll is the only item of this class (the scroll_<root> items
 * are lane-npc-avatar's generic ScrollItems). Hama's scroll is this class with root {@code bloodbending} (rulings P-7, C-3): it refuses
 * while {@code WaterConfig.BLOODBENDING_ENABLED} is false, and learning from it is permanent and
 * public (spec 2.3) -- the profile's bloodbender flag is set and the server is told.
 */
public class WaterScrollItem extends Item {

    private final String root;
    private final String abilityId;

    public WaterScrollItem(Properties properties, String root) {
        super(properties);
        WaterScrollCatalog.tierOf(root); // fail fast at registration on an unknown root
        this.root = root;
        this.abilityId = WaterScrollCatalog.abilityId(root);
    }

    public String root() { return root; }

    /** The namespaced ability id this scroll teaches, e.g. {@code avatarbending:water_whip}. */
    public String abilityId() { return abilityId; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.success(stack);
        }
        boolean bloodbending = WaterScrollCatalog.BLOODBENDING.equals(root);
        if (bloodbending && !BloodbendingSwitch.enabled()) {
            serverPlayer.displayClientMessage(Component.translatable("message.avatarbending.hama_scroll_disabled"), true);
            return InteractionResultHolder.fail(stack);
        }
        BenderState state = BenderData.of(serverPlayer).resolve().map(BenderData::state).orElse(null);
        if (state == null) return InteractionResultHolder.fail(stack);
        BenderState.LearnResult result = state.learn(abilityId(), Element.WATER, WaterScrollCatalog.tierOf(root));
        switch (result) {
            case LEARNED -> {
                stack.shrink(1);
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.2f);
                serverPlayer.displayClientMessage(Component.translatable("message.avatarbending.learned",
                        Component.translatable("ability.avatarbending." + root)), true);
                if (bloodbending) markBloodbender(serverPlayer);
                BenderCapability.sync(serverPlayer);
            }
            case ALREADY_KNOWN -> serverPlayer.displayClientMessage(
                    Component.translatable("message.avatarbending.already_known"), true);
            case WRONG_ELEMENT -> serverPlayer.displayClientMessage(
                    Component.translatable("message.avatarbending.wrong_element"), true);
            case TIER_TOO_LOW -> serverPlayer.displayClientMessage(
                    Component.translatable("message.avatarbending.tier_too_low"), true);
            case NOT_A_BENDER -> serverPlayer.displayClientMessage(
                    Component.translatable("message.avatarbending.not_a_bender"), true);
        }
        return InteractionResultHolder.success(stack);
    }

    /** Spec 2.3 consequence: permanent and public. Water Tribe blocks read this flag (P-3). */
    private static void markBloodbender(ServerPlayer player) {
        WaterProfile profile = WaterProfiles.get(player);
        profile.setBloodbender(true);
        WaterProfiles.save(player, profile);
        player.getServer().getPlayerList().broadcastSystemMessage(Component.translatable(
                "message.avatarbending.bloodbender_known", player.getDisplayName()), false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.avatarbending." + WaterScrollCatalog.itemName(root) + ".desc")
                .withStyle(ChatFormatting.GRAY));
    }
}
