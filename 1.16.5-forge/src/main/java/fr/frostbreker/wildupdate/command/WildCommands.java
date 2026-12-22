package fr.frostbreker.wildupdate.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import fr.frostbreker.wildupdate.sculk.WardenSpawnTracker;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.text.StringTextComponent;

public final class WildCommands {
    private WildCommands() {
    }

    public static void register(CommandDispatcher<CommandSource> dispatcher) {
        dispatcher.register(Commands.literal("wildupdate")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("warden_tracker")
                        .then(Commands.literal("clear")
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayerOrException();
                                    WardenSpawnTracker.reset(player);
                                    ctx.getSource().sendSuccess(new StringTextComponent("Cleared Warden warning level."), true);
                                    return 1;
                                }))
                        .then(Commands.literal("set")
                                .then(Commands.argument("level", IntegerArgumentType.integer(0, 4))
                                        .executes(ctx -> {
                                            ServerPlayerEntity player = ctx.getSource().getPlayerOrException();
                                            int level = IntegerArgumentType.getInteger(ctx, "level");
                                            WardenSpawnTracker.setWarningLevel(player, level);
                                            ctx.getSource().sendSuccess(new StringTextComponent("Set Warden warning level to " + level), true);
                                            return 1;
                                        })))
                        .then(Commands.literal("get")
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayerOrException();
                                    int level = WardenSpawnTracker.getWarningLevel(player);
                                    ctx.getSource().sendSuccess(new StringTextComponent("Current Warden warning level: " + level), false);
                                    return level;
                                }))));
    }
}
