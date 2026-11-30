package com.avatarbending.avatar;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;

/**
 * {@code /avatar}: {@code state} (the voluntary Avatar State), {@code energybend remove|restore}
 * (on the entity in reach), {@code info}; operators also get {@code grant <player>} and
 * {@code open <player> <element> <tier>} for testing and server events.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AvatarCommand {
    private AvatarCommand() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("avatar")
                .then(Commands.literal("state").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    var r = AvatarState.tryEnter(p, true);
                    ctx.getSource().sendSuccess(() -> Component.translatable("message.avatarbending.avatar_state."
                            + r.name().toLowerCase(Locale.ROOT)), false);
                    return r == AvatarRules.StateTrigger.OK ? 1 : 0;
                }))
                .then(Commands.literal("energybend")
                        .then(Commands.literal("remove").executes(ctx -> {
                            Energybending.startOnLookTarget(ctx.getSource().getPlayerOrException(), true);
                            return 1;
                        }))
                        .then(Commands.literal("restore").executes(ctx -> {
                            Energybending.startOnLookTarget(ctx.getSource().getPlayerOrException(), false);
                            return 1;
                        })))
                .then(Commands.literal("info").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    BenderData.of(p).ifPresent(d -> {
                        var a = d.state().avatar();
                        ctx.getSource().sendSuccess(() -> Component.literal("avatar=" + a.isAvatar() + " birth="
                                + d.state().getElement().getSerializedName() + ":" + d.state().getTier().getSerializedName()
                                + " opened=" + a.extraElements() + " stateTicks=" + a.stateTicks()
                                + " lionTurtle=" + a.lionTurtleBlessed()), false);
                    });
                    return 1;
                }))
                .then(Commands.literal("grant").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player()).executes(ctx -> {
                            ServerPlayer p = EntityArgument.getPlayer(ctx, "player");
                            BenderData.of(p).ifPresent(d -> d.state().avatar().setAvatar(true));
                            AvatarWorldData.get(p.server).setAvatar(p.getUUID());
                            BenderCapability.sync(p);
                            return 1;
                        })))
                .then(Commands.literal("open").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("element", StringArgumentType.word())
                                        .then(Commands.argument("tier", StringArgumentType.word()).executes(ctx -> {
                                            ServerPlayer p = EntityArgument.getPlayer(ctx, "player");
                                            Element e = Element.byName(StringArgumentType.getString(ctx, "element"));
                                            MasteryTier t = MasteryTier.byName(StringArgumentType.getString(ctx, "tier"));
                                            BenderData.of(p).ifPresent(d -> {
                                                d.state().avatar().openElement(e);
                                                d.state().avatar().setExtraTier(e, t);
                                            });
                                            BenderCapability.sync(p);
                                            return 1;
                                        }))))));
    }
}
