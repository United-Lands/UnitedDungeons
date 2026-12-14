package org.unitedlands.dungeons.classes;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.bukkit.Location;
import org.bukkit.util.BoundingBox;
import org.jetbrains.annotations.NotNull;
import org.unitedlands.dungeons.classes.configs.UnitedDungeonsConfig;
import org.unitedlands.dungeons.utils.annotations.Info;
import org.unitedlands.dungeons.utils.annotations.Range;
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
    @Range(min = 0)
    private int playerDetectionRange = 128;

    @Expose
    @Info
    private boolean isActive = false;
    @Expose
    @Info
    private boolean isLockable = true;
    @Expose
    @Info
    private boolean requireLock = false;
    @Expose
    private boolean isOnCooldown = false;
    @Expose
    @Info
    @Range(min = 0)
    private long pulloutTime = 30;
    @Expose
    @Info
    @Range(min = 0)
    private long cooldownTime = 120;
    @Expose
    @Info
    @Range(min = 1)
    private long lockTime = 120;
    @Expose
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
    @Range(min = 1)
    private int ticksBeforeSleep = 60;

    @Expose
    private ArrayList<HighScore> highscores = new ArrayList<>();

    @Expose
    private Set<PlayerLockCooldown> playerLockCooldowns = new HashSet<>();

    private transient DungeonSession session;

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

    public DungeonSession getSession() {
        if (session == null)
            session = new DungeonSession(this);
        return session;
    }

    // #region Cooldown

    public void startCooldown() {
        startCooldown(System.currentTimeMillis());
    }

    public void startCooldown(long cooldownStart) {
        this.cooldownStart = cooldownStart;
        this.isOnCooldown = true;
    }

    public void clearCooldown() {
        this.cooldownStart = 0;
        this.isOnCooldown = false;
    }

    public Long getRemainingCooldown() {
        if (!isOnCooldown)
            return 0L;
        return getCooldownEndTime() - System.currentTimeMillis();
    }

    public long getCooldownEndTime() {
        if (!isOnCooldown)
            return 0L;
        return cooldownStart + cooldownTime * 1000;
    }

    // #endregion

    // #region Player lock cooldowns

    public void addPlayerLockCooldown(PlayerLockCooldown record) {
        if (playerLockCooldowns == null)
            playerLockCooldowns = new HashSet<>();
        playerLockCooldowns.removeIf(r -> record.getPlayer().equals(r.getPlayer()));
        playerLockCooldowns.add(record);
    }

    public boolean isPlayerOnLockCooldown(UUID playerId) {
        var remaining = getPlayerRemainingLockCooldown(playerId);
        return remaining != null && remaining > 0;
    }

    public Long getPlayerRemainingLockCooldown(UUID playerId) {
        if (playerLockCooldowns == null)
            return null;
        var record = playerLockCooldowns.stream().filter(r -> r.getPlayer().equals(playerId)).findFirst().orElse(null);
        if (record == null)
            return null;

        return getRemainingLockCooldown(record);
    }

    public boolean removeExpiredPlayerLockCooldowns() {
        if (playerLockCooldowns == null || playerLockCooldowns.isEmpty())
            return false;
        return playerLockCooldowns.removeIf(r -> getRemainingLockCooldown(r) <= 0);
    }

    private long getRemainingLockCooldown(PlayerLockCooldown record) {
        var cooldown = UnitedDungeonsConfig.get().general().playerLockCooldown();
        return (cooldown * 1000L) - (System.currentTimeMillis() - record.getTime());
    }

    // #endregion

    // #region Rooms

    public Set<Room> getRooms() {
        if (rooms == null)
            rooms = new HashSet<>();
        return rooms;
    }

    public Room getRoom(String name) {
        return getRooms().stream().filter(r -> r.getName() != null && r.getName().equals(name)).findFirst()
                .orElse(null);
    }

    public void addRoom(@NotNull Room room) {
        getRooms().add(room);
    }

    public void removeRoom(@NotNull Room room) {
        if (!getRooms().remove(room))
            return;

        var name = room.getName();
        if (name == null)
            return;

        for (Room otherRoom : getRooms()) {
            if (name.equals(otherRoom.getNeedsOtherRoomCompleted()))
                otherRoom.setNeedsOtherRoomCompleted(null);
        }
    }

    public BoundingBox getRoomBounds() {
        BoundingBox bounds = null;
        for (Room room : getRooms()) {
            var box = room.getBoundingBox();
            if (box == null)
                continue;
            if (bounds == null)
                bounds = box.clone();
            else
                bounds.union(box);
        }
        return bounds;
    }

    public Set<Spawner> getSpawners() {
        return getRooms().stream().flatMap(r -> r.getSpawners().stream()).collect(Collectors.toSet());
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

    public String getCleanName() {
        return this.name.replace("_", " ");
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
        this.isActive = isActive;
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

    public long getCooldownTime() {
        return cooldownTime;
    }

    public long getLockTime() {
        return lockTime;
    }

    public long getCooldownStart() {
        return cooldownStart;
    }

    public int getPlayerDetectionRange() {
        return playerDetectionRange;
    }

    public int getTicksBeforeSleep() {
        return ticksBeforeSleep;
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

    // #endregion

}
