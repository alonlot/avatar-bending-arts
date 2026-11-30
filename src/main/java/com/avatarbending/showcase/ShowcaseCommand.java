package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.Element;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;
import java.util.stream.Stream;

/**
 * {@code /bending showcase <ability|element|all>} (op level 2): validates the target and hands the
 * roster to the caller's client, whose director stages, performs and records each take. Adds a
 * child to the {@code /bending} literal that {@code BendCommand} registers (Brigadier merges
 * literals of the same name), so this dev-only package needs no hook in shipped code.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class ShowcaseCommand {
    private ShowcaseCommand() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("bending")
            .requires(src -> src.hasPermission(2))
            .then(Commands.literal("showcase")
                .then(Commands.argument("target", StringArgumentType.string())
                    .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(Stream.concat(
                            Stream.concat(Stream.of("all"), Stream.of(Element.values())
                                    .filter(Element::isBender).map(Element::getSerializedName)),
                            Abilities.REGISTRY.all().stream().map(a -> AbilityRegistry.shortId(a.id()))), builder))
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        String target = StringArgumentType.getString(ctx, "target");
                        List<ShowcaseRoster.Take> takes = ShowcaseRoster.build(Abilities.REGISTRY, target);
                        if (takes.isEmpty()) {
                            ctx.getSource().sendFailure(Component.literal("Nothing to showcase for '"
                                    + target + "'. Use all, an element, or an ability id."));
                            return 0;
                        }
                        if (!ShowcaseStage.allowedIn(player.serverLevel())) {
                            ctx.getSource().sendFailure(Component.literal(
                                    "The showcase arena is only built in a superflat overworld."));
                            return 0;
                        }
                        ShowcaseNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                                new ShowcaseNet.Start(target));
                        ctx.getSource().sendSuccess(() -> Component.literal(
                                "Showcase: " + takes.size() + " takes for " + target), false);
                        return takes.size();
                    }))));
    }
}
