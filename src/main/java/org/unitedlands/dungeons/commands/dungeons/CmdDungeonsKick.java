package org.unitedlands.dungeons.commands.dungeons;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.dungeons.commands.CmdDungeons;
import org.unitedlands.dungeons.managers.DungeonManager;
import org.unitedlands.dungeons.managers.DungeonController;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.utils.United;

@UnitedSubCommand (
    parent = CmdDungeons.class,
    name = "kick",
    usage = "/ud kick <player>",
    playerOnly = true
)
public class CmdDungeonsKick implements UnitedCommandExecutor {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return Bukkit.getOnlinePlayers().stream().map(p -> p.getName()).collect(Collectors.toList());
        }
        return new ArrayList<>();
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 1) {
            sendUsage(sender);
            return;
        }

        var player = (Player) sender;

        var dungeon = DungeonManager.instance().getPlayerDungeon(player);
        if (dungeon == null) {
            United.messenger().send(sender, "general-errors.not-in-dungeon");
            return;
        }

        if (!dungeon.getSession().isPlayerLocked(player)) {
            United.messenger().send(sender, "general-errors.not-in-party");
            return;
        }

        if (!dungeon.getSession().isPartyLeader(player)) {
            United.messenger().send(sender, "general-errors.not-party-leader");
            return;
        }

        var playerToKick = Bukkit.getPlayer(args[0]);
        if (playerToKick == null) {
            United.messenger().send(sender, "general-errors.player-not-found");
            return;
        }

        if (playerToKick.getUniqueId().equals(player.getUniqueId())) {
            United.messenger().send(sender, "player.kick.cant-kick-yourself");
            return;
        }            

        if (!dungeon.getSession().isPlayerLocked(playerToKick)) {
            United.messenger().send(sender, "general-errors.player-not-in-party");
            return;
        }

        DungeonController.instance().removeLockedPlayer(dungeon, playerToKick);
        United.messenger().send(player, "player.kick.success", playerToKick.getName());
        United.messenger().send(playerToKick, "player.kick.kicked");

    }

}
