package org.unitedlands.dungeons.managers;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.BoundingBox;
import org.unitedlands.dungeons.UnitedDungeons;
import org.unitedlands.dungeons.classes.Dungeon;
import org.unitedlands.dungeons.classes.HighScore;
import org.unitedlands.dungeons.classes.PlayerLockCooldown;
import org.unitedlands.dungeons.classes.Room;
import org.unitedlands.dungeons.classes.Spawner;
import org.unitedlands.dungeons.classes.configs.UnitedDungeonsConfig;
import org.unitedlands.dungeons.events.DungeonCompleteEvent;
import org.unitedlands.dungeons.events.DungeonOpenEvent;
import org.unitedlands.dungeons.events.DungeonUpdatedEvent;
import org.unitedlands.dungeons.events.HighscoreEvent;
import org.unitedlands.dungeons.events.PlayerEnterDungeonEvent;
import org.unitedlands.dungeons.events.PlayerEnterRoomEvent;
import org.unitedlands.dungeons.events.PlayerExitDungeonEvent;
import org.unitedlands.dungeons.events.PlayerExitRoomEvent;
import org.unitedlands.dungeons.utils.DungeonEditor;
import org.unitedlands.utils.United;

public class DungeonController {

    private static DungeonController instance;

    public static DungeonController instance() {
        return instance;
    }

    private BukkitTask dungeonCheckerTask;

    public DungeonController() {
        instance = this;
    }

    // #region Checks

    public void startChecks() {

        United.logger().info("Starting dungeon checks...");

        if (dungeonCheckerTask != null)
            dungeonCheckerTask.cancel();

        var frequency = UnitedDungeonsConfig.get().general().tickFrequency();
        if (frequency < 50L) {
            United.logger().warning("tick-frequency is set to " + frequency
                    + "ms, which is below the minimum of 50ms. Using 50ms instead.");
            frequency = 50L;
        }
        long periodTicks = Math.max(1L, Math.round(frequency / 50.0));

        dungeonCheckerTask = new BukkitRunnable() {
            @Override
            public void run() {
                for (Dungeon dungeon : DungeonManager.instance().getDungeons())
                    tick(dungeon);

                MobManager.instance().pruneMobs();
            }
        }.runTaskTimer(UnitedDungeons.instance(), 0L, periodTicks);
    }

    public void stopChecks() {
        United.logger().info("Clearing dungeon mobs...");
        for (Dungeon dungeon : DungeonManager.instance().getDungeons()) {
            for (Spawner s : dungeon.getSpawners()) {
                MobManager.instance().removeAllSpawnerMobs(s);
            }
        }
        United.logger().info("Stopping dungeon checks...");
        if (dungeonCheckerTask != null) {
            dungeonCheckerTask.cancel();
            dungeonCheckerTask = null;
        }
    }

    private void tick(Dungeon dungeon) {

        if (!dungeon.isActive())
            return;

        var session = dungeon.getSession();

        checkPlayerProximity(dungeon);
        checkCooldown(dungeon);
        checkPlayerLockCooldowns(dungeon);

        if (!session.isSleeping()) {
            checkPlayerActivity(dungeon);
            if (dungeon.isOnCooldown())
                return;
            checkLock(dungeon);
            if (dungeon.requireLock() && !session.isLocked())
                return;
            checkRooms(dungeon);
        } else {
            if (dungeon.isOnCooldown())
                return;
            var autoResetTime = UnitedDungeonsConfig.get().general().autoResetTime();
            if (autoResetTime != -1L && session.isDirty()) {
                if (System.currentTimeMillis() - session.getSleepStartTime() > autoResetTime * 1000L) {
                    autoReset(dungeon);
                }
            }
        }
    }

    private void checkPlayerProximity(Dungeon dungeon) {
        var session = dungeon.getSession();
        var location = dungeon.getLocation();
        var range = dungeon.getPlayerDetectionRange();

        boolean playerNearby = false;

        World world = location.getWorld();
        BoundingBox detectionBox = dungeon.getRoomBounds();
        if (detectionBox == null)
            detectionBox = BoundingBox.of(location, 0, 0, 0);
        detectionBox.expand(range);

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.getWorld().equals(world))
                continue;

            if (!detectionBox.contains(player.getX(), player.getY(), player.getZ()))
                continue;

            playerNearby = true;
            break;
        }

        if (!playerNearby) {
            if (session.getTicksWithoutPlayers() < Integer.MAX_VALUE)
                session.setTicksWithoutPlayers(session.getTicksWithoutPlayers() + 1);
            if (session.getTicksWithoutPlayers() >= dungeon.getTicksBeforeSleep() && !session.isSleeping()) {
                United.logger().info("Dungeon " + dungeon.getName() + " going to sleep.");
                session.setSleeping(true);
                session.setSleepStartTime(System.currentTimeMillis());
            }
        } else {
            session.setTicksWithoutPlayers(0);
            if (session.isSleeping()) {
                United.logger().info("Dungeon " + dungeon.getName() + " waking up.");
                session.setSleeping(false);
                session.setSleepStartTime(0L);
            }
        }
    }

    private void checkPlayerActivity(Dungeon dungeon) {

        var session = dungeon.getSession();

        updatePlayersInDungeon(dungeon);

        if (session.isLocked()) {
            for (Player player : session.getPlayersInDungeon()) {
                if (player.hasPermission("united.dungeons.admin"))
                    continue;
                if (!session.isPlayerLocked(player)) {
                    player.teleport(dungeon.getWarpLocation(), TeleportCause.SPECTATE);
                    United.messenger().send(player, "dungeon.status.locked",
                            United.formatter().formatDuration(session.getRemainingLockTime()));
                }
            }
        }
        if (dungeon.isOnCooldown()) {
            for (Player player : session.getPlayersInDungeon()) {
                if (player.hasPermission("united.dungeons.admin"))
                    continue;
                if (!session.isPlayerInPullout(player)) {
                    player.teleport(dungeon.getWarpLocation(), TeleportCause.SPECTATE);
                    United.messenger().send(player, "dungeon.status.cooldown",
                            United.formatter().formatDuration(dungeon.getRemainingCooldown()));
                }
            }
        }

        var rooms = dungeon.getRooms();
        for (var room : rooms) {
            if (room.getPlayersInRoom().isEmpty())
                continue;

            var needsOtherRoom = room.getNeedsOtherRoomCompleted();
            if (needsOtherRoom == null || needsOtherRoom.isEmpty())
                continue;

            var otherRoom = rooms.stream().filter(r -> r.getName().equals(needsOtherRoom)).findFirst().orElse(null);
            if (otherRoom == null || otherRoom.isComplete())
                continue;

            for (Player player : room.getPlayersInRoom()) {
                if (player.hasPermission("united.dungeons.admin"))
                    continue;
                player.teleport(dungeon.getWarpLocation(), TeleportCause.SPECTATE);
                United.messenger().send(player, "dungeon.room.forbidden");
                United.logger().error("ERR-ROOM-FORBIDDEN: Player " + player.getName() + " has entered room "
                        + room.getName() + " in dungeon " + dungeon.getName() + " in an unintended way.");
            }
        }
    }

    private void updatePlayersInDungeon(Dungeon dungeon) {

        var session = dungeon.getSession();

        updatePlayersInRooms(dungeon);

        Set<Player> currentPlayersInDungeon = dungeon.getRooms().stream().flatMap(r -> r.getPlayersInRoom().stream())
                .collect(Collectors.toSet());

        if (!dungeon.isOnCooldown()) {
            var pastPlayers = new HashSet<>(session.getPlayersInDungeon());
            pastPlayers.removeAll(currentPlayersInDungeon);
            for (Player player : pastPlayers) {
                (new PlayerExitDungeonEvent(dungeon, player)).callEvent();
            }

            var newPlayers = new HashSet<>(currentPlayersInDungeon);
            newPlayers.removeAll(session.getPlayersInDungeon());
            for (Player player : newPlayers) {
                (new PlayerEnterDungeonEvent(dungeon, player)).callEvent();
            }
        }

        session.setPlayersInDungeon(currentPlayersInDungeon);

        if (!currentPlayersInDungeon.isEmpty())
            session.setDirty(true);
    }

    private void updatePlayersInRooms(Dungeon dungeon) {

        World world = dungeon.getLocation().getWorld();
        var uncheckedOnlinePlayers = new HashSet<Player>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getWorld().equals(world))
                uncheckedOnlinePlayers.add(player);
        }

        for (Room room : dungeon.getRooms()) {

            Set<Player> currentPlayersInRoom = new HashSet<>();
            for (Player player : uncheckedOnlinePlayers) {
                // Ignore mods / admins that might watch in spectator mode
                if (player.getGameMode() == GameMode.SPECTATOR)
                    continue;
                var ploc = player.getLocation();
                if (room.getBoundingBox().contains(ploc.getX(), ploc.getY(), ploc.getZ())) {
                    currentPlayersInRoom.add(player);
                }
            }

            Set<Player> pastPlayersInRoom = new HashSet<>(room.getPlayersInRoom());
            pastPlayersInRoom.removeAll(currentPlayersInRoom);
            for (Player pastPlayer : pastPlayersInRoom) {
                (new PlayerExitRoomEvent(dungeon, room, pastPlayer)).callEvent();
            }

            Set<Player> newPlayersInRoom = new HashSet<>(currentPlayersInRoom);
            newPlayersInRoom.removeAll(room.getPlayersInRoom());
            for (Player newPlayer : newPlayersInRoom) {
                (new PlayerEnterRoomEvent(dungeon, room, newPlayer)).callEvent();
            }

            room.setPlayersInRoom(currentPlayersInRoom);

            uncheckedOnlinePlayers.removeAll(currentPlayersInRoom);
        }
    }

    private void checkRooms(Dungeon dungeon) {
        boolean allRoomsComplete = true;
        boolean hasRequiredRoom = false;
        for (var room : dungeon.getRooms()) {
            if (room.mustBeCompleted())
                hasRequiredRoom = true;
            if (room.isComplete())
                continue;
            if (!room.getPlayersInRoom().isEmpty()) {

                // Spawner checks
                boolean allSpawnersComplete = true;
                for (Spawner spawner : room.getSpawners()) {
                    spawner.checkCompletion();
                    allSpawnersComplete = allSpawnersComplete && spawner.isComplete();
                    if (!spawner.isComplete() && spawner.isPlayerNearby()) {
                        spawner.prepareSpawn(dungeon);
                    }
                }

                // Lock chests checks
                boolean allLockChestsComplete = true;
                for (var lockChest : room.getLockChests()) {
                    lockChest.checkCompletion();
                    allLockChestsComplete = allLockChestsComplete && lockChest.isComplete();
                }

                if ((room.mustBeCompleted() || room.hasObjectives()) && allSpawnersComplete && allLockChestsComplete)
                    room.complete();

            }
            allRoomsComplete = allRoomsComplete && (room.isComplete() || !room.mustBeCompleted());
        }

        if (hasRequiredRoom && allRoomsComplete)
            complete(dungeon);
    }

    private void checkCooldown(Dungeon dungeon) {
        if (!dungeon.isOnCooldown())
            return;

        if (dungeon.getRemainingCooldown() <= 0) {
            reset(dungeon);
        }
    }

    private void checkLock(Dungeon dungeon) {
        var session = dungeon.getSession();
        if (!session.isLocked())
            return;

        if (session.getRemainingLockTime() <= 0) {

            United.messenger().send(session.getLockedPlayers(), "dungeon.status.lock-expired",
                    dungeon.getCleanName());

            endFailedLock(dungeon);
        }
    }

    private void checkPlayerLockCooldowns(Dungeon dungeon) {
        if (dungeon.removeExpiredPlayerLockCooldowns())
            DungeonManager.instance().saveDungeon(dungeon);
    }

    // #endregion

    // #region Party

    public void lockDungeon(Dungeon dungeon, Player lockingPlayer) {

        var session = dungeon.getSession();

        if (session.isLocked() || dungeon.isOnCooldown() || !dungeon.isActive())
            return;

        updatePlayersInDungeon(dungeon);

        if (!session.isPlayerInDungeon(lockingPlayer)) {
            United.messenger().send(lockingPlayer, "general-errors.not-in-room");
            return;
        }

        var validPlayersForLocking = new HashSet<Player>();
        for (Player player : session.getPlayersInDungeon()) {
            if (DungeonManager.instance().getPartyDungeon(player) != null) {
                United.messenger().send(player, "dungeon.party.already-in-other-party");
            } else if (!dungeon.isPlayerOnLockCooldown(player.getUniqueId())) {
                validPlayersForLocking.add(player);
            } else {
                United.messenger().send(player, "dungeon.party.still-on-lock-cooldown",
                        United.formatter().formatDuration(dungeon.getPlayerRemainingLockCooldown(player.getUniqueId())));
            }
        }

        if (validPlayersForLocking.isEmpty()) {
            return;
        }

        session.lock(validPlayersForLocking.stream().map(Player::getUniqueId).collect(Collectors.toSet()));
        session.setPartyLeader(lockingPlayer.getUniqueId());

        for (Player player : validPlayersForLocking) {
            dungeon.addPlayerLockCooldown(new PlayerLockCooldown(System.currentTimeMillis(), player.getUniqueId()));
        }
        United.messenger().send(validPlayersForLocking, "dungeon.status.lock",
                United.formatter().formatDuration(session.getRemainingLockTime()));

        DungeonManager.instance().saveDungeon(dungeon);

        (new DungeonUpdatedEvent(dungeon)).callEvent();
    }

    public void invitePlayer(Dungeon dungeon, Player player) {
        var session = dungeon.getSession();
        if (!session.isLocked())
            return;

        session.addLockedPlayer(player.getUniqueId());
        dungeon.addPlayerLockCooldown(new PlayerLockCooldown(System.currentTimeMillis(), player.getUniqueId()));

        DungeonManager.instance().saveDungeon(dungeon);
    }

    public void removeLockedPlayer(Dungeon dungeon, Player player) {
        var session = dungeon.getSession();
        if (!session.isLocked())
            return;

        session.removeLockedPlayer(player.getUniqueId());

        var remaining = session.getLockedPlayerIds();
        if (session.isPartyLeader(player) && !remaining.isEmpty()) {
            session.setPartyLeader(remaining.stream().findFirst().get());
            United.messenger().send(session.getLockedPlayers(), "dungeon.party.new-leader",
                    session.getPartyLeaderName());
        }

        if (remaining.isEmpty())
            endFailedLock(dungeon);
    }

    private void endFailedLock(Dungeon dungeon) {
        if (dungeon.requireLock())
            reset(dungeon);
        else
            resetLock(dungeon);
    }

    private void resetLock(Dungeon dungeon) {
        var session = dungeon.getSession();
        var wasLocked = session.isLocked();
        session.clearLock();

        if (wasLocked)
            (new DungeonUpdatedEvent(dungeon)).callEvent();
    }

    // #endregion

    // #region Completion and resets

    public void complete(Dungeon dungeon) {

        var session = dungeon.getSession();

        updateHighscores(dungeon);

        var pullout = session.getPlayersInDungeon().stream().map(Player::getUniqueId)
                .collect(Collectors.toCollection(HashSet::new));
        pullout.addAll(session.getLockedPlayerIds());
        session.setPlayersInPullout(pullout);

        Collection<Player> completingPlayers = new ArrayList<>();
        if (session.isLocked() && !session.getLockedPlayerIds().isEmpty()) {
            completingPlayers = session.getLockedPlayers();
        } else if (!session.getPlayersInDungeon().isEmpty()) {
            completingPlayers = new ArrayList<>(session.getPlayersInDungeon());
        }

        dungeon.startCooldown();

        (new DungeonCompleteEvent(dungeon, completingPlayers)).callEvent();

        Bukkit.getScheduler().runTaskLater(UnitedDungeons.instance(), () -> {
            session.setPlayersInPullout(new HashSet<>());
        }, dungeon.getPulloutTime() * 20L);

        resetLock(dungeon);

        DungeonManager.instance().saveDungeon(dungeon);
    }

    private void updateHighscores(Dungeon dungeon) {
        var session = dungeon.getSession();

        if (!session.isLocked() || session.getLockStartTime() == 0)
            return;

        if (session.getLockedPlayerIds().isEmpty())
            return;

        long timeToCompletion = System.currentTimeMillis() - session.getLockStartTime();
        String playerNames = String.join(", ", session.getLockedPlayerNames());

        var newHighscore = new HighScore(timeToCompletion, playerNames);
        var highscores = dungeon.getHighscores();

        int index = Collections.binarySearch(highscores, newHighscore, Comparator.comparingLong(h -> h.getTime()));
        if (index < 0)
            index = -index - 1;
        highscores.add(index, newHighscore);

        if (index <= 4) {
            (new HighscoreEvent(dungeon, newHighscore, index + 1)).callEvent();
        }

        if (highscores.size() > 5) {
            highscores.remove(highscores.size() - 1);
        }

        DungeonManager.instance().saveDungeon(dungeon);
    }

    public void reset(Dungeon dungeon) {

        resetWorldState(dungeon);

        if (dungeon.isActive()) {
            (new DungeonOpenEvent(dungeon)).callEvent();
        } else {
            (new DungeonUpdatedEvent(dungeon)).callEvent();
        }

        United.logger().info("Dungeon " + dungeon.getName() + " reset");
    }

    public void restoreAfterLoad(Dungeon dungeon) {

        var remainingCooldown = dungeon.getRemainingCooldown();
        if (remainingCooldown <= 0) {
            reset(dungeon);
            return;
        }

        var savedCooldownStart = dungeon.getCooldownStart();
        resetWorldState(dungeon);
        dungeon.startCooldown(savedCooldownStart);

        (new DungeonUpdatedEvent(dungeon)).callEvent();

        United.logger().info("Dungeon " + dungeon.getName() + " restored on cooldown ("
                + United.formatter().formatDuration(remainingCooldown) + " remaining)");
    }

    private void resetWorldState(Dungeon dungeon) {

        var session = dungeon.getSession();

        for (Spawner s : dungeon.getSpawners()) {
            MobManager.instance().removeAllSpawnerMobs(s);
        }

        dungeon.clearCooldown();

        resetLock(dungeon);

        for (Room room : dungeon.getRooms()) {
            room.reset();
        }

        for (var player : session.getPlayersInDungeon()) {
            if (player.hasPermission("united.dungeons.admin"))
                continue;
            player.teleport(dungeon.getWarpLocation());
            United.messenger().send(player, "dungeon.reset-teleport");
        }
        session.setPlayersInDungeon(new ArrayList<>());
        session.setDirty(false);
    }

    public void teardown(Dungeon dungeon) {

        var session = dungeon.getSession();

        resetLock(dungeon);

        for (Room room : dungeon.getRooms()) {
            DungeonEditor.clearRoom(room);
        }

        var warpLocation = dungeon.getWarpLocation();
        if (warpLocation != null) {
            for (var player : session.getPlayersInDungeon()) {
                if (player.hasPermission("united.dungeons.admin"))
                    continue;
                player.teleport(warpLocation);
                United.messenger().send(player, "dungeon.reset-teleport");
            }
        }
        session.setPlayersInDungeon(new ArrayList<>());

        United.logger().info("Dungeon " + dungeon.getName() + " torn down");
    }

    private void autoReset(Dungeon dungeon) {

        var session = dungeon.getSession();

        for (Spawner s : dungeon.getSpawners()) {
            MobManager.instance().removeAllSpawnerMobs(s);
        }

        var wasOnCooldown = dungeon.isOnCooldown();
        dungeon.clearCooldown();

        resetLock(dungeon);

        for (Room room : dungeon.getRooms()) {
            room.reset();
        }

        session.setPlayersInDungeon(new ArrayList<>());
        session.setSleepStartTime(System.currentTimeMillis());
        session.setDirty(false);

        if (wasOnCooldown)
            (new DungeonUpdatedEvent(dungeon)).callEvent();

        United.logger().info("Dungeon " + dungeon.getName() + " auto-resetting");
    }

    // #endregion

}
