package org.unitedlands.dungeons.classes;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;
import org.unitedlands.dungeons.managers.EffectsManager;
import org.unitedlands.dungeons.utils.RoomObjectSpawner;
import org.unitedlands.dungeons.utils.annotations.Info;
import com.google.gson.annotations.Expose;

public class Room {

    @Expose
    private UUID uuid;

    private Dungeon dungeon;

    @Expose
    private BoundingBox boundingBox;
    @Expose
    @Info
    private String name;
    @Expose
    private String description;
    @Expose
    @Info
    private boolean enableLocking = false;
    @Expose
    @Info
    private boolean mustBeCompleted = true;
    @Expose
    @Info
    private boolean showTitle = false;
    @Expose
    @Info
    private boolean useBossMusic = false;

    @Expose
    @Info
    private String needsOtherRoomCompleted;

    private boolean isComplete;

    @Expose
    private Set<Spawner> spawners = new HashSet<>();
    @Expose
    private Set<LootChest> lootChests = new HashSet<>();
    @Expose
    private Set<LockChest> lockChests = new HashSet<>();
    @Expose
    private Set<SupplyChest> supplyChests = new HashSet<>();
    @Expose
    private Set<Barrier> barriers = new HashSet<>();

    private Set<Player> playersInRoom = new HashSet<>();

    public Room() {

    }

    public Room(Location center, int width, int length, int height) {

        width = Math.max(width, 2);
        length = Math.max(length, 2);
        height = Math.max(height, 2);

        width = Math.max(width, 2);
        length = Math.max(length, 2);
        height = Math.max(height, 2);

        this.uuid = UUID.randomUUID();

        double halfWidth = (double) width / 2;
        double halfLength = (double) length / 2;
        double halfHeight = (double) height / 2;

        var centerX = Math.floor(center.getX());
        var centerY = Math.floor(center.getY());
        var centerZ = Math.floor(center.getZ());

        if (width % 2 == 1)
            centerX += 0.5;
        if (height % 2 == 1)
            centerY += 0.5;
        if (length % 2 == 1)
            centerZ += 0.5;

        var x1 = centerX - halfWidth;
        var y1 = centerY - halfHeight;
        var z1 = centerZ - halfLength;
        var x2 = centerX + halfWidth;
        var y2 = centerY + halfHeight;
        var z2 = centerZ + halfLength;

        var box = new BoundingBox(x1, y1, z1, x2, y2, z2);

        setBoundingBox(box);
    }

    public static boolean isReservedName(String name) {
        return name == null || name.isBlank() || name.equalsIgnoreCase("NULL");
    }

    // #region State changes

    public void complete() {

        RoomObjectSpawner.spawnLootChests(this);
        RoomObjectSpawner.despawnLockChests(this);
        RoomObjectSpawner.despawnBarriers(this, false, false);

        if (this.useBossMusic) {
            EffectsManager.instance().stopBossMusicForPlayers(playersInRoom);
        }

        this.isComplete = true;
    }

    public void reset() {

        RoomObjectSpawner.spawnSupplyChests(this);
        RoomObjectSpawner.despawnLootChests(this);
        RoomObjectSpawner.despawnBarriers(this, true, true);

        for (LockChest lockChest : lockChests)
            lockChest.setComplete(false);
        RoomObjectSpawner.spawnLockChests(this);

        RoomObjectSpawner.spawnBarriers(this);

        for (Spawner spawner : spawners)
            spawner.resetCompletion();

        if (this.useBossMusic) {
            EffectsManager.instance().stopBossMusicForPlayers(playersInRoom);
        }

        this.isComplete = false;
    }

    public void edit() {

        RoomObjectSpawner.despawnSupplyChests(this);
        RoomObjectSpawner.despawnLootChests(this);
        RoomObjectSpawner.despawnLockChests(this);
        RoomObjectSpawner.despawnBarriers(this, true, true);

        if (this.useBossMusic) {
            EffectsManager.instance().stopBossMusicForPlayers(playersInRoom);
        }

        this.isComplete = false;
    }

    // #endregion

    // #region Room Objects

    public void addSpawner(Spawner spawner) {
        if (spawners == null)
            spawners = new HashSet<>();
        if (!spawners.contains(spawner))
            spawners.add(spawner);
    }

    public void removeSpawner(Spawner spawner) {
        if (spawners == null)
            return;
        if (spawners.contains(spawner))
            spawners.remove(spawner);
    }

    public void addLootChest(LootChest chest) {
        if (lootChests == null)
            lootChests = new HashSet<>();
        if (!lootChests.contains(chest))
            lootChests.add(chest);
    }

    public void removeLootChest(LootChest chest) {
        if (lootChests == null)
            return;
        if (lootChests.contains(chest))
            lootChests.remove(chest);
    }

    public void addLockChest(LockChest chest) {
        if (lockChests == null)
            lockChests = new HashSet<>();
        if (!lockChests.contains(chest))
            lockChests.add(chest);
    }

    public void removeLockChest(LockChest chest) {
        if (lockChests == null)
            return;
        if (lockChests.contains(chest))
            lockChests.remove(chest);
    }

    public void addSupplyChest(SupplyChest chest) {
        if (supplyChests == null)
            supplyChests = new HashSet<>();
        if (!supplyChests.contains(chest))
            supplyChests.add(chest);
    }

    public void removeSupplyChest(SupplyChest chest) {
        if (supplyChests == null)
            return;
        if (supplyChests.contains(chest))
            supplyChests.remove(chest);
    }

    public void addBarrier(Barrier barrier) {
        if (barriers == null)
            barriers = new HashSet<>();
        if (!barriers.contains(barrier))
            barriers.add(barrier);
    }

    public void removeBarrier(Barrier barrier) {
        if (barriers == null)
            return;
        if (barriers.contains(barrier))
            barriers.remove(barrier);
    }

    public boolean hasObjectives() {
        return !getSpawners().isEmpty() || !getLockChests().isEmpty();
    }

    public boolean hasSpawnerAt(Block block) {
        for (Spawner spawner : getSpawners()) {
            if (spawner.getLocation().getBlock().equals(block))
                return true;
        }
        return false;
    }

    public boolean hasBlockObjectAt(Block block) {
        for (LootChest chest : getLootChests()) {
            if (chest.getLocation().getBlock().equals(block))
                return true;
        }
        for (LockChest chest : getLockChests()) {
            if (chest.getLocation().getBlock().equals(block))
                return true;
        }
        for (SupplyChest chest : getSupplyChests()) {
            if (chest.getLocation().getBlock().equals(block))
                return true;
        }
        for (Barrier barrier : getBarriers()) {
            if (barrier.getLocation().getBlock().equals(block))
                return true;
        }
        return false;
    }

    // #endregion

    // #region Getters and Setters

    public UUID getUuid() {
        return uuid;
    }

    public void setUuid(UUID uuid) {
        this.uuid = uuid;
    }

    public Dungeon getDungeon() {
        return dungeon;
    }

    public void setDungeon(Dungeon dungeon) {
        this.dungeon = dungeon;
    }

    public BoundingBox getBoundingBox() {
        return boundingBox;
    }

    public void setBoundingBox(BoundingBox boundingBox) {
        this.boundingBox = boundingBox;
    }

    public String getName() {
        return name;
    }

    public String getCleanName() {
        if (name != null)
            return name.replace("_", " ");
        return null;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Set<Spawner> getSpawners() {
        if (spawners == null)
            spawners = new HashSet<>();
        return spawners;
    }

    public Set<LootChest> getLootChests() {
        if (lootChests == null)
            lootChests = new HashSet<>();
        return lootChests;
    }

    public Set<LockChest> getLockChests() {
        if (lockChests == null)
            lockChests = new HashSet<>();
        return lockChests;
    }

    public Set<Barrier> getBarriers() {
        if (barriers == null)
            barriers = new HashSet<>();
        return barriers;
    }

    public Set<SupplyChest> getSupplyChests() {
        if (supplyChests == null)
            supplyChests = new HashSet<>();
        return supplyChests;
    }

    public boolean isComplete() {
        return isComplete;
    }

    public void setComplete(boolean isComplete) {
        this.isComplete = isComplete;
    }

    public Set<Player> getPlayersInRoom() {
        if (playersInRoom == null)
            playersInRoom = new HashSet<>();
        return playersInRoom;
    }

    public void setPlayersInRoom(Set<Player> playersInRoom) {
        this.playersInRoom = playersInRoom;
    }

    public boolean enableLocking() {
        return enableLocking;
    }

    public void setEnableLocking(boolean enableLocking) {
        this.enableLocking = enableLocking;
    }

    public boolean mustBeCompleted() {
        return mustBeCompleted;
    }

    public void setMustBeCompleted(boolean mustBeCompleted) {
        this.mustBeCompleted = mustBeCompleted;
    }

    public boolean showTitle() {
        return showTitle;
    }

    public void setShowTitle(boolean showTitle) {
        this.showTitle = showTitle;
    }

    public boolean useBossMusic() {
        return useBossMusic;
    }

    public void setUseBossMusic(boolean useBossMusic) {
        this.useBossMusic = useBossMusic;
    }

    public String getNeedsOtherRoomCompleted() {
        return needsOtherRoomCompleted;
    }

    public void setNeedsOtherRoomCompleted(String needsOtherRoomCompleted) {
        this.needsOtherRoomCompleted = needsOtherRoomCompleted;
    }

    // #endregion

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        Room r = (Room) o;
        return Objects.equals(uuid, r.getUuid());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(uuid);
    }

}
