package org.unitedlands.dungeons.managers;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.dungeons.UnitedDungeons;
import org.unitedlands.dungeons.classes.Dungeon;
import org.unitedlands.dungeons.events.DungeonRemovedEvent;
import org.unitedlands.dungeons.classes.Room;
import org.unitedlands.dungeons.utils.DataWriter;
import org.unitedlands.dungeons.utils.JsonUtils;
import org.unitedlands.utils.United;

public class DungeonManager {

    private static DungeonManager instance;

    public static DungeonManager instance() {
        return instance;
    }

    private Map<UUID, Dungeon> editSessions = new HashMap<>();
    private Map<UUID, Dungeon> dungeons = new HashMap<>();

    private final DataWriter dataWriter;

    public DungeonManager() {
        instance = this;
        dataWriter = new DataWriter(UnitedDungeons.instance());
    }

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

    public boolean isReservedDungeonName(String name) {
        return name == null || name.isBlank() || name.equalsIgnoreCase("NULL") || name.equalsIgnoreCase("clear");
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

    public Dungeon getDungeonAtLocation(Location location) {
        if (dungeons == null || location == null)
            return null;

        for (var dungeon : dungeons.values()) {
            if (!Objects.equals(dungeon.getLocation().getWorld(), location.getWorld()))
                continue;
            if (getRoomAtLocation(dungeon, location) != null)
                return dungeon;
        }
        return null;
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
            if (dungeon.getSession().isPlayerInDungeon(player))
                return dungeon;
        }
        return null;
    }

    public Dungeon getPartyDungeon(Player player) {
        for (var dungeon : dungeons.values()) {
            var session = dungeon.getSession();
            if (session.isLocked() && session.isPlayerLocked(player))
                return dungeon;
        }
        return null;
    }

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

        dataWriter.flush();

        dungeons = new HashMap<>();
        editSessions = new HashMap<>();

        String directoryPath = File.separator + "dungeons";
        File directory = new File(UnitedDungeons.instance().getDataFolder(), directoryPath);

        File[] filesList = directory.listFiles((dir, fileName) -> fileName.toLowerCase().endsWith(".json"));

        if (filesList != null) {
            for (File file : filesList) {
                Dungeon dungeon = loadDungeon(file);
                if (dungeon != null) {
                    for (var room : dungeon.getRooms())
                        room.setDungeon(dungeon);
                    dungeons.put(dungeon.getUuid(), dungeon);
                    DungeonController.instance().restoreAfterLoad(dungeon);
                    United.logger().info("Dungeon " + dungeon.getName() + " loaded.");
                } else {
                    United.logger().error("Error loading dungeon file " + file.getName());
                }
            }
        }

        LootChestManager.instance().loadLootChests(dungeons.values());
    }

    public void saveAllDungeons() {
        United.logger().info("Saving dungeons...");
        for (Dungeon dungeon : dungeons.values())
            saveDungeon(dungeon);
    }

    public void saveDungeon(Dungeon dungeon, CommandSender sender) {
        saveDungeon(dungeon, success -> United.messenger().send(sender,
                success ? "admin.save.success" : "admin.save.error"));
    }

    public void saveDungeon(Dungeon dungeon) {
        saveDungeon(dungeon, (Consumer<Boolean>) null);
    }

    public void saveDungeon(Dungeon dungeon, Consumer<Boolean> callback) {
        try {
            dataWriter.save(getDungeonFile(dungeon), dungeon, callback);
        } catch (Exception ex) {
            United.logger().error("Could not serialize dungeon " + dungeon.getName() + ": " + JsonUtils.describe(ex));
            if (callback != null)
                callback.accept(false);
        }
    }

    public void deleteDungeonFile(Dungeon dungeon, Consumer<Boolean> callback) {
        dataWriter.delete(getDungeonFile(dungeon), callback);
    }

    public void shutdownDataWriter() {
        dataWriter.flush();
        dataWriter.shutdown();
    }

    private File getDungeonFile(Dungeon dungeon) {
        return new File(new File(UnitedDungeons.instance().getDataFolder(), "dungeons"), dungeon.getUuid() + ".json");
    }

    public Dungeon loadDungeon(File file) {
        try {
            return JsonUtils.loadObjectFromFile(file, Dungeon.class);
        } catch (Exception ex) {
            United.logger().error("Could not read dungeon file " + file.getName() + ": " + JsonUtils.describe(ex));
            return null;
        }
    }

    public void registerEditSessionForPlayer(UUID userId, Dungeon dungeon) {
        editSessions.put(userId, dungeon);
    }

    public Dungeon getEditSessionForPlayer(UUID userId) {
        return editSessions.get(userId);
    }
}
