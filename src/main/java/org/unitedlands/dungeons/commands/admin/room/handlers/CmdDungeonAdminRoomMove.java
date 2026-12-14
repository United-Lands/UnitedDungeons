package org.unitedlands.dungeons.commands.admin.room.handlers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.dungeons.classes.Dungeon;
import org.unitedlands.dungeons.commands.admin.room.CmdDungeonAdminRoom;
import org.unitedlands.dungeons.managers.DungeonManager;
import org.unitedlands.dungeons.utils.DungeonEditor;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.utils.United;

@UnitedSubCommand (
    parent = CmdDungeonAdminRoom.class,
    name = "move",
    usage = "/uda room move <axis> <amount>",
    catchAll = true
)
public class CmdDungeonAdminRoomMove implements UnitedCommandExecutor {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return Arrays.asList("x", "y", "z");
        }
        return new ArrayList<>();
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 2) {
            sendUsage(sender);
            return;
        }

        Player player = (Player) sender;
        Dungeon dungeon = DungeonManager.instance().getEditSessionForPlayer(player.getUniqueId());
        if (dungeon == null) {
            United.messenger().send(sender, "general-errors.no-edit-session");
            return;
        }

        var room = DungeonManager.instance().getRoomAtLocation(dungeon, player.getLocation());
        if (room == null) {
            United.messenger().send(sender, "general-errors.not-in-room");
            return;
        }

        if (dungeon.isActive()) {
            United.messenger().send(sender, "admin.move-while-active");
            return;
        }

        var axis = args[0];
        if (!DungeonEditor.isValidAxis(axis)) {
            United.messenger().send(sender, "general-errors.invalid-axis", axis);
            return;
        }

        Long distance = 0L;

        try {
            distance = Math.round(Double.parseDouble(args[1]));
        } catch (NumberFormatException ex) {
            United.messenger().send(sender, "general-errors.wrong-number-format");
            return;
        }

        if (DungeonEditor.overlapsOtherRoom(dungeon, room, DungeonEditor.getMovedBox(room, axis, distance)))
            United.messenger().send(sender, "admin.room.overlap");

        DungeonEditor.moveRoom(room, axis, distance);

        DungeonManager.instance().saveDungeon(dungeon, sender);

    }

}
