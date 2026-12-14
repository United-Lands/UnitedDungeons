package org.unitedlands.dungeons.commands.admin.lootchest.handlers;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.dungeons.classes.Dungeon;
import org.unitedlands.dungeons.classes.LootChest;
import org.unitedlands.dungeons.commands.admin.lootchest.CmdDungeonAdminLootChest;
import org.unitedlands.dungeons.managers.DungeonManager;
import org.unitedlands.dungeons.managers.LootChestManager;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.utils.United;

@UnitedSubCommand (
    parent = CmdDungeonAdminLootChest.class,
    name = "create",
    usage = "/uda lootchest create"
)
public class CmdDungeonAdminLootChestCreate implements UnitedCommandExecutor {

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

        if (room.hasBlockObjectAt(player.getLocation().getBlock())) {
            United.messenger().send(sender, "admin.block-occupied");
            return;
        }

        LootChest chest = new LootChest(player.getLocation());
        room.addLootChest(chest);

        LootChestManager.instance().registerLootChest(chest);

        DungeonManager.instance().saveDungeon(dungeon, sender);
    }

}
