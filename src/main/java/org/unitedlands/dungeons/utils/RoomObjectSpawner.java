package org.unitedlands.dungeons.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Chest;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.type.Fence;
import org.bukkit.block.data.type.Wall;
import org.bukkit.block.data.type.Wall.Height;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.unitedlands.dungeons.UnitedDungeons;
import org.unitedlands.dungeons.classes.Barrier;
import org.unitedlands.dungeons.classes.LockChest;
import org.unitedlands.dungeons.classes.LootChest;
import org.unitedlands.dungeons.classes.Room;
import org.unitedlands.dungeons.classes.SupplyChest;
import org.unitedlands.utils.United;

import com.destroystokyo.paper.ParticleBuilder;

import net.kyori.adventure.text.Component;

public class RoomObjectSpawner {

    public static void spawnSupplyChests(Room room) {
        for (SupplyChest supplyChest : room.getSupplyChests()) {

            String facing = supplyChest.getFacing();
            if (facing == null || facing.isEmpty())
                facing = "NORTH";

            var block = supplyChest.getLocation().getBlock();
            block.setType(Material.CHEST);
            applyFacing(block, facing, "supply chest " + supplyChest.getUuid());

            if (supplyChest.getItems() == null)
                continue;

            var itemsTable = LootGenerator.parseLoot(supplyChest.getItems());
            if (itemsTable.isEmpty())
                continue;

            if (block.getState() instanceof Chest chest) {
                Inventory chestInventory = chest.getInventory();
                chestInventory.clear();
                for (var item : itemsTable) {
                    LootGenerator.addLootToInventory(chestInventory, item, "supply chest in room " + room.getUuid());
                }
            } else {
                United.logger().error("No chest found.");
            }
        }
    }

    public static void despawnSupplyChests(Room room) {
        for (SupplyChest chest : room.getSupplyChests()) {
            despawnSupplyChest(chest);
        }
    }

    public static void despawnSupplyChest(SupplyChest chest) {
        chest.getLocation().getBlock().setType(Material.AIR);
    }

    public static void spawnLootChests(Room room) {
        for (LootChest lootChest : room.getLootChests()) {

            String materialName = lootChest.getMaterial();
            if (materialName == null || materialName.isEmpty())
                materialName = "YELLOW_SHULKER_BOX";
            String facing = lootChest.getFacing();
            if (facing == null || facing.isEmpty())
                facing = "NORTH";

            Material material = Material.CHEST;
            try {
                material = Material.valueOf(materialName);
            } catch (Exception ignore) {
                United.logger().error("Loot chest material not found: " + materialName);
            }

            var block = lootChest.getLocation().getBlock();
            block.setType(material);
            applyFacing(block, facing, "loot chest " + lootChest.getUuid());

            List<UUID> playerUUIDs;
            var dungeon = room.getDungeon();
            if (dungeon != null && dungeon.getSession().isLocked() && !dungeon.getSession().getLockedPlayerIds().isEmpty()) {
                playerUUIDs = new ArrayList<>(dungeon.getSession().getLockedPlayerIds());
            } else {
                playerUUIDs = room.getPlayersInRoom().stream().map(Player::getUniqueId).collect(Collectors.toList());
            }

            if (playerUUIDs.isEmpty())
                continue;

            fillLootChest(room, lootChest, playerUUIDs);

            Bukkit.getScheduler().runTaskLater(UnitedDungeons.instance(), () -> {

                lootChest.getLocation().getWorld().playSound(lootChest.getLocation(), Sound.BLOCK_GRAVEL_HIT, 1, 1);
                new ParticleBuilder(Particle.WAX_OFF)
                        .location(lootChest.getLocation())
                        .offset(0.6, 0.6, 0.6)
                        .receivers(64)
                        .count(24)
                        .spawn();

            }, 1L);
        }
    }

    public static void despawnLootChests(Room room) {
        for (LootChest chest : room.getLootChests()) {
            despawnLootChest(chest);
        }
    }

    public static void despawnLootChest(LootChest chest) {
        chest.clearInventories();
        chest.getLocation().getBlock().setType(Material.AIR);
    }

    public static void spawnLockChests(Room room) {
        for (var lockChest : room.getLockChests()) {
            var block = lockChest.getLocation().getBlock();
            block.setType(Material.CHEST, false);
            applyFacing(block, lockChest.getFacing(), "lock chest " + lockChest.getUuid());
            if (block.getState(false) instanceof Chest chest)
                chest.getBlockInventory().clear();
        }
    }

    public static void despawnLockChests(Room room) {
        for (var lockChest : room.getLockChests()) {
            despawnLockChest(lockChest);
        }
    }

    public static void despawnLockChest(LockChest lockChest) {
        lockChest.getLocation().getBlock().setType(Material.AIR, false);
    }

    public static void spawnBarriers(Room room) {
        for (Barrier barrier : room.getBarriers()) {

            if (!rollTrigger(barrier))
                continue;

            Material barrierMaterial = getBarrierMaterial(barrier);
            if (barrierMaterial == null)
                continue;

            for (int i = 0; i < barrier.getHeight(); i++) {
                var block = barrier.getLocation().clone().add(0, i, 0).getBlock();
                if (!barrier.isInverse()) {
                    if (block.getType() == Material.AIR)
                        placeBarrierBlock(barrier, block, barrierMaterial);
                } else {
                    if (block.getType() == barrierMaterial) {
                        block.setType(Material.AIR);
                    }
                }
            }

            barrier.getLocation().getWorld().playSound(barrier.getLocation(), Sound.BLOCK_GRAVEL_HIT, 1, 1);
        }
    }

    public static void despawnBarriers(Room room, boolean ignoreInverse, boolean ignoreTrigger) {
        for (Barrier barrier : room.getBarriers()) {
            despawnBarrier(barrier, ignoreInverse, ignoreTrigger);
        }
    }

    public static void despawnBarrier(Barrier barrier, boolean ignoreInverse, boolean ignoreTrigger) {

        if (!ignoreTrigger && !rollTrigger(barrier))
            return;

        Material barrierMaterial = getBarrierMaterial(barrier);
        if (barrierMaterial == null)
            return;

        for (int i = 0; i < barrier.getHeight(); i++) {
            var block = barrier.getLocation().clone().add(0, i, 0).getBlock();
            if (!barrier.isInverse() || ignoreInverse) {
                block.setType(Material.AIR);
            } else {
                placeBarrierBlock(barrier, block, barrierMaterial);
            }
        }

        barrier.getLocation().getWorld().playSound(barrier.getLocation(), Sound.BLOCK_GRAVEL_HIT, 1, 1);
    }

    private static void fillLootChest(Room room, LootChest lootChest, List<UUID> playerUUIDs) {

        var context = "loot chest in room " + room.getUuid();

        for (var uuid : playerUUIDs) {
            Inventory inv = Bukkit.createInventory(null, InventoryType.CHEST, Component.text("Dungeon Loot"));
            lootChest.addInventory(uuid, inv);
        }

        if (lootChest.getLoot() != null) {
            var lootTable = LootGenerator.parseLoot(lootChest.getLoot());
            for (var uuid : playerUUIDs) {
                for (var loot : lootTable) {
                    LootGenerator.addLootToInventory(lootChest.getInventory(uuid), loot, context);
                }
            }
        }

        if (lootChest.getRandomLoot() == null || lootChest.getRandomLootCount() <= 0)
            return;

        var randomLootTable = LootGenerator.parseLoot(lootChest.getRandomLoot());
        if (lootChest.randomLootPerPlayer()) {
            for (var uuid : playerUUIDs) {
                for (int i = 0; i < lootChest.getRandomLootCount(); i++) {
                    var loot = LootGenerator.getRandomLoot(randomLootTable);
                    if (loot != null)
                        LootGenerator.addLootToInventory(lootChest.getInventory(uuid), loot, context);
                }
            }
        } else {
            for (int i = 0; i < lootChest.getRandomLootCount(); i++) {
                var loot = LootGenerator.getRandomLoot(randomLootTable);
                if (loot != null) {
                    UUID rndUUID = playerUUIDs.get(ThreadLocalRandom.current().nextInt(playerUUIDs.size()));
                    LootGenerator.addLootToInventory(lootChest.getInventory(rndUUID), loot, context);
                }
            }
        }
    }

    private static boolean rollTrigger(Barrier barrier) {
        double triggerChance = barrier.getTriggerChance() / 100;
        return ThreadLocalRandom.current().nextDouble() <= triggerChance;
    }

    private static Material getBarrierMaterial(Barrier barrier) {
        try {
            return Material.valueOf(barrier.getMaterial());
        } catch (Exception ex) {
            return null;
        }
    }

    private static void placeBarrierBlock(Barrier barrier, Block block, Material barrierMaterial) {
        block.setType(barrierMaterial, true);
        applyFacing(block, barrier.getFacing(), "barrier " + barrier.getUuid());

        // Update the connections one tick later
        Bukkit.getScheduler().runTaskLater(UnitedDungeons.instance(), () -> {
            updateConnections(block);
        }, 1);
    }

    private static void applyFacing(Block block, String facing, String description) {
        if (facing == null || facing.isEmpty())
            return;
        try {
            BlockFace face = BlockFace.valueOf(facing);
            var directional = (Directional) block.getBlockData();
            directional.setFacing(face);
            block.setBlockData(directional);
        } catch (Exception ex) {
            United.logger().error("Wrong facing data on " + description + ": " + facing);
        }
    }

    private static void updateConnections(Block block) {
        var data = block.getBlockData();
        if (data instanceof Wall wall) {
            if (block.getRelative(BlockFace.EAST).getType() != Material.AIR)
                wall.setHeight(BlockFace.EAST, Height.TALL);
            if (block.getRelative(BlockFace.WEST).getType() != Material.AIR)
                wall.setHeight(BlockFace.WEST, Height.TALL);
            if (block.getRelative(BlockFace.NORTH).getType() != Material.AIR)
                wall.setHeight(BlockFace.NORTH, Height.TALL);
            if (block.getRelative(BlockFace.SOUTH).getType() != Material.AIR)
                wall.setHeight(BlockFace.SOUTH, Height.TALL);
            if (block.getRelative(BlockFace.UP).getType() != Material.AIR)
                wall.setUp(true);
            block.setBlockData(wall, true);
        } else if (data instanceof Fence fence) {
            if (block.getRelative(BlockFace.EAST).getType() != Material.AIR)
                fence.setFace(BlockFace.EAST, true);
            if (block.getRelative(BlockFace.WEST).getType() != Material.AIR)
                fence.setFace(BlockFace.WEST, true);
            if (block.getRelative(BlockFace.NORTH).getType() != Material.AIR)
                fence.setFace(BlockFace.NORTH, true);
            if (block.getRelative(BlockFace.SOUTH).getType() != Material.AIR)
                fence.setFace(BlockFace.SOUTH, true);
            block.setBlockData(fence, true);
        }
    }

}
