package org.unitedlands.dungeons.listeners;

import java.time.Duration;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.dungeons.events.DungeonCompleteEvent;
import org.unitedlands.dungeons.events.DungeonOpenEvent;
import org.unitedlands.dungeons.events.HighscoreEvent;
import org.unitedlands.dungeons.events.PlayerEnterRoomEvent;
import org.unitedlands.dungeons.events.PlayerExitRoomEvent;
import org.unitedlands.dungeons.managers.EffectsManager;
import org.unitedlands.utils.United;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.Title.Times;

@UnitedListener
public class SelfListener implements Listener {

    @EventHandler
    public void onPlayerEnterRoom(PlayerEnterRoomEvent event) {
        var player = event.getPlayer();
        var dungeon = event.getDungeon();
        var room = event.getRoom();

        if (room.useBossMusic() && !dungeon.isOnCooldown() && !room.isComplete()) {

            var location = new Location(player.getWorld(), room.getBoundingBox().getCenterX(),
                    room.getBoundingBox().getCenterY(), room.getBoundingBox().getCenterZ());

            EffectsManager.instance().playBossMusicForPlayer(player, location);
        }

        if (room.showTitle() && !dungeon.isOnCooldown()) {

            var title = Title.title(
                    Component.text(dungeon.getCleanName()).color(NamedTextColor.DARK_RED),
                    Component.text(room.getCleanName()).color(NamedTextColor.WHITE),
                    Times.times(Duration.ofMillis(1000), Duration.ofMillis(3000), Duration.ofMillis(2000)));

            player.showTitle(title);

            if (!room.useBossMusic())
                player.playSound(player.getLocation(), Sound.AMBIENT_CAVE, 1, 1);
        }

        if (dungeon.isOnCooldown() || dungeon.getSession().isLocked())
            return;

        if (dungeon.isActive() && !dungeon.isOnCooldown() && !dungeon.getSession().isLocked() && room.enableLocking()) {
            United.messenger().send(player, "dungeon.room.lockable");

        } else if (dungeon.requireLock() && !dungeon.getSession().isLocked()) {
            United.messenger().send(player, "dungeon.requires-locking");
        }
    }

    @EventHandler
    public void onPlayerExitRoom(PlayerExitRoomEvent event) {
        var player = event.getPlayer();
        var room = event.getRoom();

        if (room.useBossMusic()) {
            EffectsManager.instance().stopBossMusicForPlayer(player);
        }
    }

    @EventHandler
    public void onDungeonComplete(DungeonCompleteEvent event) {
        var dungeon = event.getDungeon();

        if (dungeon.isPublic()) {
            broadcastFramed("general-broadcasts.dungeon-completed",
                    dungeon.getCleanName(),
                    United.formatter().formatDuration(dungeon.getRemainingCooldown()));
        }

        United.messenger().send(dungeon.getSession().getPlayersInPullout(),
                "dungeon.complete-countdown",
                United.formatter().formatDuration(dungeon.getPulloutTime() * 1000));
    }

    @EventHandler
    public void onDungeonOpen(DungeonOpenEvent event) {
        var dungeon = event.getDungeon();
        if (dungeon.isPublic()) {
            broadcastFramed("general-broadcasts.dungeon-opened",
                    dungeon.getCleanName(),
                    dungeon.getDescription());
        }
    }

    private void broadcastFramed(String path, Object... values) {
        United.messenger().sendFramed(Bukkit.getOnlinePlayers(), path, values);
        United.messenger().sendFramed(Bukkit.getConsoleSender(), path, values);
    }

    @EventHandler
    public void onHighscore(HighscoreEvent event) {

        var dungeon = event.getDungeon();
        var highscore = event.getHighscore();
        var placement = event.getPlacement();

        United.messenger().send(dungeon.getSession().getPlayersInDungeon(),
                "dungeon.new-highscore",
                United.formatter().formatDuration(highscore.getTime()), placement);

    }

}