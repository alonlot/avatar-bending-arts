package com.avatarbending.command.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.AirCapability;
import com.avatarbending.core.air.AirData;
import com.avatarbending.core.air.AirState;
import com.avatarbending.core.air.HeadStyle;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * {@code /bending air ...} debug commands for GameTests and humans. Brigadier merges this
 * {@code bending} literal with BendCommand's (and EarthCommand's); all require permission 2.
 * Each subcommand is a thin wrapper over a public static helper that GameTests drive directly.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AirCommand {
    public record Result(boolean ok, String message) {}

    private AirCommand() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("bending")
            .requires(src -> src.hasPermission(2))
            .then(Commands.literal("air")
                .then(Commands.literal("tattoo")
                    .then(Commands.argument("on", BoolArgumentType.bool())
                        .executes(ctx -> reply(ctx.getSource(), setTattooed(
                                ctx.getSource().getPlayerOrException(), BoolArgumentType.getBool(ctx, "on"))))))
                .then(Commands.literal("head")
                    .then(Commands.argument("style", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                Arrays.stream(HeadStyle.values()).map(HeadStyle::getSerializedName), builder))
                        .executes(ctx -> reply(ctx.getSource(), setHeadStyle(
                                ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "style"))))))
                .then(Commands.literal("attachment")
                    .then(Commands.literal("get")
                        .executes(ctx -> reply(ctx.getSource(), describeAttachment(ctx.getSource().getPlayerOrException()))))
                    .then(Commands.literal("set")
                        .then(Commands.argument("value", FloatArgumentType.floatArg(0f, AirState.MAX_ATTACHMENT))
                            .executes(ctx -> reply(ctx.getSource(), setAttachment(
                                    ctx.getSource().getPlayerOrException(), FloatArgumentType.getFloat(ctx, "value")))))))
                .then(Commands.literal("tiers")
                    .then(Commands.literal("get")
                        .executes(ctx -> reply(ctx.getSource(), describeTiers(ctx.getSource().getPlayerOrException()))))
                    .then(Commands.literal("set")
                        .then(Commands.argument("count", IntegerArgumentType.integer(0, AirState.TIER_COUNT))
                            .executes(ctx -> reply(ctx.getSource(), setTiers(
                                    ctx.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(ctx, "count")))))))
                .then(Commands.literal("vow")
                    .then(Commands.argument("strict", BoolArgumentType.bool())
                        .executes(ctx -> reply(ctx.getSource(), setStrictVow(
                                ctx.getSource().getPlayerOrException(), BoolArgumentType.getBool(ctx, "strict"))))))));
    }

    private static int reply(CommandSourceStack source, Result result) {
        if (result.ok()) source.sendSuccess(() -> Component.literal(result.message()), false);
        else source.sendFailure(Component.literal(result.message()));
        return result.ok() ? 1 : 0;
    }

    private static AirState air(ServerPlayer p) {
        return AirData.of(p).resolve().orElseThrow().state();
    }

    /** Pure: an exact (case-insensitive) style name, or empty; never HeadStyle.byName's NONE fallback. */
    public static Optional<HeadStyle> parseHeadStyle(String raw) {
        if (raw == null) return Optional.empty();
        String wanted = raw.toLowerCase(Locale.ROOT);
        return Arrays.stream(HeadStyle.values()).filter(h -> h.getSerializedName().equals(wanted)).findFirst();
    }

    public static Result setTattooed(ServerPlayer player, boolean on) {
        air(player).setTattooed(on);
        AirCapability.sync(player);
        return new Result(true, on ? "Arrow tattoos applied" : "Arrow tattoos removed");
    }

    public static Result setHeadStyle(ServerPlayer player, String raw) {
        Optional<HeadStyle> style = parseHeadStyle(raw);
        if (style.isEmpty()) {
            return new Result(false, "Unknown head style '" + raw + "'. Valid: none, shaved, forehead.");
        }
        air(player).setHeadStyle(style.get());
        AirCapability.sync(player);
        return new Result(true, "Head style: " + style.get().getSerializedName());
    }

    /** Attachment is a hidden score (never synced), so no sync here. */
    public static Result setAttachment(ServerPlayer player, float value) {
        air(player).setAttachment(value);
        return new Result(true, "Attachment " + air(player).getAttachment());
    }

    public static Result describeAttachment(ServerPlayer player) {
        AirState s = air(player);
        return new Result(true, String.format(Locale.ROOT,
                "Attachment %.1f, kill score %.1f, %ds since last kill, temple-barred %s, strict vow %s",
                s.getAttachment(), s.getKillScore(), s.getSecondsSinceLastKill(), s.isTempleBarred(), s.isStrictVow()));
    }

    public static Result setTiers(ServerPlayer player, int count) {
        air(player).setClearedTierCount(count);
        AirCapability.sync(player);
        return describeTiers(player);
    }

    public static Result describeTiers(ServerPlayer player) {
        return new Result(true, "Cleared tiers: " + air(player).clearedTierCount() + "/" + AirState.TIER_COUNT);
    }

    public static Result setStrictVow(ServerPlayer player, boolean strict) {
        air(player).setStrictVow(strict);
        AirCapability.sync(player);
        return new Result(true, strict ? "Strict vow taken" : "Strict vow released");
    }
}
