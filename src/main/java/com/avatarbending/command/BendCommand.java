package com.avatarbending.command;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FirePassives;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;

@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public class BendCommand {

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("bending")
            .requires(src -> src.hasPermission(2))
            .then(Commands.literal("awaken")
                .then(Commands.argument("element", StringArgumentType.word())
                    .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                            Arrays.stream(Element.values())
                                    .filter(Element::isBender)
                                    .map(Element::getSerializedName),
                            builder))
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        String raw = StringArgumentType.getString(ctx, "element");
                        Element e = Element.byName(raw);
                        // Element.byName falls back to NONE for anything it doesn't recognise
                        // (that fallback is relied on elsewhere, e.g. NBT decoding of old
                        // saves) - a bare "not a bender" element is never a valid awaken
                        // target, so treat it as a rejected input here rather than silently
                        // wiping the player's bending state (M-2).
                        if (!e.isBender()) {
                            ctx.getSource().sendFailure(Component.literal(
                                    "Unknown element '" + raw + "'. Valid elements: fire, water, "
                                            + "earth, air."));
                            return 0;
                        }
                        BenderData.of(player).ifPresent(d -> {
                            d.state().forceElement(e);
                            d.state().setTier(MasteryTier.MASTER);
                        });
                        BenderCapability.sync(player);
                        ctx.getSource().sendSuccess(
                            () -> Component.literal("Awakened as " + e.getSerializedName()), false);
                        return 1;
                    })))
            // Blue fire is Azula's personal trait, not what every master gets: it is an opt-in
            // (persisted in BenderState) for MASTER firebenders only. FirePassives.usesBlueFire is
            // the single rule that combines this flag with the tier.
            .then(Commands.literal("bluefire")
                .then(Commands.argument("enabled", StringArgumentType.word())
                    .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                            java.util.stream.Stream.of("on", "off"), builder))
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        String raw = StringArgumentType.getString(ctx, "enabled");
                        Boolean wanted = "on".equalsIgnoreCase(raw) ? Boolean.TRUE
                                : "off".equalsIgnoreCase(raw) ? Boolean.FALSE : null;
                        if (wanted == null) {
                            ctx.getSource().sendFailure(Component.literal(
                                    "Usage: /bending bluefire <on|off>"));
                            return 0;
                        }
                        var data = BenderData.of(player).resolve();
                        if (data.isEmpty() || !FirePassives.canToggleBlueFire(
                                data.get().state().getElement(), data.get().state().getTier())) {
                            ctx.getSource().sendFailure(Component.literal(
                                    "Blue fire is only for Master firebenders (Azula's trait). "
                                            + "You must be a firebender at Master tier."));
                            return 0;
                        }
                        data.get().state().setBlueFireEnabled(wanted);
                        BenderCapability.sync(player);
                        ctx.getSource().sendSuccess(() -> Component.literal(wanted
                                ? "Blue fire on: your fire burns blue (and hits 30% harder)."
                                : "Blue fire off: your fire burns orange."), false);
                        return 1;
                    })))
            .then(Commands.literal("learn")
                .then(Commands.argument("ability", StringArgumentType.string())
                    .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                            com.avatarbending.ability.Abilities.REGISTRY.all().stream()
                                    .map(a -> com.avatarbending.ability.AbilityRegistry
                                            .shortId(a.id())),
                            builder))
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        String abilityId = com.avatarbending.ability.AbilityRegistry.normalizeId(
                                StringArgumentType.getString(ctx, "ability"));
                        AtomicReference<BenderState.LearnResult> result =
                                new AtomicReference<>(BenderState.LearnResult.NOT_A_BENDER);
                        BenderData.of(player).ifPresent(d -> {
                            var state = d.state();
                            // Learning teaches the whole family: a variant id learns (and
                            // equips) its family root.
                            com.avatarbending.ability.Abilities.REGISTRY.learn(state, abilityId)
                                .ifPresentOrElse(fl -> {
                                    result.set(fl.result());
                                    if (fl.result() == BenderState.LearnResult.LEARNED) {
                                        state.equip(fl.root().id());
                                    }
                                }, () -> result.set(null));
                        });
                        BenderCapability.sync(player);
                        BenderState.LearnResult learnResult = result.get();
                        String message = learnResult == null
                                ? "Unknown ability " + abilityId
                                : switch (learnResult) {
                                    case LEARNED -> "Learned " + abilityId;
                                    case ALREADY_KNOWN -> "Already knows " + abilityId;
                                    case WRONG_ELEMENT -> abilityId + " is not for your element";
                                    case TIER_TOO_LOW -> "Tier too low to learn " + abilityId;
                                    case NOT_A_BENDER -> "Not a bender yet";
                                };
                        ctx.getSource().sendSuccess(() -> Component.literal(message), false);
                        return 1;
                    }))));
    }
}
