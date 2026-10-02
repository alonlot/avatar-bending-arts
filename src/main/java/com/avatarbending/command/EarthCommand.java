package com.avatarbending.command;

import com.avatarbending.AvatarBending;
import com.avatarbending.world.earth.EarthEditJournal;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;

/**
 * {@code /bending earth undo <player> [count]} (OP 2, phase ruling P-12): undoes a player's newest
 * earthbending operations from the edit journal of the command's dimension. Registered on its own
 * so BendCommand is untouched; Brigadier merges this "bending" literal into BendCommand's.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthCommand {
    public static final int MAX_COUNT = 1000;

    private EarthCommand() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("bending")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("earth")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("undo")
                                .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                        .executes(ctx -> undo(ctx, 1))
                                        .then(Commands.argument("count", IntegerArgumentType.integer(1, MAX_COUNT))
                                                .executes(ctx -> undo(ctx, IntegerArgumentType.getInteger(ctx, "count"))))))));
    }

    private static int undo(CommandContext<CommandSourceStack> ctx, int count) throws CommandSyntaxException {
        Collection<GameProfile> profiles = GameProfileArgument.getGameProfiles(ctx, "player");
        ServerLevel level = ctx.getSource().getLevel();
        EarthEditJournal journal = EarthEditJournal.get(level);
        int total = 0;
        for (GameProfile profile : profiles) {
            total += journal.undo(level, profile.getId(), count);
        }
        final int restored = total;
        ctx.getSource().sendSuccess(() -> Component.literal("Restored " + restored
                + " earthbent block(s) in " + level.dimension().location()), true);
        return restored;
    }
}
