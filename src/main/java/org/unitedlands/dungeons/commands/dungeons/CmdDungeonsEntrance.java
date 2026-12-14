package org.unitedlands.dungeons.commands.dungeons;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.dungeons.UnitedDungeons;
import org.unitedlands.dungeons.commands.CmdDungeons;
import org.unitedlands.dungeons.managers.DungeonManager;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.utils.United;

@UnitedSubCommand (
    parent = CmdDungeons.class,
    name = "entrance",
    usage = "/ud entrance",
    playerOnly = true
)
public class CmdDungeonsEntrance implements UnitedCommandExecutor {

    private static final Set<UUID> pendingTeleports = new HashSet<>();

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        return new ArrayList<>();
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        if (args.length != 0) {
            sendUsage(sender);
            return;
        }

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

        var warpLocation = dungeon.getWarpLocation();
        if (warpLocation == null) {
            United.messenger().send(sender, "player.entrance.no-warp");
            return;
        }

        var playerId = player.getUniqueId();
        if (!pendingTeleports.add(playerId)) {
            United.messenger().send(sender, "player.entrance.already-teleporting");
            return;
        }

        United.messenger().send(sender, "player.entrance.teleport");

        new BukkitRunnable() {
            int counter = 0;
            int maxExecutions = 3;

            Location startBlock = player.getLocation().getBlock().getLocation();

            @Override
            public void cancel() {
                pendingTeleports.remove(playerId);
                super.cancel();
            }

            @Override
            public void run() {
                if (!player.isOnline()) {
                    this.cancel();
                    return;
                }

                if (!player.getLocation().getBlock().getLocation().equals(startBlock)) {
                    United.messenger().send(sender, "player.entrance.cancelled");
                    this.cancel();
                    return;
                }

                counter++;

                if (counter > maxExecutions) {
                    this.cancel();
                    player.teleport(warpLocation);
                    player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
                    return;
                }

                United.messenger().send(sender, "player.entrance.countdown", maxExecutions - counter + 1);
            }
        }.runTaskTimer(UnitedDungeons.instance(), 0L, 20L);
        return;

    }

}
