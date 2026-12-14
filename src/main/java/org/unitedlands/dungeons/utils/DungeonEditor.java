package org.unitedlands.dungeons.utils;

import java.util.HashSet;
import java.util.Set;

import org.bukkit.Location;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.unitedlands.dungeons.classes.Barrier;
import org.unitedlands.dungeons.classes.Dungeon;
import org.unitedlands.dungeons.classes.LockChest;
import org.unitedlands.dungeons.classes.LootChest;
import org.unitedlands.dungeons.classes.Room;
import org.unitedlands.dungeons.classes.Spawner;
import org.unitedlands.dungeons.classes.SupplyChest;
import org.unitedlands.dungeons.managers.LootChestManager;
import org.unitedlands.dungeons.managers.MobManager;

public class DungeonEditor {

    public static boolean isValidAxis(String axis) {
        return "x".equals(axis) || "y".equals(axis) || "z".equals(axis);
    }

    public static Vector getAxisVector(@NotNull String axis, double value) {
        return switch (axis) {
            case "x" -> new Vector(value, 0, 0);
            case "y" -> new Vector(0, value, 0);
            case "z" -> new Vector(0, 0, value);
            default -> new Vector(0, 0, 0);
        };
    }

    public static BoundingBox getMovedBox(@NotNull Room room, @NotNull String axis, @NotNull Long distance) {
        return room.getBoundingBox().clone().shift(getAxisVector(axis, distance));
    }

    public static BoundingBox getExpandedBox(@NotNull Room room, @NotNull String axis, @NotNull Long value) {
        return room.getBoundingBox().clone().expand(getAxisVector(axis, value));
    }

    public static boolean overlapsOtherRoom(@NotNull Dungeon dungeon, @NotNull Room room, @NotNull BoundingBox bbox) {
        for (Room otherRoom : dungeon.getRooms()) {
            if (room.equals(otherRoom))
                continue;
            if (bbox.overlaps(otherRoom.getBoundingBox()))
                return true;
        }
        return false;
    }

    public static void moveRoom(@NotNull Room room, @NotNull String axis, @NotNull Long distance) {
        relocateRoom(room, getAxisVector(axis, distance));
    }

    public static void shiftRoom(@NotNull Room room, @NotNull Location shift) {
        relocateRoom(room, new Vector(shift.getX(), shift.getY(), shift.getZ()));
    }

    public static void clearRoom(@NotNull Room room) {
        despawnRoom(room);
        for (LootChest chest : room.getLootChests())
            LootChestManager.instance().unregisterLootChest(chest);
    }

    public static void despawnRoom(@NotNull Room room) {
        room.edit();
        for (Spawner spawner : room.getSpawners())
            MobManager.instance().removeAllSpawnerMobs(spawner);
    }

    public static void relocateRoom(@NotNull Room room, @NotNull Vector shift) {
        despawnRoom(room);
        shiftRoom(room, shift);
        room.reset();
    }

    public static void removeSpawner(@NotNull Room room, @NotNull Spawner spawner) {
        MobManager.instance().removeAllSpawnerMobs(spawner);
        room.removeSpawner(spawner);
    }

    public static void removeLootChest(@NotNull Room room, @NotNull LootChest chest) {
        RoomObjectSpawner.despawnLootChest(chest);
        LootChestManager.instance().unregisterLootChest(chest);
        room.removeLootChest(chest);
    }

    public static void removeLockChest(@NotNull Room room, @NotNull LockChest chest) {
        RoomObjectSpawner.despawnLockChest(chest);
        room.removeLockChest(chest);
    }

    public static void removeSupplyChest(@NotNull Room room, @NotNull SupplyChest chest) {
        RoomObjectSpawner.despawnSupplyChest(chest);
        room.removeSupplyChest(chest);
    }

    public static void removeBarrier(@NotNull Room room, @NotNull Barrier barrier) {
        RoomObjectSpawner.despawnBarrier(barrier, true, true);
        room.removeBarrier(barrier);
    }

    public static void expandRoom(@NotNull Room room, @NotNull String axis, @NotNull Long value) {
        var bbox = getExpandedBox(room, axis, value);

        Set<Spawner> spawnersToRemove = new HashSet<>();
        for (Spawner spawner : room.getSpawners()) {
            if (!bbox.contains(spawner.getLocation().toVector()))
                spawnersToRemove.add(spawner);
        }
        for (var spawner : spawnersToRemove)
            removeSpawner(room, spawner);

        Set<LootChest> lootChestsToRemove = new HashSet<>();
        for (LootChest chest : room.getLootChests()) {
            if (!bbox.contains(chest.getLocation().toVector()))
                lootChestsToRemove.add(chest);
        }
        for (var chest : lootChestsToRemove)
            removeLootChest(room, chest);

        Set<Barrier> barriersToRemove = new HashSet<>();
        for (Barrier barrier : room.getBarriers()) {
            if (!bbox.contains(barrier.getLocation().toVector()))
                barriersToRemove.add(barrier);
        }
        for (var barrier : barriersToRemove)
            removeBarrier(room, barrier);

        Set<LockChest> lockChestsToRemove = new HashSet<>();
        for (LockChest lockChest : room.getLockChests()) {
            if (!bbox.contains(lockChest.getLocation().toVector()))
                lockChestsToRemove.add(lockChest);
        }
        for (var lockChest : lockChestsToRemove)
            removeLockChest(room, lockChest);

        Set<SupplyChest> supplyChestsToRemove = new HashSet<>();
        for (SupplyChest supplyChest : room.getSupplyChests()) {
            if (!bbox.contains(supplyChest.getLocation().toVector()))
                supplyChestsToRemove.add(supplyChest);
        }
        for (var supplyChest : supplyChestsToRemove)
            removeSupplyChest(room, supplyChest);

        room.setBoundingBox(bbox);
    }

    private static void shiftRoom(Room room, Vector shiftVector) {
        BoundingBox bbox = room.getBoundingBox().clone();
        bbox.shift(shiftVector);
        room.setBoundingBox(bbox);

        for (Spawner spawner : room.getSpawners()) {
            spawner.getLocation().add(shiftVector);
        }
        for (LootChest chest : room.getLootChests()) {
            LootChestManager.instance().unregisterLootChest(chest);
            chest.getLocation().add(shiftVector);
            LootChestManager.instance().registerLootChest(chest);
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

}
