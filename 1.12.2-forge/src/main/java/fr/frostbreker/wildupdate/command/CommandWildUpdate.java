package fr.frostbreker.wildupdate.command;

import fr.frostbreker.wildupdate.sculk.WardenSpawnTracker;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;

public class CommandWildUpdate extends CommandBase {
    @Override
    public String getName() {
        return "wildupdate";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/wildupdate warden_tracker <get|clear|set <0-4>>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length >= 2 && "warden_tracker".equals(args[0])) {
            EntityPlayerMP player = getCommandSenderAsPlayer(sender);
            if ("get".equals(args[1])) {
                sender.sendMessage(new TextComponentString("Current Warden warning level: " + WardenSpawnTracker.getWarningLevel(player)));
                return;
            }
            if ("clear".equals(args[1])) {
                WardenSpawnTracker.reset(player);
                sender.sendMessage(new TextComponentString("Cleared Warden warning level."));
                return;
            }
            if ("set".equals(args[1]) && args.length >= 3) {
                int lvl = parseInt(args[2], 0, 4);
                WardenSpawnTracker.setWarningLevel(player, lvl);
                sender.sendMessage(new TextComponentString("Set Warden warning level to " + lvl));
                return;
            }
        }
        sender.sendMessage(new TextComponentString(getUsage(sender)));
    }
}
