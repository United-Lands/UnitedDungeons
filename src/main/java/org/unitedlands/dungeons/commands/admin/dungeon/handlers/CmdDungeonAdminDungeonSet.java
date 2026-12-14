package org.unitedlands.dungeons.commands.admin.dungeon.handlers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.dungeons.classes.Dungeon;
import org.unitedlands.dungeons.classes.Room;
import org.unitedlands.dungeons.commands.admin.dungeon.CmdDungeonAdminDungeon;
import org.unitedlands.dungeons.events.DungeonUpdatedEvent;
import org.unitedlands.dungeons.managers.DungeonManager;
import org.unitedlands.dungeons.utils.FieldHelper;
import org.unitedlands.dungeons.utils.DungeonEditor;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.utils.United;

@UnitedSubCommand (
    parent = CmdDungeonAdminDungeon.class,
    name = "set",
    usage = "/uda dungeon set <property> <value>",
    catchAll = true
)
public class CmdDungeonAdminDungeonSet implements UnitedCommandExecutor {

    private final List<String> propertyList = List.of("location", "warp", "isPublic", "isLockable", "name",
            "pulloutTime", "cooldownTime", "lockTime", "ticksBeforeSleep", "disableElytra",
            "disableEnderpearls", "disableWindcharge", "playerDetectionRange", "requireLock", "scaleMobLevels");
    private final List<String> multiWordPropertyList = List.of("description");

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            var fullList = new ArrayList<String>(propertyList);
            fullList.addAll(multiWordPropertyList);
            return fullList;
        }
        return new ArrayList<>();
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {
        if (args.length == 0) {
            sendUsage(sender);
            return;
        }

        if (!propertyList.contains(args[0]) && !multiWordPropertyList.contains(args[0])) {
            United.messenger().send(sender, "general-errors.unknown-property", args[0]);
            return;
        }

        Player player = (Player) sender;
        Dungeon dungeon = DungeonManager.instance().getEditSessionForPlayer(player.getUniqueId());
        if (dungeon == null) {
            United.messenger().send(sender, "general-errors.no-edit-session");
            return;
        }

        if (args[0].equals("location")) {
            handleSetLocation(player, dungeon);
        } else if (args[0].equals("warp")) {
            handleSetWarp(player, dungeon);
        } else if (args[0].equals("name")) {
            handleSetName(player, dungeon, args);
        } else {
            handleSetField(player, dungeon, args);
        }
    }

    private void handleSetField(Player player, Dungeon dungeon, String[] args) {
        if (args.length < 2) {
            sendUsage(player);
            return;
        }

        var value = multiWordPropertyList.contains(args[0])
                ? String.join(" ", Arrays.copyOfRange(args, 1, args.length))
                : args[1];
        if (!FieldHelper.setField(player, dungeon, args[0], value))
            return;

        saveDungeon(player, dungeon);

        if (args[0].equals("description"))
            (new DungeonUpdatedEvent(dungeon)).callEvent();
    }

    private void handleSetName(Player player, Dungeon dungeon, String[] args) {
        if (args.length != 2) {
            sendUsage(player);
            return;
        }

        var name = args[1].trim();
        if (DungeonManager.instance().isReservedDungeonName(name)) {
            United.messenger().send(player, "admin.dungeon.set.invalid-name", name);
            return;
        }

        var existingDungeon = DungeonManager.instance().getDungeon(name);
        if (existingDungeon != null && existingDungeon != dungeon) {
            United.messenger().send(player, "admin.dungeon.set.name-taken");
            return;
        }

        DungeonManager.instance().renameDungeon(dungeon, name);

        saveDungeon(player, dungeon);

        (new DungeonUpdatedEvent(dungeon)).callEvent();
    }

    private void handleSetWarp(Player player, Dungeon dungeon) {

        var room = DungeonManager.instance().getRoomAtLocation(dungeon, player.getLocation());
        if (room != null) {
            United.messenger().send(player, "admin.dungeon.set.in-room");
            return;
        }

        dungeon.setWarpLocation(player.getLocation());

        saveDungeon(player, dungeon);
    }

    private void handleSetLocation(Player player, Dungeon dungeon) {

        if (dungeon.isActive()) {
            United.messenger().send(player, "admin.move-while-active");
            return;
        }

        if (!Objects.equals(dungeon.getLocation().getWorld(), player.getWorld())) {
            United.messenger().send(player, "admin.dungeon.set.other-world");
            return;
        }

        var oldLocation = dungeon.getLocation().clone();
        var newLocation = player.getLocation().getBlock().getLocation().add(0.5, 0.5, 0.5);
        
        var delta = newLocation.subtract(oldLocation);
        for (Room room : dungeon.getRooms()) {
            DungeonEditor.shiftRoom(room, delta);
        }

        dungeon.setLocation(player.getLocation());

        saveDungeon(player, dungeon);
    }

    private void saveDungeon(Player player, Dungeon dungeon) {
        DungeonManager.instance().saveDungeon(dungeon, player);
    }

}
