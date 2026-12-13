package org.unitedlands.dungeons.managers;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.unitedlands.dungeons.UnitedDungeons;
import org.unitedlands.dungeons.classes.Dungeon;
import org.unitedlands.dungeons.events.DungeonRemovedEvent;
import org.unitedlands.dungeons.classes.Room;
import org.unitedlands.dungeons.classes.Spawner;
import org.unitedlands.dungeons.classes.configs.UnitedDungeonsConfig;
import org.unitedlands.dungeons.utils.JsonUtils;
import org.unitedlands.utils.United;

public class DungeonManager {

    private static DungeonManager instance;

    public static DungeonManager instance() {
        return instance;
    }

    private Map<UUID, Dungeon> editSessions = new HashMap<>();
    private Map<UUID, Dungeon> dungeons = new HashMap<>();

    private BukkitTask dungeonCheckerTask;

    public DungeonManager() {
        instance = this;
    }

    // #region Public utility functions

    public Collection<Dungeon> getDungeons() {
        if (dungeons == null)
            return new ArrayList<Dungeon>();
        return dungeons.values();
    }

    public List<String> getDungeonNames() {
        if (dungeons == null)
            return new ArrayList<String>();
        return dungeons.values().stream().map(d -> d.getName()).collect(Collectors.toList());
    }

    public List<String> getPublicDungeonNames() {
        if (dungeons == null)
            return new ArrayList<String>();
        return dungeons.values().stream().filter(d -> d.isPublic()).map(d -> d.getName()).collect(Collectors.toList());
    }

    public Dungeon getDungeon(UUID uuid) {
        if (dungeons == null)
            return null;
        return dungeons.getOrDefault(uuid, null);
    }

    public Dungeon getDungeon(String name) {
        if (dungeons == null)
            return null;
        return dungeons.values().stream().filter(d -> d.getName().equals(name)).findFirst().orElse(null);
    }

    public Dungeon getClosestDungeon(Location location) {

        if (dungeons == null || dungeons.isEmpty())
            return null;

        Dungeon closestDungeon = null;
        double closestDistanceSquared = Double.MAX_VALUE;

        for (var dungeon : dungeons.values()) {
            var dungeonLocation = dungeon.getLocation();
            if (!dungeonLocation.getWorld().equals(location.getWorld()))
                continue;
            double distanceSquared = dungeonLocation.distanceSquared(location);
            if (distanceSquared < closestDistanceSquared) {
                closestDistanceSquared = distanceSquared;
                closestDungeon = dungeon;
            }
        }

        return closestDungeon;
    }

    public Room getRoomAtLocation(Dungeon dungeon, Location location) {
        for (Room room : dungeon.getRooms()) {
            if (room.getBoundingBox().contains(location.getX(), location.getY(), location.getZ()))
                return room;
        }
        return null;
    }

    public Dungeon getPlayerDungeon(Player player) {
        for (var dungeon : dungeons.values()) {
            if (dungeon.isPlayerInDungeon(player))
                return dungeon;
        }
        return null;
    }

    // #endregion

    public void addDungeon(Dungeon dungeon) {
        dungeons.put(dungeon.getUuid(), dungeon);
    }

    public void renameDungeon(Dungeon dungeon, String newName) {
        dungeon.setName(newName);
        dungeons.put(dungeon.getUuid(), dungeon);
    }

    public void removeDungeon(Dungeon dungeon) {
        var editSessionsToRemove = editSessions.entrySet().stream().filter(e -> e.getValue().equals(dungeon))
                .collect(Collectors.toList());
        for (var editSession : editSessionsToRemove)
            editSessions.remove(editSession.getKey());
        if (dungeons.remove(dungeon.getUuid()) != null)
            (new DungeonRemovedEvent(dungeon)).callEvent();
    }

    public void loadDungeons() {

        dungeons = new HashMap<>();
        editSessions = new HashMap<>();

        String directoryPath = File.separator + "dungeons";
        File directory = new File(UnitedDungeons.instance().getDataFolder(), directoryPath);

        File[] filesList = directory.listFiles();

        if (filesList != null) {
            for (File file : filesList) {
                Dungeon dungeon = loadDungeon(file);
                if (dungeon != null) {
                    for (var room : dungeon.getRooms())
                        room.setDungeon(dungeon);
                    dungeons.put(dungeon.getUuid(), dungeon);
                    dungeon.reset();
                    United.logger().info("Dungeon " + dungeon.getName() + " loaded.");
                } else {
                    United.logger().error("Error loading dungeon file " + file.getName());
                }
            }
        }

        LootChestManager.instance().loadLootChests(dungeons.values());
    }

    public void startChecks() {

        United.logger().info("Starting dungeon checks...");

        if (dungeonCheckerTask != null)
            dungeonCheckerTask.cancel();

        var frequency = UnitedDungeonsConfig.get().general().tickFrequency();

        dungeonCheckerTask = new BukkitRunnable() {
            @Override
            public void run() {

                for (Dungeon dungeon : dungeons.values()) {

                    if (!dungeon.isActive())
                        continue;

                    dungeon.checkPlayerProximity();
                    dungeon.checkCooldown();
                    dungeon.checkPlayerLockCooldowns();

                    if (!dungeon.isSleeping()) {
                        dungeon.checkPlayerActivity();
                        if (dungeon.isOnCooldown()) {
                            continue;
                        } else if (dungeon.requireLock() && !dungeon.isLocked()) {
                            continue;
                        } else {
                            dungeon.checkLock();
                            dungeon.checkRooms();
                        }
                    } else {
                        if (dungeon.isOnCooldown()) {
                            continue;
                        } else {
                            var autoResetTime = UnitedDungeonsConfig.get().general().autoResetTime();
                            if (autoResetTime != -1L) {
                                var sleepStart = dungeon.getSleepStartTime();
                                if (System.currentTimeMillis() - sleepStart > autoResetTime * 1000L) {
                                    dungeon.autoReset();
                                }
                            }
                        }
                    }
                }

                MobManager.instance().pruneMobs();
            }
        }.runTaskTimer(UnitedDungeons.instance(), 0L, frequency * 20L);
    }

    public void stopChecks() {
        United.logger().info("Clearing dungeon mobs...");
        for (Dungeon dungeon : dungeons.values()) {
            var spawners = dungeon.getSpawners();
            if (spawners != null) {
                for (Spawner s : spawners) {
                    MobManager.instance().removeAllSpawnerMobs(s);
                }
            }
        }
        United.logger().info("Stopping dungeon checks...");
        if (dungeonCheckerTask != null) {
            dungeonCheckerTask.cancel();
            dungeonCheckerTask = null;
        }
    }

    public void saveAllDungeons() {
        United.logger().info("Saving dungeons...");
        for (Dungeon dungeon : dungeons.values()) {
            if (!saveDungeon(dungeon))
                United.logger().error("Could not save dungeon " + dungeon.getName());
        }
    }

    public void saveDungeon(Dungeon dungeon, CommandSender sender) {
        if (!saveDungeon(dungeon)) {
            United.messenger().send(sender, "admin.save.error");
        } else {
            United.messenger().send(sender, "admin.save.success");
        }
    }

    public boolean saveDungeon(Dungeon dungeon) {
        var uuid = dungeon.getUuid();
        var filePath = File.separator + "dungeons" + File.separator + uuid + ".json";

        File dungeonFile = new File(UnitedDungeons.instance().getDataFolder(), filePath);
        if (!dungeonFile.exists()) {
            dungeonFile.getParentFile().mkdirs();
            try {
                dungeonFile.createNewFile();
            } catch (IOException ex) {
                United.logger().error(ex.getMessage());
            }
        }

        try {
            JsonUtils.saveObjectToFile(dungeon, dungeonFile);
            return true;
        } catch (IOException ex) {
            United.logger().error(ex.getMessage());
            return false;
        }
    }

    public Dungeon loadDungeon(File file) {
        try {
            return JsonUtils.loadObjectFromFile(file, Dungeon.class);
        } catch (IOException ex) {
            United.logger().error(ex.getMessage());
            return null;
        }
    }

    public void registerEditSessionForPlayer(UUID userId, Dungeon dungen) {
        editSessions.put(userId, dungen);
    }

    public Dungeon getEditSessionForPlayr(UUID userId) {
        return editSessions.get(userId);
    }
}
