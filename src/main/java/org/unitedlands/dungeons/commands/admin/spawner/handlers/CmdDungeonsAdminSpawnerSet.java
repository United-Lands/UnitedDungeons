package org.unitedlands.dungeons.commands.admin.spawner.handlers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.dungeons.classes.Dungeon;
import org.unitedlands.dungeons.classes.Spawner;
import org.unitedlands.dungeons.commands.admin.spawner.CmdDungeonsAdminSpawner;
import org.unitedlands.dungeons.managers.DungeonManager;
import org.unitedlands.UnitedLib;
import org.unitedlands.dungeons.utils.FieldHelper;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.utils.United;

@UnitedSubCommand (
    parent = CmdDungeonsAdminSpawner.class,
    name = "set",
    usage = "/uda spawner set <property> <value>"
)
public class CmdDungeonsAdminSpawnerSet implements UnitedCommandExecutor {


    private List<String> propertyList = Arrays.asList("mobType", "maxMobs", "spawnFrequency", "radius", "isGroupSpawn",
            "killsToComplete");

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

        if (args[0].equals("mobType")) {
            if (!handleSetMobType(sender, spawner, args[1].trim()))
                return;
        } else if (!FieldHelper.setField(sender, spawner, args[0], args[1])) {
            return;
        }

        DungeonManager.instance().saveDungeon(dungeon, sender);
    }

    private boolean handleSetMobType(CommandSender sender, Spawner spawner, String mobType) {
        var mobFactory = UnitedLib.getInstance().getMobFactory();
        if (mobFactory.isValidMobType(mobType)) {
            spawner.setMobType(mobType);
            return true;
        }

        var upperCaseMobType = mobType.toUpperCase(Locale.ROOT);
        if (mobFactory.isValidMobType(upperCaseMobType)) {
            spawner.setMobType(upperCaseMobType);
            return true;
        }

        United.messenger().send(sender, "admin.spawner.invalid-mob-type", mobType);
        return false;
    }

}
