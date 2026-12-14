package org.unitedlands.dungeons.commands.dungeons;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.dungeons.classes.Room;
import org.unitedlands.dungeons.commands.CmdDungeons;
import org.unitedlands.dungeons.managers.DungeonManager;
import org.unitedlands.dungeons.managers.DungeonController;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.utils.United;

@UnitedSubCommand (
    parent = CmdDungeons.class,
    name = "start",
    usage = "/ud start",
    playerOnly = true
)
public class CmdDungeonsStart implements UnitedCommandExecutor {

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        return new ArrayList<>();
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        Player player = (Player) sender;
        var dungeon = DungeonManager.instance().getClosestDungeon(player.getLocation());
        if (dungeon == null) {
            United.messenger().send(sender, "general-errors.no-dungeon-nearby");
            return;
        }

        var room = DungeonManager.instance().getRoomAtLocation(dungeon, player.getLocation());
        if (room == null) {
            United.messenger().send(sender, "general-errors.not-in-room");
            return;
        }

        if (dungeon.isOnCooldown()) {
            United.messenger().send(sender, "player.start.on-cooldown",
                    United.formatter().formatDuration(dungeon.getRemainingCooldown()));
            return;
        }

        if (dungeon.getSession().isLocked()) {
            United.messenger().send(sender, "dungeon.status.locked",
                    United.formatter().formatDuration(dungeon.getSession().getRemainingLockTime()));
            return;
        }

        if (!dungeon.isActive()) {
            United.messenger().send(sender, "player.start.not-active");
            return;
        }

        if (!dungeon.isLockable()) {
            United.messenger().send(sender, "player.start.not-lockable");
            return;
        }

        if (!room.enableLocking()) {
            United.messenger().send(sender, "player.start.room-not-lockable");
            return;
        }

        if (DungeonManager.instance().getPartyDungeon(player) != null) {
            United.messenger().send(sender, "player.start.already-in-party");
            return;
        }

        if (dungeon.isPlayerOnLockCooldown(player.getUniqueId())) {

            United.messenger().send(sender, "player.start.leader-on-cooldown",
                            United.formatter().formatDuration(dungeon.getPlayerRemainingLockCooldown(player.getUniqueId())));
            return;
        }

        for (Room r : dungeon.getRooms()) {
            if (r.mustBeCompleted() && hasObjectives(r)) {
                if (r.isComplete()) {
                    United.messenger().send(sender, "player.start.partly-solved");
                    return;
                }
            }
        }

        DungeonController.instance().lockDungeon(dungeon, player);
    }

    private boolean hasObjectives(Room room) {
        return !room.getSpawners().isEmpty() || !room.getLockChests().isEmpty();
    }

}
