package org.unitedlands.dungeons.commands.admin.lootchest.handlers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.dungeons.classes.Dungeon;
import org.unitedlands.dungeons.classes.LootChest;
import org.unitedlands.dungeons.commands.admin.lootchest.CmdDungeonAdminLootChest;
import org.unitedlands.dungeons.managers.DungeonManager;
import org.unitedlands.dungeons.utils.FieldHelper;
import org.unitedlands.dungeons.utils.Validation;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.utils.United;

@UnitedSubCommand (
    parent = CmdDungeonAdminLootChest.class,
    name = "set",
    usage = "/uda lootchest set <property> <value>"
)
public class CmdDungeonAdminLootChestSet implements UnitedCommandExecutor {

    private List<String> propertyList = Arrays.asList("randomLoot", "randomLootCount", "loot", "material", "facing", "randomLootPerPlayer");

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

        LootChest chest = null;
        for (LootChest c : room.getLootChests()) {
            if (c.getLocation().getBlock().equals(player.getLocation().getBlock())) {
                chest = c;
            }
        }
        if (chest == null) {
            United.messenger().send(sender, "general-errors.chest-not-found");
            return;
        }

        if (args[0].equals("material")) {
            if (!handleSetMaterial(sender, chest, args[1].trim()))
                return;
        } else if (!FieldHelper.setField(sender, chest, args[0], args[1])) {
            return;
        }

        DungeonManager.instance().saveDungeon(dungeon, sender);
    }

    private boolean handleSetMaterial(CommandSender sender, LootChest chest, String value) {
        if (value.equalsIgnoreCase("NULL")) {
            chest.setMaterial(null);
            return true;
        }

        var material = Validation.parseBlockMaterial(value);
        if (material == null) {
            United.messenger().send(sender, "general-errors.invalid-block-material", value);
            return false;
        }

        chest.setMaterial(material.name());
        return true;
    }

}
