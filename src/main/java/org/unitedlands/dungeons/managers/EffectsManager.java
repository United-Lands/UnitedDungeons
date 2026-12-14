package org.unitedlands.dungeons.managers;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.BoundingBox;
import org.unitedlands.dungeons.UnitedDungeons;
import org.unitedlands.dungeons.classes.Barrier;
import org.unitedlands.dungeons.classes.LockChest;
import org.unitedlands.dungeons.classes.LootChest;
import org.unitedlands.dungeons.classes.Spawner;
import org.unitedlands.dungeons.classes.SupplyChest;
import org.unitedlands.dungeons.classes.configs.UnitedDungeonsConfig;
import org.unitedlands.utils.United;

public class EffectsManager {

    private static EffectsManager instance;

    public static EffectsManager instance() {
        return instance;
    }

    private Set<UUID> viewers = new HashSet<>();

    private BukkitRunnable displayTask = null;
    private Map<UUID, BukkitRunnable> soundLoopTasks = new HashMap<>();

    public EffectsManager() {
        instance = this;
    }

    // #region Visualisation

    public void addViewer(Player player) {
        viewers.add(player.getUniqueId());

        if (displayTask == null)
            startVisualisation();
    }

    public void removeViewer(Player player) {
        if (viewers.remove(player.getUniqueId()) && viewers.isEmpty())
            stopVisualisation();
    }

    private void startVisualisation() {

        var settings = UnitedDungeonsConfig.get().visualisation();

        // POI visualisations
        Particle dungeonCenterParticle = settings.dungeonCenterParticle();
        Particle spawnerParticle = settings.spawnerParticle();
        Particle lootChestParticle = settings.lootChestParticle();
        Particle lockChestParticle = settings.lockChestParticle();
        Particle supplyChestParticle = settings.supplyChestParticle();

        // Barrier visualisations
        Particle barrierParticle = settings.barrierParticle();

        // Warp visualisations
        Particle warpParticle = settings.warpParticle();

        // Room visualisations
        Particle roomEdgeParticle = settings.roomEdgeParticle();
        double roomEdgeParticleDensity = settings.roomEdgeDensity();

        displayTask = new BukkitRunnable() {
            @Override
            public void run() {

                var dungeons = DungeonManager.instance().getDungeons();

                // Room visualisations

                for (UUID viewerId : viewers) {

                    var player = Bukkit.getPlayer(viewerId);
                    if (player == null)
                        continue;

                    for (var dungeon : dungeons) {

                        if (!player.getWorld().equals(dungeon.getLocation().getWorld()))
                            continue;

                        player.spawnParticle(dungeonCenterParticle, dungeon.getLocation(), 1, 0, 0, 0, 0);

                        if (dungeon.getWarpLocation() != null)
                            player.spawnParticle(warpParticle, dungeon.getWarpLocation(), 1, 0, 0, 0, 0);

                        for (var room : dungeon.getRooms()) {
                            var world = dungeon.getLocation().getWorld();
                            var boundingBox = room.getBoundingBox();
                            var boxEdges = getBoundingBoxEdges(world, boundingBox);

                            for (Edge edge : boxEdges) {
                                Location start = edge.start;
                                Location end = edge.end;

                                double dx = end.getX() - start.getX();
                                double dy = end.getY() - start.getY();
                                double dz = end.getZ() - start.getZ();

                                var edgeLength = Math.abs(dx + dy + dz);
                                var particleCount = edgeLength * roomEdgeParticleDensity;

                                for (int i = 0; i <= particleCount; i++) {
                                    double t = (double) i / particleCount;
                                    double x = start.getX() + dx * t;
                                    double y = start.getY() + dy * t;
                                    double z = start.getZ() + dz * t;
                                    player.spawnParticle(roomEdgeParticle, new Location(world, x, y, z), 1, 0, 0, 0, 0);
                                }
                            }

                            for (Spawner spawner : room.getSpawners()) {
                                player.spawnParticle(spawnerParticle, spawner.getLocation(), 1, 0, 0, 0, 0);
                            }

                            for (LootChest chest : room.getLootChests()) {
                                player.spawnParticle(lootChestParticle, chest.getLocation(), 1, 0, 0, 0, 0);
                            }

                            for (LockChest lockChest : room.getLockChests()) {
                                player.spawnParticle(lockChestParticle, lockChest.getLocation(), 1, 0, 0, 0, 0);
                            }

                            for (SupplyChest supplyChest : room.getSupplyChests()) {
                                player.spawnParticle(supplyChestParticle, supplyChest.getLocation(), 1, 0, 0, 0, 0);
                            }

                            for (Barrier barrier : room.getBarriers()) {
                                for (int i = 0; i < barrier.getHeight(); i++) {
                                    var loc = barrier.getLocation().clone();
                                    player.spawnParticle(barrierParticle, loc.add(0, i, 0), 1, 0, 0, 0, 0);
                                }
                            }
                        }
                    }
                }

            }
        };
        displayTask.runTaskTimer(UnitedDungeons.instance(), 0, 10L);
    }

    private void stopVisualisation() {
        if (displayTask != null) {
            displayTask.cancel();
            displayTask = null;
        }
        United.logger().info("Dungeon visualisation task stopped.");
    }

    private Set<Edge> getBoundingBoxEdges(World world, BoundingBox boundingBox) {

        Set<Edge> edges = new HashSet<>();

        double minX = boundingBox.getMinX();
        double minY = boundingBox.getMinY();
        double minZ = boundingBox.getMinZ();
        double maxX = boundingBox.getMaxX();
        double maxY = boundingBox.getMaxY();
        double maxZ = boundingBox.getMaxZ();

        // Top
        edges.add(new Edge(new Location(world, minX, minY, minZ), new Location(world, minX, minY, maxZ)));
        edges.add(new Edge(new Location(world, minX, minY, maxZ), new Location(world, maxX, minY, maxZ)));
        edges.add(new Edge(new Location(world, maxX, minY, maxZ), new Location(world, maxX, minY, minZ)));
        edges.add(new Edge(new Location(world, maxX, minY, minZ), new Location(world, minX, minY, minZ)));
        // Bottom
        edges.add(new Edge(new Location(world, minX, maxY, minZ), new Location(world, minX, maxY, maxZ)));
        edges.add(new Edge(new Location(world, minX, maxY, maxZ), new Location(world, maxX, maxY, maxZ)));
        edges.add(new Edge(new Location(world, maxX, maxY, maxZ), new Location(world, maxX, maxY, minZ)));
        edges.add(new Edge(new Location(world, maxX, maxY, minZ), new Location(world, minX, maxY, minZ)));
        // Verticals
        edges.add(new Edge(new Location(world, minX, minY, minZ), new Location(world, minX, maxY, minZ)));
        edges.add(new Edge(new Location(world, minX, minY, maxZ), new Location(world, minX, maxY, maxZ)));
        edges.add(new Edge(new Location(world, maxX, minY, maxZ), new Location(world, maxX, maxY, maxZ)));
        edges.add(new Edge(new Location(world, maxX, minY, minZ), new Location(world, maxX, maxY, minZ)));

        return edges;
    }

    private static class Edge {
        private Location start, end;

        Edge(Location start, Location end) {
            this.start = start;
            this.end = end;
        }
    }

    // #endregion

    // #region Sound effects

    public void playBossMusicForPlayer(Player player, Location location) {

        var sound = UnitedDungeonsConfig.get().general().bossMusic();
        var loopticks = UnitedDungeonsConfig.get().general().bossMusicLoopLength();

        var existingTask = soundLoopTasks.remove(player.getUniqueId());
        if (existingTask != null) {
            existingTask.cancel();
            player.stopSound(sound);
        }

        var task = new BukkitRunnable() {
            @Override
            public void run() {
                player.playSound(location, sound, 10, 1);
            }
        };
        task.runTaskTimer(UnitedDungeons.instance(), 0, loopticks);
        soundLoopTasks.put(player.getUniqueId(), task);
    }

    public void stopBossMusicForPlayer(Player player) {
        var sound = UnitedDungeonsConfig.get().general().bossMusic();
        var task = soundLoopTasks.remove(player.getUniqueId());
        if (task != null) {
            player.stopSound(sound);
            task.cancel();
        }
    }

    public void shutdown() {
        viewers.clear();
        stopVisualisation();

        var sound = UnitedDungeonsConfig.get().general().bossMusic();
        for (var entry : soundLoopTasks.entrySet()) {
            entry.getValue().cancel();
            var player = Bukkit.getPlayer(entry.getKey());
            if (player != null)
                player.stopSound(sound);
        }
        soundLoopTasks.clear();
    }

    public void stopBossMusicForPlayers(Set<Player> players) {
        for (Player player : players) {
            stopBossMusicForPlayer(player);
        }
    }

    // #endregion
}
