package org.unitedlands.dungeons.classes;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.unitedlands.dungeons.UnitedDungeons;
import org.unitedlands.dungeons.classes.configs.UnitedDungeonsConfig;
import org.unitedlands.dungeons.events.DungeonCompleteEvent;
import org.unitedlands.dungeons.events.DungeonOpenEvent;
import org.unitedlands.dungeons.events.DungeonUpdatedEvent;
import org.unitedlands.dungeons.events.HighscoreEvent;
import org.unitedlands.dungeons.events.PlayerEnterDungeonEvent;
import org.unitedlands.dungeons.events.PlayerEnterRoomEvent;
import org.unitedlands.dungeons.events.PlayerExitDungeonEvent;
import org.unitedlands.dungeons.events.PlayerExitRoomEvent;
import org.unitedlands.dungeons.managers.DungeonManager;
import org.unitedlands.dungeons.managers.LootChestManager;
import org.unitedlands.dungeons.managers.MobManager;
import org.unitedlands.dungeons.utils.annotations.Info;
import org.unitedlands.utils.United;
import com.google.gson.annotations.Expose;

public class Dungeon {

    @Expose
    private UUID uuid;
    @Expose
    @Info
    private String name;
    @Expose
    @Info
    private String description;

    @Expose
    private Location location;
    @Expose
    private Location warpLocation;

    @Expose
    @Info
    private boolean isPublic;

    @Expose
    @Info
    private int playerDetectionRange = 128;

    @Expose
    @Info
    private boolean isActive = false;
    private boolean isSleeping = true;
    private boolean isLocked = false;
    @Expose
    @Info
    private boolean isLockable = true;
    @Expose
    @Info
    private boolean requireLock = false;
    private boolean isOnCooldown = false;
    @Expose
    @Info
    private long pulloutTime = 30;
    @Expose
    @Info
    private long cooldownTime = 120;
    @Expose
    @Info
    private long lockTime = 120;
    private long cooldownStart;

    @Expose
    @Info
    private boolean disableElytra = false;
    @Expose
    @Info
    private boolean disableEnderpearls = false;
    @Expose
    @Info
    private boolean disableWindcharge = false;

    @Expose
    @Info
    private boolean scaleMobLevels = false;

    @Expose
    private Set<Room> rooms = new HashSet<>();

    @Expose
    @Info
    int ticksBeforeSleep = 60;
    private int ticksWithoutPlayers = Integer.MAX_VALUE;
    private long sleepStartTime = 0L;

    @Expose
    private ArrayList<HighScore> highscores = new ArrayList<>();

    private Collection<Player> playersInDungeon = new HashSet<Player>();
    private Set<UUID> playersInPullout = new HashSet<>();

    private UUID partyLeader;
    private Set<UUID> lockedPlayersInDungeon = new HashSet<>();
    private long lockStartTime;

    @Expose
    private Set<PlayerLockCooldown> playerLockCooldowns = new HashSet<>();

    public Dungeon() {
        this.uuid = UUID.randomUUID();
    }

    public Dungeon(String name) {
        this.name = name;
        this.uuid = UUID.randomUUID();
    }

    public Dungeon(Location location) {
        setLocation(location);
        this.uuid = UUID.randomUUID();
    }

    public void checkPlayerProximity() {
        boolean playerNearby = false;

        World world = this.location.getWorld();
        double lx = this.location.getX();
        double ly = this.location.getY();
        double lz = this.location.getZ();

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.getWorld().equals(world))
                continue;

            double px = player.getX();
            double py = player.getY();
            double pz = player.getZ();

            if (Math.abs(px - lx) > this.playerDetectionRange)
                continue;
            if (Math.abs(py - ly) > this.playerDetectionRange)
                continue;
            if (Math.abs(pz - lz) > this.playerDetectionRange)
                continue;

            playerNearby = true;
            break;
        }

        if (!playerNearby) {
            if (ticksWithoutPlayers < Integer.MAX_VALUE)
                ticksWithoutPlayers++;
            if (ticksWithoutPlayers >= ticksBeforeSleep && !this.isSleeping) {
                United.logger().info("Dungeon " + this.name + " going to sleep.");
                this.isSleeping = true;
                this.sleepStartTime = System.currentTimeMillis();
            }
        } else {
            if (this.isSleeping) {
                United.logger().info("Dungeon " + this.name + " waking up.");
                ticksWithoutPlayers = 0;
                this.isSleeping = false;
                this.sleepStartTime = 0L;
            }
        }
    }

    public void checkPlayerActivity() {

        updatePlayersInDungeon();

        if (this.isLocked) {
            for (Player player : playersInDungeon) {
                if (player.hasPermission("united.dungeons.admin"))
                    continue;
                if (!lockedPlayersInDungeon.contains(player.getUniqueId())) {
                    player.teleport(this.warpLocation, TeleportCause.SPECTATE);
                    United.messenger().send(player, "dungeon.status.locked",
                            United.formatter().formatDuration(this.getRemainingLockTime()));
                }
            }
        }
        if (this.isOnCooldown) {
            for (Player player : playersInDungeon) {
                if (player.hasPermission("united.dungeons.admin"))
                    continue;
                if (!playersInPullout.contains(player.getUniqueId())) {
                    player.teleport(this.warpLocation, TeleportCause.SPECTATE);
                    United.messenger().send(player, "dungeon.status.cooldown",
                            United.formatter().formatDuration(this.getRemainingCooldown()));
                }
            }
        }

        for (var room : rooms) {
            if (room.getPlayersInRoom().isEmpty())
                continue;

            var needsOtherRoom = room.getNeedsOtherRoomCompleted();
            if (needsOtherRoom != null && !needsOtherRoom.isEmpty()) {
                var otherRoom = rooms.stream().filter(r -> r.getName().equals(needsOtherRoom)).findFirst().orElse(null);
                if (otherRoom != null) {
                    if (!otherRoom.isComplete()) {
                        for (Player player : room.getPlayersInRoom()) {
                            if (player.hasPermission("united.dungeons.admin"))
                                continue;
                            player.teleport(this.warpLocation, TeleportCause.SPECTATE);
                            United.messenger().send(player, "dungeon.room.forbidden");
                            United.logger().error("ERR-ROOM-FORBIDDEN: Player " + player.getName() + " has entered room "
                                    + room.getName() + " in dungeon " + this.getName() + " in an unintended way.");
                        }
                    }
                } else {

                }
            }
        }

    }

    public void updatePlayersInDungeon() {

        if (playersInDungeon == null)
            playersInDungeon = new ArrayList<>();

        updatePlayersInRooms();

        Set<Player> currentPlayersInDungeon = rooms.stream().flatMap(r -> r.getPlayersInRoom().stream())
                .collect(Collectors.toSet());

        if (!isOnCooldown) {
            var pastPlayers = new HashSet<>(playersInDungeon);
            pastPlayers.removeAll(currentPlayersInDungeon);
            for (Player player : pastPlayers) {
                (new PlayerExitDungeonEvent(this, player)).callEvent();
            }

            var newPlayers = new HashSet<>(currentPlayersInDungeon);
            newPlayers.removeAll(playersInDungeon);
            for (Player player : newPlayers) {
                (new PlayerEnterDungeonEvent(this, player)).callEvent();
            }
        }

        playersInDungeon = currentPlayersInDungeon;
    }

    public void updatePlayersInRooms() {

        var uncheckedOnlinePlayers = new HashSet<>(Bukkit.getOnlinePlayers());

        for (Room room : rooms) {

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
                (new PlayerExitRoomEvent(this, room, pastPlayer)).callEvent();
            }

            Set<Player> newPlayersInRoom = new HashSet<>(currentPlayersInRoom);
            newPlayersInRoom.removeAll(room.getPlayersInRoom());
            for (Player newPlayer : newPlayersInRoom) {
                (new PlayerEnterRoomEvent(this, room, newPlayer)).callEvent();
            }

            room.setPlayersInRoom(currentPlayersInRoom);

            uncheckedOnlinePlayers.removeAll(currentPlayersInRoom);
        }

    }

    public void checkRooms() {
        boolean allRoomsComplete = true;
        for (var room : rooms) {
            if (room.isComplete())
                continue;
            if (!room.getPlayersInRoom().isEmpty()) {

                // Spawner checks
                var spawners = room.getSpawners();
                boolean allSpawnersComplete = true;

                if (spawners != null && !spawners.isEmpty()) {
                    for (Spawner spawner : spawners) {
                        spawner.checkCompletion();
                        allSpawnersComplete = allSpawnersComplete && spawner.isComplete();
                        if (!spawner.isComplete()) {
                            if (spawner.isPlayerNearby()) {
                                spawner.prepareSpawn(this);
                            }
                        }
                    }
                }

                // Lock chests checks
                var lockChests = room.getLockChests();
                boolean allLockChestsComplete = true;

                if (lockChests != null && !lockChests.isEmpty()) {
                    for (var lockChest : lockChests) {
                        lockChest.checkCompletion();
                        allLockChestsComplete = allLockChestsComplete && lockChest.isComplete();
                    }
                }

                if (room.mustBeCompleted()) {
                    if (allSpawnersComplete && allLockChestsComplete)
                        room.complete();
                }

            }
            allRoomsComplete = allRoomsComplete && (room.isComplete() || !room.mustBeCompleted());
        }

        if (allRoomsComplete)
            this.complete();

    }

    public boolean isPlayerInDungeon(Player player) {
        return playersInDungeon.contains(player);
    }

    public boolean isPlayerLockedInDungeon(Player player) {
        return lockedPlayersInDungeon.contains(player.getUniqueId());
    }

    public boolean isPartyLeader(Player player) {
        return player.getUniqueId().equals(partyLeader);
    }

    public Collection<Player> getPlayersInDungeon() {
        if (playersInDungeon == null)
            return new HashSet<>();
        return playersInDungeon;
    }

    public void lockDungeon(Player lockingPlayer) {
        partyLeader = lockingPlayer.getUniqueId();
        lockDungeon();
    }

    public void lockDungeon() {

        if (isLocked || isOnCooldown || !isActive)
            return;

        updatePlayersInDungeon();

        var validPlayersForLocking = new HashSet<Player>();
        for (Player player : playersInDungeon) {
            if (!isPlayerOnLockCooldown(player.getUniqueId())) {
                validPlayersForLocking.add(player);
            } else {
                United.messenger().send(player, "dungeon.party.still-on-lock-cooldown",
                        United.formatter().formatDuration(getPlayerRemainingLockCooldown(player.getUniqueId())));
            }
        }

        if (validPlayersForLocking.isEmpty()) {
            return;
        }

        lockedPlayersInDungeon = validPlayersForLocking.stream().map(Player::getUniqueId).collect(Collectors.toCollection(HashSet::new));
        lockStartTime = System.currentTimeMillis();
        isLocked = true;

        for (Player player : validPlayersForLocking) {
            playerLockCooldowns.add(new PlayerLockCooldown(System.currentTimeMillis(), player.getUniqueId()));

        }
        United.messenger().send(validPlayersForLocking, "dungeon.status.lock",
                United.formatter().formatDuration(this.getRemainingLockTime()));

        DungeonManager.instance().saveDungeon(this);

        (new DungeonUpdatedEvent(this)).callEvent();
    }

    public boolean isPlayerOnLockCooldown(UUID playerId) {
        if (playerLockCooldowns == null || playerLockCooldowns.isEmpty())
            return false;
        if (!playerLockCooldowns.stream().anyMatch(r -> r.getPlayer().equals(playerId)))
            return false;

        var record = playerLockCooldowns.stream().filter(r -> r.getPlayer().equals(playerId)).findFirst().orElse(null);
        if (record == null)
            return false;

        var difference = System.currentTimeMillis() - record.getTime();
        var cooldown = UnitedDungeonsConfig.get().general().playerLockCooldown();

        if (difference < cooldown * 1000) {
            return true;
        } else {
            return false;
        }
    }

    public Long getPlayerRemainingLockCooldown(UUID playerId) {
        var record = playerLockCooldowns.stream().filter(r -> r.getPlayer().equals(playerId)).findFirst().orElse(null);
        if (record == null)
            return null;

        var cooldown = UnitedDungeonsConfig.get().general().playerLockCooldown();
        return (cooldown * 1000) - (System.currentTimeMillis() - record.getTime());
    }

    public void invitePlayer(Player player) {
        if (!isLocked)
            return;

        lockedPlayersInDungeon.add(player.getUniqueId());

        United.messenger().send(player, "dungeon.party.invitation-received",
                this.getCleanName());

    }

    public void removeLockedPlayer(Player player) {
        if (!isLocked)
            return;

        lockedPlayersInDungeon.remove(player.getUniqueId());

        if (isPartyLeader(player) && !lockedPlayersInDungeon.isEmpty()) {
            partyLeader = lockedPlayersInDungeon.stream().findFirst().get();
        }

        if (lockedPlayersInDungeon.isEmpty())
            resetLock();
    }

    public void checkCooldown() {
        if (!isOnCooldown)
            return;

        if (System.currentTimeMillis() - cooldownStart >= cooldownTime * 1000) {
            reset();
        }
    }

    public void checkLock() {
        if (!isLocked)
            return;

        if (System.currentTimeMillis() - lockStartTime >= this.lockTime * 1000) {

            United.messenger().send(getLockedPlayersInDungeon(), "dungeon.status.lock-expired",
                    this.getCleanName());

            lockedPlayersInDungeon = new HashSet<>();
            lockStartTime = 0;
            isLocked = false;

            (new DungeonUpdatedEvent(this)).callEvent();
        }
    }

    public void checkPlayerLockCooldowns() {
        if (playerLockCooldowns == null || playerLockCooldowns.isEmpty())
            return;
        Set<PlayerLockCooldown> recordsToRemove = new HashSet<>();
        for (var record : playerLockCooldowns) {
            if (!isPlayerOnLockCooldown(record.getPlayer()))
                recordsToRemove.add(record);
        }
        if (!recordsToRemove.isEmpty()) {
            for (var record : recordsToRemove)
                playerLockCooldowns.remove(record);

            DungeonManager.instance().saveDungeon(this);
        }
    }

    public void complete() {
        updateHighscores();

        playersInPullout = this.playersInDungeon.stream().map(Player::getUniqueId).collect(Collectors.toCollection(HashSet::new));
        playersInPullout.addAll(this.lockedPlayersInDungeon);

        Collection<Player> completingPlayers = new ArrayList<>();
        if (this.isLocked && !this.lockedPlayersInDungeon.isEmpty()) {
            completingPlayers = getLockedPlayersInDungeon();
        } else {
            if (this.playersInDungeon != null && !this.playersInDungeon.isEmpty()) {
                completingPlayers = new ArrayList<>(this.playersInDungeon);
            }
        }

        cooldownStart = System.currentTimeMillis();
        isOnCooldown = true;

        (new DungeonCompleteEvent(this, completingPlayers)).callEvent();

        Bukkit.getScheduler().runTaskLater(UnitedDungeons.instance(), () -> {
            playersInPullout = new HashSet<>();
        }, this.pulloutTime * 20L);

        resetLock();
    }

    private void updateHighscores() {
        if (!this.isLocked || this.lockStartTime == 0)
            return;

        if (this.lockedPlayersInDungeon.isEmpty())
            return;

        Long timeToCompletion = System.currentTimeMillis() - (long) lockStartTime;
        String playerNames = String.join(", ", getLockedPlayerNames());

        var newHighscore = new HighScore(timeToCompletion, playerNames);

        int index = Collections.binarySearch(highscores, newHighscore, Comparator.comparingLong(h -> h.getTime()));
        if (index < 0)
            index = -index - 1;
        highscores.add(index, newHighscore);

        if (index <= 4) {
            (new HighscoreEvent(this, newHighscore, index + 1)).callEvent();
        }

        if (highscores.size() > 5) {
            highscores.remove(highscores.size() - 1);
        }

        DungeonManager.instance().saveDungeon(this);
    }

    public void reset() {

        var spawners = getSpawners();
        if (spawners != null) {
            for (Spawner s : spawners) {
                MobManager.instance().removeAllSpawnerMobs(s);
            }
        }

        cooldownStart = 0;
        isOnCooldown = false;

        resetLock();

        for (Room room : rooms) {
            room.reset();
        }

        if (playersInDungeon.size() > 0) {
            for (var player : playersInDungeon) {
                if (player.hasPermission("united.dungeons.admin"))
                    continue;
                player.teleport(this.warpLocation);
                United.messenger().send(player, "dungeon.reset-teleport");
            }
        }
        playersInDungeon = new ArrayList<>();

        if (isActive) {
            (new DungeonOpenEvent(this)).callEvent();
        } else {
            (new DungeonUpdatedEvent(this)).callEvent();
        }

        United.logger().info("Dungeon " + this.name + " reset");
    }

    public void autoReset() {

        var spawners = getSpawners();
        if (spawners != null) {
            for (Spawner s : spawners) {
                MobManager.instance().removeAllSpawnerMobs(s);
            }
        }

        var wasOnCooldown = isOnCooldown;
        cooldownStart = 0;
        isOnCooldown = false;

        resetLock();

        for (Room room : rooms) {
            room.reset();
        }

        playersInDungeon = new ArrayList<>();
        sleepStartTime = System.currentTimeMillis();

        if (wasOnCooldown)
            (new DungeonUpdatedEvent(this)).callEvent();

        United.logger().info("Dungeon " + this.name + " auto-resetting");
    }

    public void resetLock() {
        var wasLocked = isLocked;
        partyLeader = null;
        lockedPlayersInDungeon = new HashSet<>();
        isLocked = false;
        lockStartTime = 0;

        if (wasLocked)
            (new DungeonUpdatedEvent(this)).callEvent();
    }

    public Set<Spawner> getSpawners() {
        if (rooms == null || rooms.isEmpty())
            return new HashSet<>();
        return rooms.stream().flatMap(r -> r.getSpawners().stream()).collect(Collectors.toSet());
    }

    public String getCleanName() {
        return this.name.replace("_", " ");
    }

    public Long getRemainingCooldown() {
        if (!isOnCooldown)
            return 0L;
        var cooldownLeft = (cooldownTime * 1000) - (System.currentTimeMillis() - cooldownStart);
        return (long) cooldownLeft;
    }

    public long getCooldownEndTime() {
        if (!isOnCooldown)
            return 0L;
        return cooldownStart + cooldownTime * 1000;
    }

    public long getLockEndTime() {
        if (!isLocked)
            return 0L;
        return lockStartTime + lockTime * 1000;
    }

    public Long getRemainingLockTime() {
        if (!isLocked)
            return 0L;
        var lockLeft = (this.lockTime * 1000) - (System.currentTimeMillis() - lockStartTime);
        return (long) lockLeft;
    }

    // #region Room functions

    public Set<Room> getRooms() {
        if (rooms == null)
            return new HashSet<Room>();
        return rooms;
    }

    public void addRoom(@NotNull Room room) {
        if (rooms == null)
            rooms = new HashSet<>();
        if (!rooms.contains(room))
            rooms.add(room);
    }

    public void removeRoom(@NotNull Room room) {
        if (rooms == null)
            return;
        if (rooms.contains(room))
            rooms.remove(room);
    }

    public void moveRoom(@NotNull Room room, @NotNull String axis, @NotNull Long distance) {
        var bbox = room.getBoundingBox().clone();
        Vector shiftVector = new Vector(0, 0, 0);

        switch (axis) {
            case "x":
                shiftVector = new Vector(distance, 0, 0);
                break;
            case "y":
                shiftVector = new Vector(0, distance, 0);
                break;
            case "z":
                shiftVector = new Vector(0, 0, distance);
                break;
        }
        bbox.shift(shiftVector);

        room.setBoundingBox(bbox);
        moveRoomContents(room, shiftVector);

    }

    public void shiftRoom(@NotNull Room room, @NotNull Location shift) {
        var bbox = room.getBoundingBox().clone();
        Vector shiftVector = new Vector(shift.getX(), shift.getY(), shift.getZ());
        bbox.shift(shiftVector);

        room.setBoundingBox(bbox);
        moveRoomContents(room, shiftVector);
    }

    private void moveRoomContents(Room room, Vector shiftVector) {
        for (Spawner spawner : room.getSpawners()) {
            spawner.getLocation().add(shiftVector);
        }
        for (LootChest chest : room.getLootChests()) {
            chest.getLocation().add(shiftVector);
        }
        for (Barrier barrier : room.getBarriers()) {
            barrier.getLocation().add(shiftVector);
        }
        for (LockChest lockChest : room.getLockChests()) {
            lockChest.getLocation().add(shiftVector);
        }
        for (SupplyChest supplyChest : room.getSupplyChests()) {
            supplyChest.getLocation().add(shiftVector);
        }
    }

    public void expandRoom(@NotNull Room room, @NotNull String axis, @NotNull Long value) {
        var bbox = room.getBoundingBox().clone();
        switch (axis) {
            case "x":
                bbox.expand(value, 0, 0);
                break;
            case "y":
                bbox.expand(0, value, 0);
                break;
            case "z":
                bbox.expand(0, 0, value);
                break;
        }

        Set<Spawner> spawnersToRemove = new HashSet<>();
        for (Spawner spawner : room.getSpawners()) {
            var spawnerLocation = new Vector(spawner.getLocation().getX(), spawner.getLocation().getY(),
                    spawner.getLocation().getZ());
            if (!bbox.contains(spawnerLocation)) {
                spawnersToRemove.add(spawner);
            }
        }
        for (var spawner : spawnersToRemove)
            room.removeSpawner(spawner);

        Set<LootChest> chestsToRemove = new HashSet<>();
        for (LootChest chest : room.getLootChests()) {
            var chestLocation = new Vector(chest.getLocation().getX(), chest.getLocation().getY(),
                    chest.getLocation().getZ());
            if (!bbox.contains(chestLocation)) {
                chestsToRemove.add(chest);
            }
        }
        for (var chest : chestsToRemove) {
            room.removeLootChest(chest);
            LootChestManager.instance().unregisterLootChest(chest);
        }

        Set<Barrier> barriersToRemove = new HashSet<>();
        for (Barrier barrier : room.getBarriers()) {
            var barrierLocation = new Vector(barrier.getLocation().getX(), barrier.getLocation().getY(),
                    barrier.getLocation().getZ());
            if (!bbox.contains(barrierLocation)) {
                barriersToRemove.add(barrier);
            }
        }
        for (var chest : barriersToRemove)
            room.removeBarrier(chest);

        Set<LockChest> lockChestsToRemove = new HashSet<>();
        for (LockChest lockChest : room.getLockChests()) {
            if (!bbox.contains(lockChest.getLocation().toVector()))
                lockChestsToRemove.add(lockChest);
        }
        for (var lockChest : lockChestsToRemove)
            room.removeLockChest(lockChest);

        Set<SupplyChest> supplyChestsToRemove = new HashSet<>();
        for (SupplyChest supplyChest : room.getSupplyChests()) {
            if (!bbox.contains(supplyChest.getLocation().toVector()))
                supplyChestsToRemove.add(supplyChest);
        }
        for (var supplyChest : supplyChestsToRemove)
            room.removeSupplyChest(supplyChest);

        room.setBoundingBox(bbox);
    }

    // #endregion

    // #region Getters / Setters

    public UUID getUuid() {
        return uuid;
    }

    public void setUuid(@NotNull UUID uuid) {
        this.uuid = uuid;
    }

    public String getName() {
        return name;
    }

    public void setName(@NotNull String name) {
        this.name = name;
    }

    public String getDescription() {
        if (description == null)
            return "";
        return description;
    }

    public void setDescription(@NotNull String description) {
        this.description = description;
    }

    public Location getLocation() {
        return location;
    }

    public void setLocation(@NotNull Location location) {
        this.location = location.getBlock().getLocation().add(0.5, 0.5, 0.5);
    }

    public Location getWarpLocation() {
        return warpLocation;
    }

    public void setWarpLocation(Location warpLocation) {
        var center = warpLocation.getBlock().getLocation().add(0.5, 0.5, 0.5);
        this.warpLocation = new Location(center.getWorld(), center.getX(), center.getY(), center.getZ(),
                warpLocation.getYaw(), warpLocation.getPitch());
    }

    public boolean isPublic() {
        return isPublic;
    }

    public void setPublic(boolean isPublic) {
        this.isPublic = isPublic;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean isActive) {
        var changed = this.isActive != isActive;
        this.isActive = isActive;

        if (changed)
            (new DungeonUpdatedEvent(this)).callEvent();
    }

    public boolean isSleeping() {
        return isSleeping;
    }

    public void setSleeping(boolean isSleeping) {
        this.isSleeping = isSleeping;
    }

    public boolean isLocked() {
        return isLocked;
    }

    public void setLocked(boolean isLocked) {
        this.isLocked = isLocked;
    }

    public boolean isLockable() {
        return isLockable;
    }

    public void setLockable(boolean isLockable) {
        this.isLockable = isLockable;
    }

    public boolean requireLock() {
        return requireLock;
    }

    public void setRequireLock(boolean requireLock) {
        this.requireLock = requireLock;
    }

    public boolean isOnCooldown() {
        return isOnCooldown;
    }

    public void setOnCooldown(boolean isOnCooldown) {
        this.isOnCooldown = isOnCooldown;
    }

    public double getCooldownTime() {
        return cooldownTime;
    }

    public double getLockTime() {
        return lockTime;
    }

    public double getCooldownStart() {
        return cooldownStart;
    }

    public int getTicksWithoutPlayers() {
        return ticksWithoutPlayers;
    }

    public Collection<Player> getLockedPlayersInDungeon() {
        return onlinePlayers(lockedPlayersInDungeon);
    }

    public Set<UUID> getLockedPlayerIds() {
        return Collections.unmodifiableSet(lockedPlayersInDungeon);
    }

    public List<String> getLockedPlayerNames() {
        return lockedPlayersInDungeon.stream().map(this::playerName).collect(Collectors.toList());
    }

    public double getLockStartTime() {
        return lockStartTime;
    }

    public UUID getPartyLeaderId() {
        return partyLeader;
    }

    public String getPartyLeaderName() {
        return partyLeader != null ? playerName(partyLeader) : null;
    }

    public ArrayList<HighScore> getHighscores() {
        return highscores;
    }

    public void setHighscores(ArrayList<HighScore> highscores) {
        this.highscores = highscores;
    }

    public long getPulloutTime() {
        return pulloutTime;
    }

    public void setPulloutTime(long pulloutTime) {
        this.pulloutTime = pulloutTime;
    }

    public Collection<Player> getPlayersInPullout() {
        return onlinePlayers(playersInPullout);
    }

    private Collection<Player> onlinePlayers(Collection<UUID> playerIds) {
        return playerIds.stream().map(Bukkit::getPlayer).filter(Objects::nonNull).collect(Collectors.toList());
    }

    private String playerName(UUID playerId) {
        var name = Bukkit.getOfflinePlayer(playerId).getName();
        return name != null ? name : playerId.toString();
    }

    public boolean disableElytra() {
        return disableElytra;
    }

    public void setDisableElytra(boolean disableElytra) {
        this.disableElytra = disableElytra;
    }

    public boolean disableEnderpearls() {
        return disableEnderpearls;
    }

    public void setDisableEnderpearls(boolean disableEnderpearls) {
        this.disableEnderpearls = disableEnderpearls;
    }

    public boolean disableWindcharge() {
        return disableWindcharge;
    }

    public void setDisableWindcharge(boolean disableWindcharge) {
        this.disableWindcharge = disableWindcharge;
    }

    public boolean scaleMobLevels() {
        return scaleMobLevels;
    }

    public void setScaleMobLevels(boolean scaleMobLevels) {
        this.scaleMobLevels = scaleMobLevels;
    }

    public long getSleepStartTime() {
        return sleepStartTime;
    }

    // #endregion

}
