package org.unitedlands.dungeons.utils;

import java.util.HashSet;
import java.util.Set;

import org.bukkit.Location;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.unitedlands.dungeons.classes.Barrier;
import org.unitedlands.dungeons.classes.LockChest;
import org.unitedlands.dungeons.classes.LootChest;
import org.unitedlands.dungeons.classes.Room;
import org.unitedlands.dungeons.classes.Spawner;
import org.unitedlands.dungeons.classes.SupplyChest;
import org.unitedlands.dungeons.managers.LootChestManager;

public class DungeonEditor {

    public static void moveRoom(@NotNull Room room, @NotNull String axis, @NotNull Long distance) {
        Vector shiftVector = switch (axis) {
            case "x" -> new Vector(distance, 0, 0);
            case "y" -> new Vector(0, distance, 0);
            case "z" -> new Vector(0, 0, distance);
            default -> new Vector(0, 0, 0);
        };
        shiftRoom(room, shiftVector);
    }

    public static void shiftRoom(@NotNull Room room, @NotNull Location shift) {
        shiftRoom(room, new Vector(shift.getX(), shift.getY(), shift.getZ()));
    }

    public static void expandRoom(@NotNull Room room, @NotNull String axis, @NotNull Long value) {
        var bbox = room.getBoundingBox().clone();
        switch (axis) {
            case "x" -> bbox.expand(value, 0, 0);
            case "y" -> bbox.expand(0, value, 0);
            case "z" -> bbox.expand(0, 0, value);
        }

        Set<Spawner> spawnersToRemove = new HashSet<>();
        for (Spawner spawner : room.getSpawners()) {
            if (!bbox.contains(spawner.getLocation().toVector()))
                spawnersToRemove.add(spawner);
        }
        for (var spawner : spawnersToRemove)
            room.removeSpawner(spawner);

        Set<LootChest> lootChestsToRemove = new HashSet<>();
        for (LootChest chest : room.getLootChests()) {
            if (!bbox.contains(chest.getLocation().toVector()))
                lootChestsToRemove.add(chest);
        }
        for (var chest : lootChestsToRemove) {
            room.removeLootChest(chest);
            LootChestManager.instance().unregisterLootChest(chest);
        }

        Set<Barrier> barriersToRemove = new HashSet<>();
        for (Barrier barrier : room.getBarriers()) {
            if (!bbox.contains(barrier.getLocation().toVector()))
                barriersToRemove.add(barrier);
        }
        for (var barrier : barriersToRemove)
            room.removeBarrier(barrier);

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

    private static void shiftRoom(Room room, Vector shiftVector) {
        BoundingBox bbox = room.getBoundingBox().clone();
        bbox.shift(shiftVector);
        room.setBoundingBox(bbox);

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

}
