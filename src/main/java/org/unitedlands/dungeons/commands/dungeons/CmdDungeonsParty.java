package org.unitedlands.dungeons.commands.dungeons;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.dungeons.commands.CmdDungeons;
import org.unitedlands.dungeons.managers.DungeonManager;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.utils.United;

@UnitedSubCommand (
    parent = CmdDungeons.class,
    name = "party",
    usage = "/ud party",
    playerOnly = true
)
public class CmdDungeonsParty implements UnitedCommandExecutor {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        var player = (Player) sender;

        var dungeon = DungeonManager.instance().getPlayerDungeon(player);
        if (dungeon == null) {
            United.messenger().send(sender, "general-errors.not-in-party");
            return;
        }

        if (!dungeon.getSession().isPlayerLocked(player)) {
            United.messenger().send(sender, "general-errors.not-in-party");
            return;
        }

        var leaderName = dungeon.getSession().getPartyLeaderName();
        var memberNames = String.join(", ", dungeon.getSession().getLockedPlayerNames());

        United.messenger().send(player, "player.party.info",
                leaderName, memberNames);

    }

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        return null;
    }

}
