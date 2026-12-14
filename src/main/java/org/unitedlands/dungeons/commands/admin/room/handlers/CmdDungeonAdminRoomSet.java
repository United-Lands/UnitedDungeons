package org.unitedlands.dungeons.commands.admin.room.handlers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.dungeons.classes.Dungeon;
import org.unitedlands.dungeons.classes.Room;
import org.unitedlands.dungeons.commands.admin.room.CmdDungeonAdminRoom;
import org.unitedlands.dungeons.managers.DungeonManager;
import org.unitedlands.dungeons.utils.FieldHelper;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.utils.United;

@UnitedSubCommand (
    parent = CmdDungeonAdminRoom.class,
    name = "set",
    usage = "/uda room set <property> <value>",
    catchAll = true
)
public class CmdDungeonAdminRoomSet implements UnitedCommandExecutor {

    private List<String> propertyList = Arrays.asList("name", "enableLocking", "mustBeCompleted", "showTitle",
            "useBossMusic", "needsOtherRoomCompleted");

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1)
            return propertyList;
        return new ArrayList<>();
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 2) {
            sendUsage(sender);
            return;
        }

        if (!propertyList.contains(args[0])) {
            United.messenger().send(sender, "general-errors.unknown-property", args[0]);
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

        if (args[0].equals("name")) {
            if (!handleSetName(sender, dungeon, room, args[1].trim()))
                return;
        } else if (args[0].equals("needsOtherRoomCompleted")) {
            if (!handleSetNeedsOtherRoom(sender, dungeon, room, args[1].trim()))
                return;
        } else if (!FieldHelper.setField(sender, room, args[0], args[1])) {
            return;
        }

        DungeonManager.instance().saveDungeon(dungeon, sender);

    }

    private boolean handleSetNeedsOtherRoom(CommandSender sender, Dungeon dungeon, Room room, String name) {
        if (name.equalsIgnoreCase("NULL")) {
            room.setNeedsOtherRoomCompleted(null);
            return true;
        }

        var requiredRoom = dungeon.getRoom(name);
        if (requiredRoom == null) {
            United.messenger().send(sender, "admin.room.unknown-room", name);
            return false;
        }

        Set<Room> visited = new HashSet<>();
        var current = requiredRoom;
        while (current != null && visited.add(current)) {
            if (current.equals(room)) {
                United.messenger().send(sender, "admin.room.circular-requirement", name);
                return false;
            }
            var next = current.getNeedsOtherRoomCompleted();
            current = next == null ? null : dungeon.getRoom(next);
        }

        room.setNeedsOtherRoomCompleted(requiredRoom.getName());
        return true;
    }

    private boolean handleSetName(CommandSender sender, Dungeon dungeon, Room room, String name) {
        if (Room.isReservedName(name)) {
            United.messenger().send(sender, "admin.room.invalid-name", name);
            return false;
        }

        var existingRoom = dungeon.getRoom(name);
        if (existingRoom != null && !existingRoom.equals(room)) {
            United.messenger().send(sender, "admin.room.name-taken");
            return false;
        }

        var oldName = room.getName();
        room.setName(name);

        if (oldName != null) {
            for (Room otherRoom : dungeon.getRooms()) {
                if (oldName.equals(otherRoom.getNeedsOtherRoomCompleted()))
                    otherRoom.setNeedsOtherRoomCompleted(name);
            }
        }
        return true;
    }

}
