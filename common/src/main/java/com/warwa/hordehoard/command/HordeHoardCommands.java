package com.warwa.hordehoard.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.warwa.hordehoard.procedures.HordeSpawnerProcedure;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;

/**
 * Server-side commands for Horde Hoard. Wired in per loader:
 *   - Fabric:   CommandRegistrationCallback (fabric-command-api-v2)
 *   - NeoForge: RegisterCommandsEvent
 *
 * Both callers route to {@link #register(CommandDispatcher)}.
 *
 *   /horde                     Spawn a horde of {@link HordeSpawnerProcedure#DEFAULT_HORDE_SIZE}
 *                              mobs around the executing player.
 *   /horde <count>             Spawn {count} mobs (1..1000) around the executing player.
 *   /horde at <player>         Spawn a default-size horde around the given player.
 *   /horde at <player> <count> Spawn {count} mobs around the given player.
 *
 * Op level 2 required (consistent with /summon).
 */
public final class HordeHoardCommands {

    private HordeHoardCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("horde")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .executes(ctx -> spawnAtSelf(ctx, HordeSpawnerProcedure.DEFAULT_HORDE_SIZE))
                        .then(Commands.argument("count", IntegerArgumentType.integer(1, 1000))
                                .executes(ctx -> spawnAtSelf(ctx, IntegerArgumentType.getInteger(ctx, "count"))))
                        .then(Commands.literal("at")
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> spawnAtTargets(ctx, HordeSpawnerProcedure.DEFAULT_HORDE_SIZE))
                                        .then(Commands.argument("count", IntegerArgumentType.integer(1, 1000))
                                                .executes(ctx -> spawnAtTargets(ctx, IntegerArgumentType.getInteger(ctx, "count"))))))
        );
    }

    private static int spawnAtSelf(CommandContext<CommandSourceStack> ctx, int count) {
        try {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            return spawnFor(ctx, player, count);
        } catch (CommandSyntaxException e) {
            ctx.getSource().sendFailure(Component.literal("/horde must be executed by a player (or use /horde at <player>)"));
            return 0;
        }
    }

    private static int spawnAtTargets(CommandContext<CommandSourceStack> ctx, int count) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(ctx, "targets");
        int total = 0;
        for (ServerPlayer target : targets) {
            total += spawnFor(ctx, target, count);
        }
        return total;
    }

    private static int spawnFor(CommandContext<CommandSourceStack> ctx, ServerPlayer target, int count) {
        ServerLevel level = target.level();
        int spawned = HordeSpawnerProcedure.spawnHordeAround(level, target, count);
        ctx.getSource().sendSuccess(
                () -> Component.literal("Spawned horde of " + spawned + " mobs around " + target.getName().getString()),
                true
        );
        return spawned;
    }
}
