package org.unitedlands.dungeons.commands.dungeons;

import java.util.ArrayList;
import java.util.List;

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
    name = "leave",
    usage = "/ud leave",
    playerOnly = true
)
public class CmdDungeonsLeave implements UnitedCommandExecutor {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        return new ArrayList<>();
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        Player player = (Player) sender;
        var dungeon = DungeonManager.instance().getClosestDungeon(player.getLocation());
        if (dungeon == null) {
            United.messenger().send(sender, "general-errors.no-dungeon-nearby");
            return;
        }

        if (!dungeon.getSession().isLocked()) {
            United.messenger().send(sender, "general-errors.dungeon-not-locked");
            return;
        }

        if (!dungeon.getSession().isPlayerLocked(player)) {
            United.messenger().send(sender, "general-errors.not-in-party");
            return;
        }

        DungeonController.instance().removeLockedPlayer(dungeon, player);
        United.messenger().send(sender, "player.leave.success");

    }

}
