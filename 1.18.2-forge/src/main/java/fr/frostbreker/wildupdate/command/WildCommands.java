package fr.frostbreker.wildupdate.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import fr.frostbreker.wildupdate.sculk.WardenSpawnTracker;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.server.level.ServerPlayer;

public final class WildCommands {
    private WildCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("wildupdate")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("warden_tracker")
                        .then(Commands.literal("clear")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    WardenSpawnTracker.reset(player);
                                    ctx.getSource().sendSuccess(new TextComponent("Cleared Warden warning level."), true);
                                    return 1;
                                }))
                        .then(Commands.literal("set")
                                .then(Commands.argument("level", IntegerArgumentType.integer(0, 4))
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            int level = IntegerArgumentType.getInteger(ctx, "level");
                                            WardenSpawnTracker.setWarningLevel(player, level);
                                            ctx.getSource().sendSuccess(new TextComponent("Set Warden warning level to " + level), true);
                                            return 1;
                                        })))
                        .then(Commands.literal("get")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    int level = WardenSpawnTracker.getWarningLevel(player);
                                    ctx.getSource().sendSuccess(new TextComponent("Current Warden warning level: " + level), false);
                                    return level;
                                }))));
    }
}
