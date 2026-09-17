package com.avatarbending.command;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.concurrent.atomic.AtomicReference;

@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public class BendCommand {

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("bending")
            .requires(src -> src.hasPermission(2))
            .then(Commands.literal("awaken")
                .then(Commands.argument("element", StringArgumentType.word())
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        Element e = Element.byName(StringArgumentType.getString(ctx, "element"));
                        BenderData.of(player).ifPresent(d -> {
                            d.state().forceElement(e);
                            d.state().setTier(MasteryTier.MASTER);
                        });
                        BenderCapability.sync(player);
                        ctx.getSource().sendSuccess(
                            () -> Component.literal("Awakened as " + e.getSerializedName()), false);
                        return 1;
                    })))
            .then(Commands.literal("learn")
                .then(Commands.argument("ability", StringArgumentType.string())
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        String abilityId = StringArgumentType.getString(ctx, "ability");
                        AtomicReference<BenderState.LearnResult> result =
                                new AtomicReference<>(BenderState.LearnResult.NOT_A_BENDER);
                        BenderData.of(player).ifPresent(d -> {
                            var state = d.state();
                            com.avatarbending.ability.Abilities.REGISTRY.get(abilityId)
                                .ifPresentOrElse(a -> {
                                    BenderState.LearnResult r =
                                            state.learn(a.id(), a.element(), a.requiredTier());
                                    result.set(r);
                                    if (r == BenderState.LearnResult.LEARNED) state.equip(a.id());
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
