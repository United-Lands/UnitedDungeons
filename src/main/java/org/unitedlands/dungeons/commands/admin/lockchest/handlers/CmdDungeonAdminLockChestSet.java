package org.unitedlands.dungeons.commands.admin.lockchest.handlers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.dungeons.classes.Dungeon;
import org.unitedlands.dungeons.classes.LockChest;
import org.unitedlands.dungeons.commands.admin.lockchest.CmdDungeonAdminLockChest;
import org.unitedlands.dungeons.managers.DungeonManager;
import org.unitedlands.dungeons.utils.FieldHelper;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.utils.United;

@UnitedSubCommand (
    parent = CmdDungeonAdminLockChest.class,
    name = "set",
    usage = "/uda lockchest set <property> <value>",
    catchAll = true
)
public class CmdDungeonAdminLockChestSet implements UnitedCommandExecutor {

    private List<String> propertyList = Arrays.asList("requiredItems", "facing");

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

        LockChest chest = null;
        for (LockChest c : room.getLockChests()) {
            if (c.getLocation().getBlock().equals(player.getLocation().getBlock())) {
                chest = c;
            }
        }
        if (chest == null) {
            United.messenger().send(sender, "general-errors.chest-not-found");
            return;
        }

        if (!FieldHelper.setField(sender, chest, args[0], args[1]))
            return;

        DungeonManager.instance().saveDungeon(dungeon, sender);

    }

}
