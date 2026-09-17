package com.avatarbending.command;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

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
                        BenderData.of(player).ifPresent(d -> {
                            var state = d.state();
                            com.avatarbending.ability.Abilities.REGISTRY.get(abilityId)
                                .ifPresent(a -> {
                                    state.learn(a.id(), a.element(), a.requiredTier());
                                    state.equip(a.id());
                                });
                        });
                        BenderCapability.sync(player);
                        ctx.getSource().sendSuccess(
                            () -> Component.literal("Learned " + abilityId), false);
                        return 1;
                    }))));
    }
}
