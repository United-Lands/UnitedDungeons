package org.unitedlands.dungeons.commands.admin.dungeon.handlers;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.dungeons.classes.Dungeon;
import org.unitedlands.dungeons.commands.admin.dungeon.CmdDungeonAdminDungeon;
import org.unitedlands.dungeons.managers.DungeonManager;
import org.unitedlands.dungeons.managers.DungeonController;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.utils.United;

@UnitedSubCommand (
    parent = CmdDungeonAdminDungeon.class,
    name = "start",
    usage = "/uda dungeon start <dungeon_name>"
)
public class CmdDungeonAdminDungeonStart implements UnitedCommandExecutor {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return DungeonManager.instance().getDungeonNames();
        }

        return new ArrayList<>();
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {
        Dungeon dungeon = null;
        Player player = (Player) sender; 

        if (args.length == 0) {
            dungeon = DungeonManager.instance().getEditSessionForPlayer(player.getUniqueId());
            if (dungeon == null) {
                United.messenger().send(sender, "general-errors.no-edit-session");
                return;
            }
        } else if (args.length == 1) {
            dungeon = DungeonManager.instance().getDungeon(args[0]);
            if (dungeon == null) {
                United.messenger().send(sender, "general-errors.dungeon-not-found");
                return;
            }
        } else {
            sendUsage(sender);
            return;
        }

        if (dungeon.getWarpLocation() == null) {
            United.messenger().send(sender, "admin.dungeon.start.no-warp");
            return;
        }

        if (dungeon.getRooms() == null || dungeon.getRooms().size() == 0) {
            United.messenger().send(sender, "admin.dungeon.start.no-rooms");
            return;
        }

        dungeon.setActive(true);
        DungeonController.instance().reset(dungeon);

        United.messenger().send(sender, "admin.dungeon.start.success");

        DungeonManager.instance().saveDungeon(dungeon, sender);

    }
}
