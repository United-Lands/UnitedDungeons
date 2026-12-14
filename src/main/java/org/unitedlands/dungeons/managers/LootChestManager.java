package org.unitedlands.dungeons.managers;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Location;
import org.unitedlands.dungeons.classes.Dungeon;
import org.unitedlands.dungeons.classes.LootChest;
import org.unitedlands.utils.United;

public class LootChestManager {

    private static LootChestManager instance;

    public static LootChestManager instance() {
        return instance;
    }

    private record BlockKey(UUID world, int x, int y, int z) {
    }

    private Map<BlockKey, LootChest> lootChests;

    public LootChestManager() {
        instance = this;
    }

    public void loadLootChests(Collection<Dungeon> dungeons) {
        lootChests = new HashMap<>();
        for (var dungeon : dungeons) {
            for (var room : dungeon.getRooms()) {
                for (var chest : room.getLootChests())
                    registerLootChest(chest);
            }
        }
        United.logger().info("Loaded " + lootChests.size() + " loot chests.");
    }

    public void registerLootChest(LootChest chest) {
        if (lootChests == null)
            return;
        var key = toKey(chest.getLocation());
        if (key != null)
            lootChests.put(key, chest);
    }

    public void unregisterLootChest(LootChest chest) {
        if (lootChests == null)
            return;
        var key = toKey(chest.getLocation());
        if (key != null)
            lootChests.remove(key, chest);
    }

    public LootChest getLootChestAtLocation(Location location) {
        if (lootChests == null)
            return null;
        var key = toKey(location);
        if (key == null)
            return null;
        return lootChests.get(key);
    }

    private BlockKey toKey(Location location) {
        if (location == null || location.getWorld() == null)
            return null;
        return new BlockKey(location.getWorld().getUID(), location.getBlockX(), location.getBlockY(),
                location.getBlockZ());
    }

}
