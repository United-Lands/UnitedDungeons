package org.unitedlands.dungeons.commands.admin.barrier.handlers;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.dungeons.classes.configs.UnitedDungeonsConfig;
import org.unitedlands.dungeons.classes.Barrier;
import org.unitedlands.dungeons.classes.Dungeon;
import org.unitedlands.dungeons.commands.admin.barrier.CmdDungeonAdminBarrier;
import org.unitedlands.dungeons.managers.DungeonManager;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.utils.United;

@UnitedSubCommand (
    parent = CmdDungeonAdminBarrier.class,
    name = "create",
    usage = "/uda barrier create"
)
public class CmdDungeonAdminBarrierCreate implements UnitedCommandExecutor {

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

        Barrier barrier = new Barrier(player.getLocation(), UnitedDungeonsConfig.get().general().maxBarrierHeight());

        room.addBarrier(barrier);

        DungeonManager.instance().saveDungeon(dungeon, sender);
    }

}
