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
    name = "invite",
    usage = "/ud invite <player>",
    playerOnly = true
)
public class CmdDungeonsInvite implements UnitedCommandExecutor {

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

        Player player = (Player) sender;
        var dungeon = DungeonManager.instance().getPartyDungeon(player);
        if (dungeon == null) {
            United.messenger().send(sender, "general-errors.not-in-party");
            return;
        }

        if (!dungeon.getSession().isPartyLeader(player)) {
            United.messenger().send(sender, "general-errors.not-party-leader");
            return;
        }

        var playerToInvite = Bukkit.getPlayerExact(args[0]);
        if (playerToInvite == null) {
            United.messenger().send(sender, "general-errors.player-not-found");
            return;
        }

        if (DungeonManager.instance().getPartyDungeon(playerToInvite) != null) {
            United.messenger().send(sender, "general-errors.player-already-in-party", playerToInvite.getName());
            return;
        }

        if (dungeon.isPlayerOnLockCooldown(playerToInvite.getUniqueId())) {
            United.messenger().send(sender, "player.invite.on-cooldown", playerToInvite.getName(),
                    United.formatter().formatDuration(dungeon.getPlayerRemainingLockCooldown(playerToInvite.getUniqueId())));
            return;
        }

        DungeonController.instance().invitePlayer(dungeon, playerToInvite);
        United.messenger().send(sender, "player.invite.success");
        United.messenger().send(playerToInvite, "player.invite.received", dungeon.getCleanName());

    }

}
