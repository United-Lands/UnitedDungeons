package org.unitedlands.dungeons.commands.dungeons;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.dungeons.commands.CmdDungeons;
import org.unitedlands.dungeons.managers.DungeonManager;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.utils.United;

@UnitedSubCommand (
    parent = CmdDungeons.class,
    name = "info",
    usage = "/ud info <dungeon_name>",
    playerOnly = true
)
public class CmdDungeonsInfo implements UnitedCommandExecutor {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            if (((Player) sender).hasPermission("united.dungeons.admin"))
                return DungeonManager.instance().getDungeonNames();
            return DungeonManager.instance().getPublicDungeonNames();
        }
        return new ArrayList<>();
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }
        
        var dungeon = DungeonManager.instance().getDungeon(args[0]);
        if (dungeon == null || (!dungeon.isPublic() && !sender.hasPermission("united.dungeons.admin"))) {
            United.messenger().send(sender, "general-errors.dungeon-not-found");
            return;
        }

        String status = "";
        if (dungeon.isOnCooldown()) {
            status = United.messenger().get(sender, "dungeon.state.on-cooldown", United.formatter().formatDuration(dungeon.getRemainingCooldown()));
        } else if (dungeon.getSession().isLocked()) {
            status = United.messenger().get(sender, "dungeon.state.locked", United.formatter().formatDuration(dungeon.getSession().getRemainingLockTime()));
        } else if (!dungeon.isActive()) {
            status = United.messenger().get(sender, "dungeon.state.closed");
        } else {
            status = United.messenger().get(sender, "dungeon.state.open");
        }

        String players = "-";
        if (!dungeon.getSession().getPlayersInDungeon().isEmpty())
        {
            players = String.join(", ", dungeon.getSession().getPlayersInDungeon().stream().map(p -> p.getName()).collect(Collectors.toSet()));
        }

        // TODO: replace with Info screen?

        United.messenger().sendFramed(sender, "player.info",
                dungeon.getCleanName(), dungeon.getDescription(), status, players);
    }

}
