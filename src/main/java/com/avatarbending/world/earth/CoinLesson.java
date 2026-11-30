package com.avatarbending.world.earth;

import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.CoinLessonModel;
import com.avatarbending.core.earth.MetalbendingEligibility;
import com.avatarbending.entity.earth.LessonCoinEntity;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The metalbending coin lesson (earth spec 3), server side. The purse's use-tick drives
 * {@link #pullTick}; progress (coins answered) lives in the purse's NBT.
 */
public final class CoinLesson {
    public static final String MASTERED_TAG = "LessonMastered";

    private static final Map<UUID, UUID> HELD = new HashMap<>();
    private static final Map<UUID, Double> HOLD_DISTANCE = new HashMap<>();

    private CoinLesson() {}

    public static int mastered(ItemStack purse) {
        return purse.getTag() == null ? 0 : purse.getTag().getInt(MASTERED_TAG);
    }

    public static boolean begin(ServerLevel level, ServerPlayer player, ItemStack purse, BlockPos clicked) {
        if (!EarthBenders.latentMetalbender(player)) {
            player.displayClientMessage(Component.translatable("message.avatarbending.coin_lesson_not_ready"), true);
            return false;
        }
        if (!ownedCoins(level, player).isEmpty()) {
            player.displayClientMessage(Component.translatable("message.avatarbending.coin_lesson_coins_out"), true);
            return false;
        }
        int remaining = CoinLessonModel.COINS - mastered(purse);
        Vec3 base = Vec3.atBottomCenterOf(clicked.above());
        for (int i = 0; i < remaining; i++) {
            LessonCoinEntity.spawn(level, player, base.add((i - (remaining - 1) / 2.0) * 0.8, 0, 0));
        }
        level.playSound(null, base.x, base.y, base.z, EarthSounds.COIN_DROP.get(), SoundSource.PLAYERS, 0.8f, 1.0f);
        player.displayClientMessage(Component.translatable("message.avatarbending.coin_lesson_begin"), false);
        return true;
    }

    @Nullable
    public static CoinLessonModel.Outcome pullTick(ServerLevel level, ServerPlayer player, ItemStack purse) {
        LessonCoinEntity coin = held(level, player);
        if (coin == null) {
            coin = aimed(level, player);
            if (coin == null) return null;
            coin.grab();
            HELD.put(player.getUUID(), coin.getUUID());
            HOLD_DISTANCE.put(player.getUUID(),
                    CoinLessonModel.holdDistance(player.getEyePosition().distanceTo(coin.position())));
            EarthSounds.play(level, null, coin.getX(), coin.getY(), coin.getZ(), EarthSounds.COIN_LIFT, SoundSource.PLAYERS, 0.6f, 1.0f);
        }
        CoinLessonModel.Outcome outcome = CoinLessonModel.tick(coin.heldTicks(), player.position().distanceTo(coin.position()));
        switch (outcome) {
            case TOUCHED -> touched(player, coin);
            case HOLDING -> {
                coin.advanceHold();
                double distance = HOLD_DISTANCE.getOrDefault(player.getUUID(), CoinLessonModel.MIN_HOLD);
                coin.pullToward(player.getEyePosition().add(player.getLookAngle().scale(distance)));
            }
            case MASTERED -> mastered(level, player, purse, coin);
        }
        return outcome;
    }

    public static void release(Player player) {
        UUID id = HELD.remove(player.getUUID());
        HOLD_DISTANCE.remove(player.getUUID());
        if (id != null && player.level() instanceof ServerLevel level && level.getEntity(id) instanceof LessonCoinEntity coin) {
            coin.release();
        }
    }

    public static void touched(Player player, LessonCoinEntity coin) {
        coin.release();
        HELD.remove(player.getUUID());
        HOLD_DISTANCE.remove(player.getUUID());
        player.displayClientMessage(Component.translatable("message.avatarbending.coin_lesson_touched"), true);
        player.level().playSound(null, coin.getX(), coin.getY(), coin.getZ(), EarthSounds.COIN_DROP.get(), SoundSource.PLAYERS, 0.6f, 1.0f);
    }

    private static void mastered(ServerLevel level, ServerPlayer player, ItemStack purse, LessonCoinEntity coin) {
        HELD.remove(player.getUUID());
        HOLD_DISTANCE.remove(player.getUUID());
        EarthSounds.play(level, null, coin.getX(), coin.getY(), coin.getZ(), EarthSounds.COIN_MASTERED, SoundSource.PLAYERS, 0.8f, 1.0f);
        coin.discard();
        int answered = mastered(purse) + 1;
        if (CoinLessonModel.complete(answered)) {
            purse.getOrCreateTag().remove(MASTERED_TAG);
            teach(level, player);
        } else {
            purse.getOrCreateTag().putInt(MASTERED_TAG, answered);
            player.displayClientMessage(Component.translatable("message.avatarbending.coin_lesson_progress",
                    answered, CoinLessonModel.COINS), true);
        }
    }

    private static void teach(ServerLevel level, ServerPlayer player) {
        EarthBenders.state(player).ifPresent(s ->
                s.learn(MetalbendingEligibility.METALBENDING_ID, Element.EARTH, MasteryTier.MASTER));
        BenderCapability.sync(player);
        EarthSounds.play(level, null, player.getX(), player.getY(), player.getZ(), EarthSounds.METAL_GROAN_PING,
                SoundSource.PLAYERS, 1.0f, 1.0f);
        player.displayClientMessage(Component.translatable("message.avatarbending.coin_lesson_complete"), false);
    }

    @Nullable
    private static LessonCoinEntity held(ServerLevel level, Player player) {
        UUID id = HELD.get(player.getUUID());
        if (id == null) return null;
        Entity e = level.getEntity(id);
        if (e instanceof LessonCoinEntity coin && coin.isAlive()) return coin;
        HELD.remove(player.getUUID());
        HOLD_DISTANCE.remove(player.getUUID());
        return null;
    }

    @Nullable
    private static LessonCoinEntity aimed(ServerLevel level, Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(CoinLessonModel.MAX_RANGE));
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, player, eye, end,
                player.getBoundingBox().expandTowards(look.scale(CoinLessonModel.MAX_RANGE)).inflate(1.0),
                e -> e instanceof LessonCoinEntity c && c.isOwnedBy(player), 0.4f);
        return hit != null && hit.getEntity() instanceof LessonCoinEntity coin ? coin : null;
    }

    public static List<LessonCoinEntity> ownedCoins(ServerLevel level, Player player) {
        return level.getEntitiesOfClass(LessonCoinEntity.class, player.getBoundingBox().inflate(32.0),
                c -> c.isOwnedBy(player));
    }
}
