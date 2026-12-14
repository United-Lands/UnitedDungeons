package org.unitedlands.dungeons.commands.admin.barrier.handlers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.dungeons.classes.Barrier;
import org.unitedlands.dungeons.classes.configs.UnitedDungeonsConfig;
import org.unitedlands.dungeons.classes.Dungeon;
import org.unitedlands.dungeons.commands.admin.barrier.CmdDungeonAdminBarrier;
import org.unitedlands.dungeons.managers.DungeonManager;
import org.unitedlands.dungeons.utils.FieldHelper;
import org.unitedlands.dungeons.utils.Validation;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.utils.United;

@UnitedSubCommand (
    parent = CmdDungeonAdminBarrier.class,
    name = "set",
    usage = "/uda barrier set <property> <value>",
    catchAll = true
)
public class CmdDungeonAdminBarrierSet implements UnitedCommandExecutor {

    private List<String> propertyList = Arrays.asList("material", "height", "inverse", "triggerChance", "facing");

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

        Barrier barrier = null;
        for (Barrier b : room.getBarriers()) {
            if (b.getLocation().getBlock().equals(player.getLocation().getBlock())) {
                barrier = b;
            }
        }
        if (barrier == null) {
            United.messenger().send(sender, "admin.barrier.not-found");
            return;
        }

        if (args[0].equals("material")) {
            if (!handleSetMaterial(sender, barrier, args[1].trim()))
                return;
        } else if (args[0].equals("height")) {
            if (!handleSetHeight(sender, barrier, args[1].trim()))
                return;
        } else if (!FieldHelper.setField(sender, barrier, args[0], args[1])) {
            return;
        }

        DungeonManager.instance().saveDungeon(dungeon, sender);
    }

    private boolean handleSetMaterial(CommandSender sender, Barrier barrier, String value) {
        var material = Validation.parseBlockMaterial(value);
        if (material == null) {
            United.messenger().send(sender, "general-errors.invalid-block-material", value);
            return false;
        }

        barrier.setMaterial(material.name());
        return true;
    }

    private boolean handleSetHeight(CommandSender sender, Barrier barrier, String value) {
        int height;
        try {
            height = Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            United.messenger().send(sender, "general-errors.wrong-number-format");
            return false;
        }

        if (barrier.getMaxHeight() == null)
            barrier.setMaxHeight(UnitedDungeonsConfig.get().general().maxBarrierHeight());

        if (height < 1 || height > barrier.getMaxHeight()) {
            United.messenger().send(sender, "admin.barrier.invalid-height", String.valueOf(barrier.getMaxHeight()));
            return false;
        }

        barrier.setHeight(height);
        return true;
    }

}
