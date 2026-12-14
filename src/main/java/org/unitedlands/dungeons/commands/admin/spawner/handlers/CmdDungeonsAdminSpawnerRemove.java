package org.unitedlands.dungeons.commands.admin.spawner.handlers;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.dungeons.classes.Dungeon;
import org.unitedlands.dungeons.classes.Spawner;
import org.unitedlands.dungeons.commands.admin.spawner.CmdDungeonsAdminSpawner;
import org.unitedlands.dungeons.managers.DungeonManager;
import org.unitedlands.dungeons.utils.DungeonEditor;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.utils.United;

@UnitedSubCommand (
    parent = CmdDungeonsAdminSpawner.class,
    name = "remove",
    usage = "/uda spawner remove"
)
public class CmdDungeonsAdminSpawnerRemove implements UnitedCommandExecutor {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        return new ArrayList<>();
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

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

        Spawner spawner = null;
        for (Spawner s : room.getSpawners()) {
            if (s.getLocation().getBlock().equals(player.getLocation().getBlock())) {
                spawner = s;
            }
        }
        if (spawner == null) {
            United.messenger().send(sender, "admin.spawner.not-found");
            return;
        }

        DungeonEditor.removeSpawner(room, spawner);

        DungeonManager.instance().saveDungeon(dungeon, sender);
    }

}
